package com.tgproxyfinder.shared.store

import com.tgproxyfinder.shared.AppEnv
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Платформенные операции с файлами в директории данных приложения. */
expect object FileIo {
    /** Прочитать текст файла либо null, если файла нет / ошибка. */
    fun readTextOrNull(relativePath: String): String?

    /** Атомарно записать текст в файл (создавая директории). */
    fun writeText(relativePath: String, text: String)

    fun fileExists(relativePath: String): Boolean
}

/** Хранение состояния в JSON-файлах директории данных приложения. */
class JsonStore {
    val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun <T> load(name: String, serializer: KSerializer<T>): T? {
        val text = FileIo.readTextOrNull(name) ?: return null
        return try {
            json.decodeFromString(serializer, text)
        } catch (_: Exception) {
            null
        }
    }

    fun <T> save(name: String, value: T, serializer: KSerializer<T>) {
        try {
            val text = json.encodeToString(serializer, value)
            FileIo.writeText(name, text)
        } catch (e: Exception) {
            com.tgproxyfinder.shared.log.AppLogger.error(
                com.tgproxyfinder.shared.log.AppLogger.Category.APP,
                "Не удалось сохранить $name",
                e,
            )
        }
    }

    inline fun <reified T> saveList(name: String, value: List<T>) {
        save(name, value, ListSerializer(kotlinx.serialization.serializer<T>()) as KSerializer<List<T>>)
    }
}
