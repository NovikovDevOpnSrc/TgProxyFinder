package com.tgproxyfinder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tgproxyfinder.app.Platform
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.checker.CheckScopes
import com.tgproxyfinder.shared.export.ExportFormat
import com.tgproxyfinder.shared.export.ProxyExport
import com.tgproxyfinder.shared.i18n.AppStrings
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.shared.link.TgLinks
import com.tgproxyfinder.shared.model.AliveStatus
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxyType
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

private enum class StatusFilter {
    ALL, ALIVE, DEAD, UNKNOWN;

    fun title(s: AppStrings): String = when (this) {
        ALL -> s.filterAll
        ALIVE -> s.filterAlive
        DEAD -> s.filterDead
        UNKNOWN -> s.filterUnknown
    }
}

private enum class TypeFilter {
    ALL, MTPROTO, SOCKS5;

    fun title(s: AppStrings): String = when (this) {
        ALL -> s.filterAllTypes
        MTPROTO -> "MTProto"
        SOCKS5 -> "SOCKS5"
    }
}

@Composable
fun ProxiesScreen(model: AppModel) {
    val proxies by model.proxies.collectAsState()
    val progress by model.checkProgress.collectAsState()
    val busy by model.busy.collectAsState()
    val settings by model.settings.collectAsState()
    val s by I18n.current.collectAsState()

    var statusFilter by remember { mutableStateOf(StatusFilter.ALL) }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var showExportDialog by remember { mutableStateOf(false) }
    var checkMenuOpen by remember { mutableStateOf(false) }

    val filtered = remember(proxies, statusFilter, typeFilter) {
        proxies.filter { e ->
            val stOk = when (statusFilter) {
                StatusFilter.ALL -> true
                StatusFilter.ALIVE -> e.alive == AliveStatus.ALIVE
                StatusFilter.DEAD -> e.alive == AliveStatus.DEAD
                StatusFilter.UNKNOWN -> e.alive == AliveStatus.UNKNOWN
            }
            val tpOk = when (typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.MTPROTO -> e.type == ProxyType.MTPROTO
                TypeFilter.SOCKS5 -> e.type == ProxyType.SOCKS5
            }
            stOk && tpOk
        }.sortedWith(
            compareBy<ProxyEntry> { it.alive != AliveStatus.ALIVE }
                .thenBy { it.lastLatencyMs ?: Long.MAX_VALUE }
                .thenBy { it.host },
        )
    }

    // варианты области проверки
    val nowMs = remember { System.currentTimeMillis() }
    val unchecked = remember(filtered) { CheckScopes.unchecked(filtered) }
    val skipRecent = remember(filtered, settings.skipCheckedWithinMin, nowMs) {
        CheckScopes.skipRecent(filtered, settings.skipCheckedWithinMin, nowMs)
    }

    val aliveCount = proxies.count { it.alive == AliveStatus.ALIVE }

    Column(Modifier.fillMaxSize()) {
        // панель действий
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { model.refreshSources() },
                enabled = busy == null,
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.refresh)
            }
            TextButton(
                onClick = { model.checkProxies(filtered) },
                enabled = progress == null && filtered.isNotEmpty(),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.checkButton(filtered.size))
            }
            Box {
                IconButton(
                    onClick = { checkMenuOpen = true },
                    enabled = progress == null && filtered.isNotEmpty(),
                ) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = s.checkScopeCd)
                }
                DropdownMenu(
                    expanded = checkMenuOpen,
                    onDismissRequest = { checkMenuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(s.scopeAll(filtered.size)) },
                        onClick = {
                            checkMenuOpen = false
                            model.checkProxies(filtered)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(s.scopeUnchecked(unchecked.size)) },
                        enabled = unchecked.isNotEmpty(),
                        onClick = {
                            checkMenuOpen = false
                            model.checkProxies(unchecked)
                        },
                    )
                    if (settings.skipCheckedWithinMin > 0) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    s.scopeSkipRecent(settings.skipCheckedWithinMin, skipRecent.size),
                                )
                            },
                            enabled = skipRecent.isNotEmpty(),
                            onClick = {
                                checkMenuOpen = false
                                model.checkProxies(skipRecent)
                            },
                        )
                    }
                }
            }
            if (progress != null) {
                IconButton(onClick = { model.cancelCheck() }) {
                    Icon(Icons.Filled.Stop, contentDescription = s.stop)
                }
            }
            TextButton(onClick = { model.removeDead() }) {
                Icon(Icons.Filled.Delete, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.removeDead)
            }
            TextButton(
                onClick = { showExportDialog = true },
                enabled = filtered.isNotEmpty(),
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.export)
            }
        }

        // прогресс проверки
        if (progress != null) {
            val p = progress!!
            Column(Modifier.padding(horizontal = 12.dp)) {
                LinearProgressIndicator(
                    progress = { if (p.total == 0) 0f else p.done.toFloat() / p.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    s.progressLine(p.done, p.total, p.alive, p.dead),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        // фильтры (горизонтальный скролл — чипы не переносятся и не сжимаются)
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusFilter.entries.forEach { f ->
                FilterChip(
                    selected = statusFilter == f,
                    onClick = { statusFilter = f },
                    label = { Text(f.title(s)) },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TypeFilter.entries.forEach { f ->
                FilterChip(
                    selected = typeFilter == f,
                    onClick = { typeFilter = f },
                    label = { Text(f.title(s)) },
                )
            }
        }

        Text(
            s.totalsLine(proxies.size, aliveCount, filtered.size),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        if (proxies.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    s.proxiesEmpty,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(filtered, key = { it.key }) { entry ->
                    ProxyRow(entry, model)
                }
            }
        }
    }

    if (showExportDialog) {
        ExportDialog(
            count = filtered.size,
            onDismiss = { showExportDialog = false },
            onExport = { format ->
                showExportDialog = false
                try {
                    val content = ProxyExport.content(filtered, format)
                    model.postToast(Platform.exportFile(ProxyExport.defaultFileName(format), content))
                } catch (e: Exception) {
                    model.postToast(I18n.current.value.exportFailed(e.message))
                }
            },
        )
    }
}

/** Диалог выбора формата экспорта отображаемого списка прокси. */
@Composable
private fun ExportDialog(count: Int, onDismiss: () -> Unit, onExport: (ExportFormat) -> Unit) {
    val s by I18n.current.collectAsState()
    var format by remember { mutableStateOf(ExportFormat.TG_LINKS) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.exportDialogTitle(count)) },
        text = {
            Column {
                Text(
                    s.exportDialogHint,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                ExportFormat.entries.forEach { f ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { format = f },
                    ) {
                        RadioButton(selected = format == f, onClick = { format = f })
                        Text(
                            when (f) {
                                ExportFormat.TG_LINKS -> s.exportFormatTgLinks
                                ExportFormat.PLAIN -> s.exportFormatPlain
                                ExportFormat.JSON -> s.exportFormatJson
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onExport(format) }) { Text(s.doExport) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}

@Composable
private fun ProxyRow(entry: ProxyEntry, model: AppModel) {
    val s by I18n.current.collectAsState()
    var showQr by remember { mutableStateOf(false) }
    val statusColor = when (entry.alive) {
        AliveStatus.ALIVE -> MaterialTheme.colorScheme.primary
        AliveStatus.DEAD -> MaterialTheme.colorScheme.error
        AliveStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // точка-индикатор статуса вместо цветной подписи
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .size(8.dp)
                    .background(statusColor, CircleShape),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    entry.hostPort(),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
                // тип прокси живёт на строке статуса: «MTProto · Живой · 1343 мс»
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (entry.type == ProxyType.MTPROTO) "MTProto" else "SOCKS5",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.type == ProxyType.MTPROTO)
                            MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        when (entry.alive) {
                            AliveStatus.ALIVE -> s.statusAlive(entry.lastLatencyMs)
                            AliveStatus.DEAD -> s.statusDead
                            AliveStatus.UNKNOWN -> s.statusUnknown
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }
            IconButton(onClick = {
                try {
                    Platform.openTgLink(TgLinks.build(entry))
                } catch (e: Exception) {
                    model.postToast(e.message ?: s.openTgFailed)
                }
            }) {
                Icon(Icons.Filled.Send, contentDescription = s.toTelegram)
            }
            IconButton(onClick = { showQr = true }) {
                Icon(Icons.Filled.QrCode2, contentDescription = s.qrCd)
            }
            IconButton(onClick = {
                try {
                    Platform.copyToClipboard(TgLinks.build(entry))
                    model.postToast(s.linkCopied)
                } catch (e: Exception) {
                    model.postToast(I18n.current.value.copyFailed(e.message))
                }
            }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = s.copyLinkCd)
            }
        }
    }

    if (showQr) {
        QrDialog(entry, model, onDismiss = { showQr = false })
    }
}

/** Диалог с QR-кодом ссылки tg:// для передачи прокси другому пользователю. */
@Composable
private fun QrDialog(entry: ProxyEntry, model: AppModel, onDismiss: () -> Unit) {
    val s by I18n.current.collectAsState()
    val link = remember(entry) { TgLinks.build(entry) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.hostPort()) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = rememberQrCodePainter(link),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(264.dp)
                        .padding(vertical = 4.dp),
                )
                Text(
                    s.qrHint,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try {
                    Platform.copyToClipboard(link)
                    model.postToast(s.linkCopied)
                } catch (e: Exception) {
                    model.postToast(I18n.current.value.copyFailed(e.message))
                }
            }) { Text(s.copyLinkCd) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
    )
}
