package io.github.brainage04.maidex.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import io.github.brainage04.maidex.CatalogController
import io.github.brainage04.maidex.data.ThemeMode
import io.github.brainage04.maidex.data.loadOfflineCatalog
import io.github.brainage04.maidex.resources.Res
import io.github.brainage04.maidex.ui.theme.MaiDexTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
fun OfflineApp() {
    val scope = rememberCoroutineScope()
    val catalog = remember(scope) { CatalogController(scope, load = ::loadOfflineCatalog) }
    var theme by remember { mutableStateOf(ThemeMode.DEFAULT) }
    MaiDexTheme(theme.isDark(isSystemInDarkTheme())) {
        MaiDexApp(catalog, theme, { theme = it }) { url, description, modifier, _ ->
            val cover by produceState<ImageBitmap?>(null, url) {
                value = withContext(Dispatchers.Default) {
                    val name = url.substringAfterLast('/').removeSuffix(".png")
                    Res.readBytes("files/jackets/$name.webp").decodeToImageBitmap()
                }
            }
            val image = cover
            if (image == null) Box(modifier) else Image(image, description, modifier, contentScale = ContentScale.Crop)
        }
    }
}
