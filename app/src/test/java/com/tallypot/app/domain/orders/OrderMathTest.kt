package com.tallypot.app.domain.orders

import org.junit.Assert.assertEquals
import org.junit.Test

class OrderMathTest {

    @Test
    fun `total costo y ganancia de un pedido con varios productos`() {
        val totals = OrderMath.totals(
            listOf(
                OrderLine(quantity = 6, unitPrice = 500, unitCost = 285), // empanadas
                OrderLine(quantity = 2, unitPrice = 1_500, unitCost = 800), // tamales
            ),
        )
        assertEquals(6_000L, totals.total)
        assertEquals(3_310L, totals.cost)
        assertEquals(2_690L, totals.profit)
        assertEquals(8, totals.units)
    }

    @Test
    fun `pedido vacio da cero`() {
        val totals = OrderMath.totals(emptyList())
        assertEquals(0L, totals.total)
        assertEquals(0L, totals.profit)
    }

    @Test
    fun `combina varios pedidos`() {
        val combined = OrderMath.combine(
            listOf(OrderTotals(total = 3_000, cost = 1_000, units = 6), OrderTotals(total = 1_500, cost = 900, units = 1)),
        )
        assertEquals(4_500L, combined.total)
        assertEquals(2_600L, combined.profit)
        assertEquals(7, combined.units)
    }
}
