package com.tgproxyfinder.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Проверка логики запуска tg://-ссылок на Windows (без реального открытия окон).
 * Запуск: ./gradlew :composeApp:desktopTest --tests "*TgOpener*"
 */
class TgOpenerTest {

    @Test
    fun parseRegistryTemplate() {
        val template = "\"C:\\Users\\albino\\AppData\\Roaming\\Telegram Desktop\\Telegram.exe\"  -- \"%1\""
        val args = TgOpener.parseCommandToArgs(template, "tg://proxy?server=a&port=1&secret=dd")
        assertEquals(
            listOf(
                "C:\\Users\\albino\\AppData\\Roaming\\Telegram Desktop\\Telegram.exe",
                "--",
                "tg://proxy?server=a&port=1&secret=dd",
            ),
            args,
        )
    }

    @Test
    fun parseTemplateUnquotedPlaceholder() {
        val args = TgOpener.parseCommandToArgs("C:\\tg\\Telegram.exe %1", "tg://socks?server=x")
        assertEquals(listOf("C:\\tg\\Telegram.exe", "tg://socks?server=x"), args)
    }

    @Test
    fun browserDetection() {
        assertTrue(TgOpener.isBrowser("\"C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe\" -- \"%1\""))
        assertTrue(TgOpener.isBrowser("C:\\Edge\\msedge.exe %1"))
        assertFalse(TgOpener.isBrowser("\"C:\\Telegram Desktop\\Telegram.exe\" -- \"%1\""))
    }

    @Test
    fun environmentInfo() {
        // информативно: что резолвится на этой машине
        println("TGOPEN handler: ${TgOpener.registryHandlerCommand()}")
        println("TGOPEN telegram exe: ${TgOpener.findTelegramExe()}")
    }
}
