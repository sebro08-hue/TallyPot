package com.tallypot.app.data.repository

import com.tallypot.app.data.local.dao.IngredientDao
import com.tallypot.app.data.local.dao.ProductDao
import com.tallypot.app.data.local.dao.SettingsDao
import com.tallypot.app.data.local.entity.ExtraCostEntity
import com.tallypot.app.data.local.entity.IngredientEntity
import com.tallypot.app.data.local.entity.ProductEntity
import com.tallypot.app.data.local.entity.ProductIngredientEntity
import com.tallypot.app.data.local.entity.ProductWithDetails
import com.tallypot.app.data.local.entity.SettingsEntity
import com.tallypot.app.domain.pricing.ExtraCostLine
import com.tallypot.app.domain.pricing.IngredientLine
import com.tallypot.app.domain.pricing.PriceBreakdown
import com.tallypot.app.domain.pricing.PriceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(private val dao: SettingsDao) {
    val settings: Flow<SettingsEntity> = dao.observe().map { it ?: SettingsEntity() }

    suspend fun current(): SettingsEntity = settings.first()

    suspend fun save(settings: SettingsEntity) = dao.upsert(settings.copy(id = 1))
}

sealed interface DeleteResult {
    data object Deleted : DeleteResult
    data class InUse(val productCount: Int) : DeleteResult
}

@Singleton
class IngredientRepository @Inject constructor(private val dao: IngredientDao) {
    val ingredients: Flow<List<IngredientEntity>> = dao.observeAll()

    suspend fun save(ingredient: IngredientEntity) =
        dao.upsert(ingredient.copy(updatedAt = System.currentTimeMillis()))

    suspend fun delete(ingredient: IngredientEntity): DeleteResult {
        val usage = dao.usageCount(ingredient.id)
        if (usage > 0) return DeleteResult.InUse(usage)
        dao.delete(ingredient)
        return DeleteResult.Deleted
    }
}

/** Producto con su costo y precio ya calculados. */
data class PricedProduct(
    val details: ProductWithDetails,
    val breakdown: PriceBreakdown,
) {
    val product get() = details.product

    /** Lo que realmente se cobra: el precio elegido o, si no hay, el sugerido. */
    val price: Long get() = product.salePrice ?: breakdown.suggestedPrice
}

@Singleton
class ProductRepository @Inject constructor(
    private val dao: ProductDao,
    private val settingsRepository: SettingsRepository,
) {
    val products: Flow<List<PricedProduct>> =
        combine(dao.observeAllWithDetails(), settingsRepository.settings) { list, settings ->
            list.map { PricedProduct(it, price(it, settings.hourlyRate)) }
        }

    suspend fun get(id: Long): ProductWithDetails? = dao.getWithDetails(id)

    suspend fun save(
        product: ProductEntity,
        recipe: List<ProductIngredientEntity>,
        extras: List<ExtraCostEntity>,
    ): Long = dao.saveProduct(product, recipe, extras)

    suspend fun delete(id: Long) = dao.deleteById(id)

    companion object {
        fun price(details: ProductWithDetails, hourlyRate: Long): PriceBreakdown =
            PriceCalculator.calculate(
                ingredients = details.recipe.map {
                    IngredientLine(
                        purchaseQuantity = it.ingredient.purchaseQuantity,
                        purchaseUnit = it.ingredient.purchaseUnit,
                        purchasePrice = it.ingredient.purchasePrice,
                        usedQuantity = it.line.quantityUsed,
                        usedUnit = it.line.unit,
                    )
                },
                extras = details.extras.map { ExtraCostLine(it.amount, it.perUnit) },
                yieldUnits = details.product.yieldUnits,
                laborMinutes = details.product.laborMinutes,
                hourlyRate = hourlyRate,
                marginPercent = details.product.marginPercent,
            )
    }
}
