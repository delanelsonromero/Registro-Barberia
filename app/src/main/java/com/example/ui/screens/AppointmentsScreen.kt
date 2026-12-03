package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.BarberServiceEntity
import com.example.data.model.ClientEntity
import com.example.domain.ArgentinaTimeUtils
import com.example.domain.SlotAvailability
import com.example.domain.WhatsAppMessageKind
import com.example.ui.components.BarberiaCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BarberiaPalette
import java.util.Calendar

private enum class DateScopeFilter(val label: String) {
    ALL("Todos"),
    TODAY("Hoy"),
    UPCOMING("Próximos"),
    PAST("Anteriores")
}

@Composable
fun AppointmentsScreen(
    appointments: List<AppointmentEntity>,
    clients: List<ClientEntity>,
    services: List<BarberServiceEntity>,
    onNewAppointment: () -> Unit,
    onEditAppointment: (AppointmentEntity) -> Unit,
    onConfirmAppointment: (AppointmentEntity) -> Unit,
    onFinishAppointment: (AppointmentEntity) -> Unit,
    onCancelAppointment: (AppointmentEntity) -> Unit,
    onOpenWhatsAppOptions: (AppointmentEntity) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<AppointmentStatus?>(null) }
    var dateScope by remember { mutableStateOf(DateScopeFilter.ALL) }
    var exactDateFilter by remember { mutableStateOf<String?>(null) }
    var appointmentToCancel by remember { mutableStateOf<AppointmentEntity?>(null) }

    val todayIso = remember { ArgentinaTimeUtils.todayIso() }

    val filtered = remember(appointments, searchQuery, statusFilter, dateScope, exactDateFilter, todayIso) {
        appointments.filter { appt ->
            val matchesQuery = searchQuery.isBlank() ||
                appt.clientNameSnapshot.contains(searchQuery, ignoreCase = true) ||
                appt.serviceNameSnapshot.contains(searchQuery, ignoreCase = true) ||
                appt.clientPhoneSnapshot.contains(searchQuery, ignoreCase = true)

            val matchesStatus = statusFilter == null || appt.status == statusFilter?.name

            val matchesDate = if (exactDateFilter != null) {
                appt.dateIso == exactDateFilter
            } else {
                when (dateScope) {
                    DateScopeFilter.ALL -> true
                    DateScopeFilter.TODAY -> appt.dateIso == todayIso
                    DateScopeFilter.UPCOMING -> appt.dateIso >= todayIso && appt.status != AppointmentStatus.CANCELADO.name
                    DateScopeFilter.PAST -> appt.dateIso < todayIso || appt.status == AppointmentStatus.FINALIZADO.name
                }
            }
            matchesQuery && matchesStatus && matchesDate
        }.sortedWith(compareByDescending<AppointmentEntity> { it.dateIso }.thenBy { it.startMinuteOfDay })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg)
    ) {
        // Header + Search + Filters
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
                    text = "Gestión de Turnos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BarberiaPalette.PureWhite
                )
                Button(
                    onClick = onNewAppointment,
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                    modifier = Modifier.testTag("appointments_new_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nuevo Turno")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar por cliente, teléfono o servicio...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BarberiaPalette.CrimsonPrimary,
                    unfocusedBorderColor = BarberiaPalette.BorderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appointments_search_input")
            )

            // Date Scope Chips + Specific Date Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateScopeFilter.entries.forEach { scope ->
                    FilterChip(
                        selected = exactDateFilter == null && dateScope == scope,
                        onClick = {
                            exactDateFilter = null
                            dateScope = scope
                        },
                        label = { Text(scope.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BarberiaPalette.CrimsonPrimary,
                            selectedLabelColor = BarberiaPalette.PureWhite
                        )
                    )
                }
                FilterChip(
                    selected = exactDateFilter != null,
                    onClick = {
                        if (exactDateFilter != null) {
                            exactDateFilter = null
                        } else {
                            val cal = ArgentinaTimeUtils.calendarNow()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = ArgentinaTimeUtils.calendarNow().apply {
                                        set(Calendar.YEAR, y)
                                        set(Calendar.MONTH, m)
                                        set(Calendar.DAY_OF_MONTH, d)
                                    }
                                    exactDateFilter = ArgentinaTimeUtils.calendarToIso(picked)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            exactDateFilter?.let { ArgentinaTimeUtils.formatIsoToDisplay(it) } ?: "Fecha"
                        )
                    }
                )
            }

            // Status Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("Todos los estados") }
                )
                AppointmentStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            BoxEmptyWrapper(
                onReset = {
                    searchQuery = ""
                    statusFilter = null
                    dateScope = DateScopeFilter.ALL
                    exactDateFilter = null
                },
                onNewAppointment = onNewAppointment
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { appt ->
                    AppointmentDetailCard(
                        appointment = appt,
                        onEdit = { onEditAppointment(appt) },
                        onConfirm = { onConfirmAppointment(appt) },
                        onFinish = { onFinishAppointment(appt) },
                        onCancel = { appointmentToCancel = appt },
                        onWhatsApp = { onOpenWhatsAppOptions(appt) }
                    )
                }
            }
        }
    }

    appointmentToCancel?.let { target ->
        ConfirmationDialog(
            title = "Cancelar Turno",
            message = "¿Confirmás cancelar el turno de ${target.clientNameSnapshot} (${ArgentinaTimeUtils.formatIsoToDisplay(target.dateIso)} ${ArgentinaTimeUtils.formatMinutes(target.startMinuteOfDay)} hs)? El horario quedará liberado.",
            confirmLabel = "Confirmar Cancelación",
            onConfirm = {
                onCancelAppointment(target)
                appointmentToCancel = null
            },
            onDismiss = { appointmentToCancel = null }
        )
    }
}

