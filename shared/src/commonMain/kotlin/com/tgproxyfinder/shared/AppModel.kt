package com.tgproxyfinder.shared

import com.tgproxyfinder.shared.checker.CheckProgress
import com.tgproxyfinder.shared.checker.CheckResult
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.fetch.FetchPipeline
import com.tgproxyfinder.shared.github.GithubSourceFinder
import com.tgproxyfinder.shared.log.AppLogger
import com.tgproxyfinder.shared.model.AliveStatus
import com.tgproxyfinder.shared.model.AppSettings
import com.tgproxyfinder.shared.model.Exclusion
import com.tgproxyfinder.shared.model.ProxyEntry
import com.tgproxyfinder.shared.model.ProxySource
import com.tgproxyfinder.shared.model.SourceCandidate
import com.tgproxyfinder.shared.net.HttpFetcher
import com.tgproxyfinder.shared.sources.SourceRepository
import com.tgproxyfinder.shared.store.JsonStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.ListSerializer

/**
 * Центральная модель приложения: источники, прокси, проверка, автопоиск, настройки.
 * Живёт в общем коде; UI только читает StateFlow и вызывает операции.
 */
class AppModel(
    val checker: ProxyChecker,
    private val scope: CoroutineScope,
    /** Платформенный хук: true — проверка началась, false — закончилась/отменена.
     *  Android использует его для foreground-сервиса с прогрессом проверки. */
    private val onCheckRunningChanged: (Boolean) -> Unit = {},
) {
    private val store = JsonStore()
    private val sourceRepo = SourceRepository(store)
    private val http get() = HttpFetcher(settings.value.githubToken.takeIf { it.isNotBlank() })

    val settings = MutableStateFlow(loadSettings())
    val sources = MutableStateFlow(sourceRepo.load())
    val exclusions = MutableStateFlow(sourceRepo.loadExclusions())

    private val proxyMap = LinkedHashMap<String, ProxyEntry>()
    val proxies = MutableStateFlow<List<ProxyEntry>>(emptyList())

    val candidates = MutableStateFlow<List<SourceCandidate>>(emptyList())
    val busy = MutableStateFlow<String?>(null)
    val checkProgress = MutableStateFlow<CheckProgress?>(null)
    val autoSearchStatus = MutableStateFlow<String?>(null)
    val toast = MutableStateFlow<String?>(null)

    private var checkJob: Job? = null
    private var running = false

    init {
        loadProxies()
        AppLogger.start(scope)
        AppLogger.info(AppLogger.Category.APP, "Приложение запущено. Прокси в базе: ${proxies.value.size}")
    }

    // ------------------------------------------------------------ сообщения UI

    fun postToast(message: String) {
        toast.value = message
    }

    fun clearToast() {
        toast.value = null
    }

    // ------------------------------------------------------------ источники

    fun addSource(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            postToast("Ссылка должна начинаться с http:// или https://")
            return false
        }
        if (sources.value.any { it.url.equals(trimmed, ignoreCase = true) }) {
            postToast("Этот источник уже есть в списке")
            return false
        }
        val updated = sources.value + ProxySource(
            id = sourceRepo.newId(),
            url = trimmed,
            addedAt = System.currentTimeMillis(),
            origin = "manual",
        )
        sources.value = updated
        sourceRepo.save(updated)
        postToast("Источник добавлен")
        return true
    }

    fun removeSource(id: String) {
        val updated = sources.value.filterNot { it.id == id }
        sources.value = updated
        sourceRepo.save(updated)
        synchronized(proxyMap) {
            proxyMap.entries.removeAll { it.value.sourceId == id }
        }
        emitProxies()
        saveProxies()
        postToast("Источник удалён вместе с его прокси")
    }

    fun toggleSource(id: String) {
        val updated = sources.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        sources.value = updated
        sourceRepo.save(updated)
    }

    fun refreshSources() {
        if (!beginWork("Обновление источников…")) return
        scope.launch(Dispatchers.Default) {
            try {
                val fetcher = FetchPipeline(http)
                var newCount = 0
                for (source in sources.value.filter { it.enabled }) {
                    val result = try {
                        fetcher.fetchSource(source)
                    } catch (e: Exception) {
                        sources.value = sources.value.map {
                            if (it.id == source.id) it.copy(
                                lastFetchAt = System.currentTimeMillis(),
                                lastFetchOk = false,
                                lastError = e.message?.take(200),
                            ) else it
                        }
                        sourceRepo.save(sources.value)
                        continue
                    }
                    newCount += mergeFetched(result.source, result.entries)
                    sources.value = sources.value.map {
                        if (it.id == source.id) it.copy(
                            lastFetchAt = System.currentTimeMillis(),
                            lastFetchOk = true,
                            lastProxyCount = result.entries.size,
                            lastError = null,
                        ) else it
                    }
                    sourceRepo.save(sources.value)
                    emitProxies()
                }
                saveProxies()
                postToast("Источники обновлены: новых прокси $newCount, всего ${proxyMap.size}")
            } catch (e: Exception) {
                AppLogger.error(AppLogger.Category.FETCH, "Обновление источников прервано", e)
                postToast("Ошибка обновления: ${e.message}")
            } finally {
                endWork()
            }
        }
    }

    /**
     * Слияние свежескачанных записей источника с базой.
     * Возвращает число ранее не известных прокси.
     */
    private fun mergeFetched(source: ProxySource, fetched: List<ProxyEntry>): Int {
        val now = System.currentTimeMillis()
        val fetchedKeys = HashSet<String>(fetched.size)
        var newCount = 0
        synchronized(proxyMap) {
            for (e in fetched) {
                val key = e.key
                fetchedKeys.add(key)
                val existing = proxyMap[key]
                if (existing == null) {
                    proxyMap[key] = e.copy(sourceId = source.id, firstSeenAt = now, lastSeenAt = now)
                    newCount++
                } else {
                    proxyMap[key] = existing.copy(lastSeenAt = now)
                }
            }
            // записи, принадлежавшие этому источнику и исчезнувшие из списка, удаляем
            proxyMap.entries.removeAll { (_, v) -> v.sourceId == source.id && v.key !in fetchedKeys }
        }
        return newCount
    }

    // ------------------------------------------------------------ проверка прокси

    fun checkProxies(entries: List<ProxyEntry>) {
        if (entries.isEmpty()) {
            postToast("Нет прокси для проверки")
            return
        }
        if (checkJob?.isActive == true) {
            postToast("Проверка уже идёт")
            return
        }
        if (!checker.available) {
            postToast("Библиотека Telegram недоступна")
            return
        }
        val settingsSnapshot = settings.value
        checkJob = scope.launch(Dispatchers.Default) {
            onCheckRunningChanged(true)
            val semaphore = Semaphore(maxOf(1, settingsSnapshot.parallelism))
            val total = entries.size
            val doneCounter = Counter()
            val aliveCounter = Counter()
            val deadCounter = Counter()
            val jobs = entries.map { entry ->
                launch {
                    semaphore.withPermit {
                        if (!isActive) return@withPermit
                        val result = withTimeoutOrNull(
                            (settingsSnapshot.checkTimeoutSec + 4).toLong() * 1000,
                        ) {
                            try {
                                checker.check(entry, settingsSnapshot.checkTimeoutSec, settingsSnapshot.dcId)
                            } catch (e: Exception) {
                                CheckResult.Dead(e.message ?: e::class.simpleName ?: "ошибка")
                            }
                        } ?: CheckResult.Dead("таймаут")

                        synchronized(proxyMap) {
                            val key = entry.key
                            val current = proxyMap[key] ?: return@synchronized
                            val now = System.currentTimeMillis()
                            val updated = when (result) {
                                is CheckResult.Alive -> current.copy(
                                    alive = AliveStatus.ALIVE,
                                    lastLatencyMs = result.latencyMs,
                                    lastCheckAt = now,
                                    consecutiveFailures = 0,
                                )
                                is CheckResult.Dead -> current.copy(
                                    alive = AliveStatus.DEAD,
                                    lastLatencyMs = null,
                                    lastCheckAt = now,
                                    consecutiveFailures = current.consecutiveFailures + 1,
                                )
                            }
                            proxyMap[key] = updated
                        }

                        val d = doneCounter.inc()
                        if (result is CheckResult.Alive) aliveCounter.inc() else deadCounter.inc()
                        checkProgress.value = CheckProgress(
                            total = total,
                            done = d,
                            alive = aliveCounter.value,
                            dead = deadCounter.value,
                            current = entry.hostPort(),
                        )
                        if (d % 20 == 0 || d == total) emitProxies()
                        // Инкрементальное сохранение: при убийстве процесса посреди
                        // долгой проверки уже проверенные статусы не теряются
                        if (d % SAVE_EVERY == 0) saveProxies()
                    }
                }
            }
            try {
                jobs.joinAll()
                applyAutoRemove(settingsSnapshot.autoRemoveDeadAfter)
                postToast("Проверка завершена: живых ${aliveCounter.value}, мёртвых ${deadCounter.value} из $total")
                AppLogger.info(
                    AppLogger.Category.CHECK,
                    "Проверка завершена: $total прокси, живых ${aliveCounter.value}, мёртвых ${deadCounter.value}",
                )
            } finally {
                // выполняется и при отмене («Стоп»): сохраняем частичные результаты и
                // обязательно сбрасываем прогресс, иначе кнопки проверки останутся заблокированными
                emitProxies()
                saveProxies()
                checkProgress.value = null
                onCheckRunningChanged(false)
            }
        }
    }

    fun cancelCheck() {
        checkJob?.cancel()
        checkProgress.value = null // мгновенно убираем прогресс-бар
        postToast("Проверка остановлена")
    }

    /** Идёт ли проверка прямо сейчас. */
    val checkRunning: Boolean
        get() = checkJob?.isActive == true

    private fun applyAutoRemove(threshold: Int) {
        if (threshold <= 0) return
        synchronized(proxyMap) {
            val before = proxyMap.size
            proxyMap.entries.removeAll { it.value.consecutiveFailures >= threshold }
            if (proxyMap.size != before) {
                AppLogger.info(
                    AppLogger.Category.CHECK,
                    "Автоудаление: удалено ${before - proxyMap.size} мёртвых прокси (порог $threshold)",
                )
            }
        }
    }

    fun removeDead() {
        synchronized(proxyMap) {
            proxyMap.entries.removeAll { it.value.alive == AliveStatus.DEAD }
        }
        emitProxies()
        saveProxies()
        postToast("Мёртвые прокси удалены")
    }

    // ------------------------------------------------------------ автопоиск

    fun runAutoSearch() {
        if (!beginWork("Автопоиск источников…")) return
        scope.launch(Dispatchers.Default) {
            try {
                val finder = GithubSourceFinder(http, settings.value.githubToken.takeIf { it.isNotBlank() })
                val found = finder.findCandidates(
                    existingUrls = sources.value.map { it.url }.toSet(),
                    exclusions = exclusions.value,
                    onProgress = { autoSearchStatus.value = it },
                )
                candidates.value = found
                postToast(
                    if (found.isEmpty()) "Новые источники не найдены"
                    else "Найдено кандидатов: ${found.size}",
                )
            } catch (e: Exception) {
                AppLogger.error(AppLogger.Category.GITHUB, "Автопоиск завершился ошибкой", e)
                postToast("Ошибка автопоиска: ${e.message}")
            } finally {
                autoSearchStatus.value = null
                endWork()
            }
        }
    }

    fun acceptCandidate(candidate: SourceCandidate) {
        val updated = sources.value + ProxySource(
            id = sourceRepo.newId(),
            url = candidate.rawUrl,
            addedAt = System.currentTimeMillis(),
            origin = "auto",
        )
        sources.value = updated
        sourceRepo.save(updated)
        candidates.value = candidates.value.filterNot { it.rawUrl == candidate.rawUrl }
        postToast("Источник добавлен: ${candidate.repoFullName}")
    }

    fun excludeCandidate(candidate: SourceCandidate) {
        exclusions.value = exclusions.value + Exclusion(
            pattern = candidate.repoFullName,
            reason = "Исключён пользователем при автопоиске",
            createdAt = System.currentTimeMillis(),
        )
        sourceRepo.saveExclusions(exclusions.value)
        candidates.value = candidates.value.filterNot { it.repoFullName == candidate.repoFullName }
        postToast("Репозиторий ${candidate.repoFullName} исключён из будущих поисков")
    }

    // ------------------------------------------------------------ настройки

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
        store.save("settings.json", settings.value, AppSettings.serializer())
    }

    // ------------------------------------------------------------ хранение

    private fun loadSettings(): AppSettings =
        store.load("settings.json", AppSettings.serializer()) ?: AppSettings()

    private fun loadProxies() {
        val saved = store.load("proxies.json", ListSerializer(ProxyEntry.serializer())) ?: emptyList()
        synchronized(proxyMap) {
            proxyMap.clear()
            for (p in saved) proxyMap[p.key] = p
        }
        emitProxies()
    }

    private fun saveProxies() {
        store.save("proxies.json", proxies.value, ListSerializer(ProxyEntry.serializer()))
    }

    private fun emitProxies() {
        proxies.value = synchronized(proxyMap) { proxyMap.values.toList() }
    }

    private fun beginWork(label: String): Boolean = synchronized(this) {
        if (running) {
            postToast("Уже выполняется другая операция")
            false
        } else {
            running = true
            busy.value = label
            true
        }
    }

    private fun endWork() = synchronized(this) {
        running = false
        busy.value = null
    }

    private class Counter {
        @Volatile
        private var v: Int = 0
        fun inc(): Int = synchronized(this) { v += 1; v }
        val value: Int get() = synchronized(this) { v }
    }

    companion object {
        /** Период сохранения статусов во время проверки (кратно эмиту 20 — список свежий). */
        private const val SAVE_EVERY = 200
    }
}
