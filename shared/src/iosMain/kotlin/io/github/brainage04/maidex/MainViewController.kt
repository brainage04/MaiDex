package io.github.brainage04.maidex

import androidx.compose.ui.window.ComposeUIViewController
import io.github.brainage04.maidex.ui.OfflineApp
import platform.UIKit.UIViewController

fun mainViewController(): UIViewController = ComposeUIViewController { OfflineApp() }
