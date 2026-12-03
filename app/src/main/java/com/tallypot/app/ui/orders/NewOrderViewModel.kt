package com.tallypot.app.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.local.entity.CustomerEntity
import com.tallypot.app.data.local.entity.OrderEntity
import com.tallypot.app.data.local.entity.OrderItemEntity
import com.tallypot.app.data.local.entity.PaymentMethod
import com.tallypot.app.data.local.entity.PaymentStatus
import com.tallypot.app.data.repository.CustomerRepository
import com.tallypot.app.data.repository.OrderRepository
import com.tallypot.app.data.repository.PricedProduct
import com.tallypot.app.data.repository.ProductRepository
import com.tallypot.app.domain.orders.OrderLine
import com.tallypot.app.domain.orders.OrderMath
import com.tallypot.app.domain.orders.OrderTotals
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
import kotlin.math.roundToLong

data class OrderLineForm(
    val key: Long,
    val productId: Long? = null,
    val quantity: String = "1",
)

data class NewOrderForm(
    val customerId: Long? = null,
    val lines: List<OrderLineForm> = emptyList(),
    val paidNow: Boolean = false,
    val method: PaymentMethod? = null,
    val notes: String = "",
)

data class NewOrderUiState(
    val loading: Boolean = true,
    val form: NewOrderForm = NewOrderForm(),
    val customers: List<CustomerEntity> = emptyList(),
    val products: List<PricedProduct> = emptyList(),
    val totals: OrderTotals = OrderTotals(0, 0, 0),
    val canSave: Boolean = false,
)

@HiltViewModel
class NewOrderViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    private val orderRepository: OrderRepository,
    productRepository: ProductRepository,
) : ViewModel() {

    private val keys = AtomicLong(1)
    private val form = MutableStateFlow(NewOrderForm(lines = listOf(OrderLineForm(keys.getAndIncrement()))))
    private var saving = false

    private val _closed = Channel<Unit>(Channel.BUFFERED)
    val closed = _closed.receiveAsFlow()

    val uiState: StateFlow<NewOrderUiState> =
        combine(form, customerRepository.customers, productRepository.products) { f, customers, products ->
            val byId = products.associateBy { it.product.id }
            val lines = f.lines.mapNotNull { it.toItem(byId) }
            NewOrderUiState(
                loading = false,
                form = f,
                customers = customers,
                products = products,
                totals = OrderMath.totals(lines.map { OrderLine(it.quantity, it.unitPrice, it.unitCost) }),
                canSave = f.customerId != null && customers.any { it.id == f.customerId } &&
                    f.lines.isNotEmpty() && lines.size == f.lines.size &&
                    (!f.paidNow || f.method != null),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewOrderUiState())

    fun selectCustomer(id: Long) = form.update { it.copy(customerId = id) }

    /** Crea el cliente desde el pedido y lo deja seleccionado. */
    fun createCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            val id = customerRepository.save(customer)
            selectCustomer(id)
        }
    }

    fun addLine() = form.update { it.copy(lines = it.lines + OrderLineForm(keys.getAndIncrement())) }
    fun removeLine(key: Long) = form.update { it.copy(lines = it.lines.filterNot { l -> l.key == key }) }
    fun selectProduct(key: Long, productId: Long) = updateLine(key) { it.copy(productId = productId) }
    fun setQuantity(key: Long, text: String) = updateLine(key) { it.copy(quantity = text.filter(Char::isDigit).take(4)) }
    fun stepQuantity(key: Long, delta: Int) = updateLine(key) { line ->
        val next = ((line.quantity.toIntOrNull() ?: 0) + delta).coerceAtLeast(1)
        line.copy(quantity = next.toString())
    }

    private fun updateLine(key: Long, change: (OrderLineForm) -> OrderLineForm) =
        form.update { it.copy(lines = it.lines.map { l -> if (l.key == key) change(l) else l }) }

    fun setPaidNow(paid: Boolean) = form.update { it.copy(paidNow = paid, method = if (paid) it.method else null) }
    fun setMethod(method: PaymentMethod) = form.update { it.copy(method = method) }
    fun setNotes(text: String) = form.update { it.copy(notes = text) }

    fun save() {
        val state = uiState.value
        if (!state.canSave || saving) return
        saving = true
        val f = state.form
        val byId = state.products.associateBy { it.product.id }
        viewModelScope.launch {
            orderRepository.create(
                order = OrderEntity(
                    customerId = f.customerId!!,
                    paymentStatus = if (f.paidNow) PaymentStatus.PAID else PaymentStatus.PENDING,
                    paymentMethod = if (f.paidNow) f.method else null,
                    notes = f.notes.trim().ifBlank { null },
                ),
                items = f.lines.map { it.toItem(byId)!! },
            )
            _closed.send(Unit)
        }
    }

    /** Copia nombre, precio y costo actuales del producto al pedido. */
    private fun OrderLineForm.toItem(products: Map<Long, PricedProduct>): OrderItemEntity? {
        val p = productId?.let(products::get) ?: return null
        val qty = quantity.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return OrderItemEntity(
            orderId = 0,
            productId = p.product.id,
            productName = p.product.name,
            quantity = qty,
            unitPrice = p.price,
            unitCost = p.breakdown.unitCost.roundToLong(),
        )
    }
}
