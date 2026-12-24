package com.tgproxyfinder.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.tgproxyfinder.app.check.CheckServiceController
import com.tgproxyfinder.app.checker.TdlibProxyChecker
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.checker.ProxyChecker
import com.tgproxyfinder.shared.i18n.I18n
import com.tgproxyfinder.shared.log.AppLogger
import kotlinx.coroutines.CoroutineScope
import java.io.File

actual object Platform {
    actual val name: String = "Android"

    actual fun createChecker(): ProxyChecker = TdlibProxyChecker()

    actual fun createAppModel(scope: CoroutineScope): AppModel {
        val model = AppModel(createChecker(), scope) { running ->
            CheckServiceController.onRunningChanged(running)
        }
        CheckServiceController.bind(model)
        return model
    }

    actual fun openTgLink(link: String) {
        val ctx = AppContext.get()
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: ActivityNotFoundException) {
            AppLogger.error(AppLogger.Category.APP, "Telegram не найден для ссылки $link", e)
            throw IllegalStateException(I18n.current.value.openTgLinkError1)
        } catch (e: Exception) {
            AppLogger.error(AppLogger.Category.APP, "Не удалось открыть ссылку $link", e)
            throw IllegalStateException(I18n.current.value.openTgLinkError(e.message))
        }
    }

    actual fun copyToClipboard(text: String) {
        val cm = AppContext.get().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("proxy", text))
    }

    actual fun exportFile(defaultName: String, content: String): String {
        val ctx = AppContext.get()
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, defaultName)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = if (defaultName.endsWith(".json")) "application/json" else "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, defaultName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Отправить $defaultName")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
        return I18n.current.value.shareDialogOpened(defaultName)
    }
}
