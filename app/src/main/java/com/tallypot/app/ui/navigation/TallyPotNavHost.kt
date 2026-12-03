package com.tallypot.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tallypot.app.ui.customers.CustomersScreen
import com.tallypot.app.ui.ingredients.IngredientsScreen
import com.tallypot.app.ui.orders.NewOrderScreen
import com.tallypot.app.ui.orders.OrdersScreen
import com.tallypot.app.ui.orders.SalesSummaryScreen
import com.tallypot.app.ui.orders.ShoppingListScreen
import com.tallypot.app.ui.products.ProductEditScreen
import com.tallypot.app.ui.products.ProductsScreen
import kotlin.reflect.KClass

private data class TopLevelTab(val route: Any, val routeClass: KClass<*>, val label: String, val icon: ImageVector)

// Pedidos va primero: es lo que más se usa en el día a día.
private val tabs = listOf(
    TopLevelTab(OrdersRoute, OrdersRoute::class, "Pedidos", Icons.AutoMirrored.Outlined.ReceiptLong),
    TopLevelTab(CustomersRoute, CustomersRoute::class, "Clientes", Icons.Outlined.People),
    TopLevelTab(ProductsRoute, ProductsRoute::class, "Productos", Icons.Outlined.RestaurantMenu),
    TopLevelTab(IngredientsRoute, IngredientsRoute::class, "Ingredientes", Icons.Outlined.Inventory2),
)

@Composable
fun TallyPotNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = tabs.any { tab -> destination?.hasRoute(tab.routeClass) == true }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = OrdersRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable<ProductsRoute> {
                ProductsScreen(onOpenProduct = { id -> navController.navigate(ProductEditRoute(id)) })
            }
            composable<IngredientsRoute> { IngredientsScreen() }
            composable<OrdersRoute> {
                OrdersScreen(
                    onNewOrder = { navController.navigate(NewOrderRoute) },
                    onOpenShoppingList = { navController.navigate(ShoppingListRoute) },
                    onOpenSummary = { navController.navigate(SalesSummaryRoute) },
                )
            }
            composable<ShoppingListRoute> { ShoppingListScreen(onClose = { navController.popBackStack() }) }
            composable<SalesSummaryRoute> { SalesSummaryScreen(onClose = { navController.popBackStack() }) }
            composable<CustomersRoute> { CustomersScreen() }
            composable<NewOrderRoute> { NewOrderScreen(onClose = { navController.popBackStack() }) }
            composable<ProductEditRoute> {
                ProductEditScreen(onClose = { navController.popBackStack() })
            }
        }
    }
}
