package com.tallypot.app.ui.orders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallypot.app.data.local.entity.PaymentMethod
import com.tallypot.app.data.repository.OrderSummary
import com.tallypot.app.domain.orders.WhatsAppReminder
import com.tallypot.app.ui.common.EmptyState
import com.tallypot.app.ui.common.colones
import com.tallypot.app.ui.common.friendlyDate
import com.tallypot.app.ui.common.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    onNewOrder: () -> Unit,
    onOpenShoppingList: () -> Unit,
    onOpenSummary: () -> Unit,
    viewModel: OrdersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Se guarda el id para que el diálogo muestre siempre la versión más reciente del pedido.
    var selectedId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pedidos") },
                actions = {
                    IconButton(onClick = onOpenShoppingList) {
                        Icon(Icons.Outlined.ShoppingCart, contentDescription = "Lista de compras")
                    }
                    IconButton(onClick = onOpenSummary) {
                        Icon(Icons.Outlined.Insights, contentDescription = "Resumen de ventas")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewOrder,
                modifier = Modifier.semantics { contentDescription = "Nuevo pedido" },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo pedido") },
            )
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        if (!state.hasAnyOrder) {
            EmptyState(
                title = "Sin pedidos todavía",
                message = "Anote aquí lo que le piden sus clientes y lleve el control de quién ya pagó.",
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(padding),
        ) {
            item { SummaryCard(state) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrderFilter.entries.forEach { f ->
                        FilterChip(
                            selected = state.filter == f,
                            onClick = { viewModel.setFilter(f) },
                            label = { Text(f.label) },
                        )
                    }
                }
            }
            if (state.orders.isEmpty()) {
                item {
                    Text(
                        if (state.filter == OrderFilter.PENDING) "¡Nadie le debe! 🎉" else "No hay pedidos aquí.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(state.orders, key = { it.order.id }) { order ->
                OrderCard(order, onClick = { selectedId = order.order.id })
            }
        }
    }

    val selected = selectedId?.let { id -> state.orders.firstOrNull { it.order.id == id } }
    LaunchedEffect(selectedId, selected == null, state.loading) {
        // El pedido salió del filtro o se borró: se cierra el diálogo.
        if (selectedId != null && selected == null && !state.loading) selectedId = null
    }
    selected?.let { order ->
        OrderDialog(
            order = order,
            reminderLink = WhatsAppReminder.normalizePhone(order.customer.phone)?.let { phone ->
                WhatsAppReminder.link(
                    phone,
                    WhatsAppReminder.message(
                        customerName = order.customer.name,
                        items = order.details.items.map { WhatsAppReminder.Item(it.quantity, it.productName) },
                        total = order.totals.total,
                        sinpePhone = state.sinpePhone,
                    ),
                )
            },
            onDismiss = { selectedId = null },
            onMarkPaid = { method ->
                viewModel.markPaid(order.order.id, method)
                selectedId = null
            },
            onMarkPending = {
                viewModel.markPending(order.order.id)
                selectedId = null
            },
            onDelete = {
                viewModel.delete(order.order.id)
                selectedId = null
            },
        )
    }
}

@Composable
private fun SummaryCard(state: OrdersUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Por cobrar", style = MaterialTheme.typography.labelLarge)
                Text(
                    colones(state.owed.total),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (state.owed.total > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text("${state.pendingCount} pedido(s)", style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("Este mes", style = MaterialTheme.typography.labelLarge)
                Text(colones(state.thisMonth.total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Ganancia ${colones(state.thisMonth.profit)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun OrderSummary.itemsText(): String =
    details.items.joinToString(", ") { "${it.quantity} ${it.productName}" }

@Composable
private fun OrderCard(order: OrderSummary, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(order.customer.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(colones(order.totals.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(order.itemsText(), style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    friendlyDate(order.order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (order.isPaid) {
                    Text(
                        "Pagado · ${order.order.paymentMethod?.label ?: ""}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text("Pendiente", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun OrderDialog(
    order: OrderSummary,
    /** Enlace de WhatsApp para cobrar; null si el cliente no tiene teléfono válido. */
    reminderLink: String?,
    onDismiss: () -> Unit,
    onMarkPaid: (PaymentMethod) -> Unit,
    onMarkPending: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("¿Eliminar este pedido?") },
            text = { Text("Se borra del historial y de las ventas del mes. No se puede deshacer.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(order.customer.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(friendlyDate(order.order.createdAt), color = MaterialTheme.colorScheme.onSurfaceVariant)
                order.details.items.forEach { item ->
                    Row {
                        Text("${item.quantity} × ${item.productName}", modifier = Modifier.weight(1f))
                        Text(colones(item.unitPrice * item.quantity))
                    }
                }
                HorizontalDivider()
                Row {
                    Text("Total", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(colones(order.totals.total), fontWeight = FontWeight.Bold)
                }
                Text("Ganancia: ${colones(order.totals.profit)}", style = MaterialTheme.typography.bodySmall)
                order.order.notes?.let { Text("Nota: $it", style = MaterialTheme.typography.bodySmall) }

                if (order.isPaid) {
                    Text(
                        "Pagado con ${order.order.paymentMethod?.label ?: "—"}" +
                            (order.order.paidAt?.let { " · ${friendlyDate(it)}" } ?: ""),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(onClick = onMarkPending) { Text("Marcar como pendiente") }
                } else {
                    val uriHandler = LocalUriHandler.current
                    if (reminderLink != null) {
                        Button(onClick = { uriHandler.openUri(reminderLink) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Cobrar por WhatsApp")
                        }
                    } else {
                        Text(
                            "Agregue el teléfono de ${order.customer.name} en Clientes para cobrarle por WhatsApp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("¿Cómo pagó?", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            AssistChip(onClick = { onMarkPaid(method) }, label = { Text(method.label) })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        dismissButton = {
            TextButton(onClick = { confirmDelete = true }) {
                Text("Eliminar", color = MaterialTheme.colorScheme.error)
            }
        },
    )
}
