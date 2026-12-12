package com.imarixu.arixumusic.core

import kotlin.js.Date

actual fun currentHourOfDay(): Int =
    runCatching { Date().getHours() }.getOrDefault(14)
