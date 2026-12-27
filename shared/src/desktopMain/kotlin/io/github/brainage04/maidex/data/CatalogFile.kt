package io.github.brainage04.maidex.data

import io.github.brainage04.maidex.resources.Res
import java.nio.file.Files

internal actual suspend fun <T> withCatalogFile(read: (String) -> T): T {
    val file = Files.createTempFile("maidex-", ".db")
    try {
        Files.write(file, Res.readBytes("files/catalog.db"))
        return read(file.toString())
    } finally {
        Files.delete(file)
    }
}
