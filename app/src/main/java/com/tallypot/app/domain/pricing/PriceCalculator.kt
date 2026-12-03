package com.tallypot.app.domain.pricing

import com.tallypot.app.domain.model.MeasureUnit
import kotlin.math.ceil
import kotlin.math.roundToLong

/** Un ingrediente tal como se compra y la cantidad que usa la receta. */
data class IngredientLine(
    val purchaseQuantity: Double,
    val purchaseUnit: MeasureUnit,
    val purchasePrice: Long,
    val usedQuantity: Double,
    val usedUnit: MeasureUnit,
) {
    /** Costo en colones de la parte usada en una tanda. */
    fun cost(): Double {
        if (purchaseQuantity <= 0.0) return 0.0
        val usedInPurchaseUnit = usedUnit.convert(usedQuantity, purchaseUnit)
        return purchasePrice * usedInPurchaseUnit / purchaseQuantity
    }
}

/** Un costo adicional: empaque, gas, electricidad, etc. */
data class ExtraCostLine(
    val amount: Long,
    /** true = se cobra por cada unidad producida (ej. una bolsita); false = una vez por tanda. */
    val perUnit: Boolean,
)

data class PriceBreakdown(
    val ingredientsCost: Double,
    val extrasCost: Double,
    val laborCost: Double,
    val batchCost: Double,
    val unitCost: Double,
    val marginPercent: Int,
    /** Precio exacto antes de redondear. */
    val rawPrice: Double,
    /** Precio sugerido, redondeado hacia arriba al siguiente múltiplo de ₡100. */
    val suggestedPrice: Long,
)

/** Resultado de vender a un precio concreto. */
data class Profit(
    val price: Long,
    val profitPerUnit: Double,
    val profitPerBatch: Double,
    /** Margen real sobre el precio de venta, en porcentaje. */
    val realMarginPercent: Double,
)

object PriceCalculator {

    const val DEFAULT_MARGIN_PERCENT = 40
    const val ROUNDING_STEP = 100L

    /**
     * Calcula el costo de una tanda y el precio sugerido por unidad.
     *
     * precio = costoUnitario / (1 − margen), redondeado hacia arriba a ₡100.
     * El margen se calcula sobre el precio de venta (no sobre el costo).
     */
    fun calculate(
        ingredients: List<IngredientLine>,
        extras: List<ExtraCostLine>,
        yieldUnits: Int,
        laborMinutes: Int,
        hourlyRate: Long,
        marginPercent: Int = DEFAULT_MARGIN_PERCENT,
    ): PriceBreakdown {
        require(yieldUnits > 0) { "El rendimiento debe ser mayor que 0" }
        require(marginPercent in 0..95) { "El margen debe estar entre 0 % y 95 %" }

        val ingredientsCost = ingredients.sumOf { it.cost() }
        val extrasCost = extras.sumOf { if (it.perUnit) it.amount.toDouble() * yieldUnits else it.amount.toDouble() }
        val laborCost = laborMinutes / 60.0 * hourlyRate
        val batchCost = ingredientsCost + extrasCost + laborCost
        val unitCost = batchCost / yieldUnits
        val rawPrice = unitCost / (1 - marginPercent / 100.0)

        return PriceBreakdown(
            ingredientsCost = ingredientsCost,
            extrasCost = extrasCost,
            laborCost = laborCost,
            batchCost = batchCost,
            unitCost = unitCost,
            marginPercent = marginPercent,
            rawPrice = rawPrice,
            suggestedPrice = roundUp(rawPrice),
        )
    }

    /** Ganancia si se vende a [price] con el costo de [breakdown]. */
    fun profitAt(price: Long, breakdown: PriceBreakdown, yieldUnits: Int): Profit {
        val perUnit = price - breakdown.unitCost
        return Profit(
            price = price,
            profitPerUnit = perUnit,
            profitPerBatch = perUnit * yieldUnits,
            realMarginPercent = if (price > 0) perUnit / price * 100 else 0.0,
        )
    }

    /**
     * Redondea hacia arriba al siguiente múltiplo de [step].
     * Primero se redondea a céntimos para que errores de punto flotante
     * (ej. 500.0000001) no suban el precio ₡100 de más.
     */
    fun roundUp(value: Double, step: Long = ROUNDING_STEP): Long {
        if (value <= 0.0) return 0L
        val cents = (value * 100).roundToLong()
        val stepCents = step * 100
        return ceil(cents.toDouble() / stepCents).toLong() * step
    }
}
