package com.tallypot.app.ui.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallypot.app.domain.model.MeasureUnit
import com.tallypot.app.domain.pricing.PriceBreakdown
import com.tallypot.app.domain.pricing.PriceCalculator
import com.tallypot.app.ui.common.DropdownField
import com.tallypot.app.ui.common.NumberField
import com.tallypot.app.ui.common.colones
import com.tallypot.app.ui.common.parseColones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditScreen(
    onClose: () -> Unit,
    viewModel: ProductEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { if (it == ProductEditEvent.Closed) onClose() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isNew) "Nuevo producto" else "Editar producto") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (!state.isNew && !state.loading) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Eliminar producto")
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = viewModel::save,
                    enabled = state.canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(52.dp),
                ) { Text("Guardar", style = MaterialTheme.typography.titleMedium) }
            }
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            BasicsSection(state, viewModel)
            RecipeSection(state, viewModel)
            ExtrasSection(state, viewModel)
            PriceSection(state, viewModel)
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Eliminar ${state.form.name}?") },
            text = { Text("Se borra el producto y su receta. Los pedidos ya hechos se conservan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun BasicsSection(state: ProductEditUiState, vm: ProductEditViewModel) {
    val f = state.form
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = f.name,
            onValueChange = vm::setName,
            label = { Text("Nombre del producto") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(
                value = f.yieldUnits,
                onValueChange = vm::setYield,
                label = "¿Cuántas salen?",
                suffix = "unid.",
                modifier = Modifier.weight(1f),
            )
            NumberField(
                value = f.laborMinutes,
                onValueChange = vm::setLaborMinutes,
                label = "Tiempo de trabajo",
                suffix = "min",
                modifier = Modifier.weight(1f),
            )
        }
        if (state.hourlyRate == 0L && f.laborMinutes.isNotBlank()) {
            Hint("Para cobrar el tiempo, ponga el valor de la hora en Ajustes (⚙ en Productos).")
        }
    }
}

@Composable
private fun RecipeSection(state: ProductEditUiState, vm: ProductEditViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Receta (una tanda)")
        if (state.catalog.isEmpty()) {
            Hint("Primero agregue ingredientes en la pestaña Ingredientes.")
        }
        state.form.recipe.forEach { line ->
            val ingredient = state.catalog.firstOrNull { it.id == line.ingredientId }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DropdownField(
                            label = "Ingrediente",
                            selected = ingredient,
                            options = state.catalog,
                            optionLabel = { it.name },
                            onSelect = { vm.selectIngredient(line.key, it) },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { vm.removeRecipeLine(line.key) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Quitar ingrediente")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NumberField(
                            value = line.quantity,
                            onValueChange = { v -> vm.updateRecipeLine(line.key) { it.copy(quantity = v) } },
                            label = "Cantidad usada",
                            decimal = true,
                            modifier = Modifier.weight(1f),
                        )
                        DropdownField(
                            label = "Unidad",
                            selected = line.unit,
                            options = ingredient?.purchaseUnit?.compatibleUnits() ?: MeasureUnit.entries,
                            optionLabel = { it.label },
                            onSelect = { u -> vm.updateRecipeLine(line.key) { it.copy(unit = u) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    state.lineCosts[line.key]?.let {
                        Text("Costo: ${colones(it)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        TextButton(onClick = vm::addRecipeLine, enabled = state.catalog.isNotEmpty()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("Agregar ingrediente")
        }
    }
}

@Composable
private fun ExtrasSection(state: ProductEditUiState, vm: ProductEditViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Otros costos")
        Hint("Empaques, gas, electricidad… Déjelo en blanco si no aplica.")
        state.form.extras.forEach { extra ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = extra.name,
                            onValueChange = { v -> vm.updateExtra(extra.key) { it.copy(name = v) } },
                            label = { Text("Concepto") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { vm.removeExtra(extra.key) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Quitar costo")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NumberField(
                            value = extra.amount,
                            onValueChange = { v -> vm.updateExtra(extra.key) { it.copy(amount = v) } },
                            label = "Monto",
                            prefix = "₡",
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = extra.perUnit,
                            onClick = { vm.updateExtra(extra.key) { it.copy(perUnit = true) } },
                            label = { Text("c/u") },
                        )
                        FilterChip(
                            selected = !extra.perUnit,
                            onClick = { vm.updateExtra(extra.key) { it.copy(perUnit = false) } },
                            label = { Text("tanda") },
                        )
                    }
                }
            }
        }
        TextButton(onClick = vm::addExtra) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("Agregar costo")
        }
    }
}

@Composable
private fun PriceSection(state: ProductEditUiState, vm: ProductEditViewModel) {
    val f = state.form
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Precio")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberField(
                value = f.margin,
                onValueChange = vm::setMargin,
                label = "Ganancia",
                suffix = "%",
                modifier = Modifier.weight(1f),
            )
            listOf(30, PriceCalculator.DEFAULT_MARGIN_PERCENT, 50).forEach { m ->
                FilterChip(
                    selected = f.margin == m.toString(),
                    onClick = { vm.setMargin(m.toString()) },
                    label = { Text("$m %") },
                )
            }
        }

        val b = state.breakdown
        if (b == null) {
            Hint("Indique cuántas unidades salen y la ganancia para ver el precio.")
            return@Column
        }
        Breakdown(b)

        NumberField(
            value = f.salePrice,
            onValueChange = vm::setSalePrice,
            label = "Precio que voy a cobrar (opcional)",
            prefix = "₡",
            modifier = Modifier.fillMaxWidth(),
        )
        val chosen = parseColones(f.salePrice) ?: b.suggestedPrice
        val yieldUnits = f.yieldUnits.toInt()
        val profit = PriceCalculator.profitAt(chosen, b, yieldUnits)
        val color = if (profit.profitPerUnit < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        Text(
            "A ${colones(chosen)}: gana ${colones(profit.profitPerUnit)} c/u · " +
                "${colones(profit.profitPerBatch)} por tanda (${"%.0f".format(profit.realMarginPercent)} %)",
            color = color,
        )
    }
}

@Composable
private fun Breakdown(b: PriceBreakdown) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CostRow("Ingredientes", b.ingredientsCost)
            CostRow("Otros costos", b.extrasCost)
            if (b.laborCost > 0) CostRow("Mano de obra", b.laborCost)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            CostRow("Costo de la tanda", b.batchCost, bold = true)
            CostRow("Costo por unidad", b.unitCost, bold = true)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Precio sugerido", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    colones(b.suggestedPrice),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun CostRow(label: String, amount: Double, bold: Boolean = false) {
    val weight = if (bold) FontWeight.SemiBold else FontWeight.Normal
    Row {
        Text(label, fontWeight = weight, modifier = Modifier.weight(1f))
        Text(colones(amount), fontWeight = weight)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
