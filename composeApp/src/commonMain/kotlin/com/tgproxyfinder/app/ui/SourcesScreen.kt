package com.tgproxyfinder.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.shared.model.ProxySource

@Composable
fun SourcesScreen(model: AppModel) {
    val sources by model.sources.collectAsState()
    val candidates by model.candidates.collectAsState()
    val busy by model.busy.collectAsState()
    val searchStatus by model.autoSearchStatus.collectAsState()
    val s by I18n.current.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { model.refreshSources() },
                enabled = busy == null,
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.refreshAll)
            }
            TextButton(
                onClick = { model.runAutoSearch() },
                enabled = busy == null,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.autoSearch)
            }
            TextButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.add)
            }
        }

        if (searchStatus != null) {
            Row(
                Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.width(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(searchStatus ?: "", style = MaterialTheme.typography.bodySmall)
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            if (candidates.isNotEmpty()) {
                item {
                    Text(
                        s.candidatesTitle,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                items(candidates, key = { "cand-" + it.rawUrl }) { c ->
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(c.repoFullName, fontWeight = FontWeight.SemiBold)
                            Text(
                                s.candidateLine(c.stars, c.proxyCount) +
                                    (c.description?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                c.rawUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Row {
                                TextButton(onClick = { model.acceptCandidate(c) }) { Text(s.add) }
                                TextButton(onClick = { model.excludeCandidate(c) }) {
                                    Text(s.excludeForever)
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        s.mySources,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            items(sources, key = { it.id }) { source ->
                SourceRow(source, model)
            }
        }
    }

    if (showAddDialog) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(s.newSourceTitle) },
            text = {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(s.sourceUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (model.addSource(url)) showAddDialog = false
                }) { Text(s.add) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(s.cancel) }
            },
        )
    }
}

@Composable
private fun SourceRow(source: ProxySource, model: AppModel) {
    val s by I18n.current.collectAsState()
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    source.url.substringAfter("raw.githubusercontent.com/").ifEmpty { source.url },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(
                            when (source.lastFetchOk) {
                                null -> s.srcNeverFetched
                                true -> s.srcOk(source.lastProxyCount)
                                false -> s.srcError
                            },
                        )
                        if (source.origin == "seed") append(s.srcSeed)
                        if (source.origin == "auto") append(s.srcAuto)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (source.lastFetchOk == false) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                source.lastError?.let { err ->
                    Text(
                        err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
            Switch(
                checked = source.enabled,
                onCheckedChange = { model.toggleSource(source.id) },
            )
            IconButton(onClick = { model.removeSource(source.id) }) {
                Icon(Icons.Filled.Delete, contentDescription = s.deleteCd)
            }
        }
    }
}
