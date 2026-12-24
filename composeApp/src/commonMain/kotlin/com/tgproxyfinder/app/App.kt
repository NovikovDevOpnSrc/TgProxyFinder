package com.tgproxyfinder.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.app.ui.LogScreen
import com.tgproxyfinder.app.ui.ProxiesScreen
import com.tgproxyfinder.app.ui.SettingsScreen
import com.tgproxyfinder.app.ui.SourcesScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay

@Composable
fun App() {
    val model = remember {
        Platform.createAppModel(CoroutineScope(SupervisorJob() + Dispatchers.Main))
    }
    DisposableEffect(Unit) {
        onDispose {
            model.checker.close()
        }
    }

    var tab by remember { mutableStateOf(0) }
    var showLog by remember { mutableStateOf(false) }
    val s by I18n.current.collectAsState()

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            icon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
                            label = { Text(s.tabProxies) },
                        )
                        NavigationBarItem(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                            label = { Text(s.tabSources) },
                        )
                        NavigationBarItem(
                            selected = tab == 2,
                            onClick = { tab = 2 },
                            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                            label = { Text(s.tabSettings) },
                        )
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (tab) {
                        0 -> ProxiesScreen(model)
                        1 -> SourcesScreen(model)
                        2 -> SettingsScreen(model, onShowLog = { showLog = true })
                    }
                    ToastOverlay(model)
                }
            }
        }
    }

    if (showLog) {
        LogScreen(model, onClose = { showLog = false })
    }
}

/** Простое всплывающее сообщение внизу экрана. */
@Composable
private fun ToastOverlay(model: AppModel) {
    val toast by model.toast.collectAsState()
    if (toast != null) {
        LaunchedEffect(toast) {
            delay(3800)
            model.clearToast()
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 6.dp,
                modifier = Modifier.padding(16.dp).fillMaxWidth(0.9f),
            ) {
                Text(
                    toast ?: "",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
