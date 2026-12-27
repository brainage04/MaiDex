package io.github.brainage04.maidex.ui

import android.app.Activity
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.brainage04.maidex.data.decodeFilters
import io.github.brainage04.maidex.data.encodeFilters
import io.github.brainage04.maidex.ui.theme.MaiDexTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import io.github.brainage04.maidex.BuildConfig
import io.github.brainage04.maidex.DxNetLoginActivity
import io.github.brainage04.maidex.CatalogUiState
import io.github.brainage04.maidex.ImportStatus
import io.github.brainage04.maidex.MainViewModel
import io.github.brainage04.maidex.AutoLoginUiState
import androidx.compose.material3.SnackbarHostState
import io.github.brainage04.maidex.R
import io.github.brainage04.maidex.data.AccountRegion
import io.github.brainage04.maidex.data.BestScore
import io.github.brainage04.maidex.data.BestScoreMetric
import io.github.brainage04.maidex.data.CatalogInfo
import io.github.brainage04.maidex.data.ChartFilters
import io.github.brainage04.maidex.data.ComboMedal
import io.github.brainage04.maidex.data.CircleDailySnapshot
import io.github.brainage04.maidex.data.CircleData
import io.github.brainage04.maidex.data.MedalLevelTable
import io.github.brainage04.maidex.data.SongChart
import io.github.brainage04.maidex.data.DxNetAssets
import io.github.brainage04.maidex.data.Grade
import io.github.brainage04.maidex.data.JudgeCounts
import io.github.brainage04.maidex.data.PlayDetail
import io.github.brainage04.maidex.data.PlayCountSnapshot
import io.github.brainage04.maidex.data.PlayerProfile
import io.github.brainage04.maidex.data.ScoreAnalytics
import io.github.brainage04.maidex.data.ScoreAnalyticsSummary
import java.util.Locale
import io.github.brainage04.maidex.data.SyncMedal
import io.github.brainage04.maidex.data.TrackingSettings
import io.github.brainage04.maidex.data.UserScore
import io.github.brainage04.maidex.network.DX_NET_MAINTENANCE_MESSAGE
import io.github.brainage04.maidex.rating.AchievementLossCalculator
import io.github.brainage04.maidex.rating.RatingCalculator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import org.json.JSONObject

import androidx.compose.foundation.lazy.LazyListState

class AndroidDxNetUi(private val viewModel: MainViewModel) : DxNetUi {
    override val version = BuildConfig.VERSION_NAME
    override val filtersSaver = Saver<ChartFilters, String>(
        save = { encodeFilters(it).toString() },
        restore = { decodeFilters(JSONObject(it)) },
    )

    @Composable
    override fun UpdateStatus(loading: Boolean, snackbarHostState: SnackbarHostState) {
        LaunchedEffect(viewModel) {
            viewModel.autoUpdateMessages.collect { message ->
                snackbarHostState.currentSnackbarData?.dismiss()
                launch { snackbarHostState.showSnackbar(message, withDismissAction = true) }
            }
        }
        ReportDrawnWhen { !loading }
    }

    @Composable
    override fun Menu(profile: PlayerProfile?, onOpen: (AppScreen) -> Unit) {
        Column {
            NavigationDrawerItem(
                label = { Text("DX NET account") },
                selected = false,
                onClick = { onOpen(AppScreen.Account) },
                icon = {
                    if (profile?.avatarUrl.isNullOrBlank()) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null)
                    } else {
                        DxNetAvatar(profile = profile, modifier = Modifier.size(28.dp))
                    }
                },
                modifier = Modifier.padding(horizontal = 12.dp).uiTag("drawer", "account"),
            )
            NavigationDrawerItem(
                label = { Text("Circle data") },
                selected = false,
                onClick = { onOpen(AppScreen.Circle) },
                icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                modifier = Modifier.padding(horizontal = 12.dp).uiTag("drawer", "circle"),
            )
            NavigationDrawerItem(
                label = { Text("Score stats") },
                selected = false,
                onClick = { onOpen(AppScreen.ScoreStats) },
                icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                modifier = Modifier.padding(horizontal = 12.dp).uiTag("drawer", "score-stats"),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
    }

    @Composable
    override fun About(info: CatalogInfo?) {
        InfoSection(
            title = "Offline catalog",
            body = "MaiDex starts with a bundled catalog, then checks arcade-songs every hour. " +
                "A changed source is rebuilt into a validated local database and becomes active " +
                "on the next app launch; the current catalog always remains available offline.",
        )
        InfoSection(
            title = "Catalog freshness",
            body = "arcade-songs does not publish a fixed update schedule. " +
                if ((info?.lastCheckedAt ?: 0L) > 0L) {
                    "MaiDex last checked the published dataset " +
                        "${formatTrackedTime(info?.lastCheckedAt ?: 0L)}."
                } else {
                    "MaiDex will check the published dataset when Android next runs the hourly updater."
                },
        )
        InfoSection(
            title = "DX NET and privacy",
            body = "Sign-in happens on the official DX NET site. Imported scores, recent-play " +
                "details, circle history, play-count snapshots, cookies, and cached artwork stay " +
                "in app-private storage on this device. MaiDex does not store your SEGA ID password.",
        )
        InfoSection(
            title = "Hourly DX NET tracking",
            body = "MaiDex asks Android to refresh circle, member, profile, and play-count data once " +
                "per hour while the saved session remains valid. Android may defer exact timing for " +
                "battery or network reasons; DX NET cannot backfill unavailable history.",
        )
        InfoSection(
            title = "Images and matching",
            body = "Cover thumbnails ship with the app and full-size cover art is cached after viewing; profile/circle artwork is cached after import. " +
                "DX NET scores are matched by song, chart type, difficulty, and level. A source change " +
                "is downloaded hourly and used after the next app launch.",
        )
    }

