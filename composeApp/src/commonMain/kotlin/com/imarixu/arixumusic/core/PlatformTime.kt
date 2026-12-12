package com.imarixu.arixumusic.core

/**
 * Devuelve la hora local actual en formato 24h (`0..23`) para calcular el saludo dinámico.
 */
expect fun currentHourOfDay(): Int

/**
 * Calcula el saludo dinámico según la franja horaria local.
 */
fun dynamicGreetingForHour(hour: Int = currentHourOfDay()): String = when (hour) {
    in 5..12 -> "Buenos días"
    in 13..20 -> "Buenas tardes"
    else -> "Buenas noches"
}
