package com.tallypot.app.domain.orders

import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/** Arma el recordatorio de cobro y el enlace de WhatsApp (wa.me). */
object WhatsAppReminder {

    private const val COSTA_RICA_CODE = "506"

    /**
     * Normaliza un teléfono para wa.me: solo dígitos y con código de país.
     * Un número de 8 dígitos se asume de Costa Rica. Devuelve null si no parece válido.
     */
    fun normalizePhone(raw: String?): String? {
        val digits = raw?.filter { it.isDigit() } ?: return null
        return when {
            digits.length == 8 -> COSTA_RICA_CODE + digits
            digits.length in 10..15 -> digits
            else -> null
        }
    }

    data class Item(val quantity: Int, val name: String)

    fun message(
        customerName: String,
        items: List<Item>,
        total: Long,
        sinpePhone: String? = null,
    ): String {
        val firstName = customerName.trim().substringBefore(' ').ifBlank { customerName.trim() }
        val what = items.joinToString(", ") { "${it.quantity} ${it.name}" }
        val sinpe = sinpePhone?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }
            ?.let { "\nPuede pagar por SINPE Móvil al ${formatPhone(it)}." } ?: ""
        return "Hola $firstName 😊 Le recuerdo el pago de ${colones(total)} por $what.$sinpe\n¡Muchas gracias!"
    }

    fun link(phone: String, message: String): String =
        // encode(String, String) en lugar de encode(String, Charset): la segunda requiere Android 13.
        "https://wa.me/$phone?text=" + URLEncoder.encode(message, "UTF-8").replace("+", "%20")

    /** 88887777 → 8888-7777 */
    private fun formatPhone(digits: String): String =
        if (digits.length == 8) "${digits.take(4)}-${digits.drop(4)}" else digits

    private fun colones(amount: Long): String =
        "₡" + DecimalFormat("#,##0", DecimalFormatSymbols().apply { groupingSeparator = '.' }).format(amount)
}
