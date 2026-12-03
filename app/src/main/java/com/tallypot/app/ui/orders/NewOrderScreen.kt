package com.tallypot.app.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallypot.app.data.local.entity.CustomerEntity
import com.tallypot.app.data.local.entity.PaymentMethod
import com.tallypot.app.ui.common.DropdownField
import com.tallypot.app.ui.common.bottomBarInsets
import com.tallypot.app.ui.common.NumberField
import com.tallypot.app.ui.common.colones
import com.tallypot.app.ui.common.label
import com.tallypot.app.ui.customers.CustomerDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewOrderScreen(
    onClose: () -> Unit,
    viewModel: NewOrderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var creatingCustomer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.closed.collect { onClose() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo pedido") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().bottomBarInsets().padding(16.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Total", style = MaterialTheme.typography.labelLarge)
                        Text(
                            colones(state.totals.total),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Button(onClick = viewModel::save, enabled = state.canSave, modifier = Modifier.height(52.dp)) {
                        Text("Guardar pedido", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val f = state.form
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            // ----- Cliente -----
            SectionTitle("Cliente")
            Row(verticalAlignment = Alignment.CenterVertically) {
                DropdownField(
                    label = "¿Quién lo pide?",
                    selected = state.customers.firstOrNull { it.id == f.customerId },
                    options = state.customers,
                    optionLabel = { it.name },
                    onSelect = { viewModel.selectCustomer(it.id) },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { creatingCustomer = true }) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = "Nuevo cliente")
                }
            }

            // ----- Productos -----
            SectionTitle("Productos")
            if (state.products.isEmpty()) {
                Text(
                    "Primero cree sus productos en la pestaña Productos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            f.lines.forEach { line ->
                val product = state.products.firstOrNull { it.product.id == line.productId }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DropdownField(
                                label = "Producto",
                                selected = product,
                                options = state.products,
                                optionLabel = { "${it.product.name} · ${colones(it.price)}" },
                                onSelect = { viewModel.selectProduct(line.key, it.product.id) },
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.removeLine(line.key) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Quitar producto")
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(onClick = { viewModel.stepQuantity(line.key, -1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Uno menos")
                            }
                            NumberField(
                                value = line.quantity,
                                onValueChange = { viewModel.setQuantity(line.key, it) },
                                label = "Cantidad",
                                modifier = Modifier.width(110.dp),
                            )
                            FilledTonalIconButton(onClick = { viewModel.stepQuantity(line.key, 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Uno más")
                            }
                            val qty = line.quantity.toIntOrNull() ?: 0
                            Text(
                                product?.let { colones(it.price * qty) } ?: "",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            TextButton(onClick = viewModel::addLine, enabled = state.products.isNotEmpty()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Agregar otro producto")
            }

            // ----- Pago -----
            SectionTitle("Pago")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ya pagó", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = f.paidNow, onCheckedChange = viewModel::setPaidNow)
            }
            if (f.paidNow) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = f.method == method,
                            onClick = { viewModel.setMethod(method) },
                            label = { Text(method.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = f.notes,
                onValueChange = viewModel::setNotes,
                label = { Text("Nota (opcional)") },
                placeholder = { Text("Ej. entregar el sábado") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (creatingCustomer) {
        CustomerDialog(
            initial = CustomerEntity(name = ""),
            onDismiss = { creatingCustomer = false },
            onSave = {
                viewModel.createCustomer(it)
                creatingCustomer = false
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}
