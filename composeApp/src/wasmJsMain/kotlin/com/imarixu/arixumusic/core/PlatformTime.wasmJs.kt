@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.imarixu.arixumusic.core

private fun jsCurrentHour(): Int = js("new Date().getHours()")

private fun jsCurrentYear(): Int = js("new Date().getFullYear()")

private fun jsCurrentMonthOneBased(): Int = js("new Date().getMonth() + 1")

private fun jsCurrentDayOfMonth(): Int = js("new Date().getDate()")

actual fun currentHourOfDay(): Int =
    runCatching { jsCurrentHour() }.getOrDefault(14)

actual fun currentLocalDateIso(): String =
    runCatching {
        formatLocalDateIso(
            year = jsCurrentYear(),
            monthOneBased = jsCurrentMonthOneBased(),
            dayOfMonth = jsCurrentDayOfMonth(),
        )
    }.getOrDefault("1970-01-01")
