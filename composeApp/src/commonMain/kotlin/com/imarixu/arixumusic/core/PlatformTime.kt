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
 * Devuelve la fecha local actual en formato ISO `YYYY-MM-DD` sin llamadas de red.
 */
expect fun currentLocalDateIso(): String

/**
 * Franja horaria local para adaptar saludos y la píldora editorial del check-in diario.
 */
enum class DayPeriod {
    MORNING,
    AFTERNOON,
    NIGHT,
}

fun dayPeriodForHour(hour: Int = currentHourOfDay()): DayPeriod = when (hour.mod(24)) {
    in 5..12 -> DayPeriod.MORNING
    in 13..20 -> DayPeriod.AFTERNOON
    else -> DayPeriod.NIGHT
}

fun timeOfDayPillLabel(hour: Int = currentHourOfDay()): String = when (dayPeriodForHour(hour)) {
    DayPeriod.MORNING -> "Buenos días"
    DayPeriod.AFTERNOON -> "Buenas tardes"
    DayPeriod.NIGHT -> "Buenas noches"
}

/**
 * Calcula el saludo dinámico según la franja horaria local del dispositivo del usuario,
 * incluyendo siempre el saludo cercano a la comunidad ("Arixulito").
 */
fun dynamicGreetingForHour(hour: Int = currentHourOfDay()): String = when (dayPeriodForHour(hour)) {
    DayPeriod.MORNING -> "Buenos días, Arixulito"
    DayPeriod.AFTERNOON -> "Buenas tardes, Arixulito"
    DayPeriod.NIGHT -> "Buenas noches, Arixulito"
}

internal fun formatLocalDateIso(year: Int, monthOneBased: Int, dayOfMonth: Int): String {
    val safeYear = year.coerceIn(1970, 9999).toString().padStart(4, '0')
    val safeMonth = monthOneBased.coerceIn(1, 12).toString().padStart(2, '0')
    val safeDay = dayOfMonth.coerceIn(1, 31).toString().padStart(2, '0')
    return "$safeYear-$safeMonth-$safeDay"
}
