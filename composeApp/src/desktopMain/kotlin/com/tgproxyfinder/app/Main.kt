package com.tgproxyfinder.app

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.tgproxyfinder.shared.AppEnv
import com.tgproxyfinder.shared.BuildInfo
import com.tgproxyfinder.shared.i18n.I18n
import java.io.File

fun main() {
    val appData = File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "TgProxyFinder")
    appData.mkdirs()
    AppEnv.init(appData.absolutePath)

    application {
        val state = rememberWindowState(size = DpSize(1200.dp, 780.dp))
        val s by I18n.current.collectAsState()
        Window(
            onCloseRequest = ::exitApplication,
            title = s.windowTitle(BuildInfo.FULL_VERSION),
            state = state,
        ) {
            App()
        }
    }
}
