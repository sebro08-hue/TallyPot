package com.tallypot.app.domain.orders

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** Ventas agrupadas por mes, para el historial. */
object SalesSummary {

    data class Sale(
        val createdAt: Long,
        val paid: Boolean,
        val items: List<SoldItem>,
    )

    data class SoldItem(val productName: String, val quantity: Int, val unitPrice: Long, val unitCost: Long)

    data class TopProduct(val name: String, val units: Int, val total: Long)

    data class Month(
        val month: YearMonth,
        val orders: Int,
        val total: Long,
        val cost: Long,
        /** Parte del total que todavía no se ha cobrado. */
        val pending: Long,
        val topProducts: List<TopProduct>,
    ) {
        val profit: Long get() = total - cost
    }

    /** Meses con ventas, del más reciente al más antiguo. */
    fun byMonth(sales: List<Sale>, zone: ZoneId = ZoneId.systemDefault(), topN: Int = 3): List<Month> =
        sales.groupBy { YearMonth.from(Instant.ofEpochMilli(it.createdAt).atZone(zone)) }
            .map { (month, list) ->
                val items = list.flatMap { it.items }
                Month(
                    month = month,
                    orders = list.size,
                    total = items.sumOf { it.unitPrice * it.quantity },
                    cost = items.sumOf { it.unitCost * it.quantity },
                    pending = list.filterNot { it.paid }.sumOf { s -> s.items.sumOf { it.unitPrice * it.quantity } },
                    topProducts = items.groupBy { it.productName }
                        .map { (name, sold) -> TopProduct(name, sold.sumOf { it.quantity }, sold.sumOf { it.unitPrice * it.quantity }) }
                        .sortedWith(compareByDescending<TopProduct> { it.total }.thenBy { it.name })
                        .take(topN),
                )
            }
            .sortedByDescending { it.month }
}
