package com.imarixu.arixumusic.core

import java.util.Calendar

actual fun currentHourOfDay(): Int =
    runCatching { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }.getOrDefault(14)
