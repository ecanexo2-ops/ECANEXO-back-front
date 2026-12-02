package com.ecanexo.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun UsersScreen(onError: (Throwable) -> Unit) {
    var users by remember { mutableStateOf<List<UserRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<UserRecord?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            loading = true
            try {
                users = EcanexoApi.users()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                onError(error)
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(Unit) { load() }

    Column(Modifier.fillMaxSize()) {
        Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
            Text("＋  Crear usuario")
        }
        Spacer(Modifier.height(10.dp))
        if (loading && users.isEmpty()) {
            LoadingState("Cargando usuarios…")
        } else if (users.isEmpty()) {
            EmptyCard("No hay usuarios registrados.")
        } else {
            Text("Usuarios registrados (${users.size})", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(users, key = { it.id }) { user ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(user.usuario, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${user.rol} · ${user.estado}",
                                    color = AppColors.secondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = { deleteTarget = user }) {
                                Text("Eliminar", color = Color(0xFFB3261E))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateUserDialog(
            onDismiss = { showCreate = false },
            onCreate = { username, password, confirm, role ->
                scope.launch {
                    try {
                        EcanexoApi.createUser(username, password, confirm, role)
                        showCreate = false
                        load()
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        onError(error)
                    }
                }
            }
        )
    }
    deleteTarget?.let { user ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar usuario") },
            text = { Text("¿Deseas eliminar a ${user.usuario}? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            EcanexoApi.deleteUser(user.id)
                            deleteTarget = null
                            load()
                        } catch (error: Exception) {
                            deleteTarget = null
                            if (error is CancellationException) throw error
                            onError(error)
                        }
                    }
                }) {
                    Text("Eliminar", color = Color(0xFFB3261E))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CreateUserDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Caja") }
    var roleMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear usuario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { value ->
                        username = value.filter { char ->
                            char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9' ||
                                char == '.' || char == '_'
                        }
                    },
                    label = { Text("Usuario") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña (mínimo 6)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Confirmar contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                    singleLine = true
                )
                Box {
                    OutlinedButton(onClick = { roleMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Rol: $role")
                    }
                    DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }) {
                        listOf("Caja", "Planillero", "Admin").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    role = option
                                    roleMenu = false
                                }
                            )
                        }
                    }
                }
                error?.let {
                    Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    username.isBlank() || password.isBlank() ->
                        error = "Usuario y contraseña son obligatorios."
                    password.length < 6 ->
                        error = "La contraseña debe tener al menos 6 caracteres."
                    password != confirmation ->
                        error = "Las contraseñas no coinciden."
                    else -> onCreate(username, password, confirmation, role)
                }
            }) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
