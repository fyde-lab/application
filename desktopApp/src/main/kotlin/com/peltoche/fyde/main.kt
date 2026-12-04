package com.peltoche.fyde

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() {
    // On Linux, AWT's FileDialog is a GTK3 dialog run from AWT's thread, while
    // the scrapers' webview (fyde-browser-wry) runs its own GTK loop on a Rust
    // thread. GTK is single-threaded: the dialog's response can be dispatched
    // on the webview's thread, not attached to the JVM, and AWT's
    // `handle_response` segfaults. AWT's own X11 dialog keeps GTK to wry.
    // Read on the first FileDialog, so set before any is created.
    System.setProperty("sun.awt.disableGtkFileDialogs", "true")
    runApp()
}

private fun runApp() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Fyde",
        icon = fydeLogoPainter(),
    ) {
        CompositionLocalProvider(LocalAppWindow provides window) {
            App()
        }
    }
}