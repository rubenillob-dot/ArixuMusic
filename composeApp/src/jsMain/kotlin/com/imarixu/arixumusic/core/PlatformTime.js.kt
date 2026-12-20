package com.imarixu.arixumusic.core

import kotlin.js.Date

actual fun currentHourOfDay(): Int =
    runCatching { Date().getHours() }.getOrDefault(14)

actual fun currentLocalDateIso(): String =
    runCatching {
        val now = Date()
        formatLocalDateIso(
            year = now.getFullYear(),
            monthOneBased = now.getMonth() + 1,
            dayOfMonth = now.getDate(),
        )
    }.getOrDefault("1970-01-01")
