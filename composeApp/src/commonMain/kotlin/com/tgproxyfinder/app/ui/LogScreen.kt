package com.tgproxyfinder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tgproxyfinder.app.Platform
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.shared.log.AppLogger

/** Полноэкранный просмотр лога ошибок с экспортом файла. */
@Composable
fun LogScreen(model: AppModel, onClose: () -> Unit) {
    var records by remember { mutableStateOf(AppLogger.records) }
    val s by I18n.current.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    s.logTitle(records.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    try {
                        model.postToast(Platform.exportFile("tgproxyfinder-errors.log", AppLogger.exportText()))
                    } catch (e: Exception) {
                        model.postToast(s.exportFailedGeneric(e.message))
                    }
                }) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(s.export)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = s.closeCd)
                }
            }

            val listState = rememberLazyListState()
            LaunchedEffect(records.size) {
                if (records.isNotEmpty()) listState.scrollToItem(records.size - 1)
            }

            if (records.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(s.logEmpty)
                }
            } else {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(records) { r ->
                        Text(
                            r.render(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = when (r.level) {
                                AppLogger.Level.ERROR -> MaterialTheme.colorScheme.error
                                AppLogger.Level.WARN -> Color(0xFFB8860B)
                                AppLogger.Level.INFO -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (r.level == AppLogger.Level.ERROR)
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                                    else androidx.compose.ui.graphics.Color.Transparent,
                                )
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
