package com.tallypot.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object ProductsRoute
@Serializable data object IngredientsRoute
@Serializable data object OrdersRoute
@Serializable data object CustomersRoute
@Serializable data object NewOrderRoute
@Serializable data object ShoppingListRoute
@Serializable data object SalesSummaryRoute

/** productId = 0 crea un producto nuevo. */
@Serializable data class ProductEditRoute(val productId: Long = 0)
