package com.tgproxyfinder.shared

import java.io.File

/** Файл в директории данных приложения; null, если AppEnv ещё не инициализирован. */
internal fun dataFileOf(relativePath: String): File? {
    val dir = AppEnv.dataDir
    if (dir.isEmpty()) return null
    return File(dir, relativePath)
}
