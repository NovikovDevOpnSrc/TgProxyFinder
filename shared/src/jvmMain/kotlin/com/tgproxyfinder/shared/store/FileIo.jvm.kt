package com.tgproxyfinder.shared.store

import com.tgproxyfinder.shared.dataFileOf
import java.io.File

actual object FileIo {
    actual fun readTextOrNull(relativePath: String): String? = try {
        dataFileOf(relativePath)?.takeIf { it.isFile }?.readText()
    } catch (_: Exception) {
        null
    }

    actual fun writeText(relativePath: String, text: String) {
        val f = dataFileOf(relativePath) ?: throw IllegalStateException("AppEnv не инициализирован")
        f.parentFile?.mkdirs()
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(text)
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) {
            tmp.copyTo(f, overwrite = true)
            tmp.delete()
        }
    }

    actual fun fileExists(relativePath: String): Boolean =
        dataFileOf(relativePath)?.isFile == true
}
