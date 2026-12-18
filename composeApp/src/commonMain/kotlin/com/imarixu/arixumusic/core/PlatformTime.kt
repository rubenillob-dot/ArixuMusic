package com.imarixu.arixumusic.core

import kotlin.time.TimeSource

private val monotonicOrigin = TimeSource.Monotonic.markNow()

/**
 * Devuelve un reloj monotónico multiplataforma en milisegundos (inmune a cambios de hora del sistema),
 * utilizado para interpolar con precisión la posición de audio entre ticks del reproductor.
 */
fun monotonicTimeMs(): Long = monotonicOrigin.elapsedNow().inWholeMilliseconds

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
