package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.ClientEntity
import com.example.data.repository.ClientDeleteCheck
import com.example.domain.ArgentinaTimeUtils
import com.example.ui.components.BarberiaCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BarberiaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsScreen(
    clients: List<ClientEntity>,
    appointments: List<AppointmentEntity>,
    onNewClient: () -> Unit,
    onEditClient: (ClientEntity) -> Unit,
    onWhatsAppClient: (ClientEntity) -> Unit,
    onCheckDeleteImpact: (Long, (ClientDeleteCheck) -> Unit) -> Unit,
    onDeactivateClient: (ClientEntity) -> Unit,
    onReactivateClient: (ClientEntity) -> Unit,
    onDeleteClientPermanently: (ClientEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showInactive by remember { mutableStateOf(false) }
    var selectedClient by remember { mutableStateOf<ClientEntity?>(null) }
    var pendingDeleteDialog by remember { mutableStateOf<Pair<ClientEntity, ClientDeleteCheck>?>(null) }

    val appointmentsByClient = remember(appointments) {
        appointments.groupBy { it.clientId }
    }

    val filtered = remember(clients, query, showInactive) {
        clients.filter { client ->
            val matchesActive = showInactive || client.active
            val matchesQuery = query.isBlank() ||
                client.fullName.contains(query, ignoreCase = true) ||
                client.phone.contains(query, ignoreCase = true) ||
                client.whatsapp.contains(query, ignoreCase = true)
            matchesActive && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Clientes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BarberiaPalette.PureWhite
                )
                Button(
                    onClick = onNewClient,
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                    modifier = Modifier.testTag("clients_new_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo Cliente")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar por nombre o teléfono...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clients_search_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showInactive,
                    onClick = { showInactive = false },
                    label = { Text("Solo activos (${clients.count { it.active }})") }
                )
                FilterChip(
                    selected = showInactive,
                    onClick = { showInactive = true },
                    label = { Text("Todos (${clients.size})") }
                )
            }
        }

        if (filtered.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Filled.PersonAdd,
                    title = "No se encontraron clientes",
                    subtitle = "Agregá un cliente nuevo o ajustá tu búsqueda.",
                    actionLabel = "Nuevo Cliente",
                    onAction = onNewClient
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { client ->
                    val clientAppts = appointmentsByClient[client.id].orEmpty()
                    val visits = clientAppts.count { it.status != AppointmentStatus.CANCELADO.name }
                    BarberiaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { selectedClient = client }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = client.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BarberiaPalette.PureWhite
                                    )
                                    if (!client.active) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = BarberiaPalette.CharcoalElevated
                                        ) {
                                            Text(
                                                text = "Inactivo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BarberiaPalette.TextMuted,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Tel: ${client.phone} · $visits visitas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BarberiaPalette.TextSecondary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onWhatsAppClient(client) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Chat,
                                        contentDescription = "Enviar WhatsApp",
                                        tint = BarberiaPalette.WhatsAppGreen
                                    )
                                }
                                IconButton(
                                    onClick = { onEditClient(client) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Editar cliente",
                                        tint = BarberiaPalette.PureWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedClient?.let { client ->
        val history = appointmentsByClient[client.id].orEmpty()
            .sortedWith(compareByDescending<AppointmentEntity> { it.dateIso }.thenByDescending { it.startMinuteOfDay })
        val visits = history.count { it.status != AppointmentStatus.CANCELADO.name }

        ModalBottomSheet(
            onDismissRequest = { selectedClient = null },
            containerColor = BarberiaPalette.CharcoalSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = client.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = BarberiaPalette.PureWhite
                )
                Text(
                    text = "Teléfono: ${client.phone} · WhatsApp: ${client.whatsapp}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BarberiaPalette.TextSecondary
                )
                Text(
                    text = "Registrado: ${ArgentinaTimeUtils.formatMillisDate(client.registeredAtMillis)} · Visitas: $visits",
                    style = MaterialTheme.typography.bodySmall,
                    color = BarberiaPalette.TextSecondary
                )
                if (client.notes.isNotBlank()) {
                    Text(
                        text = "Observaciones: ${client.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BarberiaPalette.PureWhite
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            selectedClient = null
                            onWhatsAppClient(client)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BarberiaPalette.WhatsAppGreen,
                            contentColor = BarberiaPalette.ObsidianBg
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            selectedClient = null
                            onEditClient(client)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Editar")
                    }
                }

                if (!client.active) {
                    OutlinedButton(
                        onClick = {
                            onReactivateClient(client)
                            selectedClient = null
                        },
                        border = BorderStroke(1.dp, BarberiaPalette.StatusConfirmed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, tint = BarberiaPalette.StatusConfirmed)
                        Spacer(Modifier.width(6.dp))
                        Text("Reactivar Cliente", color = BarberiaPalette.StatusConfirmed)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            onCheckDeleteImpact(client.id) { check ->
                                selectedClient = null
                                pendingDeleteDialog = client to check
                            }
                        },
                        border = BorderStroke(1.dp, BarberiaPalette.StatusCancelled),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = BarberiaPalette.StatusCancelled)
                        Spacer(Modifier.width(6.dp))
                        Text("Eliminar Cliente", color = BarberiaPalette.StatusCancelled)
                    }
                }

                HorizontalDivider(color = BarberiaPalette.BorderSubtle)
                Text(
                    text = "Historial de Turnos (${history.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                if (history.isEmpty()) {
                    Text(
                        text = "Este cliente todavía no tiene turnos registrados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextSecondary
                    )
                } else {
                    history.take(12).forEach { appt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ArgentinaTimeUtils.formatIsoToDisplay(appt.dateIso)} · ${ArgentinaTimeUtils.formatMinutes(appt.startMinuteOfDay)} hs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BarberiaPalette.PureWhite
                                )
                                Text(
                                    text = appt.serviceNameSnapshot,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BarberiaPalette.TextSecondary
                                )
                            }
                            StatusBadge(status = AppointmentStatus.fromRaw(appt.status))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    pendingDeleteDialog?.let { (client, impact) ->
        when (impact) {
            ClientDeleteCheck.CanDeleteCleanly -> {
                ConfirmationDialog(
                    title = "Eliminar Cliente",
                    message = "¿Confirmás eliminar a ${client.fullName}? Esta acción no se puede deshacer.",
                    confirmLabel = "Eliminar",
                    onConfirm = {
                        onDeleteClientPermanently(client)
                        pendingDeleteDialog = null
                    },
                    onDismiss = { pendingDeleteDialog = null }
                )
            }
            is ClientDeleteCheck.HasHistory -> {
                ConfirmationDialog(
                    title = "Cliente con historial (${impact.appointmentCount} turnos)",
                    message = "${client.fullName} tiene ${impact.appointmentCount} turnos asociados. Te recomendamos desactivarlo para conservar su historial y reportes intactos, o podés eliminarlo definitivamente.",
                    confirmLabel = "Eliminar definitivamente",
                    secondaryActionLabel = "Desactivar y conservar historial",
                    onSecondaryAction = {
                        onDeactivateClient(client)
                        pendingDeleteDialog = null
                    },
                    onConfirm = {
                        onDeleteClientPermanently(client)
                        pendingDeleteDialog = null
                    },
                    onDismiss = { pendingDeleteDialog = null }
                )
            }
        }
    }
}

@Composable
fun ClientFormDialog(
    editingClient: ClientEntity?,
    onSave: (
        id: Long?,
        fullName: String,
        phone: String,
        whatsapp: String,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf(editingClient?.fullName ?: "") }
    var phone by remember { mutableStateOf(editingClient?.phone ?: "") }
    var whatsapp by remember { mutableStateOf(editingClient?.whatsapp ?: "") }
    var notes by remember { mutableStateOf(editingClient?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BarberiaPalette.CharcoalCard,
        title = {
            Text(
                text = if (editingClient == null) "Nuevo Cliente" else "Editar Cliente",
                color = BarberiaPalette.PureWhite
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nombre y apellido *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_form_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Número de teléfono *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_form_phone")
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp (si difiere del teléfono)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(editingClient?.id, fullName, phone, whatsapp, notes) },
                enabled = fullName.trim().length >= 2 && phone.filter { it.isDigit() }.length >= 8,
                colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                modifier = Modifier.testTag("client_form_save")
            ) {
                Text("Guardar Cliente")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = BarberiaPalette.TextSecondary)
            }
        }
    )
}
