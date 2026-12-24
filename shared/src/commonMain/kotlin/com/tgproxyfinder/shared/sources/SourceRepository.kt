package com.tgproxyfinder.shared.sources

import com.tgproxyfinder.shared.model.Exclusion
import com.tgproxyfinder.shared.model.ProxySource
import com.tgproxyfinder.shared.store.JsonStore
import kotlinx.serialization.builtins.ListSerializer
import kotlin.random.Random

/** Стартовые источники (проверенные GitHub-списки). */
val SEED_SOURCES = listOf(
    "https://raw.githubusercontent.com/SoliSpirit/mtproto/master/all_proxies.txt",
    "https://raw.githubusercontent.com/hookzof/socks5_list/master/proxy.txt",
    "https://raw.githubusercontent.com/monosans/proxy-list/main/proxies/socks5.txt",
)

/** Управление списком источников и исключений. */
class SourceRepository(private val store: JsonStore) {

    fun load(): List<ProxySource> {
        val saved = store.load("sources.json", ListSerializer(ProxySource.serializer()))
        return if (saved == null) {
            val now = System.currentTimeMillis()
            val seeded = SEED_SOURCES.map { url ->
                ProxySource(id = newId(), url = url, addedAt = now, origin = "seed")
            }
            store.save("sources.json", seeded, ListSerializer(ProxySource.serializer()))
            seeded
        } else {
            saved
        }
    }

    fun save(sources: List<ProxySource>) {
        store.save("sources.json", sources, ListSerializer(ProxySource.serializer()))
    }

    fun loadExclusions(): List<Exclusion> =
        store.load("exclusions.json", ListSerializer(Exclusion.serializer())) ?: emptyList()

    fun saveExclusions(list: List<Exclusion>) {
        store.save("exclusions.json", list, ListSerializer(Exclusion.serializer()))
    }

    /**
     * Совпадает ли URL/репозиторий с исключениями.
     * Шаблон исключения — либо точный URL, либо "owner/repo" (исключает все файлы репозитория).
     */
    fun isExcluded(rawUrl: String, repoFullName: String?, exclusions: List<Exclusion>): Boolean {
        val u = rawUrl.trim().lowercase().trimEnd('/')
        val repo = repoFullName?.trim()?.lowercase()
        return exclusions.any { e ->
            val p = e.pattern.trim().lowercase().trimEnd('/')
            when {
                u == p -> true
                repo != null && repo == p -> true
                u.startsWith("https://raw.githubusercontent.com/") &&
                    Regex("^[a-z0-9_.-]+/[a-z0-9_.-]+$").matches(p) ->
                    u.removePrefix("https://raw.githubusercontent.com/").startsWith("$p/")
                else -> false
            }
        }
    }

    fun newId(): String {
        val rnd = Random.Default
        return buildString {
            repeat(16) {
                append("0123456789abcdef"[rnd.nextInt(16)])
            }
        }
    }
}
