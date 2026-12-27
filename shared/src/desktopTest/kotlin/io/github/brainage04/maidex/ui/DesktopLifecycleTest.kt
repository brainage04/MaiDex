package io.github.brainage04.maidex.ui

import javax.swing.SwingUtilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopLifecycleTest {
    @Test
    fun `lifecycle collectors run on the Swing event thread`() = runBlocking {
        withContext(Dispatchers.Main.immediate) {
            assertTrue(SwingUtilities.isEventDispatchThread())
        }
    }
}
