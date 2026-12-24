package com.tgproxyfinder.app.check

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tgproxyfinder.app.AppContext
import com.tgproxyfinder.app.R
import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.checker.CheckProgress
import com.tgproxyfinder.shared.i18n.I18n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Мост между моделью и foreground-сервисом. Модель сообщает [onRunningChanged]
 * о начале/конце проверки, сервис читает прогресс из [model].
 */
object CheckServiceController {
    @Volatile
    var model: AppModel? = null
        private set

    fun bind(m: AppModel) {
        model = m
    }

    fun onRunningChanged(running: Boolean) {
        val ctx = AppContext.get()
        val intent = Intent(ctx, CheckForegroundService::class.java)
        if (running) ContextCompat.startForegroundService(ctx, intent)
        else ctx.stopService(intent)
    }
}

private const val CHANNEL_ID = "proxy_check"
private const val NOTIFICATION_ID = 1
private const val ACTION_STOP = "com.tgproxyfinder.app.CHECK_STOP"

/**
 * Foreground-сервис на время проверки прокси: при заблокированном экране или
 * свёрнутом приложении система не выгружает процесс и не ограничивает сеть;
 * в шторке — прогресс и кнопка «Остановить».
 */
class CheckForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observing = false
    private var lastShown = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, I18n.current.value.notifChannel, NotificationManager.IMPORTANCE_LOW),
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            CheckServiceController.model?.cancelCheck()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        startAsForeground()
        observeProgress()
        return START_NOT_STICKY
    }

    /** targetSdk 34+: startForeground требует явный тип сервиса. */
    private fun startAsForeground() {
        val notification = buildNotification(null)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun observeProgress() {
        if (observing) return
        observing = true
        scope.launch {
            CheckServiceController.model?.checkProgress?.collect { p ->
                if (p == null) return@collect
                // обновляем шторку не чаще, чем каждые 20 проверенных
                if (p.done == lastShown || (p.done - lastShown < 20 && p.done != p.total)) return@collect
                lastShown = p.done
                if (canNotify()) {
                    getSystemService(NotificationManager::class.java)
                        .notify(NOTIFICATION_ID, buildNotification(p))
                }
            }
        }
    }

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun buildNotification(p: CheckProgress?): Notification {
        val s = I18n.current.value
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, CheckForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = p?.let { s.progressLine(it.done, it.total, it.alive, it.dead) } ?: s.notifStart
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(s.notifTitle)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, s.stop, stopIntent)
        if (p != null) builder.setProgress(p.total, p.done, false)
        return builder.build()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
