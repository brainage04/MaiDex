package io.github.brainage04.maidex

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.brainage04.maidex.data.AccountRegion
import io.github.brainage04.maidex.data.AppSettingsStore
import io.github.brainage04.maidex.data.CatalogRepository
import io.github.brainage04.maidex.data.CatalogUpdateScheduler
import io.github.brainage04.maidex.data.CircleDailySnapshot
import io.github.brainage04.maidex.data.CircleData
import io.github.brainage04.maidex.data.FilterPreset
import io.github.brainage04.maidex.data.PlayDetail
import io.github.brainage04.maidex.data.PlayerProfile
import io.github.brainage04.maidex.data.PlayCountSnapshot
import io.github.brainage04.maidex.data.UserDataRepository
import io.github.brainage04.maidex.data.TrackingSettings
import io.github.brainage04.maidex.data.UserScore
import io.github.brainage04.maidex.data.ThemeMode
import io.github.brainage04.maidex.network.DX_NET_MAINTENANCE_MESSAGE
import io.github.brainage04.maidex.network.MaimaiDxClient
import io.github.brainage04.maidex.tracking.CircleTrackingScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import androidx.work.WorkInfo
import androidx.work.WorkManager
import io.github.brainage04.maidex.autologin.AutoLoginStore
import io.github.brainage04.maidex.autologin.AutoUpdateScheduler
import io.github.brainage04.maidex.autologin.AutoUpdateWorker
import io.github.brainage04.maidex.autologin.DxNetCredentials
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CatalogRepository(application)
    private val userRepository = UserDataRepository(application)
    private val dxClient by lazy(LazyThreadSafetyMode.NONE) { MaimaiDxClient() }
    private val scores = MutableStateFlow<Map<String, UserScore>>(emptyMap())
    private val playDetails = MutableStateFlow<Map<String, PlayDetail>>(emptyMap())
    private val profile = MutableStateFlow<PlayerProfile?>(null)
    private val importStatus = MutableStateFlow<ImportStatus>(ImportStatus.Idle)
    private val circleHistory = MutableStateFlow<List<CircleData>>(emptyList())
    private val circleSnapshots = MutableStateFlow<List<CircleDailySnapshot>>(emptyList())
    private val playCountSnapshots = MutableStateFlow<List<PlayCountSnapshot>>(emptyList())
    private val trackingSettings = MutableStateFlow(TrackingSettings())
    private val autoLoginStore = AutoLoginStore.create(application)
    private val autoLoginState = MutableStateFlow(AutoLoginUiState())
    val autoLogin: StateFlow<AutoLoginUiState> = autoLoginState
    private val autoUpdateEvents = Channel<String>(Channel.BUFFERED)

    /** One-off in-app messages marking the start and end of an automatic update; buffered until shown. */
    val autoUpdateMessages: Flow<String> = autoUpdateEvents.receiveAsFlow()

    private val appSettings = AppSettingsStore(application)
    private val themeModeState = MutableStateFlow(appSettings.themeMode())
    val themeMode: StateFlow<ThemeMode> = themeModeState

    fun setThemeMode(mode: ThemeMode) {
        appSettings.setThemeMode(mode)
        themeModeState.value = mode
    }

    private val trackingData = combine(
        circleHistory,
        circleSnapshots,
        playCountSnapshots,
        trackingSettings,
    ) { history, circlePoints, playCounts, settings ->
        TrackingData(history, circlePoints, playCounts, settings)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TrackingData())

    private val playerData = combine(scores, playDetails, profile, importStatus, trackingData) {
            currentScores,
            currentDetails,
            currentProfile,
            currentImportStatus,
            currentTracking,
        ->
        PlayerData(
            currentScores,
            currentDetails,
            currentProfile,
            currentImportStatus,
            currentTracking,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PlayerData())

    val catalog = CatalogController(viewModelScope, playerData, object : PresetStore {
        override suspend fun save(preset: FilterPreset) = withContext(Dispatchers.IO) {
            userRepository.saveFilterPreset(preset)
            userRepository.loadFilterPresets()
        }

        override suspend fun delete(id: String) = withContext(Dispatchers.IO) {
            userRepository.deleteFilterPreset(id)
            userRepository.loadFilterPresets()
        }
    }) {
        val loaded = withContext(Dispatchers.IO) { repository.load() }
        CatalogUpdateScheduler.schedule(application)
        loaded
    }

    init {
        viewModelScope.launch {
            reloadUserData()
            if (profile.value != null) {
                CircleTrackingScheduler.schedule(application)
            }
        }
        viewModelScope.launch { reloadAutoLoginState() }
        viewModelScope.launch { observeAutoUpdates() }
    }

    private suspend fun reloadUserData() {
        withContext(Dispatchers.IO) {
            scores.value = userRepository.loadScores()
            playDetails.value = userRepository.loadPlayDetails()
            profile.value = userRepository.loadProfile()
            catalog.setPresets(userRepository.loadFilterPresets())
        }
        reloadTrackingData()
    }

    fun importData(region: AccountRegion) {
        val charts = catalog.charts ?: return
        if (importStatus.value is ImportStatus.Running) return
        viewModelScope.launch {
            importStatus.value = ImportStatus.Running("Starting import…")
            val version = userRepository.beginAccountRequest()
            runCatching {
                val result = dxClient.import(region, charts) { message ->
                    importStatus.value = ImportStatus.Running(message)
                }
                val cachedProfile = withContext(Dispatchers.IO) { userRepository.saveImport(result, version) }
                result.copy(profile = cachedProfile)
            }.onSuccess { result ->
                scores.value = result.scores.associateBy(UserScore::chartKey)
                playDetails.value = withContext(Dispatchers.IO) { userRepository.loadPlayDetails() }
                profile.value = result.profile
                reloadTrackingData()
                CircleTrackingScheduler.schedule(getApplication())
                importStatus.value = ImportStatus.Success(
                    imported = result.scores.size,
                    recentDetails = result.playDetails.size,
                    unmatched = result.unmatchedCharts,
                )
            }.onFailure { failure ->
                if (failure is CancellationException) throw failure
                importStatus.value = ImportStatus.Failure(
                    failure.message ?: "Unable to import DX NET data",
                )
            }
        }
    }

    fun clearAccount() {
        viewModelScope.launch {
            AutoUpdateScheduler.cancel(getApplication())
            withContext(Dispatchers.IO) {
                userRepository.clear()
                autoLoginStore.forget()
            }
            scores.value = emptyMap()
            playDetails.value = emptyMap()
            profile.value = null
            importStatus.value = ImportStatus.Idle
            circleHistory.value = emptyList()
            circleSnapshots.value = emptyList()
            playCountSnapshots.value = emptyList()
            trackingSettings.value = TrackingSettings()
            CircleTrackingScheduler.cancel(getApplication())
            reloadAutoLoginState()
        }
    }

    /** Called whenever the app comes to the foreground; does nothing unless the user opted in. */
    fun requestAutoUpdateOnAppOpen() {
        viewModelScope.launch {
            val enabled = withContext(Dispatchers.IO) { autoLoginStore.isEnabled }
            if (enabled) AutoUpdateScheduler.request(getApplication())
        }
    }

    /** Encrypts and saves the credentials, turns automatic sign-in on, and starts an update now. */
    fun saveAutoLoginCredentials(username: String, password: String) {
        val credentials = runCatching { DxNetCredentials(username.trim(), password) }.getOrNull() ?: return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    autoLoginStore.saveCredentials(credentials)
                    autoLoginStore.setEnabled(true)
                }
            }
            saved.onFailure { failure ->
                autoUpdateEvents.trySend("Couldn't store credentials securely: ${failure.message}")
            }
            reloadAutoLoginState()
            if (saved.isSuccess) AutoUpdateScheduler.request(getApplication(), force = true)
        }
    }

    /** Opt in or out. Opting out keeps saved credentials until [forgetAutoLoginCredentials]. */
    fun setAutoLoginEnabled(enabled: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { autoLoginStore.setEnabled(enabled) }
            if (enabled) AutoUpdateScheduler.request(getApplication()) else AutoUpdateScheduler.cancel(getApplication())
            reloadAutoLoginState()
        }
    }

    fun forgetAutoLoginCredentials() {
        viewModelScope.launch {
            AutoUpdateScheduler.cancel(getApplication())
            withContext(Dispatchers.IO) { autoLoginStore.forget() }
            reloadAutoLoginState()
        }
    }

    private suspend fun reloadAutoLoginState() {
        autoLoginState.value = withContext(Dispatchers.IO) {
            AutoLoginUiState(
                enabled = autoLoginStore.isEnabled,
                username = autoLoginStore.savedUsername(),
                pausedReason = autoLoginStore.rejectionMessage,
                lastResult = autoLoginStore.lastResult,
                supported = (userRepository.loadProfile()?.region ?: AccountRegion.INTERNATIONAL).supportsSegaIdLogin,
            )
        }
    }

    /** Mirrors the background worker into the in-app status and snackbar events. */
    private suspend fun observeAutoUpdates() {
        val observingSince = System.currentTimeMillis()
        val announced = mutableSetOf<UUID>()
        val handled = mutableSetOf<UUID>()
        WorkManager.getInstance(getApplication())
            .getWorkInfosForUniqueWorkFlow(AutoUpdateScheduler.WORK_NAME)
            .collect { infos ->
                val info = infos.lastOrNull() ?: return@collect
                if (!info.state.isFinished) {
                    val message = info.progress.getString(AutoUpdateWorker.KEY_MESSAGE) ?: return@collect
                    importStatus.value = ImportStatus.Running(message)
                    if (announced.add(info.id)) autoUpdateEvents.trySend(AutoUpdateWorker.STARTED_MESSAGE)
                    return@collect
                }
                // React once per run, and only to runs that finished while this screen existed (a run
                // can finish before its RUNNING state is ever observed), not to stale earlier results.
                val finishedAt = info.outputData.getLong(AutoUpdateWorker.KEY_FINISHED_AT, 0L)
                if (finishedAt < observingSince && info.id !in announced) return@collect
                if (!handled.add(info.id)) return@collect
                val output = info.outputData
                val message = output.getString(AutoUpdateWorker.KEY_MESSAGE)
                when (output.getString(AutoUpdateWorker.KEY_OUTCOME)) {
                    AutoUpdateWorker.OUTCOME_UPDATED -> {
                        reloadUserData()
                        CircleTrackingScheduler.schedule(getApplication())
                        importStatus.value = ImportStatus.Success(
                            imported = output.getInt(AutoUpdateWorker.KEY_SCORES, 0),
                            recentDetails = output.getInt(AutoUpdateWorker.KEY_RECENT, 0),
                            unmatched = output.getInt(AutoUpdateWorker.KEY_UNMATCHED, 0),
                        )
                        autoUpdateEvents.trySend("DX NET data updated: ${message.orEmpty()}")
                    }
                    AutoUpdateWorker.OUTCOME_FAILED -> {
                        importStatus.value = ImportStatus.Failure(message ?: "Automatic DX NET update failed")
                        autoUpdateEvents.trySend("Automatic DX NET update failed: ${message.orEmpty()}")
                    }
                    AutoUpdateWorker.OUTCOME_MAINTENANCE -> {
                        importStatus.value = ImportStatus.Failure(DX_NET_MAINTENANCE_MESSAGE)
                        autoUpdateEvents.trySend(DX_NET_MAINTENANCE_MESSAGE)
                    }
                    else -> if (importStatus.value is ImportStatus.Running) importStatus.value = ImportStatus.Idle
                }
                if (info.state == WorkInfo.State.CANCELLED && importStatus.value is ImportStatus.Running) {
                    importStatus.value = ImportStatus.Idle
                }
                reloadAutoLoginState()
            }
    }


    fun refreshTrackingData() {
        viewModelScope.launch { reloadTrackingData() }
    }

    private suspend fun reloadTrackingData() {
        val loaded = withContext(Dispatchers.IO) {
            TrackingData(
                circleHistory = userRepository.loadCircleHistory(),
                circleSnapshots = userRepository.loadCircleSnapshots(),
                playCountSnapshots = userRepository.loadPlayCountSnapshots(),
                settings = userRepository.loadTrackingSettings(),
            )
        }
        circleHistory.value = loaded.circleHistory
        circleSnapshots.value = loaded.circleSnapshots
        playCountSnapshots.value = loaded.playCountSnapshots
        trackingSettings.value = loaded.settings
    }

    fun dismissImportStatus() {
        if (importStatus.value !is ImportStatus.Running) importStatus.value = ImportStatus.Idle
    }
}

data class AutoLoginUiState(
    val enabled: Boolean = false,
    val username: String? = null,
    val pausedReason: String? = null,
    val lastResult: String? = null,
    val supported: Boolean = true,
)
