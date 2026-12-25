package com.tgproxyfinder.shared.i18n

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Локализация интерфейса: русский/английский. Все видимые строки приложения
 * берутся из [AppStrings]; выбор — настройка lang ("auto" | "ru" | "en"),
 * "auto" следует языку системы (ожидание [systemLangIsRussian]).
 */
interface AppStrings {
    // ------------------------------------------------------------ общие
    val cancel: String

    // ------------------------------------------------------------ вкладки
    val tabProxies: String
    val tabSources: String
    val tabSettings: String

    // ------------------------------------------------------------ экран «Прокси»
    val refresh: String
    fun checkButton(n: Int): String
    val checkScopeCd: String
    fun scopeAll(n: Int): String
    fun scopeUnchecked(n: Int): String
    fun scopeSkipRecent(min: Int, n: Int): String
    val stop: String
    val removeDead: String
    val export: String
    fun progressLine(done: Int, total: Int, alive: Int, dead: Int): String
    val filterAll: String
    val filterAlive: String
    val filterDead: String
    val filterUnknown: String
    val filterAllTypes: String
    fun totalsLine(total: Int, alive: Int, shown: Int): String
    val proxiesEmpty: String
    fun exportDialogTitle(n: Int): String
    val exportDialogHint: String
    val exportFormatTgLinks: String
    val exportFormatPlain: String
    val exportFormatJson: String
    val doExport: String
    fun statusAlive(ms: Long?): String
    val statusDead: String
    val statusUnknown: String
    val toTelegram: String
    val copyLinkCd: String
    val linkCopied: String
    fun copyFailed(e: String?): String
    fun exportFailed(e: String?): String
    val openTgFailed: String
    val qrCd: String
    val qrHint: String

    // ------------------------------------------------------------ экран «Источники»
    val refreshAll: String
    val autoSearch: String
    val add: String
    val candidatesTitle: String
    fun candidateLine(stars: Int, count: Int): String
    val mySources: String
    val excludeForever: String
    val newSourceTitle: String
    val sourceUrlLabel: String
    val srcNeverFetched: String
    fun srcOk(n: Int): String
    val srcError: String
    val srcSeed: String
    val srcAuto: String
    val deleteCd: String
    fun ghSearchProgress(keyword: String): String
    fun ghScanProgress(repo: String): String

    // ------------------------------------------------------------ экран «Настройки»
    val sectionCheck: String
    val timeoutLabel: String
    val parallelismLabel: String
    val dcLabel: String
    val autoRemoveLabel: String
    val skipRecentLabel: String
    val checkHelp: String
    val sectionLang: String
    val langAuto: String
    val langRu: String
    val langEn: String
    val sectionAutoSearch: String
    val tokenLabel: String
    val tokenHelp: String
    val saveSettings: String
    val settingsSaved: String
    val sectionDiag: String
    val diagHelp: String
    val viewLog: String
    val exportLogFile: String
    fun logExportFailed(e: String?): String
    val footerNote: String

    // ------------------------------------------------------------ экран «Лог»
    fun logTitle(n: Int): String
    val logEmpty: String
    fun exportFailedGeneric(e: String?): String
    val closeCd: String

    // ------------------------------------------------------------ тосты модели
    val noProxiesToCheck: String
    val checkAlreadyRunning: String
    val tdlibUnavailable: String
    fun checkDone(alive: Int, dead: Int, total: Int): String
    val checkStopped: String
    val deadRemoved: String
    val sourceAdded: String
    val sourceExists: String
    val urlMustBeHttp: String
    val sourceRemoved: String
    val refreshingSources: String
    fun sourcesRefreshed(newCount: Int, total: Int): String
    fun refreshFailed(e: String?): String
    val anotherOperation: String
    val autoSearching: String
    val noCandidates: String
    fun candidatesFound(n: Int): String
    fun candidateAdded(repo: String): String
    fun candidateExcluded(repo: String): String
    fun autoSearchFailed(e: String?): String

    // ------------------------------------------------------------ Android-сервис
    val notifChannel: String
    val notifTitle: String
    val notifStart: String

    // ------------------------------------------------------------ платформенные сообщения
    fun shareDialogOpened(name: String): String
    fun fileSaved(path: String): String
    val exportCancelled: String
    val openTgLinkError1: String
    fun openTgLinkError(e: String?): String
    fun windowTitle(version: String): String
}

/** Язык системы — русский? (actual для jvm и android) */
expect fun systemLangIsRussian(): Boolean

