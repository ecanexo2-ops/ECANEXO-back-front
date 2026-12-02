package com.ecanexo.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun TariffsScreen(onError: (Throwable) -> Unit) {
    var tariffs by remember { mutableStateOf<Map<String, Tariff>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            loading = true
            try {
                tariffs = EcanexoApi.tariffs()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                onError(error)
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(Unit) { load() }

    if (loading && tariffs.isEmpty()) {
        LoadingState("Cargando tarifas…")
    } else if (tariffs.isEmpty()) {
        EmptyCard("No hay tarifas disponibles.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Precios vigentes por material", color = AppColors.secondaryText)
            }
            items(tariffs.toList(), key = { it.first }) { (_, tariff) ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            tariff.nombre.trim(),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PriceColumn("Compra / kg", tariff.precioCompra)
                            PriceColumn("Venta / kg", tariff.precioVenta)
                        }
                    }
                }
            }
            item {
                Text(
                    "Las tarifas son de solo consulta en el API actual.",
                    color = AppColors.secondaryText,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = ::load, modifier = Modifier.fillMaxWidth()) {
                    Text("Actualizar tarifas")
                }
            }
        }
    }
}

@Composable
private fun PriceColumn(label: String, amount: Double) {
    Column {
        Text(label, color = AppColors.secondaryText, style = MaterialTheme.typography.bodySmall)
        Text(formatCurrency(amount), fontWeight = FontWeight.SemiBold, color = AppColors.darkGreen)
    }
}
