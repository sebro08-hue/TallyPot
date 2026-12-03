package com.tallypot.app.di

import android.content.Context
import androidx.room.Room
import com.tallypot.app.data.local.TallyPotDatabase
import com.tallypot.app.data.local.dao.CustomerDao
import com.tallypot.app.data.local.dao.IngredientDao
import com.tallypot.app.data.local.dao.OrderDao
import com.tallypot.app.data.local.dao.ProductDao
import com.tallypot.app.data.local.dao.SettingsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TallyPotDatabase =
        Room.databaseBuilder(context, TallyPotDatabase::class.java, TallyPotDatabase.NAME).build()

    @Provides fun ingredientDao(db: TallyPotDatabase): IngredientDao = db.ingredientDao()
    @Provides fun productDao(db: TallyPotDatabase): ProductDao = db.productDao()
    @Provides fun settingsDao(db: TallyPotDatabase): SettingsDao = db.settingsDao()
    @Provides fun customerDao(db: TallyPotDatabase): CustomerDao = db.customerDao()
    @Provides fun orderDao(db: TallyPotDatabase): OrderDao = db.orderDao()
}
