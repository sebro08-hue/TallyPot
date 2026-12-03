package com.tallypot.app.domain.pricing

import com.tallypot.app.domain.model.MeasureUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceCalculatorTest {

    private val delta = 0.001

    // Receta de ejemplo: 20 empanadas de pollo.
    private val empanadas = listOf(
        IngredientLine(1.0, MeasureUnit.KILOGRAM, 1_100, 1.0, MeasureUnit.KILOGRAM), // harina
        IngredientLine(1.0, MeasureUnit.KILOGRAM, 3_200, 1000.0, MeasureUnit.GRAM), // pollo
        IngredientLine(1.0, MeasureUnit.LITER, 2_000, 250.0, MeasureUnit.MILLILITER), // aceite
        IngredientLine(1.0, MeasureUnit.UNIT, 400, 1.0, MeasureUnit.UNIT), // condimentos
    )

    @Test
    fun `ingrediente usa solo la parte proporcional de lo comprado`() {
        val harina = IngredientLine(1.0, MeasureUnit.KILOGRAM, 1_100, 500.0, MeasureUnit.GRAM)
        assertEquals(550.0, harina.cost(), delta)
    }

    @Test
    fun `ejemplo de empanadas da 600 con margen 50`() {
        val result = PriceCalculator.calculate(
            ingredients = empanadas,
            extras = listOf(ExtraCostLine(25, perUnit = true)), // bolsitas
            yieldUnits = 20,
            laborMinutes = 0,
            hourlyRate = 0,
            marginPercent = 50,
        )
        assertEquals(5_200.0, result.ingredientsCost, delta)
        assertEquals(500.0, result.extrasCost, delta)
        assertEquals(5_700.0, result.batchCost, delta)
        assertEquals(285.0, result.unitCost, delta)
        assertEquals(570.0, result.rawPrice, delta)
        assertEquals(600L, result.suggestedPrice)
    }

    @Test
    fun `margen por defecto es 40`() {
        val result = PriceCalculator.calculate(empanadas, listOf(ExtraCostLine(25, true)), 20, 0, 0)
        assertEquals(40, result.marginPercent)
        assertEquals(475.0, result.rawPrice, delta)
        assertEquals(500L, result.suggestedPrice)
    }

    @Test
    fun `incluye mano de obra y costos por tanda`() {
        val result = PriceCalculator.calculate(
            ingredients = emptyList(),
            extras = listOf(ExtraCostLine(600, perUnit = false)), // gas
            yieldUnits = 10,
            laborMinutes = 90,
            hourlyRate = 2_000,
            marginPercent = 0,
        )
        assertEquals(3_000.0, result.laborCost, delta)
        assertEquals(3_600.0, result.batchCost, delta)
        assertEquals(400L, result.suggestedPrice)
    }

    @Test
    fun `redondeo siempre hacia arriba`() {
        assertEquals(500L, PriceCalculator.roundUp(401.0))
        assertEquals(500L, PriceCalculator.roundUp(500.0))
        assertEquals(500L, PriceCalculator.roundUp(500.0000001))
        assertEquals(600L, PriceCalculator.roundUp(500.5))
        assertEquals(0L, PriceCalculator.roundUp(0.0))
    }

    @Test
    fun `ganancia a un precio dado`() {
        val breakdown = PriceCalculator.calculate(empanadas, listOf(ExtraCostLine(25, true)), 20, 0, 0)
        val profit = PriceCalculator.profitAt(600, breakdown, 20)
        assertEquals(315.0, profit.profitPerUnit, delta)
        assertEquals(6_300.0, profit.profitPerBatch, delta)
        assertEquals(52.5, profit.realMarginPercent, delta)
    }

    @Test
    fun `conversion de unidades de cocina`() {
        assertEquals(45.0, MeasureUnit.TABLESPOON.convert(3.0, MeasureUnit.MILLILITER), delta)
        assertEquals(0.24, MeasureUnit.CUP.convert(1.0, MeasureUnit.LITER), delta)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `no convierte entre masa y volumen`() {
        MeasureUnit.GRAM.convert(1.0, MeasureUnit.MILLILITER)
    }
}
