package com.tgproxyfinder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tgproxyfinder.app.Platform
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.BuildInfo
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.shared.log.AppLogger

@Composable
fun SettingsScreen(model: AppModel, onShowLog: () -> Unit) {
    val settings by model.settings.collectAsState()
    val s by I18n.current.collectAsState()

    var timeout by remember(settings.checkTimeoutSec) { mutableStateOf(settings.checkTimeoutSec.toString()) }
    var parallelism by remember(settings.parallelism) { mutableStateOf(settings.parallelism.toString()) }
    var dcId by remember(settings.dcId) { mutableStateOf(settings.dcId.toString()) }
    var autoRemove by remember(settings.autoRemoveDeadAfter) { mutableStateOf(settings.autoRemoveDeadAfter.toString()) }
    var skipChecked by remember(settings.skipCheckedWithinMin) { mutableStateOf(settings.skipCheckedWithinMin.toString()) }
    var token by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
    ) {
        Text(s.sectionCheck, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = timeout,
                        onValueChange = { timeout = it.filter(Char::isDigit).take(3) },
                        label = { Text(s.timeoutLabel) },
                        singleLine = true,
                        modifier = Modifier.width(140.dp),
                    )
                    OutlinedTextField(
                        value = parallelism,
                        onValueChange = { parallelism = it.filter(Char::isDigit).take(3) },
                        label = { Text(s.parallelismLabel) },
                        singleLine = true,
                        modifier = Modifier.width(140.dp),
                    )
                    OutlinedTextField(
                        value = dcId,
                        onValueChange = {
                            dcId = it.filter(Char::isDigit).take(1).ifEmpty { "" }
                        },
                        label = { Text(s.dcLabel) },
                        singleLine = true,
                        modifier = Modifier.width(110.dp),
                    )
                }
                OutlinedTextField(
                    value = autoRemove,
                    onValueChange = { autoRemove = it.filter(Char::isDigit).take(2) },
                    label = { Text(s.autoRemoveLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                OutlinedTextField(
                    value = skipChecked,
                    onValueChange = { skipChecked = it.filter(Char::isDigit).take(5) },
                    label = { Text(s.skipRecentLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                Text(
                    s.checkHelp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        // выбор языка интерфейса: применяется сразу, без перезапуска
        Text(s.sectionLang, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("auto" to s.langAuto, "ru" to s.langRu, "en" to s.langEn).forEach { (code, label) ->
                FilterChip(
                    selected = settings.lang == code,
                    onClick = { model.updateSettings { it.copy(lang = code) } },
                    label = { Text(label) },
                )
            }
        }

        Text(s.sectionAutoSearch, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text(s.tokenLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    s.tokenHelp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        TextButton(onClick = {
            model.updateSettings {
                it.copy(
                    checkTimeoutSec = timeout.toIntOrNull()?.coerceIn(2, 120) ?: it.checkTimeoutSec,
                    parallelism = parallelism.toIntOrNull()?.coerceIn(1, 128) ?: it.parallelism,
                    dcId = dcId.toIntOrNull()?.coerceIn(1, 5) ?: it.dcId,
                    autoRemoveDeadAfter = autoRemove.toIntOrNull()?.coerceIn(0, 20) ?: it.autoRemoveDeadAfter,
                    skipCheckedWithinMin = skipChecked.toIntOrNull()?.coerceIn(0, 10080) ?: it.skipCheckedWithinMin,
                    githubToken = token.trim(),
                )
            }
            model.postToast(s.settingsSaved)
        }) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(s.saveSettings)
        }

        Text(s.sectionDiag, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                Text(
                    s.diagHelp,
                    style = MaterialTheme.typography.bodySmall,
                )
                Row {
                    TextButton(onClick = onShowLog) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.viewLog)
                    }
                    TextButton(onClick = {
                        try {
                            model.postToast(Platform.exportFile("tgproxyfinder-errors.log", AppLogger.exportText()))
                        } catch (e: Exception) {
                            AppLogger.error(AppLogger.Category.APP, "Экспорт лога не удался", e)
                            model.postToast(I18n.current.value.logExportFailed(e.message))
                        }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.exportLogFile)
                    }
                }
            }
        }

        Text(
            "Tg Proxy Finder ${BuildInfo.FULL_VERSION} · ${Platform.name}\n" + s.footerNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
