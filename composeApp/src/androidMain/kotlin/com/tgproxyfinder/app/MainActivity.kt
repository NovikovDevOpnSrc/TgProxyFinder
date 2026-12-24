package com.tgproxyfinder.app

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.tgproxyfinder.shared.AppEnv

/** Глобальный доступ к контексту приложения (для Platform-функций). */
object AppContext {
    @Volatile
    private var app: Application? = null

    fun init(application: Application) {
        app = application
        AppEnv.init(application.filesDir.absolutePath)
    }

    fun get(): Context = requireNotNull(app) { "AppContext не инициализирован" }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContext.init(application)
        requestNotificationsPermission()
        setContent {
            App()
        }
    }

    /** Android 13+: уведомление с прогрессом проверки требует явного разрешения. */
    private fun requestNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }
}
