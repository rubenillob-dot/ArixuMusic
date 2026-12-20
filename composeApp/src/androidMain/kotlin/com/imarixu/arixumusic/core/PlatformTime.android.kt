package com.imarixu.arixumusic.core

import java.util.Calendar

actual fun currentHourOfDay(): Int =
    runCatching { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }.getOrDefault(14)

actual fun currentLocalDateIso(): String =
    runCatching {
        val cal = Calendar.getInstance()
        formatLocalDateIso(
            year = cal.get(Calendar.YEAR),
            monthOneBased = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
        )
    }.getOrDefault("1970-01-01")
