package com.tallypot.app.ui.common

import com.tallypot.app.data.local.entity.PaymentMethod
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

val PaymentMethod.label: String
    get() = when (this) {
        PaymentMethod.SINPE -> "SINPE Móvil"
        PaymentMethod.CASH -> "Efectivo"
        PaymentMethod.TRANSFER -> "Transferencia"
        PaymentMethod.OTHER -> "Otro"
    }

private val spanishCR = Locale.forLanguageTag("es-CR")
private val dayMonth = DateTimeFormatter.ofPattern("d MMM", spanishCR)
private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", spanishCR)

/** "Hoy", "Ayer", "3 dic" o "3 dic 2025" si es de otro año. */
fun friendlyDate(epochMillis: Long, today: LocalDate = LocalDate.now()): String {
    val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (ChronoUnit.DAYS.between(date, today)) {
        0L -> "Hoy"
        1L -> "Ayer"
        else -> if (date.year == today.year) dayMonth.format(date) else dayMonthYear.format(date)
    }
}
