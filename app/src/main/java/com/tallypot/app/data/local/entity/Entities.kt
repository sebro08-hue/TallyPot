package com.tallypot.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.tallypot.app.domain.model.MeasureUnit

// El dinero siempre se guarda en colones enteros (Long) para evitar errores de redondeo.

/** Ingrediente del catálogo, tal como se compra. Si sube el precio, se cambia aquí una sola vez. */
@Entity(tableName = "ingredients")
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "purchase_quantity") val purchaseQuantity: Double,
    @ColumnInfo(name = "purchase_unit") val purchaseUnit: MeasureUnit,
    @ColumnInfo(name = "purchase_price") val purchasePrice: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Cuántas unidades para vender salen de una tanda. */
    @ColumnInfo(name = "yield_units") val yieldUnits: Int,
    @ColumnInfo(name = "margin_percent") val marginPercent: Int,
    /** Tiempo de trabajo por tanda. */
    @ColumnInfo(name = "labor_minutes") val laborMinutes: Int = 0,
    /** Precio que se eligió cobrar. Null = usar el sugerido. */
    @ColumnInfo(name = "sale_price") val salePrice: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Cantidad de un ingrediente del catálogo que usa la receta de un producto. */
@Entity(
    tableName = "product_ingredients",
    foreignKeys = [
        ForeignKey(ProductEntity::class, ["id"], ["product_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(IngredientEntity::class, ["id"], ["ingredient_id"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("product_id"), Index("ingredient_id")],
)
data class ProductIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "ingredient_id") val ingredientId: Long,
    @ColumnInfo(name = "quantity_used") val quantityUsed: Double,
    val unit: MeasureUnit,
)

/** Empaque, gas, electricidad u otro costo adicional de un producto. */
@Entity(
    tableName = "extra_costs",
    foreignKeys = [ForeignKey(ProductEntity::class, ["id"], ["product_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("product_id")],
)
data class ExtraCostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "product_id") val productId: Long,
    val name: String,
    val amount: Long,
    @ColumnInfo(name = "per_unit") val perUnit: Boolean,
)

/** Ajustes generales. Siempre hay una sola fila (id = 1). */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "default_margin_percent") val defaultMarginPercent: Int = 40,
    /** Cuánto vale una hora de trabajo, en colones. */
    @ColumnInfo(name = "hourly_rate") val hourlyRate: Long = 0,
    /** Número para recibir SINPE Móvil; se incluye en los recordatorios de cobro. (v2) */
    @ColumnInfo(name = "sinpe_phone") val sinpePhone: String? = null,
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String? = null,
)

enum class PaymentStatus { PENDING, PAID }

enum class PaymentMethod { SINPE, CASH, TRANSFER, OTHER }

@Entity(
    tableName = "orders",
    foreignKeys = [ForeignKey(CustomerEntity::class, ["id"], ["customer_id"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("customer_id"), Index("created_at")],
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "customer_id") val customerId: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "delivery_date") val deliveryDate: Long? = null,
    @ColumnInfo(name = "payment_status") val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    @ColumnInfo(name = "payment_method") val paymentMethod: PaymentMethod? = null,
    @ColumnInfo(name = "paid_at") val paidAt: Long? = null,
    val notes: String? = null,
)

/**
 * Línea de un pedido. Precio y costo se copian al momento de la venta,
 * así el historial no cambia si después sube un ingrediente.
 */
@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(OrderEntity::class, ["id"], ["order_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ProductEntity::class, ["id"], ["product_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("order_id"), Index("product_id")],
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "order_id") val orderId: Long,
    @ColumnInfo(name = "product_id") val productId: Long?,
    @ColumnInfo(name = "product_name") val productName: String,
    val quantity: Int,
    @ColumnInfo(name = "unit_price") val unitPrice: Long,
    @ColumnInfo(name = "unit_cost") val unitCost: Long,
)

// ---------- Relaciones para consultas ----------

data class RecipeLineWithIngredient(
    @Embedded val line: ProductIngredientEntity,
    @Relation(parentColumn = "ingredient_id", entityColumn = "id")
    val ingredient: IngredientEntity,
)

data class ProductWithDetails(
    @Embedded val product: ProductEntity,
    @Relation(entity = ProductIngredientEntity::class, parentColumn = "id", entityColumn = "product_id")
    val recipe: List<RecipeLineWithIngredient>,
    @Relation(parentColumn = "id", entityColumn = "product_id")
    val extras: List<ExtraCostEntity>,
)

data class OrderWithDetails(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "customer_id", entityColumn = "id")
    val customer: CustomerEntity,
    @Relation(parentColumn = "id", entityColumn = "order_id")
    val items: List<OrderItemEntity>,
)
