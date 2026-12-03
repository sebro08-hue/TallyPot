package com.tallypot.app.ui.products

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.tallypot.app.data.local.entity.ExtraCostEntity
import com.tallypot.app.data.local.entity.IngredientEntity
import com.tallypot.app.data.local.entity.ProductEntity
import com.tallypot.app.data.local.entity.ProductIngredientEntity
import com.tallypot.app.data.repository.IngredientRepository
import com.tallypot.app.data.repository.ProductRepository
import com.tallypot.app.data.repository.SettingsRepository
import com.tallypot.app.domain.model.MeasureUnit
import com.tallypot.app.domain.pricing.ExtraCostLine
import com.tallypot.app.domain.pricing.IngredientLine
import com.tallypot.app.domain.pricing.PriceBreakdown
import com.tallypot.app.domain.pricing.PriceCalculator
import com.tallypot.app.ui.common.parseColones
import com.tallypot.app.ui.common.parseDecimal
import com.tallypot.app.ui.common.quantity
import com.tallypot.app.ui.navigation.ProductEditRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

data class RecipeLineForm(
    val key: Long,
    val ingredientId: Long? = null,
    val quantity: String = "",
    val unit: MeasureUnit? = null,
)

data class ExtraForm(
    val key: Long,
    val name: String = "",
    val amount: String = "",
    val perUnit: Boolean = false,
)

data class ProductForm(
    val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val name: String = "",
    val yieldUnits: String = "",
    val laborMinutes: String = "",
    val margin: String = PriceCalculator.DEFAULT_MARGIN_PERCENT.toString(),
    val salePrice: String = "",
    val recipe: List<RecipeLineForm> = emptyList(),
    val extras: List<ExtraForm> = emptyList(),
)

data class ProductEditUiState(
    val loading: Boolean = true,
    val form: ProductForm = ProductForm(),
    val catalog: List<IngredientEntity> = emptyList(),
    val hourlyRate: Long = 0,
    /** Null mientras falten datos (nombre no hace falta para calcular). */
    val breakdown: PriceBreakdown? = null,
    /** Costo por línea de receta, por key. */
    val lineCosts: Map<Long, Double> = emptyMap(),
    val canSave: Boolean = false,
) {
    val isNew get() = form.id == 0L
}

sealed interface ProductEditEvent {
    data object Closed : ProductEditEvent
}

