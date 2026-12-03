package com.tallypot.app.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.tallypot.app.data.local.dao.CustomerDao
import com.tallypot.app.data.local.dao.IngredientDao
import com.tallypot.app.data.local.dao.OrderDao
import com.tallypot.app.data.local.dao.ProductDao
import com.tallypot.app.data.local.dao.SettingsDao
import com.tallypot.app.data.local.entity.CustomerEntity
import com.tallypot.app.data.local.entity.ExtraCostEntity
import com.tallypot.app.data.local.entity.IngredientEntity
import com.tallypot.app.data.local.entity.OrderEntity
import com.tallypot.app.data.local.entity.OrderItemEntity
import com.tallypot.app.data.local.entity.ProductEntity
import com.tallypot.app.data.local.entity.ProductIngredientEntity
import com.tallypot.app.data.local.entity.SettingsEntity

@Database(
    entities = [
        IngredientEntity::class,
        ProductEntity::class,
        ProductIngredientEntity::class,
        ExtraCostEntity::class,
        SettingsEntity::class,
        CustomerEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [
        // v2: settings.sinpe_phone
        AutoMigration(from = 1, to = 2),
    ],
)
abstract class TallyPotDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun productDao(): ProductDao
    abstract fun settingsDao(): SettingsDao
    abstract fun customerDao(): CustomerDao
    abstract fun orderDao(): OrderDao

    companion object {
        const val NAME = "tallypot.db"
    }
}