@Composable
private fun BoxEmptyWrapper(
    onReset: () -> Unit,
    onNewAppointment: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EmptyStatePanel(
            icon = Icons.Filled.EventBusy,
            title = "Sin turnos con esos filtros",
            subtitle = "Probá limpiando los filtros o registrá un nuevo turno.",
            actionLabel = "Nuevo Turno",
            onAction = onNewAppointment
        )
        TextButton(
            onClick = onReset,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Restablecer filtros", color = BarberiaPalette.TextSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppointmentDetailCard(
    appointment: AppointmentEntity,
    onEdit: () -> Unit,
    onConfirm: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val status = AppointmentStatus.fromRaw(appointment.status)
    BarberiaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appointment.clientNameSnapshot,
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Text(
                    text = "${ArgentinaTimeUtils.formatIsoToDisplay(appointment.dateIso)} · ${ArgentinaTimeUtils.formatMinutes(appointment.startMinuteOfDay)} - ${ArgentinaTimeUtils.formatMinutes(appointment.endMinuteOfDay)} hs",
                    style = MaterialTheme.typography.bodySmall,
                    color = BarberiaPalette.TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${appointment.serviceNameSnapshot} (${appointment.serviceDurationMinutes} min · ${ArgentinaTimeUtils.formatArs(appointment.servicePriceArs)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BarberiaPalette.PureWhite
                )
                if (appointment.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Obs: ${appointment.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextMuted
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(status = status)
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onWhatsApp,
                border = BorderStroke(1.dp, BarberiaPalette.WhatsAppGreen),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.Filled.Chat,
                    contentDescription = null,
                    tint = BarberiaPalette.WhatsAppGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (status == AppointmentStatus.FINALIZADO && !appointment.isRated) {
                        "Enviar Calificación"
                    } else {
                        "WhatsApp"
                    },
                    color = BarberiaPalette.WhatsAppGreen,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            if (status == AppointmentStatus.PENDIENTE) {
                OutlinedButton(
                    onClick = onConfirm,
                    border = BorderStroke(1.dp, BarberiaPalette.StatusConfirmed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = BarberiaPalette.StatusConfirmed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Confirmar", color = BarberiaPalette.StatusConfirmed, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (status == AppointmentStatus.CONFIRMADO || status == AppointmentStatus.PENDIENTE) {
                OutlinedButton(
                    onClick = onFinish,
                    border = BorderStroke(1.dp, BarberiaPalette.StatusFinished),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.DoneAll,
                        contentDescription = null,
                        tint = BarberiaPalette.StatusFinished,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Finalizar", color = BarberiaPalette.StatusFinished, style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onEdit,
                border = BorderStroke(1.dp, BarberiaPalette.BorderSubtle),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = null,
                    tint = BarberiaPalette.PureWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Modificar", color = BarberiaPalette.PureWhite, style = MaterialTheme.typography.labelMedium)
            }

            if (status != AppointmentStatus.CANCELADO && status != AppointmentStatus.FINALIZADO) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, BarberiaPalette.StatusCancelled),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.Cancel,
                        contentDescription = null,
                        tint = BarberiaPalette.StatusCancelled,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Cancelar Turno", color = BarberiaPalette.StatusCancelled, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (status == AppointmentStatus.FINALIZADO && appointment.isRated) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BarberiaPalette.CharcoalElevated
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = BarberiaPalette.StarGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Calificado",
                            style = MaterialTheme.typography.labelSmall,
                            color = BarberiaPalette.StarGold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppointmentFormModal(
    editingAppointment: AppointmentEntity?,
    initialDateIso: String?,
    clients: List<ClientEntity>,
    services: List<BarberServiceEntity>,
    computeSlots: (dateIso: String, durationMin: Int, editingId: Long?) -> List<SlotAvailability>,
    onQuickCreateClient: (
        fullName: String,
        phone: String,
        whatsapp: String,
        notes: String,
        onCreated: (ClientEntity) -> Unit
    ) -> Unit,
    onSaveAppointment: (
        editingId: Long?,
        clientId: Long,
        serviceId: Long,
        dateIso: String,
        startMinute: Int,
        status: AppointmentStatus,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activeClients = remember(clients) { clients.filter { it.active } }
    val activeServices = remember(services) { services.filter { it.active } }

    var selectedClientId by remember {
        mutableLongStateOf(editingAppointment?.clientId ?: activeClients.firstOrNull()?.id ?: 0L)
    }
    var selectedServiceId by remember {
        mutableLongStateOf(editingAppointment?.serviceId ?: activeServices.firstOrNull()?.id ?: 0L)
    }
    var selectedDateIso by remember {
        mutableStateOf(
            editingAppointment?.dateIso
                ?: initialDateIso
                ?: ArgentinaTimeUtils.todayIso().let { today ->
                    if (ArgentinaTimeUtils.dayOfWeekIso(today) == 7) {
                        ArgentinaTimeUtils.addDaysIso(today, 1)
                    } else today
                }
        )
    }
    var selectedStartMinute by remember {
        mutableIntStateOf(editingAppointment?.startMinuteOfDay ?: -1)
    }
    var selectedStatus by remember {
        mutableStateOf(
            editingAppointment?.let { AppointmentStatus.fromRaw(it.status) }
                ?: AppointmentStatus.CONFIRMADO
        )
    }
    var notes by remember { mutableStateOf(editingAppointment?.notes ?: "") }
    var showInlineClientDialog by remember { mutableStateOf(false) }

    var clientMenuExpanded by remember { mutableStateOf(false) }
    var serviceMenuExpanded by remember { mutableStateOf(false) }

    val selectedClient = activeClients.firstOrNull { it.id == selectedClientId }
    val selectedService = activeServices.firstOrNull { it.id == selectedServiceId }
        ?: services.firstOrNull { it.id == selectedServiceId }

    val slots = remember(selectedDateIso, selectedService?.durationMinutes, editingAppointment?.id) {
        val dur = selectedService?.durationMinutes ?: 30
        computeSlots(selectedDateIso, dur, editingAppointment?.id)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BarberiaPalette.CharcoalSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingAppointment == null) "Nuevo Turno" else "Modificar Turno",
                style = MaterialTheme.typography.headlineSmall,
                color = BarberiaPalette.PureWhite
            )

            // Client Picker + Inline New Client button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = clientMenuExpanded,
                    onExpandedChange = { clientMenuExpanded = !clientMenuExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedClient?.fullName ?: "Seleccionar cliente",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Cliente") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("appointment_client_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = clientMenuExpanded,
                        onDismissRequest = { clientMenuExpanded = false },
                        containerColor = BarberiaPalette.CharcoalElevated
                    ) {
                        activeClients.forEach { client ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(client.fullName, color = BarberiaPalette.PureWhite)
                                        Text(client.phone, style = MaterialTheme.typography.labelSmall, color = BarberiaPalette.TextSecondary)
                                    }
                                },
                                onClick = {
                                    selectedClientId = client.id
                                    clientMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showInlineClientDialog = true },
                    border = BorderStroke(1.dp, BarberiaPalette.CrimsonPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("appointment_inline_new_client")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Nuevo cliente", tint = BarberiaPalette.CrimsonPrimary)
                }
            }

            // Service Picker
            ExposedDropdownMenuBox(
                expanded = serviceMenuExpanded,
                onExpandedChange = { serviceMenuExpanded = !serviceMenuExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedService?.let {
                        "${it.name} · ${it.durationMinutes} min · ${ArgentinaTimeUtils.formatArs(it.priceArs)}"
                    } ?: "Seleccionar servicio",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Servicio") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("appointment_service_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = serviceMenuExpanded,
                    onDismissRequest = { serviceMenuExpanded = false },
                    containerColor = BarberiaPalette.CharcoalElevated
                ) {
                    activeServices.forEach { svc ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${svc.name} · ${svc.durationMinutes} min · ${ArgentinaTimeUtils.formatArs(svc.priceArs)}",
                                    color = BarberiaPalette.PureWhite
                                )
                            },
                            onClick = {
                                selectedServiceId = svc.id
                                selectedStartMinute = -1
                                serviceMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Date Picker Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val cal = ArgentinaTimeUtils.parseIsoToCalendar(selectedDateIso)
                            ?: ArgentinaTimeUtils.calendarNow()
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = ArgentinaTimeUtils.calendarNow().apply {
                                    set(Calendar.YEAR, y)
                                    set(Calendar.MONTH, m)
                                    set(Calendar.DAY_OF_MONTH, d)
                                }
                                selectedDateIso = ArgentinaTimeUtils.calendarToIso(picked)
                                selectedStartMinute = -1
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    border = BorderStroke(1.dp, BarberiaPalette.BorderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("appointment_date_picker")
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${ArgentinaTimeUtils.formatIsoToShort(selectedDateIso)} (${ArgentinaTimeUtils.formatIsoToDisplay(selectedDateIso)})",
                        color = BarberiaPalette.PureWhite
                    )
                }
            }

            // Available Slots Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Horarios disponibles (hora argentina)",
                    style = MaterialTheme.typography.titleSmall,
                    color = BarberiaPalette.PureWhite
                )
                if (slots.isEmpty()) {
                    Text(
                        text = "No hay horarios disponibles para la fecha seleccionada (día cerrado o sin franjas).",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.StatusCancelled
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEach { slot ->
                            val isSelected = selectedStartMinute == slot.startMinute
                            val bg = when {
                                isSelected -> BarberiaPalette.CrimsonPrimary
                                slot.isAvailable -> BarberiaPalette.CharcoalElevated
                                else -> BarberiaPalette.ObsidianBg
                            }
                            val border = when {
                                isSelected -> BarberiaPalette.CrimsonPrimary
                                slot.isAvailable -> BarberiaPalette.BorderSubtle
                                else -> BarberiaPalette.BorderSubtle.copy(alpha = 0.4f)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .testTag("slot_${slot.startMinute}")
                                    .clickable(enabled = slot.isAvailable) {
                                        selectedStartMinute = slot.startMinute
                                    }
                            ) {
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isSelected -> BarberiaPalette.PureWhite
                                        slot.isAvailable -> BarberiaPalette.PureWhite
                                        else -> BarberiaPalette.TextMuted
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Status selection
            if (editingAppointment != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estado del turno", style = MaterialTheme.typography.titleSmall, color = BarberiaPalette.PureWhite)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppointmentStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(AppointmentStatus.CONFIRMADO, AppointmentStatus.PENDIENTE).forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Observaciones (opcional)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancelar", color = BarberiaPalette.TextSecondary)
                }
                Button(
                    onClick = {
                        if (selectedClientId > 0 && selectedServiceId > 0 && selectedStartMinute >= 0) {
                            onSaveAppointment(
                                editingAppointment?.id,
                                selectedClientId,
                                selectedServiceId,
                                selectedDateIso,
                                selectedStartMinute,
                                selectedStatus,
                                notes
                            )
                        }
                    },
                    enabled = selectedClientId > 0 && selectedServiceId > 0 && selectedStartMinute >= 0,
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("appointment_save_button")
                ) {
                    Text("Guardar Turno", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showInlineClientDialog) {
        QuickInlineClientDialog(
            onSave = { name, phone, wa, clientNotes ->
                onQuickCreateClient(name, phone, wa, clientNotes) { newClient ->
                    selectedClientId = newClient.id
                    showInlineClientDialog = false
                }
            },
            onDismiss = { showInlineClientDialog = false }
        )
    }
}

@Composable
private fun QuickInlineClientDialog(
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BarberiaPalette.CharcoalCard,
        title = { Text("Nuevo Cliente Rápido", color = BarberiaPalette.PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre y apellido") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp (opcional si es igual)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, whatsapp, notes) },
                enabled = name.trim().length >= 2 && phone.filter { it.isDigit() }.length >= 8,
                colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary)
            ) {
                Text("Crear y Seleccionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = BarberiaPalette.TextSecondary)
            }
        }
    )
}

@Composable
fun WhatsAppComposerModal(
    clients: List<ClientEntity>,
    initialAppointment: AppointmentEntity?,
    initialClient: ClientEntity?,
    shopName: String,
    buildTemplateMessage: (AppointmentEntity, WhatsAppMessageKind) -> String,
    onSend: (
        appointmentId: Long?,
        clientId: Long?,
        clientName: String,
        phone: String,
        kind: WhatsAppMessageKind,
        message: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val activeClients = remember(clients) { clients.filter { it.active } }
    var selectedClient by remember {
        mutableStateOf(
            initialClient
                ?: initialAppointment?.let { appt -> clients.firstOrNull { it.id == appt.clientId } }
                ?: activeClients.firstOrNull()
        )
    }
    var selectedKind by remember {
        mutableStateOf(
            when {
                initialAppointment?.status == AppointmentStatus.FINALIZADO.name -> WhatsAppMessageKind.RATING
                initialAppointment?.status == AppointmentStatus.CANCELADO.name -> WhatsAppMessageKind.CANCELLATION
                initialAppointment != null -> WhatsAppMessageKind.CONFIRMATION
                else -> WhatsAppMessageKind.MANUAL
            }
        )
    }
    var messageText by remember(selectedKind, selectedClient, initialAppointment) {
        mutableStateOf(
            if (initialAppointment != null && selectedKind != WhatsAppMessageKind.MANUAL) {
                buildTemplateMessage(initialAppointment, selectedKind)
            } else {
                val clientName = selectedClient?.fullName ?: "Cliente"
                "¡Hola, $clientName! Te escribimos de $shopName 💈"
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BarberiaPalette.CharcoalCard,
        title = {
            Text("Enviar WhatsApp", color = BarberiaPalette.PureWhite)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialAppointment == null && initialClient == null) {
                    Text(
                        text = "Seleccioná destinatario:",
                        style = MaterialTheme.typography.labelMedium,
                        color = BarberiaPalette.TextSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeClients.forEach { cl ->
                            FilterChip(
                                selected = selectedClient?.id == cl.id,
                                onClick = { selectedClient = cl },
                                label = { Text(cl.fullName) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Para: ${initialAppointment?.clientNameSnapshot ?: selectedClient?.fullName} (${initialAppointment?.clientWhatsappSnapshot ?: selectedClient?.whatsapp})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BarberiaPalette.PureWhite
                    )
                }

                if (initialAppointment != null) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            WhatsAppMessageKind.CONFIRMATION,
                            WhatsAppMessageKind.REMINDER,
                            WhatsAppMessageKind.CANCELLATION,
                            WhatsAppMessageKind.RATING,
                            WhatsAppMessageKind.MANUAL
                        ).forEach { kind ->
                            val enabled = kind != WhatsAppMessageKind.RATING || initialAppointment.ratingToken != null
                            if (enabled) {
                                FilterChip(
                                    selected = selectedKind == kind,
                                    onClick = { selectedKind = kind },
                                    label = { Text(kind.label) }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    label = { Text("Mensaje preparado") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val phone = initialAppointment?.clientWhatsappSnapshot
                        ?: selectedClient?.whatsapp
                        ?: selectedClient?.phone
                        ?: ""
                    val name = initialAppointment?.clientNameSnapshot
                        ?: selectedClient?.fullName
                        ?: "Cliente"
                    onSend(
                        initialAppointment?.id,
                        initialAppointment?.clientId ?: selectedClient?.id,
                        name,
                        phone,
                        selectedKind,
                        messageText
                    )
                },
                enabled = messageText.isNotBlank() && (initialAppointment != null || selectedClient != null),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BarberiaPalette.WhatsAppGreen,
                    contentColor = BarberiaPalette.ObsidianBg
                ),
                modifier = Modifier.testTag("whatsapp_open_app_button")
            ) {
                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Abrir WhatsApp", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = BarberiaPalette.TextSecondary)
            }
        }
    )
}
