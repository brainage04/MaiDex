package io.github.brainage04.maidex

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.window.singleWindowApplication
import io.github.brainage04.maidex.ui.OfflineApp
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.ValueLayout
import org.jetbrains.compose.resources.decodeToImageBitmap

fun main() = runDesktopApp(System.getProperty("os.name"), ::exitLinux) { exitProcessOnExit ->
    singleWindowApplication(
        title = "MaiDex",
        icon = icon(),
        exitProcessOnExit = exitProcessOnExit
    ) {
        OfflineApp()
    }
}

internal fun runDesktopApp(os: String, exitLinux: (Int) -> Unit, runWindow: (exitProcessOnExit: Boolean) -> Unit) {
    val linux = os == "Linux"
    runWindow(!linux)
    if (linux) exitLinux(0)
}

// Skip native exit handlers on X11: https://github.com/brainage04/AndroidAppTemplate/issues/4
// https://man7.org/linux/man-pages/man2/_exit.2.html
private fun exitLinux(status: Int) {
    val linker = Linker.nativeLinker()
    val exit = linker.defaultLookup().find("_exit").orElseThrow()
    linker.downcallHandle(exit, FunctionDescriptor.ofVoid(ValueLayout.JAVA_INT)).invokeExact(status)
}

private fun icon(): Painter = checkNotNull(object {}.javaClass.getResourceAsStream("/icon.png")) { "icon.png is missing from the app" }
    .use { BitmapPainter(it.readAllBytes().decodeToImageBitmap()) }