/** Русские строки. */
object RuStrings : AppStrings {
    override val cancel = "Отмена"
    override val tabProxies = "Прокси"
    override val tabSources = "Источники"
    override val tabSettings = "Настройки"
    override val refresh = "Обновить"
    override fun checkButton(n: Int) = "Проверить ($n)"
    override val checkScopeCd = "Область проверки"
    override fun scopeAll(n: Int) = "Все показанные ($n)"
    override fun scopeUnchecked(n: Int) = "Только непроверенные ($n)"
    override fun scopeSkipRecent(min: Int, n: Int) = "Пропустить проверенных < $min мин ($n)"
    override val stop = "Остановить"
    override val removeDead = "Убрать мёртвые"
    override val export = "Экспорт"
    override fun progressLine(done: Int, total: Int, alive: Int, dead: Int) =
        "Проверено $done из $total · живых $alive · мёртвых $dead"
    override val filterAll = "Все"
    override val filterAlive = "Живые"
    override val filterDead = "Мёртвые"
    override val filterUnknown = "Не проверенные"
    override val filterAllTypes = "Все типы"
    override fun totalsLine(total: Int, alive: Int, shown: Int) =
        "Всего $total · живых $alive · показано $shown"
    override val proxiesEmpty =
        "Список прокси пуст.\nОткройте вкладку «Источники» и нажмите «Обновить все»."
    override fun exportDialogTitle(n: Int) = "Экспорт прокси ($n)"
    override val exportDialogHint = "Экспортируются прокси, отображаемые с текущими фильтрами."
    override val exportFormatTgLinks = "Ссылки tg:// (по одной в строке)"
    override val exportFormatPlain = "Простой список (host:port[:secret|:user:pass])"
    override val exportFormatJson = "JSON"
    override val doExport = "Экспортировать"
    override fun statusAlive(ms: Long?) = "живой · ${ms ?: "?"} мс"
    override val statusDead = "не работает"
    override val statusUnknown = "не проверен"
    override val toTelegram = "В Telegram"
    override val copyLinkCd = "Копировать ссылку"
    override val linkCopied = "Ссылка скопирована"
    override val qrCd = "Показать QR-код"
    override val qrHint =
        "Наведите камеру телефона: Telegram предложит подключить этот прокси"
    override fun copyFailed(e: String?) = "Не удалось скопировать: $e"
    override fun exportFailed(e: String?) = "Экспорт не удался: $e"
    override val openTgFailed = "Не удалось открыть Telegram"
    override val refreshAll = "Обновить все"
    override val autoSearch = "Автопоиск"
    override val add = "Добавить"
    override val candidatesTitle = "Кандидаты автопоиска"
    override fun candidateLine(stars: Int, count: Int) = "★ $stars · найдено прокси: $count"
    override val mySources = "Мои источники"
    override val excludeForever = "Исключить навсегда"
    override val newSourceTitle = "Новый источник"
    override val sourceUrlLabel = "Ссылка на список (raw GitHub или любой URL)"
    override val srcNeverFetched = "ещё не обновлялся"
    override fun srcOk(n: Int) = "ок · прокси: $n"
    override val srcError = "ошибка"
    override val srcSeed = " · стартовый"
    override val srcAuto = " · автопоиск"
    override val deleteCd = "Удалить"
    override fun ghSearchProgress(keyword: String) = "Поиск: \"$keyword\""
    override fun ghScanProgress(repo: String) = "Сканирование $repo"
    override val sectionCheck = "Проверка прокси"
    override val timeoutLabel = "Таймаут, сек"
    override val parallelismLabel = "Параллельно"
    override val dcLabel = "DC (1-5)"
    override val autoRemoveLabel = "Автоудаление мёртвых после N неудач (0 — выкл.)"
    override val skipRecentLabel = "Не перепроверять проверенных N минут (0 — выкл.)"
    override val checkHelp =
        "Проверка выполняется нативной библиотекой Telegram (TDLib, метод testProxy).\n" +
            "Порог «не перепроверять» добавляет пункт в меню кнопки «Проверить»; " +
            "«Только непроверенные» доступен всегда."
    override val sectionLang = "Язык / Language"
    override val langAuto = "Авто"
    override val langRu = "Русский"
    override val langEn = "English"
    override val sectionAutoSearch = "Автопоиск источников"
    override val tokenLabel = "GitHub-токен (необязательно, повышает лимиты API)"
    override val tokenHelp = "Без токена поиск ограничен ~10 запросами/мин к GitHub API."
    override val saveSettings = "Сохранить настройки"
    override val settingsSaved = "Настройки сохранены"
    override val sectionDiag = "Диагностика"
    override val diagHelp =
        "Ошибки загрузки источников, парсинга, проверки прокси и GitHub API записываются в файл лога."
    override val viewLog = "Просмотреть лог"
    override val exportLogFile = "Экспорт файла лога"
    override fun logExportFailed(e: String?) = "Не удалось экспортировать лог: $e"
    override val footerNote = "Платформа проверки: TDLib (нативная библиотека Telegram)"
    override fun logTitle(n: Int) = "Лог ошибок ($n)"
    override val logEmpty = "Записей пока нет — ошибок не было."
    override fun exportFailedGeneric(e: String?) = "Не удалось экспортировать: $e"
    override val closeCd = "Закрыть"
    override val noProxiesToCheck = "Нет прокси для проверки"
    override val checkAlreadyRunning = "Проверка уже идёт"
    override val tdlibUnavailable = "Библиотека Telegram недоступна"
    override fun checkDone(alive: Int, dead: Int, total: Int) =
        "Проверка завершена: живых $alive, мёртвых $dead из $total"
    override val checkStopped = "Проверка остановлена"
    override val deadRemoved = "Мёртвые прокси удалены"
    override val sourceAdded = "Источник добавлен"
    override val sourceExists = "Этот источник уже есть в списке"
    override val urlMustBeHttp = "Ссылка должна начинаться с http:// или https://"
    override val sourceRemoved = "Источник удалён вместе с его прокси"
    override val refreshingSources = "Обновление источников…"
    override fun sourcesRefreshed(newCount: Int, total: Int) =
        "Источники обновлены: новых прокси $newCount, всего $total"
    override fun refreshFailed(e: String?) = "Ошибка обновления: $e"
    override val anotherOperation = "Уже выполняется другая операция"
    override val autoSearching = "Автопоиск источников…"
    override val noCandidates = "Новые источники не найдены"
    override fun candidatesFound(n: Int) = "Найдено кандидатов: $n"
    override fun candidateAdded(repo: String) = "Источник добавлен: $repo"
    override fun candidateExcluded(repo: String) = "Репозиторий $repo исключён из будущих поисков"
    override fun autoSearchFailed(e: String?) = "Ошибка автопоиска: $e"
    override val notifChannel = "Проверка прокси"
    override val notifTitle = "Tg Proxy Finder — идёт проверка"
    override val notifStart = "Проверка прокси запущена"
    override fun shareDialogOpened(name: String) = "Открыт диалог отправки $name"
    override fun fileSaved(path: String) = "Файл сохранён: $path"
    override val exportCancelled = "Экспорт отменён"
    override val openTgLinkError1 = "Telegram не установлен или не открывает tg://-ссылки"
    override fun openTgLinkError(e: String?) = "Не удалось открыть Telegram: $e"
    override fun windowTitle(version: String) = "Tg Proxy Finder $version — поиск прокси для Telegram"
}

