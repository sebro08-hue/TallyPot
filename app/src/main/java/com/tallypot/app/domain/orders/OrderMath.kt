package com.tallypot.app.domain.orders

/** Una línea de pedido: cuántas unidades, a qué precio y con qué costo. */
data class OrderLine(
    val quantity: Int,
    val unitPrice: Long,
    val unitCost: Long,
)

data class OrderTotals(
    val total: Long,
    val cost: Long,
    val units: Int,
) {
    val profit: Long get() = total - cost
}

object OrderMath {
    fun totals(lines: List<OrderLine>): OrderTotals = OrderTotals(
        total = lines.sumOf { it.unitPrice * it.quantity },
        cost = lines.sumOf { it.unitCost * it.quantity },
        units = lines.sumOf { it.quantity },
    )

    /** Suma varios pedidos, ej. "cuánto me deben" o "cuánto vendí este mes". */
    fun combine(totals: List<OrderTotals>): OrderTotals = OrderTotals(
        total = totals.sumOf { it.total },
        cost = totals.sumOf { it.cost },
        units = totals.sumOf { it.units },
    )
}
