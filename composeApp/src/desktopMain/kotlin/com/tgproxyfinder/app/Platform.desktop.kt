package com.tgproxyfinder.app

import com.tgproxyfinder.app.checker.TdlightProxyChecker
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.shared.log.AppLogger
import kotlinx.coroutines.CoroutineScope
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI

actual object Platform {
    actual val name: String = "Windows (Desktop)"

    actual fun createChecker(): ProxyChecker = TdlightProxyChecker()

    actual fun createAppModel(scope: CoroutineScope): AppModel =
        AppModel(createChecker(), scope)

    actual fun openTgLink(link: String) {
        try {
            TgOpener.open(link)
        } catch (e: Exception) {
            AppLogger.error(AppLogger.Category.APP, "Не удалось открыть ссылку $link", e)
            throw IllegalStateException(
                I18n.current.value.openTgLinkError(e.message),
            )
        }
    }

    actual fun copyToClipboard(text: String) {
        val selection = StringSelection(text)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
    }

    actual fun exportFile(defaultName: String, content: String): String {
        val dialog = FileDialog(null as Frame?, "Сохранение файла", FileDialog.SAVE)
        dialog.file = defaultName
        dialog.isVisible = true // модальный диалог
        val fileName = dialog.file ?: return I18n.current.value.exportCancelled
        val dir = dialog.directory ?: System.getProperty("user.home")
        val target = File(dir, fileName)
        target.writeText(content)
        if (Desktop.getDesktop().isSupported(Desktop.Action.BROWSE_FILE_DIR)) {
            Desktop.getDesktop().browseFileDirectory(target.parentFile)
        }
        return I18n.current.value.fileSaved(target.absolutePath)
    }
}

/**
 * Открытие tg://-ссылок на Windows напрямую в Telegram Desktop.
 *
 * Desktop.browse() (AWT) на части систем уводит кастомные схемы в браузер,
 * который открывает пустое окно (tg:// невозможно отобразить как страницу).
 * Вместо этого: команда-обработчик tg:// из реестра -> прямой запуск
 * Telegram.exe с ссылкой. Telegram одно-инстансовый: уже открытое окно
 * активируется, новые окна не создаются.
 */
internal object TgOpener {

    /** Маркеры браузеров: если обработчик tg:// — браузер, обходим его. */
    private val BROWSER_MARKERS = listOf(
        "chrome", "msedge", "firefox", "opera", "brave", "vivaldi", "browser",
        "dragon", "maxthon", "waterfox", "palemoon", "thorium", "iron",
    )

    fun open(link: String) {
        // 1. Зарегистрированный обработчик tg:// из реестра (если это не браузер)
        val handler = registryHandlerCommand()
        if (handler != null && !isBrowser(handler)) {
            val args = parseCommandToArgs(handler, link)
            if (args.isNotEmpty() && launch(args)) return
        }

        // 2. Прямой поиск Telegram Desktop в стандартных расположениях
        val exe = findTelegramExe()
        if (exe != null && launch(listOf(exe.absolutePath, link))) return

        // 3. Последний шанс — системный ShellExecute (может открыть браузер,
        //    если tg:// не связан с Telegram)
        Desktop.getDesktop().browse(URI(link))
    }

    /** Является ли команда-обработчик браузером. */
    fun isBrowser(handlerCommand: String): Boolean {
        val lower = handlerCommand.lowercase()
        return BROWSER_MARKERS.any { lower.contains("$it.exe") }
    }

    /**
     * Команда-шаблон обработчика tg:// из реестра (вида `"C:\...\Telegram.exe" -- "%1"`),
     * либо null. Порядок: HKCU\Software\Classes\tg, затем HKCR\tg.
     */
    fun registryHandlerCommand(): String? {
        for (root in listOf("HKCU\\Software\\Classes\\tg", "HKCR\\tg")) {
            val out = runCapture("reg", "query", "$root\\shell\\open\\command", "/ve") ?: continue
            val m = Regex("REG_SZ\\s+(.+)").find(out) ?: continue
            val cmd = m.groupValues[1].trim()
            if (cmd.isNotEmpty()) return cmd
        }
        return null
    }

    /** Telegram.exe в стандартных расположениях установки. */
    fun findTelegramExe(): File? {
        val appData = System.getenv("APPDATA")
        val localAppData = System.getenv("LOCALAPPDATA")
        val candidates = buildList {
            appData?.let { add(File(it, "Telegram Desktop\\Telegram.exe")) }
            localAppData?.let { add(File(it, "Telegram Desktop\\Telegram.exe")) }
            add(File("C:\\Program Files\\Telegram Desktop\\Telegram.exe"))
            add(File("C:\\Program Files (x86)\\Telegram Desktop\\Telegram.exe"))
        }
        return candidates.firstOrNull { it.isFile }
    }

    /** Разбор команды-шаблона реестра в аргументы с подстановкой %1 -> ссылка. */
    fun parseCommandToArgs(template: String, url: String): List<String> {
        val args = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var hasToken = false
        for (c in template) {
            when {
                c == '"' -> {
                    inQuotes = !inQuotes
                    hasToken = true
                }
                c == ' ' && !inQuotes -> {
                    if (hasToken) {
                        args.add(sb.toString())
                        sb.clear()
                        hasToken = false
                    }
                }
                else -> {
                    sb.append(c)
                    hasToken = true
                }
            }
        }
        if (hasToken) args.add(sb.toString())
        return args.map { arg -> if (arg.contains("%1")) arg.replace("%1", url) else arg }
    }

    private fun launch(args: List<String>): Boolean = try {
        ProcessBuilder(args).start()
        true
    } catch (e: Exception) {
        AppLogger.warn(AppLogger.Category.APP, "Не удалось запустить: ${args.firstOrNull()}", e)
        false
    }

    private fun runCapture(vararg cmd: String): String? = try {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        p.inputStream.readBytes().toString(Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }
}
