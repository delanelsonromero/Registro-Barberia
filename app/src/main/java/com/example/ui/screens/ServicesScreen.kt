package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BarberServiceEntity
import com.example.domain.ArgentinaTimeUtils
import com.example.ui.components.BarberiaCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.BarberiaPalette

@Composable
fun ServicesScreen(
    services: List<BarberServiceEntity>,
    onSaveService: (
        id: Long?,
        name: String,
        description: String,
        price: Double,
        durationMin: Int,
        active: Boolean
    ) -> Unit,
    onToggleActive: (BarberServiceEntity) -> Unit,
    onDeleteService: (BarberServiceEntity) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<BarberServiceEntity?>(null) }
    var serviceToDelete by remember { mutableStateOf<BarberServiceEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Servicios",
                style = MaterialTheme.typography.headlineMedium,
                color = BarberiaPalette.PureWhite
            )
            Button(
                onClick = {
                    editingService = null
                    showForm = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                modifier = Modifier.testTag("services_new_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Nuevo Servicio")
            }
        }

        if (services.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Filled.ContentCut,
                    title = "Sin servicios cargados",
                    subtitle = "Agregá tus servicios con duración y precio para habilitar turnos.",
                    actionLabel = "Agregar Servicio",
                    onAction = { showForm = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(services, key = { it.id }) { svc ->
                    BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = svc.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (svc.active) BarberiaPalette.PureWhite else BarberiaPalette.TextMuted
                                )
                                if (svc.description.isNotBlank()) {
                                    Text(
                                        text = svc.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BarberiaPalette.TextSecondary
                                    )
                                }
                                Text(
                                    text = "${ArgentinaTimeUtils.formatArs(svc.priceArs)} · ${svc.durationMinutes} min",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BarberiaPalette.CrimsonPrimary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = svc.active,
                                    onCheckedChange = { onToggleActive(svc) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = BarberiaPalette.PureWhite,
                                        checkedTrackColor = BarberiaPalette.StatusConfirmed
                                    )
                                )
                                IconButton(
                                    onClick = {
                                        editingService = svc
                                        showForm = true
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar servicio", tint = BarberiaPalette.PureWhite)
                                }
                                IconButton(
                                    onClick = { serviceToDelete = svc },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar servicio", tint = BarberiaPalette.StatusCancelled)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ServiceFormDialog(
            editingService = editingService,
            onSave = { name, desc, price, duration, active ->
                onSaveService(editingService?.id, name, desc, price, duration, active)
                showForm = false
            },
            onDismiss = { showForm = false }
        )
    }

    serviceToDelete?.let { target ->
        ConfirmationDialog(
            title = "Eliminar Servicio",
            message = "¿Confirmás eliminar el servicio \"${target.name}\"? Los turnos ya registrados conservarán el historial.",
            confirmLabel = "Eliminar",
            onConfirm = {
                onDeleteService(target)
                serviceToDelete = null
            },
            onDismiss = { serviceToDelete = null }
        )
    }
}

@Composable
private fun ServiceFormDialog(
    editingService: BarberServiceEntity?,
    onSave: (String, String, Double, Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(editingService?.name ?: "") }
    var description by remember { mutableStateOf(editingService?.description ?: "") }
    var priceText by remember { mutableStateOf(editingService?.priceArs?.toInt()?.toString() ?: "12000") }
    var durationText by remember { mutableStateOf(editingService?.durationMinutes?.toString() ?: "30") }
    var active by remember { mutableStateOf(editingService?.active ?: true) }

    val parsedPrice = priceText.toDoubleOrNull()
    val parsedDuration = durationText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BarberiaPalette.CharcoalCard,
        title = {
            Text(
                text = if (editingService == null) "Nuevo Servicio" else "Editar Servicio",
                color = BarberiaPalette.PureWhite
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del servicio *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                        label = { Text("Precio (ARS) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Duración (min) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Servicio activo", color = BarberiaPalette.PureWhite)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedPrice != null && parsedDuration != null) {
                        onSave(name, description, parsedPrice, parsedDuration, active)
                    }
                },
                enabled = name.isNotBlank() && parsedPrice != null && parsedDuration != null && parsedDuration in 5..360,
                colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = BarberiaPalette.TextSecondary)
            }
        }
    )
}
