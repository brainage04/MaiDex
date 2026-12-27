package io.github.brainage04.maidex

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import io.github.brainage04.maidex.ui.JacketCatalog

private const val MEMORY_CACHE_FRACTION = 0.25

class MaiDexApplication : Application(), ImageLoaderFactory {
    val jackets: JacketCatalog by lazy { JacketCatalog(this) }

    /**
     * One shared loader: a quarter of the app's memory class for decoded bitmaps, and no crossfade so a
     * cached jacket draws in its first frame instead of fading in.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(MEMORY_CACHE_FRACTION).build() }
        .crossfade(false)
        .build()
}
