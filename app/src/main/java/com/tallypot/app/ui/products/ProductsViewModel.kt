package com.tallypot.app.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.local.entity.SettingsEntity
import com.tallypot.app.data.repository.PricedProduct
import com.tallypot.app.data.repository.ProductRepository
import com.tallypot.app.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductsViewModel @Inject constructor(
    productRepository: ProductRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val products: StateFlow<List<PricedProduct>?> = productRepository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<SettingsEntity> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsEntity())

    fun saveSettings(settings: SettingsEntity) {
        viewModelScope.launch { settingsRepository.save(settings) }
    }
}
