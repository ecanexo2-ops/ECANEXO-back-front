package com.ecanexo.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun DashboardScreen(onError: (Throwable) -> Unit) {
    var dashboard by remember { mutableStateOf<Dashboard?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            loading = true
            try {
                dashboard = EcanexoApi.dashboard()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                onError(error)
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(Unit) { load() }

    if (loading && dashboard == null) {
        LoadingState("Cargando panel…")
        return
    }
    val data = dashboard ?: return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStatCard("Clientes registrados", data.clientesRegistrados.toString(), Modifier.weight(1f))
                DashboardStatCard("Recicladores activos", data.recicladoresActivos.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStatCard("Ventas del mes", formatCurrency(data.ventasMes), Modifier.weight(1f))
                DashboardStatCard("Inventario total", "${formatQuantity(data.inventarioTotalKg)} kg", Modifier.weight(1f))
            }
        }
        item { DashboardSectionTitle("Últimas solicitudes") }
        if (data.ultimasSolicitudes.isEmpty()) {
            item { EmptyCard("No hay solicitudes recientes.") }
        } else {
            items(data.ultimasSolicitudes) { request ->
                DashboardDataRow(request.cliente, request.material, request.estado)
            }
        }
        item { DashboardSectionTitle("Inventario actual") }
        if (data.inventario.isEmpty()) {
            item { EmptyCard("No hay materiales en inventario.") }
        } else {
            items(data.inventario) { inventoryItem ->
                DashboardDataRow(
                    inventoryItem.nombre,
                    "${formatQuantity(inventoryItem.stockKg)} kg",
                    "${formatCurrency(inventoryItem.precioKg)} / kg"
                )
            }
        }
        item {
            OutlinedButton(onClick = ::load, modifier = Modifier.fillMaxWidth()) {
                Text("Actualizar panel")
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun DashboardStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, color = AppColors.secondaryText, style = MaterialTheme.typography.bodySmall)
            Text(
                value,
                fontWeight = FontWeight.Bold,
                color = AppColors.darkGreen,
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

@Composable
private fun DashboardSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun DashboardDataRow(title: String, detail: String, status: String) {
    Card(colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, color = AppColors.secondaryText, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(10.dp))
            Text(status, color = AppColors.green, style = MaterialTheme.typography.labelMedium)
        }
    }
}
