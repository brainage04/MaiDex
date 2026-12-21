package io.github.brainage04.maidex.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Size
import io.github.brainage04.maidex.MaiDexApplication
import io.github.brainage04.maidex.data.COVER_IMAGE_BASE_URL

/** Edge of the bundled square thumbnails; also the decode size of every list jacket request. */
internal const val JACKET_THUMB_PX = 160

/** Jackets requested ahead of and behind the first visible list item. */
internal const val JACKET_PREFETCH_ITEMS = 16

private const val JACKET_ASSET_DIR = "jackets"
private const val JACKET_ASSET_EXTENSION = ".webp"
private const val COVER_EXTENSION = ".png"

/**
 * Cover-art lookup. Every cover in the bundled catalog has a [JACKET_THUMB_PX] WebP thumbnail in
 * `assets/jackets` (see `tools/make-jacket-thumbs.sh`); a cover added by a catalog refresh has none and
 * loads from the network at the same decode size.
 */
class JacketCatalog(context: Context) {
    private val bundled: Set<String> = context.assets.list(JACKET_ASSET_DIR).orEmpty().toHashSet()

    private fun name(url: String): String? =
        url.takeIf { it.startsWith("$COVER_IMAGE_BASE_URL/") }?.substringAfterLast('/')?.removeSuffix(COVER_EXTENSION)

    /** Key shared by the list thumbnail and the detail screen's placeholder. */
    fun cacheKey(url: String): String = "jacket:${name(url) ?: url}"

    private fun source(url: String): String {
        val name = name(url)
        return if (name != null && "$name$JACKET_ASSET_EXTENSION" in bundled) {
            "file:///android_asset/$JACKET_ASSET_DIR/$name$JACKET_ASSET_EXTENSION"
        } else {
            url
        }
    }

    fun thumbRequest(context: Context, url: String): ImageRequest = ImageRequest.Builder(context)
        .data(source(url))
        .size(Size(JACKET_THUMB_PX, JACKET_THUMB_PX))
        .memoryCacheKey(cacheKey(url))
        .build()

    fun fullRequest(context: Context, url: String): ImageRequest = ImageRequest.Builder(context)
        .data(url)
        .build()
}

private val Context.jackets: JacketCatalog get() = (applicationContext as MaiDexApplication).jackets

/** A list jacket: decoded at the exact thumbnail size so a prefetched one is in memory for the first frame. */
@Composable
internal fun JacketImage(url: String, contentDescription: String?, modifier: Modifier) {
    val context = LocalContext.current
    val request = remember(url) { context.jackets.thumbRequest(context, url) }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

/** The detail screen's full-size jacket drawn over the list thumbnail, which stays visible until the full image loads and when it cannot load. */
@Composable
internal fun FullJacketImage(url: String, contentDescription: String?, modifier: Modifier) {
    val context = LocalContext.current
    val request = remember(url) { context.jackets.fullRequest(context, url) }
    Box(modifier) {
        JacketImage(url, contentDescription = null, modifier = Modifier.fillMaxSize())
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

/** Keeps the jackets of the items within [JACKET_PREFETCH_ITEMS] of the first visible one decoded in memory. */
@Composable
internal fun PrefetchJackets(listState: LazyListState, urls: List<String>) {
    val context = LocalContext.current
    LaunchedEffect(listState, urls) {
        val loader = context.imageLoader
        val jackets = context.jackets
        var requested = IntRange.EMPTY
        snapshotFlow { listState.firstVisibleItemIndex }.collect { first ->
            val window = (first - JACKET_PREFETCH_ITEMS).coerceAtLeast(0)..
                (first + JACKET_PREFETCH_ITEMS).coerceAtMost(urls.lastIndex)
            for (index in window) {
                if (index !in requested) loader.enqueue(jackets.thumbRequest(context, urls[index]))
            }
            requested = window
        }
    }
}
