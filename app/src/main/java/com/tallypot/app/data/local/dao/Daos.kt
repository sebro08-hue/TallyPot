package com.tallypot.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.tallypot.app.data.local.entity.CustomerEntity
import com.tallypot.app.data.local.entity.ExtraCostEntity
import com.tallypot.app.data.local.entity.IngredientEntity
import com.tallypot.app.data.local.entity.OrderEntity
import com.tallypot.app.data.local.entity.OrderItemEntity
import com.tallypot.app.data.local.entity.OrderWithDetails
import com.tallypot.app.data.local.entity.PaymentMethod
import com.tallypot.app.data.local.entity.PaymentStatus
import com.tallypot.app.data.local.entity.ProductEntity
import com.tallypot.app.data.local.entity.ProductIngredientEntity
import com.tallypot.app.data.local.entity.ProductWithDetails
import com.tallypot.app.data.local.entity.SettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Upsert
    suspend fun upsert(ingredient: IngredientEntity): Long

    @Delete
    suspend fun delete(ingredient: IngredientEntity)

    /** Cuántos productos usan este ingrediente (no se puede borrar si es > 0). */
    @Query("SELECT COUNT(DISTINCT product_id) FROM product_ingredients WHERE ingredient_id = :id")
    suspend fun usageCount(id: Long): Int
}

@Dao
interface ProductDao {
    @Transaction
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE")
    fun observeAllWithDetails(): Flow<List<ProductWithDetails>>

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getWithDetails(id: Long): ProductWithDetails?

    @Upsert
    suspend fun upsertProduct(product: ProductEntity): Long

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM product_ingredients WHERE product_id = :productId")
    suspend fun deleteRecipe(productId: Long)

    @Query("DELETE FROM extra_costs WHERE product_id = :productId")
    suspend fun deleteExtras(productId: Long)

    @Insert
    suspend fun insertRecipe(lines: List<ProductIngredientEntity>)

    @Insert
    suspend fun insertExtras(extras: List<ExtraCostEntity>)

    /** Guarda el producto con su receta y costos extra en una sola transacción (si algo falla, no se guarda nada). */
    @Transaction
    suspend fun saveProduct(
        product: ProductEntity,
        recipe: List<ProductIngredientEntity>,
        extras: List<ExtraCostEntity>,
    ): Long {
        // @Upsert devuelve -1 cuando actualiza una fila existente.
        val id = upsertProduct(product).let { if (it == -1L) product.id else it }
        deleteRecipe(id)
        deleteExtras(id)
        insertRecipe(recipe.map { it.copy(id = 0, productId = id) })
        insertExtras(extras.map { it.copy(id = 0, productId = id) })
        return id
    }
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<SettingsEntity?>

    @Upsert
    suspend fun upsert(settings: SettingsEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Upsert
    suspend fun upsert(customer: CustomerEntity): Long

    @Delete
    suspend fun delete(customer: CustomerEntity)

    /** Cuántos pedidos tiene (no se puede borrar un cliente con historial). */
    @Query("SELECT COUNT(*) FROM orders WHERE customer_id = :id")
    suspend fun orderCount(id: Long): Int
}

@Dao
interface OrderDao {
    @Transaction
    @Query("SELECT * FROM orders ORDER BY created_at DESC")
    fun observeAllWithDetails(): Flow<List<OrderWithDetails>>

    @Insert
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert
    suspend fun insertItems(items: List<OrderItemEntity>)

    @Transaction
    suspend fun createOrder(order: OrderEntity, items: List<OrderItemEntity>): Long {
        val id = insertOrder(order)
        insertItems(items.map { it.copy(id = 0, orderId = id) })
        return id
    }

    @Query("UPDATE orders SET payment_status = :status, payment_method = :method, paid_at = :paidAt WHERE id = :id")
    suspend fun updatePayment(id: Long, status: PaymentStatus, method: PaymentMethod?, paidAt: Long?)

    @Query("DELETE FROM orders WHERE id = :id")
    suspend fun deleteById(id: Long)
}
