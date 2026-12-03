package com.tallypot.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object ProductsRoute
@Serializable data object IngredientsRoute
@Serializable data object OrdersRoute

/** productId = 0 crea un producto nuevo. */
@Serializable data class ProductEditRoute(val productId: Long = 0)
