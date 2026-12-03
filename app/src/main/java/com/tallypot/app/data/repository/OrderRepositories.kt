package com.tallypot.app.data.repository

import com.tallypot.app.data.local.dao.CustomerDao
import com.tallypot.app.data.local.dao.OrderDao
import com.tallypot.app.data.local.entity.CustomerEntity
import com.tallypot.app.data.local.entity.OrderEntity
import com.tallypot.app.data.local.entity.OrderItemEntity
import com.tallypot.app.data.local.entity.OrderWithDetails
import com.tallypot.app.data.local.entity.PaymentMethod
import com.tallypot.app.data.local.entity.PaymentStatus
import com.tallypot.app.domain.orders.OrderLine
import com.tallypot.app.domain.orders.OrderMath
import com.tallypot.app.domain.orders.OrderTotals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

sealed interface CustomerDeleteResult {
    data object Deleted : CustomerDeleteResult
    data class HasOrders(val orderCount: Int) : CustomerDeleteResult
}

@Singleton
class CustomerRepository @Inject constructor(private val dao: CustomerDao) {
    val customers: Flow<List<CustomerEntity>> = dao.observeAll()

    suspend fun save(customer: CustomerEntity): Long {
        val clean = customer.copy(name = customer.name.trim(), phone = customer.phone?.trim()?.ifBlank { null })
        // @Upsert devuelve -1 cuando actualiza una fila existente.
        return dao.upsert(clean).let { if (it == -1L) customer.id else it }
    }

    suspend fun delete(customer: CustomerEntity): CustomerDeleteResult {
        val count = dao.orderCount(customer.id)
        if (count > 0) return CustomerDeleteResult.HasOrders(count)
        dao.delete(customer)
        return CustomerDeleteResult.Deleted
    }
}

/** Pedido con sus totales ya calculados. */
data class OrderSummary(
    val details: OrderWithDetails,
    val totals: OrderTotals,
) {
    val order get() = details.order
    val customer get() = details.customer
    val isPaid get() = order.paymentStatus == PaymentStatus.PAID
}

@Singleton
class OrderRepository @Inject constructor(private val dao: OrderDao) {

    val orders: Flow<List<OrderSummary>> = dao.observeAllWithDetails().map { list ->
        list.map { OrderSummary(it, totalsOf(it.items)) }
    }

    suspend fun create(order: OrderEntity, items: List<OrderItemEntity>): Long {
        require(items.isNotEmpty()) { "Un pedido necesita al menos un producto" }
        val paid = order.paymentStatus == PaymentStatus.PAID
        return dao.createOrder(order.copy(paidAt = if (paid) order.createdAt else null), items)
    }

    suspend fun markPaid(orderId: Long, method: PaymentMethod) =
        dao.updatePayment(orderId, PaymentStatus.PAID, method, System.currentTimeMillis())

    suspend fun markPending(orderId: Long) =
        dao.updatePayment(orderId, PaymentStatus.PENDING, null, null)

    suspend fun delete(orderId: Long) = dao.deleteById(orderId)

    companion object {
        fun totalsOf(items: List<OrderItemEntity>): OrderTotals =
            OrderMath.totals(items.map { OrderLine(it.quantity, it.unitPrice, it.unitCost) })
    }
}
