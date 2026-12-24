package com.tgproxyfinder.shared.fetch

import com.tgproxyfinder.shared.log.AppLogger
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxySource
import com.tgproxyfinder.shared.net.HttpFetcher
import com.tgproxyfinder.shared.parser.ProxyParser

/** Итог обновления одного источника. */
data class SourceFetchResult(
    val source: ProxySource,
    val entries: List<ProxyEntry>,
)

/**
 * Загрузка и разбор списков прокси из источников.
 * Для каждого включённого источника: HTTP GET (с GitHub API fallback) -> парсинг.
 */
class FetchPipeline(private val http: HttpFetcher) {

    suspend fun fetchSource(source: ProxySource): SourceFetchResult {
        val now = System.currentTimeMillis()
        val text = try {
            http.fetchText(source.url)
        } catch (e: Exception) {
            AppLogger.error(
                AppLogger.Category.FETCH,
                "Источник ${source.url}: загрузка не удалась",
                e,
            )
            throw e
        }
        val parsed = ProxyParser.parseText(text, source.id, now)
        if (parsed.badLines > 0) {
            AppLogger.warn(
                AppLogger.Category.PARSE,
                "Источник ${source.url}: не распознано строк ${parsed.badLines} из ${parsed.totalLines}" +
                    (parsed.sampleBad.firstOrNull()?.let { " (пример: $it)" } ?: ""),
            )
        }
        AppLogger.info(
            AppLogger.Category.FETCH,
            "Источник ${source.url}: получено ${parsed.entries.size} прокси " +
                "(${parsed.badLines} нераспознанных строк)",
        )
        return SourceFetchResult(source, parsed.entries)
    }
}
