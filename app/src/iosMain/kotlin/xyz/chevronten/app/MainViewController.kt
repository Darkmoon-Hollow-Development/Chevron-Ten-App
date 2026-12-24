package xyz.chevronten.app

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.UIKit.UIViewController
import xyz.chevronten.app.ui.AppRoot
import xyz.chevronten.app.ui.ChevronTheme

/** The iPhone app's only screen; the Swift wrapper in /iosApp shows it. */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController {
    if (!isPlatformReady) { platform = IosPlatform(); isPlatformReady = true }
    return ComposeUIViewController { ChevronTheme { AppRoot() } }
}

private var isPlatformReady = false

/** Called from Swift when the phone opens a chevronten:// link (the end of a browser sign-in). */
@Suppress("unused")
fun handleOpenUrl(url: String) {
    if (!isPlatformReady) { platform = IosPlatform(); isPlatformReady = true }
    MainScope().launch { Links.handleAuthUrl(url) }
}
