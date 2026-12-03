package com.tallypot.app.domain.orders

import com.tallypot.app.domain.model.MeasureUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class WhatsAppReminderTest {

    @Test
    fun `numero de 8 digitos se asume de Costa Rica`() {
        assertEquals("50688887777", WhatsAppReminder.normalizePhone("8888-7777"))
        assertEquals("50688887777", WhatsAppReminder.normalizePhone("+506 8888 7777"))
        assertNull(WhatsAppReminder.normalizePhone("1234"))
        assertNull(WhatsAppReminder.normalizePhone(null))
    }

    @Test
    fun `mensaje usa el primer nombre e incluye SINPE si existe`() {
        val msg = WhatsAppReminder.message(
            customerName = "Ana Mora",
            items = listOf(WhatsAppReminder.Item(3, "Empanadas")),
            total = 1_200,
            sinpePhone = "88887777",
        )
        assertTrue(msg.startsWith("Hola Ana 😊"))
        assertTrue(msg.contains("₡1.200 por 3 Empanadas"))
        assertTrue(msg.contains("SINPE Móvil al 8888-7777"))
    }

    @Test
    fun `sin numero SINPE no menciona SINPE`() {
        val msg = WhatsAppReminder.message("Ana", listOf(WhatsAppReminder.Item(1, "Tamal")), 1_500, null)
        assertTrue(!msg.contains("SINPE"))
    }

    @Test
    fun `enlace codifica espacios como porcentaje 20`() {
        val link = WhatsAppReminder.link("50688887777", "Hola Ana")
        assertEquals("https://wa.me/50688887777?text=Hola%20Ana", link)
    }
}

class ShoppingListTest {

    private val empanadas = ShoppingList.Recipe(
        productId = 1, productName = "Empanadas", yieldUnits = 20,
        lines = listOf(
            ShoppingList.RecipeLine(10, "Harina", 500.0, MeasureUnit.GRAM, 1.0, MeasureUnit.KILOGRAM, 1_100),
            ShoppingList.RecipeLine(11, "Pollo", 1.0, MeasureUnit.KILOGRAM, 1.0, MeasureUnit.KILOGRAM, 3_200),
        ),
    )
    private val tortillas = ShoppingList.Recipe(
        productId = 2, productName = "Tortillas", yieldUnits = 10,
        lines = listOf(ShoppingList.RecipeLine(10, "Harina", 250.0, MeasureUnit.GRAM, 1.0, MeasureUnit.KILOGRAM, 1_100)),
    )

    @Test
    fun `redondea a tandas completas y suma ingredientes compartidos`() {
        // 25 empanadas -> 2 tandas; 5 tortillas -> 1 tanda
        val result = ShoppingList.compute(mapOf(1L to 25, 2L to 5), listOf(empanadas, tortillas))

        assertEquals(2, result.batches.first { it.productName == "Empanadas" }.batches)
        assertEquals(40, result.batches.first { it.productName == "Empanadas" }.unitsMade)
        assertEquals(1, result.batches.first { it.productName == "Tortillas" }.batches)

        val harina = result.ingredients.first { it.ingredientName == "Harina" }
        assertEquals(1.25, harina.quantity, 0.0001) // 2 × 0,5 kg + 1 × 0,25 kg
        assertEquals(MeasureUnit.KILOGRAM, harina.unit)
        assertEquals(1_375.0, harina.estimatedCost, 0.01)

        val pollo = result.ingredients.first { it.ingredientName == "Pollo" }
        assertEquals(2.0, pollo.quantity, 0.0001)
        assertEquals(6_400.0 + 1_375.0, result.estimatedCost, 0.01)
    }

    @Test
    fun `ignora productos borrados o sin receta`() {
        val result = ShoppingList.compute(mapOf(99L to 10), listOf(empanadas))
        assertTrue(result.batches.isEmpty())
        assertTrue(result.ingredients.isEmpty())
    }
}

class SalesSummaryTest {

    private fun at(y: Int, m: Int, d: Int) =
        LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun `agrupa por mes con ganancia, pendiente y productos mas vendidos`() {
        val sales = listOf(
            SalesSummary.Sale(at(2026, 11, 3), paid = true, items = listOf(SalesSummary.SoldItem("Empanadas", 10, 400, 240))),
            SalesSummary.Sale(at(2026, 11, 20), paid = false, items = listOf(SalesSummary.SoldItem("Tamales", 2, 1_500, 800))),
            SalesSummary.Sale(at(2026, 12, 1), paid = true, items = listOf(SalesSummary.SoldItem("Empanadas", 5, 400, 240))),
        )
        val months = SalesSummary.byMonth(sales, ZoneOffset.UTC)

        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), months.map { it.month })
        val nov = months[1]
        assertEquals(2, nov.orders)
        assertEquals(7_000L, nov.total)
        assertEquals(4_000L, nov.cost)
        assertEquals(3_000L, nov.profit)
        assertEquals(3_000L, nov.pending)
        assertEquals("Empanadas", nov.topProducts.first().name)
        assertEquals(10, nov.topProducts.first().units)
    }
}