    @Composable
    override fun Screen(
        screen: AppScreen.Online,
        state: CatalogUiState,
        backStack: AppBackStack,
        pop: () -> Unit,
        openChart: (SongChart) -> Unit,
    ) {
        val autoLogin by viewModel.autoLogin.collectAsStateWithLifecycle()
        when (screen) {
            AppScreen.Account -> AccountScreen(
                profile = state.profile,
                importStatus = state.importStatus,
                playCountSnapshots = state.playCountSnapshots,
                autoLogin = autoLogin,
                onImportData = viewModel::importData,
                onClear = viewModel::clearAccount,
                onSaveAutoLoginCredentials = viewModel::saveAutoLoginCredentials,
                onAutoLoginEnabledChange = viewModel::setAutoLoginEnabled,
                onForgetAutoLoginCredentials = viewModel::forgetAutoLoginCredentials,
                onOpenProfileCard = { backStack.push(AppScreen.ProfileCard) },
                onOpenPlayCountHistory = { backStack.push(AppScreen.PlayCountHistory) },
                onBack = {
                    viewModel.dismissImportStatus()
                    pop()
                },
            )

            AppScreen.ProfileCard -> {
                val profile = state.profile
                if (profile != null) {
                    ProfileCardScreen(profile = profile, onBack = pop)
                } else {
                    LaunchedEffect(screen) { pop() }
                }
            }

            AppScreen.PlayCountHistory -> PlayCountHistoryScreen(
                snapshots = state.playCountSnapshots,
                onBack = pop,
            )

            AppScreen.Circle -> CircleScreen(
                history = state.circleHistory,
                snapshots = state.circleSnapshots,
                trackingSettings = state.trackingSettings,
                importStatus = state.importStatus,
                onSync = {
                    viewModel.importData(state.profile?.region ?: AccountRegion.INTERNATIONAL)
                },
                onOpenAccount = { backStack.push(AppScreen.Account) },
                onBack = pop,
            )

            AppScreen.ScoreStats -> ScoreStatsScreen(
                charts = state.allCharts,
                scores = state.scores,
                onBack = pop,
                onChart = openChart,
                onOpenAccount = { backStack.push(AppScreen.Account) },
            )
        }
    }

    @Composable
    override fun Prefetch(listState: LazyListState, urls: List<String>) = PrefetchJackets(listState, urls)

    @Composable
    override fun ScorePanel(chart: SongChart, score: UserScore) = DxNetScorePanel(chart, score)

    @Composable
    override fun ScoreDetails(chart: SongChart, score: UserScore, playDetail: PlayDetail?, state: CatalogUiState) =
        ScoreSection(chart, score, playDetail, state)
}

