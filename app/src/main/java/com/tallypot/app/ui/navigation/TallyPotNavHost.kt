package com.tallypot.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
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
import com.tallypot.app.ui.ingredients.IngredientsScreen
import com.tallypot.app.ui.orders.OrdersScreen
import com.tallypot.app.ui.products.ProductEditScreen
import com.tallypot.app.ui.products.ProductsScreen
import kotlin.reflect.KClass

private data class TopLevelTab(val route: Any, val routeClass: KClass<*>, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TopLevelTab(ProductsRoute, ProductsRoute::class, "Productos", Icons.Outlined.RestaurantMenu),
    TopLevelTab(IngredientsRoute, IngredientsRoute::class, "Ingredientes", Icons.Outlined.Inventory2),
    TopLevelTab(OrdersRoute, OrdersRoute::class, "Pedidos", Icons.AutoMirrored.Outlined.ReceiptLong),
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
            startDestination = ProductsRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable<ProductsRoute> {
                ProductsScreen(onOpenProduct = { id -> navController.navigate(ProductEditRoute(id)) })
            }
            composable<IngredientsRoute> { IngredientsScreen() }
            composable<OrdersRoute> { OrdersScreen() }
            composable<ProductEditRoute> {
                ProductEditScreen(onClose = { navController.popBackStack() })
            }
        }
    }
}
