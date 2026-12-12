@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.imarixu.arixumusic.core

private fun jsCurrentHour(): Int = js("new Date().getHours()")

actual fun currentHourOfDay(): Int =
    runCatching { jsCurrentHour() }.getOrDefault(14)
