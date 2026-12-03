package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.domain.ArgentinaTimeUtils
import com.example.ui.components.BarberiaCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColor
import com.example.ui.theme.BarberiaPalette
import java.util.Calendar

enum class CalendarViewMode(val label: String) {
    DAILY("Diaria"),
    WEEKLY("Semanal"),
    MONTHLY("Mensual")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    appointments: List<AppointmentEntity>,
    onNewAppointmentForDate: (String) -> Unit,
    onEditAppointment: (AppointmentEntity) -> Unit,
    onCancelAppointment: (AppointmentEntity) -> Unit,
    onFinishAppointment: (AppointmentEntity) -> Unit,
    onWhatsAppAppointment: (AppointmentEntity) -> Unit
) {
    var mode by remember { mutableStateOf(CalendarViewMode.DAILY) }
    var selectedDateIso by remember { mutableStateOf(ArgentinaTimeUtils.todayIso()) }
    var inspectedAppointment by remember { mutableStateOf<AppointmentEntity?>(null) }
    var cancelTarget by remember { mutableStateOf<AppointmentEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg)
    ) {
        // Header + Mode Switcher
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
                    text = "Calendario y Agenda",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BarberiaPalette.PureWhite
                )
                Button(
                    onClick = { onNewAppointmentForDate(selectedDateIso) },
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                    modifier = Modifier.testTag("calendar_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Agendar")
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CalendarViewMode.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = mode == item,
                        onClick = { mode = item },
                        shape = SegmentedButtonDefaults.itemShape(index, CalendarViewMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = BarberiaPalette.CrimsonPrimary,
                            activeContentColor = BarberiaPalette.PureWhite,
                            inactiveContainerColor = BarberiaPalette.CharcoalCard,
                            inactiveContentColor = BarberiaPalette.TextSecondary
                        )
                    ) {
                        Text(item.label)
                    }
                }
            }

            // Date Navigation Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        selectedDateIso = when (mode) {
                            CalendarViewMode.DAILY -> ArgentinaTimeUtils.addDaysIso(selectedDateIso, -1)
                            CalendarViewMode.WEEKLY -> ArgentinaTimeUtils.addDaysIso(selectedDateIso, -7)
                            CalendarViewMode.MONTHLY -> ArgentinaTimeUtils.addDaysIso(selectedDateIso, -30)
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Anterior", tint = BarberiaPalette.PureWhite)
                }

                Text(
                    text = when (mode) {
                        CalendarViewMode.DAILY -> ArgentinaTimeUtils.formatIsoToLongHeader(selectedDateIso)
                        CalendarViewMode.WEEKLY -> {
                            val (s, e) = ArgentinaTimeUtils.weekRangeIso(selectedDateIso)
                            "${ArgentinaTimeUtils.formatIsoToShort(s)} - ${ArgentinaTimeUtils.formatIsoToShort(e)}"
                        }
                        CalendarViewMode.MONTHLY -> {
                            val cal = ArgentinaTimeUtils.parseIsoToCalendar(selectedDateIso) ?: ArgentinaTimeUtils.calendarNow()
                            ArgentinaTimeUtils.monthYearTitle(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )

                IconButton(
                    onClick = {
                        selectedDateIso = when (mode) {
                            CalendarViewMode.DAILY -> ArgentinaTimeUtils.addDaysIso(selectedDateIso, 1)
                            CalendarViewMode.WEEKLY -> ArgentinaTimeUtils.addDaysIso(selectedDateIso, 7)
                            CalendarViewMode.MONTHLY -> ArgentinaTimeUtils.addDaysIso(selectedDateIso, 30)
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Siguiente", tint = BarberiaPalette.PureWhite)
                }
            }
        }

        // Body per Mode
        when (mode) {
            CalendarViewMode.DAILY -> {
                val dayAppts = appointments
                    .filter { it.dateIso == selectedDateIso }
                    .sortedBy { it.startMinuteOfDay }
                if (dayAppts.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Filled.CalendarMonth,
                            title = "Sin turnos este día",
                            subtitle = "Tocá Agendar para reservar un horario en ${ArgentinaTimeUtils.formatIsoToDisplay(selectedDateIso)}.",
                            actionLabel = "Nuevo Turno",
                            onAction = { onNewAppointmentForDate(selectedDateIso) }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(dayAppts, key = { it.id }) { appt ->
                            CalendarSlotCard(appt = appt, onClick = { inspectedAppointment = appt })
                        }
                    }
                }
            }

            CalendarViewMode.WEEKLY -> {
                val weekDates = ArgentinaTimeUtils.weekDatesIso(selectedDateIso)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(weekDates) { dayIso ->
                        val dayAppts = appointments
                            .filter { it.dateIso == dayIso }
                            .sortedBy { it.startMinuteOfDay }
                        BarberiaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedDateIso = dayIso
                                    mode = CalendarViewMode.DAILY
                                },
                            borderColor = if (dayIso == ArgentinaTimeUtils.todayIso()) {
                                BarberiaPalette.CrimsonPrimary
                            } else BarberiaPalette.BorderSubtle
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ArgentinaTimeUtils.formatIsoToLongHeader(dayIso),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BarberiaPalette.PureWhite
                                )
                                Text(
                                    text = "${dayAppts.size} turnos",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BarberiaPalette.TextSecondary
                                )
                            }
                            if (dayAppts.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    dayAppts.forEach { appt ->
                                        val st = AppointmentStatus.fromRaw(appt.status)
                                        val color = statusColor(st)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(color.copy(alpha = 0.14f))
                                                .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .clickable { inspectedAppointment = appt }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${ArgentinaTimeUtils.formatMinutes(appt.startMinuteOfDay)} · ${appt.clientNameSnapshot}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = BarberiaPalette.PureWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = color
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.MONTHLY -> {
                MonthCalendarView(
                    selectedDateIso = selectedDateIso,
                    appointments = appointments,
                    onSelectDate = { selectedDateIso = it },
                    onInspectAppointment = { inspectedAppointment = it }
                )
            }
        }
    }

    inspectedAppointment?.let { appt ->
        val status = AppointmentStatus.fromRaw(appt.status)
        ModalBottomSheet(
            onDismissRequest = { inspectedAppointment = null },
            containerColor = BarberiaPalette.CharcoalSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = appt.clientNameSnapshot,
                        style = MaterialTheme.typography.headlineSmall,
                        color = BarberiaPalette.PureWhite
                    )
                    StatusBadge(status = status)
                }
                Text(
                    text = "${ArgentinaTimeUtils.formatIsoToLongHeader(appt.dateIso)} · ${ArgentinaTimeUtils.formatMinutes(appt.startMinuteOfDay)} a ${ArgentinaTimeUtils.formatMinutes(appt.endMinuteOfDay)} hs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BarberiaPalette.TextSecondary
                )
                Text(
                    text = "Servicio: ${appt.serviceNameSnapshot} (${appt.serviceDurationMinutes} min · ${ArgentinaTimeUtils.formatArs(appt.servicePriceArs)})",
                    style = MaterialTheme.typography.bodyLarge,
                    color = BarberiaPalette.PureWhite
                )
                if (appt.notes.isNotBlank()) {
                    Text(
                        text = "Observaciones: ${appt.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BarberiaPalette.TextSecondary
                    )
                }

                Button(
                    onClick = {
                        inspectedAppointment = null
                        onWhatsAppAppointment(appt)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BarberiaPalette.WhatsAppGreen,
                        contentColor = BarberiaPalette.ObsidianBg
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar WhatsApp", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            inspectedAppointment = null
                            onEditAppointment(appt)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Modificar")
                    }
                    if (status != AppointmentStatus.FINALIZADO && status != AppointmentStatus.CANCELADO) {
                        OutlinedButton(
                            onClick = {
                                inspectedAppointment = null
                                onFinishAppointment(appt)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Finalizar")
                        }
                    }
                }
                if (status != AppointmentStatus.CANCELADO && status != AppointmentStatus.FINALIZADO) {
                    OutlinedButton(
                        onClick = {
                            inspectedAppointment = null
                            cancelTarget = appt
                        },
                        border = BorderStroke(1.dp, BarberiaPalette.StatusCancelled),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, tint = BarberiaPalette.StatusCancelled)
                        Spacer(Modifier.width(6.dp))
                        Text("Cancelar Turno", color = BarberiaPalette.StatusCancelled)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    cancelTarget?.let { target ->
        ConfirmationDialog(
            title = "Cancelar Turno",
            message = "¿Confirmás cancelar el turno de ${target.clientNameSnapshot}?",
            confirmLabel = "Confirmar Cancelación",
            onConfirm = {
                onCancelAppointment(target)
                cancelTarget = null
            },
            onDismiss = { cancelTarget = null }
        )
    }
}

@Composable
private fun CalendarSlotCard(
    appt: AppointmentEntity,
    onClick: () -> Unit
) {
    val status = AppointmentStatus.fromRaw(appt.status)
    val accent = statusColor(status)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = BarberiaPalette.CharcoalCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${ArgentinaTimeUtils.formatMinutes(appt.startMinuteOfDay)} - ${ArgentinaTimeUtils.formatMinutes(appt.endMinuteOfDay)} hs · ${appt.clientNameSnapshot}",
                    style = MaterialTheme.typography.titleSmall,
                    color = BarberiaPalette.PureWhite
                )
                Text(
                    text = appt.serviceNameSnapshot,
                    style = MaterialTheme.typography.bodySmall,
                    color = BarberiaPalette.TextSecondary
                )
            }
            StatusBadge(status = status)
        }
    }
}

