package com.tgproxyfinder.app.ui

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
import com.tgproxyfinder.shared.log.AppLogger

@Composable
fun SettingsScreen(model: AppModel, onShowLog: () -> Unit) {
    val settings by model.settings.collectAsState()

    var timeout by remember(settings.checkTimeoutSec) { mutableStateOf(settings.checkTimeoutSec.toString()) }
    var parallelism by remember(settings.parallelism) { mutableStateOf(settings.parallelism.toString()) }
    var dcId by remember(settings.dcId) { mutableStateOf(settings.dcId.toString()) }
    var autoRemove by remember(settings.autoRemoveDeadAfter) { mutableStateOf(settings.autoRemoveDeadAfter.toString()) }
    var skipChecked by remember(settings.skipCheckedWithinMin) { mutableStateOf(settings.skipCheckedWithinMin.toString()) }
    var token by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
    ) {
        Text("Проверка прокси", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = timeout,
                        onValueChange = { timeout = it.filter(Char::isDigit).take(3) },
                        label = { Text("Таймаут, сек") },
                        singleLine = true,
                        modifier = Modifier.width(140.dp),
                    )
                    OutlinedTextField(
                        value = parallelism,
                        onValueChange = { parallelism = it.filter(Char::isDigit).take(3) },
                        label = { Text("Параллельно") },
                        singleLine = true,
                        modifier = Modifier.width(140.dp),
                    )
                    OutlinedTextField(
                        value = dcId,
                        onValueChange = {
                            dcId = it.filter(Char::isDigit).take(1).ifEmpty { "" }
                        },
                        label = { Text("DC (1-5)") },
                        singleLine = true,
                        modifier = Modifier.width(110.dp),
                    )
                }
                OutlinedTextField(
                    value = autoRemove,
                    onValueChange = { autoRemove = it.filter(Char::isDigit).take(2) },
                    label = { Text("Автоудаление мёртвых после N неудач (0 — выкл.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                OutlinedTextField(
                    value = skipChecked,
                    onValueChange = { skipChecked = it.filter(Char::isDigit).take(5) },
                    label = { Text("Не перепроверять проверенных N минут (0 — выкл.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                Text(
                    "Проверка выполняется нативной библиотекой Telegram (TDLib, метод testProxy).\n" +
                        "Порог «не перепроверять» добавляет пункт в меню кнопки «Проверить»; " +
                        "«Только непроверенные» доступен всегда.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        Text("Автопоиск источников", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("GitHub-токен (необязательно, повышает лимиты API)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Без токена поиск ограничен ~10 запросами/мин к GitHub API.",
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
            model.postToast("Настройки сохранены")
        }) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Сохранить настройки")
        }

        Text("Диагностика", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        Card {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Ошибки загрузки источников, парсинга, проверки прокси и GitHub API " +
                        "записываются в файл лога.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row {
                    TextButton(onClick = onShowLog) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Просмотреть лог")
                    }
                    TextButton(onClick = {
                        try {
                            model.postToast(Platform.exportFile("tgproxyfinder-errors.log", AppLogger.exportText()))
                        } catch (e: Exception) {
                            AppLogger.error(AppLogger.Category.APP, "Экспорт лога не удался", e)
                            model.postToast("Не удалось экспортировать лог: ${e.message}")
                        }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Экспорт файла лога")
                    }
                }
            }
        }

        Text(
            "TgProxyFinder ${com.tgproxyfinder.shared.BuildInfo.FULL_VERSION} · ${Platform.name}\n" +
                "Платформа проверки: TDLib (нативная библиотека Telegram)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
