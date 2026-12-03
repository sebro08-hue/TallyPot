package com.tallypot.app.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.local.entity.PaymentMethod
import com.tallypot.app.data.repository.OrderRepository
import com.tallypot.app.data.repository.OrderSummary
import com.tallypot.app.data.repository.SettingsRepository
import com.tallypot.app.domain.orders.OrderMath
import com.tallypot.app.domain.orders.OrderTotals
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class OrderFilter(val label: String) { PENDING("Por cobrar"), PAID("Pagados"), ALL("Todos") }

data class OrdersUiState(
    val loading: Boolean = true,
    val filter: OrderFilter = OrderFilter.PENDING,
    val orders: List<OrderSummary> = emptyList(),
    /** Total de pedidos sin pagar. */
    val owed: OrderTotals = OrderTotals(0, 0, 0),
    val pendingCount: Int = 0,
    /** Ventas del mes actual (pagadas y pendientes). */
    val thisMonth: OrderTotals = OrderTotals(0, 0, 0),
    val hasAnyOrder: Boolean = false,
    /** Número SINPE de la vendedora, para el mensaje de cobro. */
    val sinpePhone: String? = null,
)

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: OrderRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(OrderFilter.PENDING)

    val uiState: StateFlow<OrdersUiState> = combine(repository.orders, filter, settingsRepository.settings) { all, f, settings ->
        val pending = all.filterNot { it.isPaid }
        val monthStart = LocalDate.now().withDayOfMonth(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        OrdersUiState(
            loading = false,
            filter = f,
            orders = when (f) {
                OrderFilter.PENDING -> pending
                OrderFilter.PAID -> all.filter { it.isPaid }
                OrderFilter.ALL -> all
            },
            owed = OrderMath.combine(pending.map { it.totals }),
            pendingCount = pending.size,
            thisMonth = OrderMath.combine(all.filter { it.order.createdAt >= monthStart }.map { it.totals }),
            hasAnyOrder = all.isNotEmpty(),
            sinpePhone = settings.sinpePhone,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersUiState())

    fun setFilter(f: OrderFilter) {
        filter.value = f
    }

    fun markPaid(orderId: Long, method: PaymentMethod) {
        viewModelScope.launch { repository.markPaid(orderId, method) }
    }

    fun markPending(orderId: Long) {
        viewModelScope.launch { repository.markPending(orderId) }
    }

    fun delete(orderId: Long) {
        viewModelScope.launch { repository.delete(orderId) }
    }
}
