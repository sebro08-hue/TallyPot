package com.tallypot.app.ui.orders

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tallypot.app.ui.common.EmptyState

/** Fase 2: clientes y pedidos. La base de datos ya está lista; falta la interfaz. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text("Pedidos") }) }) { padding ->
        EmptyState(
            title = "Próximamente",
            message = "Aquí va a poder anotar los pedidos de sus clientes y quién ya pagó.",
            modifier = Modifier.padding(padding),
        )
    }
}
