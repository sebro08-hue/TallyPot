package com.tallypot.app.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.repository.OrderRepository
import com.tallypot.app.data.repository.ProductRepository
import com.tallypot.app.domain.orders.ShoppingList
import com.tallypot.app.ui.common.EmptyState
import com.tallypot.app.ui.common.colones
import com.tallypot.app.ui.common.quantity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ShoppingListViewModel @Inject constructor(
    orderRepository: OrderRepository,
    productRepository: ProductRepository,
) : ViewModel() {

    /** Lista para los pedidos pendientes. Null mientras carga. */
    val result: StateFlow<ShoppingList.Result?> =
        combine(orderRepository.orders, productRepository.products) { orders, products ->
            val units = orders.filterNot { it.isPaid }
                .flatMap { it.details.items }
                .filter { it.productId != null }
                .groupBy { it.productId!! }
                .mapValues { (_, items) -> items.sumOf { it.quantity } }
            val recipes = products.map { p ->
                ShoppingList.Recipe(
                    productId = p.product.id,
                    productName = p.product.name,
                    yieldUnits = p.product.yieldUnits,
                    lines = p.details.recipe.map {
                        ShoppingList.RecipeLine(
                            ingredientId = it.ingredient.id,
                            ingredientName = it.ingredient.name,
                            quantity = it.line.quantityUsed,
                            unit = it.line.unit,
                            purchaseQuantity = it.ingredient.purchaseQuantity,
                            purchaseUnit = it.ingredient.purchaseUnit,
                            purchasePrice = it.ingredient.purchasePrice,
                        )
                    },
                )
            }
            ShoppingList.compute(units, recipes)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    onClose: () -> Unit,
    viewModel: ShoppingListViewModel = hiltViewModel(),
) {
    val result by viewModel.result.collectAsStateWithLifecycle()
    // Lo que ya se compró, para ir tachando en el súper. Solo vive mientras la pantalla está abierta.
    val bought = rememberSaveable(saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })) {
        mutableStateListOf<String>()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lista de compras") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        val r = result
        when {
            r == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            r.batches.isEmpty() -> EmptyState(
                title = "Nada que comprar",
                message = "Aquí aparecen los ingredientes que necesita para los pedidos pendientes.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(padding),
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Para los pedidos pendientes", style = MaterialTheme.typography.titleMedium)
                            r.batches.forEach { b ->
                                Text(
                                    "${b.productName}: ${b.batches} tanda(s) · piden ${b.unitsOrdered}, salen ${b.unitsMade}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            Text(
                                "Costo estimado: ${colones(r.estimatedCost)}",
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
                items(r.ingredients, key = { it.ingredientName }) { item ->
                    val done = item.ingredientName in bought
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = done,
                            onCheckedChange = { if (it) bought += item.ingredientName else bought -= item.ingredientName },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.ingredientName,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (done) TextDecoration.LineThrough else null,
                            )
                            Text(
                                "≈ ${colones(item.estimatedCost)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            "${quantity(item.quantity)} ${item.unit.label}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
