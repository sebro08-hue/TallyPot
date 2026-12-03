package com.tallypot.app.ui.products

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallypot.app.data.local.entity.SettingsEntity
import com.tallypot.app.ui.common.EmptyState
import com.tallypot.app.ui.common.NumberField
import com.tallypot.app.ui.common.colones
import com.tallypot.app.ui.common.parseColones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    onOpenProduct: (Long) -> Unit,
    viewModel: ProductsViewModel = hiltViewModel(),
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Productos") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Ajustes")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOpenProduct(0) },
                modifier = Modifier.semantics { contentDescription = "Nuevo producto" },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo producto") },
            )
        },
    ) { padding ->
        val list = products
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            list.isEmpty() -> EmptyState(
                title = "Sin productos todavía",
                message = "Cree su primer producto con su receta y la app le calcula el precio.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.padding(padding)) {
                items(list, key = { it.product.id }) { item ->
                    val unitProfit = item.price - item.breakdown.unitCost
                    ListItem(
                        headlineContent = { Text(item.product.name) },
                        supportingContent = {
                            Text(
                                "Costo ${colones(item.breakdown.unitCost)} c/u · " +
                                    "gana ${colones(unitProfit)} c/u · rinde ${item.product.yieldUnits}",
                            )
                        },
                        trailingContent = {
                            Text(
                                colones(item.price),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        modifier = Modifier.clickable { onOpenProduct(item.product.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            initial = settings,
            onDismiss = { showSettings = false },
            onSave = {
                viewModel.saveSettings(it)
                showSettings = false
            },
        )
    }
}

@Composable
private fun SettingsDialog(
    initial: SettingsEntity,
    onDismiss: () -> Unit,
    onSave: (SettingsEntity) -> Unit,
) {
    var margin by rememberSaveable { mutableStateOf(initial.defaultMarginPercent.toString()) }
    var rate by rememberSaveable { mutableStateOf(initial.hourlyRate.toString()) }
    var sinpe by rememberSaveable { mutableStateOf(initial.sinpePhone ?: "") }
    val parsedMargin = margin.toIntOrNull()
    val parsedRate = parseColones(rate)
    val valid = parsedMargin != null && parsedMargin in 0..95 && parsedRate != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    value = margin,
                    onValueChange = { margin = it },
                    label = "Ganancia para productos nuevos",
                    suffix = "%",
                    isError = parsedMargin == null || parsedMargin !in 0..95,
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = "Valor de una hora de trabajo",
                    prefix = "₡",
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "La hora de trabajo se suma al costo de cada producto según los minutos que tarda.",
                    style = MaterialTheme.typography.bodySmall,
                )
                NumberField(
                    value = sinpe,
                    onValueChange = { v -> sinpe = v.filter { it.isDigit() || it == '-' }.take(9) },
                    label = "Mi número de SINPE Móvil",
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Se incluye en los recordatorios de cobro por WhatsApp.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(
                    initial.copy(
                        defaultMarginPercent = parsedMargin!!,
                        hourlyRate = parsedRate!!,
                        sinpePhone = sinpe.filter { it.isDigit() }.ifBlank { null },
                    ),
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
