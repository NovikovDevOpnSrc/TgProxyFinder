package com.tgproxyfinder.app

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.tgproxyfinder.shared.AppEnv
import com.tgproxyfinder.shared.BuildInfo
import java.io.File

fun main() {
    val appData = File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "TgProxyFinder")
    appData.mkdirs()
    AppEnv.init(appData.absolutePath)

    application {
        val state = rememberWindowState(size = DpSize(1200.dp, 780.dp))
        Window(
            onCloseRequest = ::exitApplication,
            title = "TgProxyFinder ${BuildInfo.FULL_VERSION} — поиск прокси для Telegram",
            state = state,
        ) {
            App()
        }
    }
}
