package com.tgproxyfinder.shared

/**
 * Директория данных приложения. Инициализируется платформой при запуске:
 * - Windows: %APPDATA%/TgProxyFinder
 * - Android: context.filesDir
 */
object AppEnv {
    @Volatile
    var dataDir: String = ""
        private set

    val isReady: Boolean get() = dataDir.isNotEmpty()

    fun init(dir: String) {
        dataDir = dir
    }
}
