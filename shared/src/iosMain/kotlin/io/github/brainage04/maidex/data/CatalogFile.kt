package io.github.brainage04.maidex.data

import io.github.brainage04.maidex.resources.Res
import platform.Foundation.NSURL

internal actual suspend fun <T> withCatalogFile(read: (String) -> T): T =
    read(checkNotNull(NSURL.URLWithString(Res.getUri("files/catalog.db"))?.path) { "Missing bundled catalog" })