/** Английские строки. */
object EnStrings : AppStrings {
    override val cancel = "Cancel"
    override val tabProxies = "Proxies"
    override val tabSources = "Sources"
    override val tabSettings = "Settings"
    override val refresh = "Refresh"
    override fun checkButton(n: Int) = "Check ($n)"
    override val checkScopeCd = "Check scope"
    override fun scopeAll(n: Int) = "All shown ($n)"
    override fun scopeUnchecked(n: Int) = "Unchecked only ($n)"
    override fun scopeSkipRecent(min: Int, n: Int) = "Skip checked < $min min ago ($n)"
    override val stop = "Stop"
    override val removeDead = "Remove dead"
    override val export = "Export"
    override fun progressLine(done: Int, total: Int, alive: Int, dead: Int) =
        "Checked $done of $total · alive $alive · dead $dead"
    override val filterAll = "All"
    override val filterAlive = "Alive"
    override val filterDead = "Dead"
    override val filterUnknown = "Unchecked"
    override val filterAllTypes = "All types"
    override fun totalsLine(total: Int, alive: Int, shown: Int) =
        "Total $total · alive $alive · shown $shown"
    override val proxiesEmpty =
        "No proxies yet.\nOpen the “Sources” tab and press “Refresh all”."
    override fun exportDialogTitle(n: Int) = "Export proxies ($n)"
    override val exportDialogHint = "Exports the proxies shown with the current filters."
    override val exportFormatTgLinks = "tg:// links (one per line)"
    override val exportFormatPlain = "Plain list (host:port[:secret|:user:pass])"
    override val exportFormatJson = "JSON"
    override val doExport = "Export"
    override fun statusAlive(ms: Long?) = "alive · ${ms ?: "?"} ms"
    override val statusDead = "dead"
    override val statusUnknown = "unchecked"
    override val toTelegram = "To Telegram"
    override val copyLinkCd = "Copy link"
    override val linkCopied = "Link copied"
    override val qrCd = "Show QR code"
    override val qrHint =
        "Point a phone camera at the code: Telegram will offer to connect this proxy"
    override fun copyFailed(e: String?) = "Copy failed: $e"
    override fun exportFailed(e: String?) = "Export failed: $e"
    override val openTgFailed = "Failed to open Telegram"
    override val refreshAll = "Refresh all"
    override val autoSearch = "Auto-search"
    override val add = "Add"
    override val candidatesTitle = "Auto-search candidates"
    override fun candidateLine(stars: Int, count: Int) = "★ $stars · proxies found: $count"
    override val mySources = "My sources"
    override val excludeForever = "Exclude forever"
    override val newSourceTitle = "New source"
    override val sourceUrlLabel = "List URL (raw GitHub or any URL)"
    override val srcNeverFetched = "not fetched yet"
    override fun srcOk(n: Int) = "ok · proxies: $n"
    override val srcError = "error"
    override val srcSeed = " · bundled"
    override val srcAuto = " · auto-found"
    override val deleteCd = "Delete"
    override fun ghSearchProgress(keyword: String) = "Searching: \"$keyword\""
    override fun ghScanProgress(repo: String) = "Scanning $repo"
    override val sectionCheck = "Proxy checking"
    override val timeoutLabel = "Timeout, s"
    override val parallelismLabel = "Parallelism"
    override val dcLabel = "DC (1-5)"
    override val autoRemoveLabel = "Auto-remove dead after N failures (0 = off)"
    override val skipRecentLabel = "Don't recheck proxies checked within N minutes (0 = off)"
    override val checkHelp =
        "Checking is done by the native Telegram library (TDLib, testProxy).\n" +
            "The “don’t recheck” threshold adds an item to the “Check” menu; " +
            "“Unchecked only” is always available."
    override val sectionLang = "Язык / Language"
    override val langAuto = "Auto"
    override val langRu = "Русский"
    override val langEn = "English"
    override val sectionAutoSearch = "Source auto-search"
    override val tokenLabel = "GitHub token (optional, raises API limits)"
    override val tokenHelp = "Without a token, search is limited to ~10 GitHub API requests/min."
    override val saveSettings = "Save settings"
    override val settingsSaved = "Settings saved"
    override val sectionDiag = "Diagnostics"
    override val diagHelp =
        "Source fetching, parsing, proxy checking and GitHub API errors are written to a log file."
    override val viewLog = "View log"
    override val exportLogFile = "Export log file"
    override fun logExportFailed(e: String?) = "Failed to export log: $e"
    override val footerNote = "Checking engine: TDLib (native Telegram library)"
    override fun logTitle(n: Int) = "Error log ($n)"
    override val logEmpty = "No entries yet — no errors occurred."
    override fun exportFailedGeneric(e: String?) = "Export failed: $e"
    override val closeCd = "Close"
    override val noProxiesToCheck = "No proxies to check"
    override val checkAlreadyRunning = "A check is already running"
    override val tdlibUnavailable = "Telegram library unavailable"
    override fun checkDone(alive: Int, dead: Int, total: Int) =
        "Check finished: $alive alive, $dead dead of $total"
    override val checkStopped = "Check stopped"
    override val deadRemoved = "Dead proxies removed"
    override val sourceAdded = "Source added"
    override val sourceExists = "This source already exists"
    override val urlMustBeHttp = "The URL must start with http:// or https://"
    override val sourceRemoved = "Source removed along with its proxies"
    override val refreshingSources = "Refreshing sources…"
    override fun sourcesRefreshed(newCount: Int, total: Int) =
        "Sources refreshed: $newCount new proxies, $total total"
    override fun refreshFailed(e: String?) = "Refresh failed: $e"
    override val anotherOperation = "Another operation is already running"
    override val autoSearching = "Auto-searching sources…"
    override val noCandidates = "No new sources found"
    override fun candidatesFound(n: Int) = "Candidates found: $n"
    override fun candidateAdded(repo: String) = "Source added: $repo"
    override fun candidateExcluded(repo: String) = "Repository $repo excluded from future searches"
    override fun autoSearchFailed(e: String?) = "Auto-search failed: $e"
    override val notifChannel = "Proxy checking"
    override val notifTitle = "Tg Proxy Finder — checking"
    override val notifStart = "Proxy check started"
    override fun shareDialogOpened(name: String) = "Share dialog opened for $name"
    override fun fileSaved(path: String) = "File saved: $path"
    override val exportCancelled = "Export cancelled"
    override val openTgLinkError1 = "Telegram is not installed or does not open tg:// links"
    override fun openTgLinkError(e: String?) = "Failed to open Telegram: $e"
    override fun windowTitle(version: String) = "Tg Proxy Finder $version — Telegram proxy finder"
}

/** Текущие строки; применяется из настроек (см. AppModel.init / updateSettings). */
object I18n {
    private val _current = MutableStateFlow<AppStrings>(default())

    val current: StateFlow<AppStrings> = _current

    /** Применить настройку lang: "auto" | "ru" | "en". */
    fun apply(pref: String) {
        _current.value = when (pref) {
            "ru" -> RuStrings
            "en" -> EnStrings
            else -> default()
        }
    }

    private fun default(): AppStrings = if (systemLangIsRussian()) RuStrings else EnStrings
}
