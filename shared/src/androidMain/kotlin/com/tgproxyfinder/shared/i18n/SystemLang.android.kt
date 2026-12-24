package com.tgproxyfinder.shared.i18n

import android.content.res.Resources
import java.util.Locale

actual fun systemLangIsRussian(): Boolean =
    try {
        Resources.getSystem().configuration.locales[0]?.language.equals("ru", ignoreCase = true)
    } catch (_: Exception) {
        Locale.getDefault()?.language.equals("ru", ignoreCase = true)
    }
