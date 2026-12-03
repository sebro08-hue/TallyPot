package com.tallypot.app.ui.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.roundToLong

private val crSymbols = DecimalFormatSymbols().apply {
    groupingSeparator = '.'
    decimalSeparator = ','
}
private val moneyFormat = DecimalFormat("#,##0", crSymbols)
private val quantityFormat = DecimalFormat("#,##0.##", crSymbols)

/** ₡1.250 */
fun colones(amount: Long): String = "₡" + moneyFormat.format(amount)

fun colones(amount: Double): String = colones(amount.roundToLong())

/** 1,5 / 250 / 0,25 */
fun quantity(value: Double): String = quantityFormat.format(value)

/** Convierte lo que escribe la persona a número; acepta coma o punto decimal. */
fun parseDecimal(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()

/** Montos en colones: ignora puntos o espacios de miles. */
fun parseColones(text: String): Long? =
    text.filter { it.isDigit() }.takeIf { it.isNotEmpty() }?.toLongOrNull()
