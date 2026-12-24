package com.tgproxyfinder.shared.i18n

import java.util.Locale

actual fun systemLangIsRussian(): Boolean =
    Locale.getDefault()?.language.equals("ru", ignoreCase = true)
