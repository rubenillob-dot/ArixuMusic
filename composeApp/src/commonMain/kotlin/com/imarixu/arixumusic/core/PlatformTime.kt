package com.imarixu.arixumusic.core

/**
 * Devuelve la hora local actual en formato 24h (`0..23`) para calcular el saludo dinámico.
 */
expect fun currentHourOfDay(): Int

/**
 * Calcula el saludo dinámico según la franja horaria local del dispositivo del usuario,
 * incluyendo siempre el saludo cercano a la comunidad ("Arixulito").
 */
fun dynamicGreetingForHour(hour: Int = currentHourOfDay()): String = when (hour.mod(24)) {
    in 5..12 -> "Buenos días, Arixulito"
    in 13..20 -> "Buenas tardes, Arixulito"
    else -> "Buenas noches, Arixulito"
}
