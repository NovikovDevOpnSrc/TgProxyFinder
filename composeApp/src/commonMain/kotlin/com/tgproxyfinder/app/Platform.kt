package com.tgproxyfinder.app

import com.tgproxyfinder.shared.AppModel
import com.tgproxyfinder.shared.checker.ProxyChecker
import kotlinx.coroutines.CoroutineScope

/** Платформенные возможности: чекер TDLib, открытие ссылок, буфер обмена, экспорт файлов. */
expect object Platform {
    val name: String

    /** Создать проверщик прокси на нативной библиотеке Telegram (TDLib). */
    fun createChecker(): ProxyChecker

    /**
     * Создать модель приложения. Android подключает сюда foreground-сервис
     * с прогрессом проверки (работа при заблокированном экране/свернутом приложении);
     * desktop — просто создаёт модель.
     */
    fun createAppModel(scope: CoroutineScope): AppModel

    /** Открыть tg://-ссылку в Telegram. Бросает исключение, если не удалось. */
    fun openTgLink(link: String)

    fun copyToClipboard(text: String)

    /**
     * Экспорт текстового файла пользователю.
     * Windows: диалог сохранения файла (defaultName — имя по умолчанию).
     * Android: системный диалог отправки (шеринг) файла.
     * Возвращает сообщение о результате для показа пользователю.
     */
    fun exportFile(defaultName: String, content: String): String
}
