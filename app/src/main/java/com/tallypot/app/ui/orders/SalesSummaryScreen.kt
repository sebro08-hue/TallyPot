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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.repository.OrderRepository
import com.tallypot.app.domain.orders.SalesSummary
import com.tallypot.app.ui.common.EmptyState
import com.tallypot.app.ui.common.colones
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SalesSummaryViewModel @Inject constructor(orderRepository: OrderRepository) : ViewModel() {
    val months: StateFlow<List<SalesSummary.Month>?> = orderRepository.orders.map { orders ->
        SalesSummary.byMonth(
            orders.map { o ->
                SalesSummary.Sale(
                    createdAt = o.order.createdAt,
                    paid = o.isPaid,
                    items = o.details.items.map { SalesSummary.SoldItem(it.productName, it.quantity, it.unitPrice, it.unitCost) },
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private val spanishCR = Locale.forLanguageTag("es-CR")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesSummaryScreen(
    onClose: () -> Unit,
    viewModel: SalesSummaryViewModel = hiltViewModel(),
) {
    val months by viewModel.months.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen de ventas") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        val list = months
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> EmptyState(
                title = "Todavía no hay ventas",
                message = "Cuando anote pedidos, aquí verá cuánto vende y gana cada mes.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(padding),
            ) {
                items(list, key = { it.month.toString() }) { MonthCard(it) }
            }
        }
    }
}

@Composable
private fun MonthCard(m: SalesSummary.Month) {
    val title = m.month.month.getDisplayName(TextStyle.FULL_STANDALONE, spanishCR)
        .replaceFirstChar { it.titlecase(spanishCR) } + " ${m.month.year}"
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Row {
                Stat("Vendido", colones(m.total), Modifier.weight(1f))
                Stat("Ganancia", colones(m.profit), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                Stat("Pedidos", m.orders.toString(), Modifier.weight(0.7f))
            }
            if (m.pending > 0) {
                Text(
                    "Falta cobrar ${colones(m.pending)}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (m.topProducts.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Lo que más se vendió", style = MaterialTheme.typography.labelLarge)
                m.topProducts.forEach { p ->
                    Row {
                        Text("${p.units} ${p.name}", modifier = Modifier.weight(1f))
                        Text(colones(p.total))
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
