package com.tallypot.app.domain.orders

import com.tallypot.app.domain.model.MeasureUnit
import kotlin.math.ceil

/**
 * Calcula qué hay que comprar para cumplir con pedidos pendientes.
 * Se cocinan tandas completas: si piden 25 y una tanda rinde 20, se hacen 2 tandas.
 */
object ShoppingList {

    data class RecipeLine(
        val ingredientId: Long,
        val ingredientName: String,
        val quantity: Double,
        val unit: MeasureUnit,
        /** Cómo se compra, para expresar el total en esa unidad y estimar el costo. */
        val purchaseQuantity: Double,
        val purchaseUnit: MeasureUnit,
        val purchasePrice: Long,
    )

    data class Recipe(
        val productId: Long,
        val productName: String,
        val yieldUnits: Int,
        val lines: List<RecipeLine>,
    )

    data class Batch(val productName: String, val unitsOrdered: Int, val batches: Int, val unitsMade: Int)

    data class Needed(
        val ingredientName: String,
        /** Cantidad total en la unidad en que se compra. */
        val quantity: Double,
        val unit: MeasureUnit,
        val estimatedCost: Double,
    )

    data class Result(val batches: List<Batch>, val ingredients: List<Needed>) {
        val estimatedCost: Double get() = ingredients.sumOf { it.estimatedCost }
    }

    /** [unitsByProduct]: unidades pedidas por id de producto. */
    fun compute(unitsByProduct: Map<Long, Int>, recipes: List<Recipe>): Result {
        val byId = recipes.associateBy { it.productId }
        val batches = mutableListOf<Batch>()
        val totals = linkedMapOf<Long, Pair<RecipeLine, Double>>() // ingrediente -> (línea modelo, cantidad en unidad de compra)

        for ((productId, units) in unitsByProduct) {
            val recipe = byId[productId] ?: continue
            if (units <= 0 || recipe.yieldUnits <= 0) continue
            val n = ceil(units.toDouble() / recipe.yieldUnits).toInt()
            batches += Batch(recipe.productName, units, n, n * recipe.yieldUnits)
            for (line in recipe.lines) {
                val inPurchaseUnit = line.unit.convert(line.quantity, line.purchaseUnit) * n
                val prev = totals[line.ingredientId]?.second ?: 0.0
                totals[line.ingredientId] = line to prev + inPurchaseUnit
            }
        }

        val needed = totals.values.map { (line, qty) ->
            Needed(
                ingredientName = line.ingredientName,
                quantity = qty,
                unit = line.purchaseUnit,
                estimatedCost = if (line.purchaseQuantity > 0) line.purchasePrice * qty / line.purchaseQuantity else 0.0,
            )
        }.sortedBy { it.ingredientName.lowercase() }

        return Result(batches.sortedBy { it.productName.lowercase() }, needed)
    }
}
