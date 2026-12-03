package com.tallypot.app.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.local.entity.CustomerEntity
import com.tallypot.app.data.repository.CustomerDeleteResult
import com.tallypot.app.data.repository.CustomerRepository
import com.tallypot.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerRow(
    val customer: CustomerEntity,
    val orderCount: Int,
    /** Lo que debe en pedidos pendientes. */
    val owed: Long,
)

@HiltViewModel
class CustomersViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    orderRepository: OrderRepository,
) : ViewModel() {

    val customers: StateFlow<List<CustomerRow>?> =
        combine(customerRepository.customers, orderRepository.orders) { customers, orders ->
            val byCustomer = orders.groupBy { it.customer.id }
            customers.map { c ->
                val own = byCustomer[c.id].orEmpty()
                CustomerRow(c, own.size, own.filterNot { it.isPaid }.sumOf { it.totals.total })
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun save(customer: CustomerEntity) {
        viewModelScope.launch { customerRepository.save(customer) }
    }

    fun delete(customer: CustomerEntity) {
        viewModelScope.launch {
            when (val r = customerRepository.delete(customer)) {
                CustomerDeleteResult.Deleted -> _messages.send("Se eliminó ${customer.name}")
                is CustomerDeleteResult.HasOrders -> _messages.send(
                    "No se puede eliminar: ${customer.name} tiene ${r.orderCount} pedido(s)",
                )
            }
        }
    }
}