@Composable
private fun DxNetScorePanel(
    chart: SongChart,
    score: UserScore,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scorePanelColor(score.grade),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, MaiDexTheme.colors.scoreBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    String.format(Locale.US, "%.4f%%", score.achievement),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaiDexTheme.colors.ink,
                )
                AsyncImage(
                    model = DxNetAssets.gradeIconUrl(score.grade),
                    contentDescription = "${score.grade.label} rank",
                    modifier = Modifier
                        .width(52.dp)
                        .height(24.dp),
                    contentScale = ContentScale.Fit,
                )
                if (score.comboMedal != ComboMedal.NONE) {
                    AsyncImage(
                        model = DxNetAssets.comboIconUrl(score.comboMedal),
                        contentDescription = score.comboMedal.label,
                        modifier = Modifier
                            .width(32.dp)
                            .height(27.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                if (score.syncMedal != SyncMedal.NONE) {
                    AsyncImage(
                        model = DxNetAssets.syncIconUrl(score.syncMedal),
                        contentDescription = score.syncMedal.label,
                        modifier = Modifier
                            .width(32.dp)
                            .height(27.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            DxScoreLine(score = score)
            HorizontalDivider(color = MaiDexTheme.colors.ink.copy(alpha = 0.16f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "NOTES DESIGNER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = MaiDexTheme.colors.positive,
                    )
                    Text(
                        titleWithRomanization(
                            chart.noteDesigner.orEmpty(),
                            chart.noteDesignerRomanized,
                        ).ifBlank { "—" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaiDexTheme.colors.inkSoft,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    RatingCalculator.chartRating(chart, score)?.let {
                        Text(
                            "Rt $it",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = MaiDexTheme.colors.ink,
                        )
                    }
                    chart.bpm?.let {
                        Text(
                            "BPM $it",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaiDexTheme.colors.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DxScoreLine(
    score: UserScore,
    modifier: Modifier = Modifier,
) {
    val percentage = score.dxScorePercentage
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = Color(0xFF169B55),
                shape = RoundedCornerShape(3.dp),
            ) {
                Text(
                    "DX SCORE",
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                )
            }
            Text(
                "${score.dxScore} / ${score.maxDxScore}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black,
                color = MaiDexTheme.colors.inkSoft,
            )
            DxStarImage(score.dxStarCount)
        }
        percentage?.let {
            Text(
                "${String.format(Locale.US, "%.2f", it)}% of maximum DX score",
                modifier = Modifier.align(Alignment.End),
                style = MaterialTheme.typography.labelSmall,
                color = MaiDexTheme.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun DxStarImage(stars: Int) {
    val resourceId = when (stars) {
        1 -> R.drawable.dxstar_1
        2 -> R.drawable.dxstar_2
        3 -> R.drawable.dxstar_3
        4 -> R.drawable.dxstar_4
        5 -> R.drawable.dxstar_5
        else -> return
    }
    Image(
        painter = painterResource(resourceId),
        contentDescription = "$stars DX stars",
        modifier = Modifier
            .width(94.dp)
            .height(16.dp),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun AccountScreen(
    profile: PlayerProfile?,
    importStatus: ImportStatus,
    playCountSnapshots: List<PlayCountSnapshot>,
    autoLogin: AutoLoginUiState,
    onImportData: (AccountRegion) -> Unit,
    onClear: () -> Unit,
    onSaveAutoLoginCredentials: (String, String) -> Unit,
    onAutoLoginEnabledChange: (Boolean) -> Unit,
    onForgetAutoLoginCredentials: () -> Unit,
    onOpenProfileCard: () -> Unit,
    onOpenPlayCountHistory: () -> Unit,
    onBack: () -> Unit,
) {
    var region by rememberSaveable(profile?.region) {
        mutableStateOf(profile?.region ?: AccountRegion.INTERNATIONAL)
    }
    val context = LocalContext.current
    val isImporting = importStatus is ImportStatus.Running
    val loginLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) onImportData(region)
    }

    SecondaryScreen(title = "maimai DX NET", subtitle = profile?.name, onBack = onBack) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                "Region",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccountRegion.entries.forEach { option ->
                    FilterChip(
                        selected = region == option,
                        enabled = !isImporting,
                        onClick = { region = option },
                        modifier = Modifier.uiTag("account", "region", option.label),
                        label = { Text(option.label) },
                    )
                }
            }

            if (profile != null) {
                DxNetProfileCard(
                    profile = profile,
                    modifier = Modifier
                        .padding(top = 6.dp, bottom = 8.dp)
                        .uiTag("account", "profile-card")
                        .clickable(onClick = onOpenProfileCard),
                )
                DxNetPlayCounts(profile)
                if (playCountSnapshots.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${playCountSnapshots.size} daily play-count snapshot" +
                                if (playCountSnapshots.size == 1) "" else "s",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onOpenPlayCountHistory, modifier = Modifier.uiTag("account", "play-count-history")) {
                            Text("View history")
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 8.dp),
                    color = MaiDexTheme.colors.infoContainer,
                    border = BorderStroke(1.dp, MaiDexTheme.colors.infoBorder),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaiDexTheme.colors.info,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("No DX NET profile imported", fontWeight = FontWeight.Bold)
                            Text(
                                "Sign in to import your profile, scores, play history, and circle data.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            when (importStatus) {
                is ImportStatus.Running -> Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(9.dp))
                    Text(importStatus.message)
                }
                is ImportStatus.Success -> Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Imported ${importStatus.imported} scores and " +
                            "${importStatus.recentDetails} recent play details.",
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (importStatus.unmatched > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                "${importStatus.unmatched} DX NET score entries could not be matched " +
                                    "to this catalog, so they are not shown. This usually means a chart " +
                                    "was added or renamed before the offline metadata was updated.",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
                is ImportStatus.Failure -> Text(
                    importStatus.message,
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                )
                ImportStatus.Idle -> Unit
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        "Sign-in opens the official DX NET site full screen. MaiDex automatically imports " +
                            "your profile, scores, play history, and circle data after sign-in succeeds.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { loginLauncher.launch(DxNetLoginActivity.intent(context, region)) },
                    enabled = !isImporting,
                    modifier = Modifier.weight(1f).uiTag("account", "sign-in"),
                ) {
                    Text("Sign in", maxLines = 1)
                }
                Button(
                    onClick = { onImportData(region) },
                    enabled = !isImporting,
                    modifier = Modifier.weight(1f).uiTag("account", "import-data"),
                ) {
                    Text("Import data", maxLines = 1)
                }
            }
            AutoSignInCard(
                state = autoLogin,
                busy = isImporting,
                onSaveCredentials = onSaveAutoLoginCredentials,
                onEnabledChange = onAutoLoginEnabledChange,
                onForget = onForgetAutoLoginCredentials,
            )
            if (profile != null || autoLogin.username != null) {
                TextButton(
                    onClick = onClear,
                    enabled = !isImporting,
                    modifier = Modifier.align(Alignment.CenterHorizontally).uiTag("account", "clear"),
                ) {
                    Text(
                        if (autoLogin.username != null) {
                            "Remove imported account data and saved SEGA ID login"
                        } else {
                            "Remove imported account data"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CircleScreen(
    history: List<CircleData>,
    snapshots: List<CircleDailySnapshot>,
    trackingSettings: TrackingSettings,
    importStatus: ImportStatus,
    onSync: () -> Unit,
    onOpenAccount: () -> Unit,
    onBack: () -> Unit,
) {
    val current = history.firstOrNull()
    val memberTrends = remember(snapshots) { circleMemberTrends(snapshots) }
    SecondaryScreen(
        title = current?.name ?: "Circle",
        subtitle = current?.let { circle ->
            listOfNotNull(circle.month, circle.circleClass.takeIf(String::isNotBlank)?.let { "Class $it" })
                .joinToString(" · ")
        } ?: "No circle data yet",
        onBack = onBack,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "tracking") {
                CircleTrackingCard(
                    settings = trackingSettings,
                    importStatus = importStatus,
                    onSync = onSync,
                )
            }
            if (current == null) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Default.Groups,
                        title = "No circle data yet",
                        body = "Sign in to DX NET or use Sync now. Monthly history starts with the first " +
                            "successful circle sync.",
                    ) {
                        OutlinedButton(onClick = onOpenAccount, modifier = Modifier.uiTag("circle", "open-account")) { Text("Open DX NET account") }
                    }
                }
            } else {
                item(key = "summary") { CircleSummaryCard(current) }
                item(key = "history-heading") {
                    SectionHeading(
                        "Daily point tracking",
                        if (snapshots.isEmpty()) {
                            "Trends appear after the first successful hourly sync"
                        } else {
                            "${snapshots.size} daily snapshot" + if (snapshots.size == 1) "" else "s"
                        },
                    )
                }
                if (snapshots.isNotEmpty()) {
                    item(key = "circle-trend") {
                        PointTrendCard(
                            title = "Circle total",
                            points = snapshots.map { it.day to it.circle.totalPoints },
                        )
                    }
                    if (memberTrends.isNotEmpty()) {
                        item(key = "member-trend") { MemberTrendCard(memberTrends) }
                    }
                }
                item(key = "months-heading") {
                    SectionHeading(
                        "Monthly history",
                        "History starts when MaiDex first syncs each month",
                    )
                }
                items(history, key = { circle -> "month-${circle.month}-${circle.key}" }) { circle ->
                    CircleMonthCard(circle, initiallyExpanded = circle === current)
                }
                val officialPages = current.pages.filter { it.html.isNotBlank() }
                item(key = "official-heading") {
                    SectionHeading(
                        "Official DX NET pages",
                        if (officialPages.isEmpty()) {
                            "Read-only copies of DX NET's own Circle pages"
                        } else {
                            "${officialPages.size} page" + (if (officialPages.size == 1) "" else "s") +
                                " from the last sync, as DX NET shows them"
                        },
                    )
                }
                if (officialPages.isEmpty()) {
                    item(key = "snapshot-required") {
                        EmptyState(
                            icon = Icons.Default.Language,
                            title = "No official pages captured",
                            body = "Sync now to capture the official Circle layouts.",
                        )
                    }
                }
                items(
                    officialPages,
                    key = { page -> "page-${page.type}-${page.title}" },
                ) { page ->
                    OfficialPageCard(title = page.title, html = page.html)
                }
            }
        }
    }
}

@Composable
private fun CircleSummaryCard(circle: CircleData) {
    val metrics = listOfNotNull(
        formatCount(circle.totalPoints) to "Points",
        circle.regionalRank?.let { "#${formatCount(it)}" to "Regional rank" },
        circle.memberCount?.let { it.toString() to "Members" },
        circle.daysUntilReset?.let { it.toString() to "Days to reset" },
    )
    // Two per row: four tiles in one row wrap large point totals mid-number.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        metrics.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (value, label) ->
                    InfoMetric(value = value, label = label, modifier = Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** An official DX NET page, collapsed by default so the app's own cards stay together above it. */
@Composable
private fun OfficialPageCard(title: String, html: String) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .uiTag("circle", "official-page", title)
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(
                title.ifBlank { "DX NET page" },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
            )
        }
        if (expanded) {
            OfficialCirclePage(html = html, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Status line of the Circle sync card. Maintenance is not a failure, so it is shown on its own. */
internal fun circleSyncStatus(isSyncing: Boolean, lastError: String, lastSuccessAt: Long): String = when {
    isSyncing -> "Syncing now…"
    lastError == DX_NET_MAINTENANCE_MESSAGE -> "$DX_NET_MAINTENANCE_MESSAGE; try again later"
    lastError.isNotBlank() -> "Last sync failed: $lastError"
    lastSuccessAt > 0L -> "Last synced ${formatTrackedTime(lastSuccessAt)}"
    else -> "Not synced yet"
}

@Composable
private fun CircleTrackingCard(
    settings: TrackingSettings,
    importStatus: ImportStatus,
    onSync: () -> Unit,
) {
    val isSyncing = importStatus is ImportStatus.Running
    val lastError = (importStatus as? ImportStatus.Failure)?.message ?: settings.lastError
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Circle data sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val status = circleSyncStatus(isSyncing, lastError, settings.lastSuccessAt)
                    Text(
                        status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (lastError.isBlank() || isSyncing || lastError == DX_NET_MAINTENANCE_MESSAGE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
                Button(onClick = onSync, enabled = !isSyncing, modifier = Modifier.uiTag("circle", "sync")) {
                    if (isSyncing) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSyncing) "Syncing…" else "Sync now")
                }
            }
            Text(
                "Automatic sync remains scheduled hourly. Android may defer a run because of battery " +
                    "or network restrictions.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CircleMonthCard(circle: CircleData, initiallyExpanded: Boolean) {
    var expanded by rememberSaveable(circle.month, circle.key) { mutableStateOf(initiallyExpanded) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .uiTag("circle", "month", circle.key)
                    .clickable { expanded = !expanded }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(circle.month, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${formatCount(circle.totalPoints)} PT" +
                            (circle.regionalRank?.let { " · regional rank #${formatCount(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Rewards", fontWeight = FontWeight.Bold)
                    val earnedRewards = circle.rewards.filter { it.earned }
                    if (earnedRewards.isEmpty()) {
                        Text(
                            "No received reward details were available in this sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        earnedRewards.forEach { reward ->
                            CircleInfoRow("${formatCount(reward.pointsRequired)} PT", reward.name)
                        }
                    }
                    Text("Member contributions", fontWeight = FontWeight.Bold)
                    if (circle.members.isEmpty()) {
                        Text(
                            "DX NET did not expose member point details on the imported pages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        circle.members.sortedByDescending { it.points }.forEachIndexed { index, member ->
                            CircleInfoRow(
                                "${index + 1}. ${member.name}${if (member.isCurrentUser) " (you)" else ""}",
                                "${formatCount(member.points)} PT",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CircleInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PointTrendCard(title: String, points: List<Pair<String, Int>>) {
    if (points.isEmpty()) return
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(12.dp)) {
            TrendHeader(title, points)
            TrendChart(points)
        }
    }
}

/** One trend card for all members: chips pick the member, the signed-in player first. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberTrendCard(trends: List<MemberTrend>) {
    var selectedKey by rememberSaveable { mutableStateOf(trends.first().key) }
    val selected = trends.firstOrNull { it.key == selectedKey } ?: trends.first()
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(12.dp)) {
            TrendHeader(
                title = if (selected.isCurrentUser) "${selected.name} (you)" else selected.name,
                points = selected.points,
            )
            TrendChart(selected.points)
            FlowRow(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                trends.forEach { trend ->
                    FilterChip(
                        selected = trend.key == selected.key,
                        onClick = { selectedKey = trend.key },
                        modifier = Modifier.uiTag("circle", "member", trend.key),
                        label = { Text(if (trend.isCurrentUser) "${trend.name} (you)" else trend.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendHeader(title: String, points: List<Pair<String, Int>>) {
    val first = points.first().second
    val latest = points.last().second
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(
                "${points.size} day" + (if (points.size == 1) "" else "s") + " · since ${points.first().first}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatCount(latest),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
            )
            if (latest != first) {
                Text(
                    "${if (latest > first) "+" else ""}${formatCount(latest - first)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (latest > first) MaiDexTheme.colors.positive else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Line chart with a light grid, the highest and lowest value on the left and the first and last day below. */
@Composable
private fun TrendChart(points: List<Pair<String, Int>>) {
    val values = points.map { it.second }
    val minimum = values.min()
    val maximum = values.max()
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .height(96.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            Text(formatCount(maximum), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (maximum != minimum) {
                Text(formatCount(minimum), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 6.dp),
        ) {
            val range = (maximum - minimum).toFloat().takeIf { it > 0f } ?: 1f
            val step = if (values.size > 1) size.width / values.lastIndex else 0f
            fun point(index: Int): androidx.compose.ui.geometry.Offset {
                val x = if (values.size == 1) size.width / 2f else index * step
                val y = if (maximum == minimum) {
                    size.height / 2f
                } else {
                    size.height - ((values[index] - minimum) / range * size.height)
                }
                return androidx.compose.ui.geometry.Offset(x, y)
            }
            listOf(0f, 0.5f, 1f).forEach { fraction ->
                val y = size.height * fraction
                drawLine(gridColor, start = androidx.compose.ui.geometry.Offset(0f, y), end = androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            if (values.size > 1) {
                val area = androidx.compose.ui.graphics.Path().apply {
                    moveTo(point(0).x, size.height)
                    values.indices.forEach { lineTo(point(it).x, point(it).y) }
                    lineTo(point(values.lastIndex).x, size.height)
                    close()
                }
                drawPath(area, lineColor.copy(alpha = 0.12f))
            }
            values.indices.drop(1).forEach { index ->
                drawLine(
                    color = lineColor,
                    start = point(index - 1),
                    end = point(index),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            values.indices.forEach { index ->
                drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = point(index))
            }
        }
    }
    Row(Modifier.fillMaxWidth()) {
        Text(
            points.first().first,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            points.last().first,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayCountHistoryScreen(
    snapshots: List<PlayCountSnapshot>,
    onBack: () -> Unit,
) {
    SecondaryScreen(
        title = "Play-count history",
        subtitle = "${snapshots.size} daily snapshot" + if (snapshots.size == 1) "" else "s",
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (snapshots.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.BarChart,
                    title = "No play counts yet",
                    body = "MaiDex records your play counts once a day when it syncs with DX NET.",
                )
            } else {
                PointTrendCard(
                    title = "Current version play count",
                    points = snapshots.map { it.day to it.currentVersionPlayCount },
                )
                PointTrendCard(
                    title = "maimaiDX total play count",
                    points = snapshots.map { it.day to it.totalPlayCount },
                )
            }
        }
    }
}

private fun formatCount(value: Int): String = String.format(Locale.US, "%,d", value)

private fun formatTrackedTime(timestamp: Long): String = DateTimeFormatter
    .ofPattern("yyyy-MM-dd HH:mm", Locale.US)
    .withZone(ZoneId.systemDefault())
    .format(Instant.ofEpochMilli(timestamp))

internal class MedalTableExpansionState {
    private val values = mutableStateMapOf<String, Boolean>()

    operator fun get(title: String): Boolean = values[title] ?: true

    operator fun set(title: String, expanded: Boolean) {
        values[title] = expanded
    }
}

@Composable
internal fun ScoreStatsScreen(
    charts: List<SongChart>,
    scores: Map<String, UserScore>,
    onBack: () -> Unit,
    onChart: (SongChart) -> Unit,
    onOpenAccount: () -> Unit,
) {
    val summary = remember(charts, scores) { ScoreAnalytics.summarize(charts, scores) }
    val expandedTables = remember { MedalTableExpansionState() }
    SecondaryScreen(
        title = "Score stats",
        subtitle = if (summary.playedCharts > 0) "${summary.playedCharts} matched scores" else null,
        onBack = onBack,
    ) { padding ->
        if (summary.playedCharts == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = Icons.Default.BarChart,
                    title = "No scores imported yet",
                    body = "Import your DX NET scores to see personal bests and medal counts for every level.",
                ) {
                    Button(onClick = onOpenAccount, modifier = Modifier.uiTag("score-stats", "open-account")) { Text("Open DX NET account") }
                }
            }
            return@SecondaryScreen
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "bests") {
                BestScoresCard(summary, onChart)
            }
            summary.levelTables.forEachIndexed { index, table ->
                item(key = "standard-levels-$index") {
                    MedalTableCard(
                        table = table,
                        expanded = expandedTables[table.title],
                        onExpandedChange = { expandedTables[table.title] = it },
                    )
                }
            }
            item(key = "utage-levels") {
                MedalTableCard(
                    table = summary.utage,
                    expanded = expandedTables[summary.utage.title],
                    onExpandedChange = { expandedTables[summary.utage.title] = it },
                )
            }
        }
    }
}

@Composable
private fun BestScoresCard(
    summary: ScoreAnalyticsSummary,
    onChart: (SongChart) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text("Personal bests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            summary.bestScores.forEach { best ->
                BestScoreRow(best, onChart)
            }
        }
    }
}

@Composable
private fun BestScoreRow(
    best: BestScore,
    onChart: (SongChart) -> Unit,
) {
    val chart = best.chart
    val score = best.score
    val modifier = if (chart == null) {
        Modifier
    } else {
        Modifier.uiTag("score-stats", "best-score", "${best.metric.name}:${chart.id}").clickable { onChart(chart) }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            best.metric.label.removePrefix("Best ").uppercase(Locale.ROOT),
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
        )
        if (chart == null || score == null) {
            Text(
                "No matching score",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Row
        }
        JacketImage(
            url = chart.imageUrl,
            contentDescription = null,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(7.dp)),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                titleWithRomanization(chart.title, chart.titleRomanized),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${chart.displayDifficulty} ${chart.level.orEmpty()} · ${bestScoreValue(best.metric, score)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun bestScoreValue(metric: BestScoreMetric, score: UserScore): String =
    if (metric == BestScoreMetric.DX_SCORE) {
        val percentage = score.dxScorePercentage
        if (percentage == null) "${score.dxScore}/${score.maxDxScore}"
        else "${String.format(Locale.US, "%.2f", percentage)}% · ${score.dxScore}/${score.maxDxScore}"
    } else {
        "${String.format(Locale.US, "%.4f", score.achievement)}%"
    }

@Composable
private fun MedalTableCard(
    table: MedalLevelTable,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    val fitsWidth = table.levels.size <= 6
    val scrollState = rememberScrollState()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .uiTag("score-stats", "medal-table", table.title)
                    .clickable { onExpandedChange(!expanded) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    table.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (expanded) "Collapse" else "Expand",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (expanded) {
                val tableModifier = if (fitsWidth) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.horizontalScroll(scrollState)
                }
                Column(
                    modifier = tableModifier.padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Row(
                        modifier = if (fitsWidth) Modifier.fillMaxWidth() else Modifier,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(48.dp))
                        table.levels.forEach { level ->
                            Text(
                                level,
                                modifier = if (fitsWidth) Modifier.weight(1f) else Modifier.width(36.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    table.rows.forEachIndexed { index, row ->
                        if (index == 4) Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .then(if (fitsWidth) Modifier.fillMaxWidth() else Modifier)
                                .clip(RoundedCornerShape(5.dp))
                                .background(medalRowColor(row.label)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                row.label,
                                modifier = Modifier
                                    .width(48.dp)
                                    .padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = medalLabelColor(row.label),
                            )
                            row.counts.forEach { count ->
                                Text(
                                    count.takeIf { it > 0 }?.toString() ?: "·",
                                    modifier = if (fitsWidth) Modifier.weight(1f) else Modifier.width(36.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun medalRowColor(label: String): Color = when (label) {
    "FC", "FC+" -> MaiDexTheme.colors.medalComboRow
    "AP", "AP+" -> MaiDexTheme.colors.medalPerfectRow
    "FS", "FS+" -> MaiDexTheme.colors.medalSyncRow
    else -> MaiDexTheme.colors.medalOtherRow
}

@Composable
private fun medalLabelColor(label: String): Color = when (label) {
    "FC", "FC+" -> MaiDexTheme.colors.medalComboLabel
    "AP", "AP+" -> MaiDexTheme.colors.medalPerfectLabel
    "FS", "FS+" -> MaiDexTheme.colors.medalSyncLabel
    else -> MaiDexTheme.colors.medalOtherLabel
}

@Composable
private fun ProfileCardScreen(
    profile: PlayerProfile,
    onBack: () -> Unit,
) {
    var rotated by rememberSaveable { mutableStateOf(false) }
    SecondaryScreen(
        title = "Profile card",
        subtitle = profile.name,
        onBack = onBack,
        actions = {
            TextButton(onClick = { rotated = !rotated }, modifier = Modifier.uiTag("profile-card", "rotate")) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text(if (rotated) "Return card" else "Rotate · larger")
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            val naturalWidth = if (rotated) {
                (maxHeight * 0.92f).coerceAtMost(720.dp)
            } else {
                (maxWidth * 0.96f).coerceAtMost(720.dp)
            }
            val naturalHeight = naturalWidth / PROFILE_CARD_ASPECT_RATIO
            DxNetProfileCard(
                profile = profile,
                modifier = Modifier
                    .requiredWidth(naturalWidth)
                    .requiredHeight(naturalHeight)
                    .graphicsLayer(rotationZ = if (rotated) 90f else 0f),
            )
        }
    }
}

private const val PROFILE_CARD_ASPECT_RATIO = 450f / 132f

@Composable
private fun DxNetProfileCard(
    profile: PlayerProfile,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(PROFILE_CARD_ASPECT_RATIO),
    ) {
        val scale = (maxWidth.value / 450f).coerceIn(0.68f, 1.8f)
        val nameFontSize = 16.sp * scale
        val starFontSize = 14.sp * scale
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(6.dp * scale),
            color = Color(0xFFD9F3FC),
            border = BorderStroke(1.dp, Color(0xFF8ED0EA)),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(112.dp * scale),
                    shape = RoundedCornerShape(4.dp * scale),
                    color = Color(0xFFE5F6FD),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp * scale),
                            tint = Color(0xFF178AB6),
                        )
                        if (profile.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = "${profile.name}'s DX NET icon",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp * scale))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    DxNetTitleBadge(
                        title = profile.title.ifBlank { "DX NET profile" },
                        imageUrl = profile.titleBackgroundUrl,
                        scale = scale,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(3.dp * scale),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFB8C3C9)),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp * scale),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    profile.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = nameFontSize,
                                    lineHeight = nameFontSize,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    color = Color(0xFF111111),
                                )
                            }
                        }
                        Spacer(Modifier.width(7.dp * scale))
                        DxRatingBadge(
                            rating = profile.officialRating,
                            imageUrl = profile.ratingBaseUrl,
                            scale = scale,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(35.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        profile.courseRankUrl.takeIf(String::isNotBlank)?.let {
                            DxNetRankImage(
                                url = it,
                                description = "Course rank",
                                modifier = Modifier.size(
                                    width = 90.dp * scale,
                                    height = 35.dp * scale,
                                ),
                            )
                        }
                        profile.classRankUrl.takeIf(String::isNotBlank)?.let {
                            Spacer(Modifier.width(10.dp * scale))
                            DxNetRankImage(
                                url = it,
                                description = "Class rank",
                                modifier = Modifier.size(
                                    width = 63.dp * scale,
                                    height = 35.dp * scale,
                                ),
                            )
                        }
                        Spacer(Modifier.width(10.dp * scale))
                        profile.starCount?.let { stars ->
                            AsyncImage(
                                model = profile.starIconUrl,
                                contentDescription = "DX star",
                                modifier = Modifier.size(25.dp * scale),
                                contentScale = ContentScale.Fit,
                            )
                            Spacer(Modifier.width(3.dp * scale))
                            Text(
                                "×$stars",
                                maxLines = 1,
                                fontSize = starFontSize,
                                lineHeight = starFontSize,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                                color = Color(0xFF202020),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DxNetPlayCounts(profile: PlayerProfile) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 5.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.End,
    ) {
        profile.currentVersionPlayCount?.let { count ->
            Text(
                "play count of current version : ${formatCount(count)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        profile.totalPlayCount?.let { count ->
            Text(
                "maimaiDX total play count : ${formatCount(count)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DxNetTitleBadge(title: String, imageUrl: String, scale: Float) {
    val fontSize = 13.sp * scale
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp * scale),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        Text(
            title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color.Black,
                fontSize = fontSize,
                lineHeight = fontSize,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.sp,
                drawStyle = Stroke(width = 2f * scale),
            ),
        )
        Text(
            title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color.White,
                fontSize = fontSize,
                lineHeight = fontSize,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.sp,
            ),
        )
    }
}

@Composable
private fun DxNetAvatar(profile: PlayerProfile, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFFE5F6FD),
        border = BorderStroke(2.dp, Color(0xFF9DD8F5)),
        shadowElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(58.dp),
                tint = Color(0xFF178AB6),
            )
            if (profile.avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = profile.avatarUrl,
                    contentDescription = "${profile.name}'s DX NET icon",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun DxRatingBadge(rating: Int, imageUrl: String, scale: Float) {
    val fontSize = 16.sp * scale
    Box(
        modifier = Modifier
            .width(92.dp * scale)
            .height(28.dp * scale),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        Text(
            rating.toString(),
            modifier = Modifier.padding(end = 8.dp * scale),
            color = Color.White,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize,
            letterSpacing = 0.sp,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun DxNetRankImage(
    url: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = url,
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun ScoreSection(
    chart: SongChart,
    score: UserScore,
    playDetail: PlayDetail?,
    state: CatalogUiState,
) {
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Text("My score", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    DxNetScorePanel(chart = chart, score = score)

    val bestBreakJudgments = playDetail?.judgments?.breakNotes
    val milestones = remember(chart.chartKey, score, state.scores, bestBreakJudgments) {
        RatingCalculator.milestones(
            chart = chart,
            score = score,
            charts = state.allCharts,
            scores = state.scores,
            newVersions = state.newVersions,
            breakJudgments = bestBreakJudgments,
        )
    }
    if (milestones.isNotEmpty() && chart.constant != null) {
        Spacer(Modifier.height(12.dp))
        Text("Next rating milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "AP keeps the Critical Perfect/Perfect Break split from the imported detailed play. " +
                "The range covers every Perfect Break being in the near or far timing window.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        milestones.forEach { milestone ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text(milestone.label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text(achievementRangeText(milestone.minimumAchievement, milestone.maximumAchievement))
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        "Chart Rt " + integerRangeText(
                            milestone.minimumChartRating,
                            milestone.maximumChartRating,
                        ),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        signedRatingRangeText(
                            milestone.minimumTotalChange,
                            milestone.maximumTotalChange,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
    if (playDetail != null) {
        JudgmentDetail(chart, playDetail)
    } else {
        Spacer(Modifier.height(12.dp))
        Text("Judgement breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "DX NET exposes detailed judgements for the 50 most recent plays. Play this chart and import again to attach a breakdown.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun achievementRangeText(minimum: Double, maximum: Double): String =
    if (kotlin.math.abs(maximum - minimum) < 0.00005) {
        String.format(Locale.US, "%.4f%%", minimum)
    } else {
        String.format(Locale.US, "%.4f–%.4f%%", minimum, maximum)
    }

private fun integerRangeText(minimum: Int?, maximum: Int?): String = when {
    minimum == null || maximum == null -> "—"
    minimum == maximum -> minimum.toString()
    else -> "$minimum–$maximum"
}

private fun signedRatingRangeText(minimum: Int, maximum: Int): String {
    fun signed(value: Int) = if (value >= 0) "+$value" else value.toString()
    return if (minimum == maximum) {
        "${signed(minimum)} total rating"
    } else {
        "${signed(minimum)}–${signed(maximum)} total rating"
    }
}

@Composable
private fun JudgmentDetail(chart: SongChart, detail: PlayDetail) {
    val losses = AchievementLossCalculator
        .groupedJudgmentLosses(chart.noteCounts, detail.judgments, detail.achievement)
        .associateBy { it.noteType }
    Spacer(Modifier.height(14.dp))
    Text("Latest detailed play", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Text(
        "${detail.playedAt.ifBlank { "Recent play" }}  ·  " +
            String.format(Locale.US, "%.4f%%", detail.achievement) +
            "  ·  FAST ${detail.fast} / LATE ${detail.late}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        Row(Modifier.padding(vertical = 5.dp)) {
            TableCell("Note", 38, true)
            TableCell("CP", 30, true)
            TableCell("P", 30, true)
            TableCell("Gr", 62, true)
            TableCell("Go", 62, true)
            TableCell("M", 62, true)
        }
        JudgeRow("Tap", detail.judgments.tap, losses["Tap"])
        JudgeRow("Hold", detail.judgments.hold, losses["Hold"])
        JudgeRow("Slide", detail.judgments.slide, losses["Slide"])
        JudgeRow("Touch", detail.judgments.touch, losses["Touch"])
        JudgeRow("Break", detail.judgments.breakNotes, losses["Break"])
    }
}

@Composable
private fun JudgeRow(
    name: String,
    counts: JudgeCounts,
    losses: io.github.brainage04.maidex.rating.JudgmentRowLoss?,
) {
    Row(Modifier.padding(vertical = 3.dp)) {
        TableCell(name, 38, true)
        TableCell(counts.criticalPerfect.toString(), 30)
        TableCell(counts.perfect.toString(), 30)
        TableCell(judgmentCountText(counts.great, losses?.great), 62)
        TableCell(judgmentCountText(counts.good, losses?.good), 62)
        TableCell(judgmentCountText(counts.miss, losses?.miss), 62)
    }
}

private fun judgmentCountText(
    count: Int,
    loss: io.github.brainage04.maidex.rating.LossRange?,
): String {
    if (count == 0 || loss == null) return count.toString()
    return if (kotlin.math.abs(loss.maximum - loss.minimum) < 0.00005) {
        String.format(Locale.US, "%d%n(-%.2f%%)", count, loss.minimum)
    } else {
        String.format(Locale.US, "%d%n(-%.2f–%.2f%%)", count, loss.minimum, loss.maximum)
    }
}

@Composable
private fun TableCell(value: String, width: Int, bold: Boolean = false) {
    Text(
        value,
        modifier = Modifier.width(width.dp),
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}

@Composable
private fun scorePanelColor(grade: Grade): Color = when (grade) {
    Grade.SSS_PLUS,
    Grade.SSS,
    -> MaiDexTheme.colors.scoreGold
    Grade.SS_PLUS,
    Grade.SS,
    -> MaiDexTheme.colors.scoreBlue
    Grade.S_PLUS,
    Grade.S,
    -> MaiDexTheme.colors.scoreRed
    else -> MaiDexTheme.colors.scoreNeutral
}
