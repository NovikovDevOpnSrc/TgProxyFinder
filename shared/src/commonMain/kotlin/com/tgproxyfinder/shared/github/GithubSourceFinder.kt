package com.tgproxyfinder.shared.github

import com.tgproxyfinder.shared.log.AppLogger
import com.tgproxyfinder.shared.model.Exclusion
import com.tgproxyfinder.shared.model.SourceCandidate
import com.tgproxyfinder.shared.net.HttpFetcher
import com.tgproxyfinder.shared.parser.ProxyParser
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/**
 * Автопоиск новых источников прокси на GitHub:
 *  1. поиск репозиториев по ключевым словам (Search API);
 *  2. сканирование дерева репозитория и README на предмет raw-ссылок на списки;
 *  3. валидация: загрузка файла и подсчёт распарсенных прокси > 0.
 */
class GithubSourceFinder(
    private val http: HttpFetcher,
    private val token: String?,
) {

    companion object {
        val KEYWORDS = listOf(
            "telegram mtproto proxy list",
            "mtproto proxies",
            "telegram proxy list",
            "telegram socks5 proxy",
        )

        private val FILE_NAME_HINTS = listOf("proxy", "proxies", "mtproto", "socks", "tg")
        private val FILE_EXT = setOf("txt", "json")
        private const val MAX_REPOS = 12
        private const val MAX_FILES_PER_REPO = 4
    }

    /** Запуск поиска. onProgress — короткие текстовые статусы для UI. */
    suspend fun findCandidates(
        existingUrls: Set<String>,
        exclusions: List<Exclusion>,
        onProgress: (String) -> Unit,
    ): List<SourceCandidate> {
        val repos = ArrayList<RepoInfo>()
        val seenRepoNames = HashSet<String>()
        val searchDelayMs = if (token.isNullOrBlank()) 7000L else 2500L

        for (keyword in KEYWORDS) {
            onProgress(com.tgproxyfinder.shared.i18n.I18n.current.value.ghSearchProgress(keyword))
            val found = searchRepos(keyword) ?: run {
                AppLogger.warn(AppLogger.Category.GITHUB, "Поиск \"$keyword\" не удался (лимит API или сеть)")
                emptyList()
            }
            for (r in found) {
                if (seenRepoNames.add(r.fullName) && repos.size < MAX_REPOS) repos.add(r)
            }
            if (keyword !== KEYWORDS.last()) {
                kotlinx.coroutines.delay(searchDelayMs)
            }
        }

        AppLogger.info(
            AppLogger.Category.GITHUB,
            "Автопоиск: репозиториев-кандидатов ${repos.size} по ${KEYWORDS.size} запросам",
        )

        val candidates = LinkedHashMap<String, SourceCandidate>()
        for (repo in repos) {
            if (existingUrls.any { it.lowercase().contains(repo.fullName.lowercase()) }) continue
            onProgress(com.tgproxyfinder.shared.i18n.I18n.current.value.ghScanProgress(repo.fullName))
            val files = collectCandidateFiles(repo)
            var checked = 0
            for (rawUrl in files) {
                if (checked >= MAX_FILES_PER_REPO) break
                if (existingUrls.contains(rawUrl)) continue
                if (isExcludedMatch(rawUrl, repo.fullName, exclusions)) continue
                checked++
                val count = validateFile(rawUrl)
                if (count > 0) {
                    val candidate = SourceCandidate(
                        repoFullName = repo.fullName,
                        repoUrl = "https://github.com/${repo.fullName}",
                        stars = repo.stars,
                        description = repo.description,
                        rawUrl = rawUrl,
                        proxyCount = count,
                    )
                    val prev = candidates[rawUrl]
                    if (prev == null || prev.proxyCount < count) candidates[rawUrl] = candidate
                    break // достаточно одного валидного файла на репозиторий
                }
            }
        }
        return candidates.values.sortedByDescending { it.stars }
    }

    private data class RepoInfo(
        val fullName: String,
        val defaultBranch: String,
        val stars: Int,
        val description: String?,
    )

    private suspend fun searchRepos(query: String): List<RepoInfo>? {
        val url = "https://api.github.com/search/repositories?q=" +
            com.tgproxyfinder.shared.link.TgLinks.encode(query).replace("%20", "+") +
            "&sort=updated&order=desc&per_page=8"
        val text = http.tryFetch(url) ?: return null
        return parseSearchResult(text)
    }

    private fun parseSearchResult(text: String): List<RepoInfo>? = try {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(text) as? JsonObject ?: return null
        val items = root["items"] as? JsonArray ?: return null
        items.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val full = (obj["full_name"] as? JsonPrimitive)?.content ?: return@mapNotNull null
            RepoInfo(
                fullName = full,
                defaultBranch = (obj["default_branch"] as? JsonPrimitive)?.content ?: "main",
                stars = (obj["stargazers_count"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0,
                description = (obj["description"] as? JsonPrimitive)?.content,
            )
        }
    } catch (_: Exception) {
        null
    }

    /** Ссылки на возможные файлы-списки: дерево репозитория + raw-ссылки из README. */
    private suspend fun collectCandidateFiles(repo: RepoInfo): List<String> {
        val result = LinkedHashSet<String>()

        // дерево файлов репозитория
        val treeUrl = "https://api.github.com/repos/${repo.fullName}/git/trees/${repo.defaultBranch}?recursive=1"
        val treeText = http.tryFetch(treeUrl)
        if (treeText != null) {
            try {
                val root = kotlinx.serialization.json.Json.parseToJsonElement(treeText) as? JsonObject
                val tree = root?.get("tree") as? JsonArray
                if (tree != null) {
                    for (item in tree) {
                        val obj = item as? JsonObject ?: continue
                        val type = (obj["type"] as? JsonPrimitive)?.content
                        val path = (obj["path"] as? JsonPrimitive)?.content ?: continue
                        val size = (obj["size"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0
                        if (type == "blob" && size in 1..(4L * 1024 * 1024)) {
                            val name = path.substringAfterLast('/').lowercase()
                            val ext = name.substringAfterLast('.', "")
                            if (ext in FILE_EXT && FILE_NAME_HINTS.any { name.contains(it) }) {
                                result.add(
                                    "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/$path",
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                AppLogger.warn(AppLogger.Category.GITHUB, "Не разобрано дерево ${repo.fullName}", e)
            }
        }

        // raw-ссылки из README
        val readmeUrl = "https://raw.githubusercontent.com/${repo.fullName}/${repo.defaultBranch}/README.md"
        val readme = http.tryFetch(readmeUrl)
        if (readme != null) {
            for (m in Regex("""https?://\S+""").findAll(readme)) {
                val link = m.value.trimEnd(')', ']', '>', '"', '\'', '.', ',')
                result.addAll(normalizeToRaw(link, repo))
            }
        }
        return result.toList()
    }

    /** Приводит github/blob-ссылки и t.me-ссылки к raw.githubusercontent.com, где возможно. */
    private fun normalizeToRaw(link: String, repo: RepoInfo): List<String> {
        val out = ArrayList<String>(1)
        val blob = Regex("""^https?://github\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)/blob/([^/]+)/(.+)$""")
            .find(link)
        if (blob != null) {
            val (repoName, branch, path) = blob.destructured
            val name = path.substringAfterLast('/').lowercase()
            val ext = name.substringAfterLast('.', "")
            if (ext in FILE_EXT && FILE_NAME_HINTS.any { name.contains(it) }) {
                out.add("https://raw.githubusercontent.com/$repoName/$branch/$path")
            }
            return out
        }
        if (link.startsWith("https://raw.githubusercontent.com/")) {
            val name = link.substringAfterLast('/').lowercase()
            if (FILE_NAME_HINTS.any { name.contains(it) }) out.add(link)
        }
        return out
    }

    /** Загружает файл и возвращает число распознанных прокси (0 — не валиден). */
    private suspend fun validateFile(rawUrl: String): Int {
        val text = try {
            http.fetchText(rawUrl)
        } catch (e: Exception) {
            return 0
        }
        val result = ProxyParser.parseText(text, null, 0L)
        return result.entries.size
    }

    private fun isExcludedMatch(rawUrl: String, repoFullName: String, exclusions: List<Exclusion>): Boolean {
        val u = rawUrl.lowercase()
        val repo = repoFullName.lowercase()
        return exclusions.any { e ->
            val p = e.pattern.trim().lowercase()
            u == p || repo == p || (u.startsWith("https://raw.githubusercontent.com/") &&
                Regex("^[a-z0-9_.-]+/[a-z0-9_.-]+$").matches(p) &&
                u.removePrefix("https://raw.githubusercontent.com/").startsWith("$p/"))
        }
    }
}
