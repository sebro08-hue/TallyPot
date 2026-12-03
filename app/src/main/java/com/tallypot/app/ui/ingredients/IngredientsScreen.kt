package com.tallypot.app.ui.ingredients

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallypot.app.data.local.entity.IngredientEntity
import com.tallypot.app.domain.model.MeasureUnit
import com.tallypot.app.ui.common.DropdownField
import com.tallypot.app.ui.common.EmptyState
import com.tallypot.app.ui.common.NumberField
import com.tallypot.app.ui.common.colones
import com.tallypot.app.ui.common.parseColones
import com.tallypot.app.ui.common.parseDecimal
import com.tallypot.app.ui.common.quantity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientsScreen(viewModel: IngredientsViewModel = hiltViewModel()) {
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    // null = cerrado; id 0 = nuevo
    var editing by remember { mutableStateOf<IngredientEntity?>(null) }
    var toDelete by remember { mutableStateOf<IngredientEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Ingredientes") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = NEW_INGREDIENT },
                modifier = Modifier.semantics { contentDescription = "Agregar ingrediente" },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Agregar") },
            )
        },
    ) { padding ->
        val list = ingredients
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            list.isEmpty() -> EmptyState(
                title = "Sin ingredientes todavía",
                message = "Agregue lo que compra (harina, pollo, aceite…) con su precio. " +
                    "Después lo usa en las recetas de sus productos.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.padding(padding)) {
                items(list, key = { it.id }) { ingredient ->
                    ListItem(
                        headlineContent = { Text(ingredient.name) },
                        supportingContent = {
                            Text(
                                "${quantity(ingredient.purchaseQuantity)} ${ingredient.purchaseUnit.label} " +
                                    "a ${colones(ingredient.purchasePrice)}",
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { toDelete = ingredient }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Eliminar ${ingredient.name}")
                            }
                        },
                        modifier = Modifier.clickable { editing = ingredient },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    editing?.let { current ->
        IngredientDialog(
            initial = current,
            onDismiss = { editing = null },
            onSave = {
                viewModel.save(it)
                editing = null
            },
        )
    }

    toDelete?.let { ingredient ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("¿Eliminar ${ingredient.name}?") },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(ingredient)
                    toDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
}

private val NEW_INGREDIENT = IngredientEntity(
    name = "",
    purchaseQuantity = 1.0,
    purchaseUnit = MeasureUnit.KILOGRAM,
    purchasePrice = 0,
)

@Composable
private fun IngredientDialog(
    initial: IngredientEntity,
    onDismiss: () -> Unit,
    onSave: (IngredientEntity) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var qty by rememberSaveable { mutableStateOf(quantity(initial.purchaseQuantity)) }
    var unit by rememberSaveable { mutableStateOf(initial.purchaseUnit) }
    var price by rememberSaveable {
        mutableStateOf(if (initial.purchasePrice > 0) initial.purchasePrice.toString() else "")
    }

    val parsedQty = parseDecimal(qty)
    val parsedPrice = parseColones(price)
    val valid = name.isNotBlank() && parsedQty != null && parsedQty > 0 && parsedPrice != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nuevo ingrediente" else "Editar ingrediente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("¿Cuánto compra y a qué precio?")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = "Cantidad",
                        decimal = true,
                        modifier = Modifier.weight(1f),
                    )
                    DropdownField(
                        label = "Unidad",
                        selected = unit,
                        // Si ya existe, solo se permiten unidades compatibles para no romper las recetas que lo usan.
                        options = if (initial.id == 0L) MeasureUnit.entries else initial.purchaseUnit.compatibleUnits(),
                        optionLabel = { it.label },
                        onSelect = { unit = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                NumberField(
                    value = price,
                    onValueChange = { price = it },
                    label = "Precio pagado",
                    prefix = "₡",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            purchaseQuantity = parsedQty!!,
                            purchaseUnit = unit,
                            purchasePrice = parsedPrice!!,
                        ),
                    )
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