@HiltViewModel
class ProductEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    ingredientRepository: IngredientRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val productId = savedStateHandle.toRoute<ProductEditRoute>().productId
    private val keys = AtomicLong(1)
    private val form = MutableStateFlow<ProductForm?>(null)

    private val _events = Channel<ProductEditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<ProductEditUiState> =
        combine(form, ingredientRepository.ingredients, settingsRepository.settings) { f, catalog, settings ->
            if (f == null) return@combine ProductEditUiState(loading = true)
            val byId = catalog.associateBy { it.id }
            val lines = f.recipe.mapNotNull { line -> line.toPricing(byId)?.let { line.key to it } }
            val breakdown = computeBreakdown(f, lines.map { it.second }, settings.hourlyRate)
            ProductEditUiState(
                loading = false,
                form = f,
                catalog = catalog,
                hourlyRate = settings.hourlyRate,
                breakdown = breakdown,
                lineCosts = lines.associate { (key, line) -> key to line.cost() },
                canSave = f.name.isNotBlank() && breakdown != null &&
                    f.recipe.all { it.toPricing(byId) != null } &&
                    f.extras.all { it.amount.isBlank() || parseColones(it.amount) != null },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductEditUiState())

    init {
        viewModelScope.launch { form.value = loadForm() }
    }

    private suspend fun loadForm(): ProductForm {
        val details = if (productId != 0L) productRepository.get(productId) else null
        if (details == null) {
            val settings = settingsRepository.current()
            return ProductForm(
                margin = settings.defaultMarginPercent.toString(),
                // Recordatorios para no olvidar estos costos.
                extras = listOf(
                    ExtraForm(keys.getAndIncrement(), name = "Empaque", perUnit = true),
                    ExtraForm(keys.getAndIncrement(), name = "Gas / electricidad", perUnit = false),
                ),
            )
        }
        val p = details.product
        return ProductForm(
            id = p.id,
            createdAt = p.createdAt,
            name = p.name,
            yieldUnits = p.yieldUnits.toString(),
            laborMinutes = if (p.laborMinutes > 0) p.laborMinutes.toString() else "",
            margin = p.marginPercent.toString(),
            salePrice = p.salePrice?.toString() ?: "",
            recipe = details.recipe.map {
                RecipeLineForm(keys.getAndIncrement(), it.ingredient.id, quantity(it.line.quantityUsed), it.line.unit)
            },
            extras = details.extras.map {
                ExtraForm(keys.getAndIncrement(), it.name, it.amount.toString(), it.perUnit)
            },
        )
    }

    // ---------- Edición ----------

    private fun edit(block: (ProductForm) -> ProductForm) = form.update { it?.let(block) }

    fun setName(v: String) = edit { it.copy(name = v) }
    fun setYield(v: String) = edit { it.copy(yieldUnits = v.filter(Char::isDigit)) }
    fun setLaborMinutes(v: String) = edit { it.copy(laborMinutes = v.filter(Char::isDigit)) }
    fun setMargin(v: String) = edit { it.copy(margin = v.filter(Char::isDigit).take(2)) }
    fun setSalePrice(v: String) = edit { it.copy(salePrice = v.filter(Char::isDigit)) }

    fun addRecipeLine() = edit { it.copy(recipe = it.recipe + RecipeLineForm(keys.getAndIncrement())) }
    fun removeRecipeLine(key: Long) = edit { it.copy(recipe = it.recipe.filterNot { l -> l.key == key }) }
    fun updateRecipeLine(key: Long, change: (RecipeLineForm) -> RecipeLineForm) =
        edit { it.copy(recipe = it.recipe.map { l -> if (l.key == key) change(l) else l }) }

    /** Al elegir ingrediente, la unidad por defecto es la misma con la que se compra. */
    fun selectIngredient(key: Long, ingredient: IngredientEntity) = updateRecipeLine(key) { line ->
        val keepUnit = line.unit?.dimension == ingredient.purchaseUnit.dimension
        line.copy(ingredientId = ingredient.id, unit = if (keepUnit) line.unit else ingredient.purchaseUnit)
    }

    fun addExtra() = edit { it.copy(extras = it.extras + ExtraForm(keys.getAndIncrement())) }
    fun removeExtra(key: Long) = edit { it.copy(extras = it.extras.filterNot { e -> e.key == key }) }
    fun updateExtra(key: Long, change: (ExtraForm) -> ExtraForm) =
        edit { it.copy(extras = it.extras.map { e -> if (e.key == key) change(e) else e }) }

    // ---------- Guardar / eliminar ----------

    fun save() {
        val state = uiState.value
        if (!state.canSave) return
        val f = state.form
        viewModelScope.launch {
            productRepository.save(
                product = ProductEntity(
                    id = f.id,
                    name = f.name.trim(),
                    yieldUnits = f.yieldUnits.toInt(),
                    marginPercent = f.margin.toInt(),
                    laborMinutes = f.laborMinutes.toIntOrNull() ?: 0,
                    salePrice = parseColones(f.salePrice),
                    createdAt = f.createdAt,
                ),
                recipe = f.recipe.map {
                    ProductIngredientEntity(
                        productId = f.id,
                        ingredientId = it.ingredientId!!,
                        quantityUsed = parseDecimal(it.quantity)!!,
                        unit = it.unit!!,
                    )
                },
                extras = f.extras
                    .filter { it.name.isNotBlank() && (parseColones(it.amount) ?: 0) > 0 }
                    .map { ExtraCostEntity(productId = f.id, name = it.name.trim(), amount = parseColones(it.amount)!!, perUnit = it.perUnit) },
            )
            _events.send(ProductEditEvent.Closed)
        }
    }

    fun delete() {
        if (productId == 0L) return
        viewModelScope.launch {
            productRepository.delete(productId)
            _events.send(ProductEditEvent.Closed)
        }
    }

    // ---------- Cálculo ----------

    private fun RecipeLineForm.toPricing(catalog: Map<Long, IngredientEntity>): IngredientLine? {
        val ingredient = ingredientId?.let(catalog::get) ?: return null
        val qty = parseDecimal(quantity)?.takeIf { it > 0 } ?: return null
        val u = unit?.takeIf { it.dimension == ingredient.purchaseUnit.dimension } ?: return null
        return IngredientLine(ingredient.purchaseQuantity, ingredient.purchaseUnit, ingredient.purchasePrice, qty, u)
    }

    private fun computeBreakdown(f: ProductForm, lines: List<IngredientLine>, hourlyRate: Long): PriceBreakdown? {
        val yieldUnits = f.yieldUnits.toIntOrNull()?.takeIf { it > 0 } ?: return null
        val margin = f.margin.toIntOrNull()?.takeIf { it in 0..95 } ?: return null
        return PriceCalculator.calculate(
            ingredients = lines,
            extras = f.extras.mapNotNull { e -> parseColones(e.amount)?.let { ExtraCostLine(it, e.perUnit) } },
            yieldUnits = yieldUnits,
            laborMinutes = f.laborMinutes.toIntOrNull() ?: 0,
            hourlyRate = hourlyRate,
            marginPercent = margin,
        )
    }
}