@Composable
private fun MonthCalendarView(
    selectedDateIso: String,
    appointments: List<AppointmentEntity>,
    onSelectDate: (String) -> Unit,
    onInspectAppointment: (AppointmentEntity) -> Unit
) {
    val cal = ArgentinaTimeUtils.parseIsoToCalendar(selectedDateIso) ?: ArgentinaTimeUtils.calendarNow()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val firstDayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val firstIsoDow = ArgentinaTimeUtils.dayOfWeekIso(ArgentinaTimeUtils.calendarToIso(firstDayCal)) // 1..7
    val daysInMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val apptsByDate = remember(appointments) { appointments.groupBy { it.dateIso } }
    val selectedDayAppts = apptsByDate[selectedDateIso].orEmpty().sortedBy { it.startMinuteOfDay }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("L", "M", "M", "J", "V", "S", "D").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            color = BarberiaPalette.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val leadingEmpty = firstIsoDow - 1
                val totalCells = leadingEmpty + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingEmpty + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(modifier = Modifier.weight(1f).height(44.dp))
                                } else {
                                    val cellCal = ArgentinaTimeUtils.calendarNow().apply {
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayNum)
                                    }
                                    val cellIso = ArgentinaTimeUtils.calendarToIso(cellCal)
                                    val dayAppts = apptsByDate[cellIso].orEmpty()
                                    val isSelected = cellIso == selectedDateIso
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) BarberiaPalette.CrimsonPrimary.copy(alpha = 0.25f)
                                                else BarberiaPalette.CharcoalCard
                                            )
                                            .border(
                                                width = if (isSelected) 1.5.dp else 0.dp,
                                                color = if (isSelected) BarberiaPalette.CrimsonPrimary else BarberiaPalette.CharcoalCard,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSelectDate(cellIso) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = BarberiaPalette.PureWhite,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (dayAppts.isNotEmpty()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    dayAppts.take(3).forEach { a ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(statusColor(AppointmentStatus.fromRaw(a.status)))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Turnos del ${ArgentinaTimeUtils.formatIsoToDisplay(selectedDateIso)}",
                style = MaterialTheme.typography.titleMedium,
                color = BarberiaPalette.PureWhite
            )
        }

        if (selectedDayAppts.isEmpty()) {
            item {
                Text(
                    text = "Sin turnos registrados en esta fecha.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BarberiaPalette.TextSecondary
                )
            }
        } else {
            items(selectedDayAppts, key = { it.id }) { appt ->
                CalendarSlotCard(appt = appt, onClick = { onInspectAppointment(appt) })
            }
        }
    }
}
