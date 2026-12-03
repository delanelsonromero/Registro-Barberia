package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.ShopConfigEntity
import com.example.domain.ArgentinaTimeUtils
import com.example.domain.DaySchedule
import com.example.ui.components.BarberiaCard
import com.example.ui.components.BarberiaLogo
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BarberiaPalette
import com.example.ui.viewmodel.DashboardSummary

@Composable
fun DashboardScreen(
    shopConfig: ShopConfigEntity?,
    schedules: List<DaySchedule>,
    summary: DashboardSummary,
    recentActivities: List<ActivityLogEntity>,
    onNewAppointment: () -> Unit,
    onNewClient: () -> Unit,
    onViewCalendar: () -> Unit,
    onOpenManualWhatsApp: () -> Unit,
    onOpenClients: () -> Unit,
    onOpenAppointments: () -> Unit,
    onEditAppointment: (AppointmentEntity) -> Unit,
    onCancelAppointment: (AppointmentEntity) -> Unit,
    onWhatsAppAppointment: (AppointmentEntity) -> Unit
) {
    var appointmentToCancel by remember { mutableStateOf<AppointmentEntity?>(null) }
    val todayIso = remember { ArgentinaTimeUtils.todayIso() }
    val todayLabel = remember(todayIso) { ArgentinaTimeUtils.formatIsoToLongHeader(todayIso) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BarberiaLogo(logoPath = shopConfig?.logoPath, size = 54.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shopConfig?.shopName ?: "ValenBarbers",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BarberiaPalette.PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Bienvenido a tu Barbería · $todayLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // KPI Cards Grid (2x2 + Clients card)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Turnos de Hoy",
                        value = summary.todayCount.toString(),
                        icon = Icons.Filled.Today,
                        accentColor = BarberiaPalette.InfoBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAppointments
                    )
                    KpiCard(
                        title = "Confirmados",
                        value = summary.confirmedCount.toString(),
                        icon = Icons.Filled.CheckCircle,
                        accentColor = BarberiaPalette.StatusConfirmed,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAppointments
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Próximos Turnos",
                        value = summary.upcomingCount.toString(),
                        icon = Icons.Filled.Upcoming,
                        accentColor = BarberiaPalette.StatusPending,
                        modifier = Modifier.weight(1f),
                        onClick = onViewCalendar
                    )
                    KpiCard(
                        title = "Cancelados",
                        value = summary.cancelledCount.toString(),
                        icon = Icons.Filled.Cancel,
                        accentColor = BarberiaPalette.StatusCancelled,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAppointments
                    )
                }
                KpiCard(
                    title = "Clientes Registrados Activos",
                    value = summary.totalClientsCount.toString(),
                    icon = Icons.Filled.Groups,
                    accentColor = BarberiaPalette.PureWhite,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenClients
                )
            }
        }

        // Always-Visible Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ACCESOS RÁPIDOS",
                    style = MaterialTheme.typography.labelLarge,
                    color = BarberiaPalette.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        label = "Nuevo Turno",
                        icon = Icons.Filled.AddCircle,
                        containerColor = BarberiaPalette.CrimsonPrimary,
                        contentColor = BarberiaPalette.PureWhite,
                        testTag = "quick_new_appointment",
                        onClick = onNewAppointment,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Nuevo Cliente",
                        icon = Icons.Filled.PersonAdd,
                        containerColor = BarberiaPalette.CharcoalCard,
                        contentColor = BarberiaPalette.PureWhite,
                        testTag = "quick_new_client",
                        onClick = onNewClient,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "Ver Agenda",
                        icon = Icons.Filled.CalendarMonth,
                        containerColor = BarberiaPalette.CharcoalCard,
                        contentColor = BarberiaPalette.PureWhite,
                        testTag = "quick_view_calendar",
                        onClick = onViewCalendar,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "WhatsApp",
                        icon = Icons.Filled.Chat,
                        containerColor = BarberiaPalette.WhatsAppDark,
                        contentColor = BarberiaPalette.WhatsAppGreen,
                        testTag = "quick_send_whatsapp",
                        onClick = onOpenManualWhatsApp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Turnos de Hoy
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Turnos de Hoy",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BarberiaPalette.PureWhite
                )
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = BarberiaPalette.TextSecondary
                )
            }
        }

        if (summary.todayAppointments.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.EventAvailable,
                    title = "No hay turnos para hoy",
                    subtitle = "Registrá un nuevo turno o consultá los próximos días en la agenda.",
                    actionLabel = "Nuevo Turno",
                    onAction = onNewAppointment
                )
            }
        } else {
            items(summary.todayAppointments, key = { it.id }) { appt ->
                DashboardAppointmentRow(
                    appointment = appt,
                    onEdit = { onEditAppointment(appt) },
                    onCancel = { appointmentToCancel = appt },
                    onWhatsApp = { onWhatsAppAppointment(appt) }
                )
            }
        }

        // Próximos Turnos preview (excluding today if already listed, or showing next ones)
        val futureOnly = summary.upcomingAppointments.filter { it.dateIso > todayIso }.take(4)
        if (futureOnly.isNotEmpty()) {
            item {
                Text(
                    text = "Próximos Turnos",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BarberiaPalette.PureWhite
                )
            }
            items(futureOnly, key = { "up_${it.id}" }) { appt ->
                DashboardAppointmentRow(
                    appointment = appt,
                    showDate = true,
                    onEdit = { onEditAppointment(appt) },
                    onCancel = { appointmentToCancel = appt },
                    onWhatsApp = { onWhatsAppAppointment(appt) }
                )
            }
        }

        // Horario de Atención Summary Card
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = BarberiaPalette.CrimsonPrimary
                    )
                    Text(
                        text = "Horario de Atención (AR)",
                        style = MaterialTheme.typography.titleMedium,
                        color = BarberiaPalette.PureWhite
                    )
                }
                Spacer(Modifier.height(10.dp))
                val monFri = schedules.firstOrNull { it.dayOfWeekIso == 1 }
                val sat = schedules.firstOrNull { it.dayOfWeekIso == 6 }
                val sun = schedules.firstOrNull { it.dayOfWeekIso == 7 }
                ScheduleSummaryLine(
                    label = "Lunes a Viernes",
                    detail = if (monFri?.isOpen == true) {
                        monFri.shifts.joinToString(" · ") { it.label() }
                    } else "Cerrado",
                    highlightColor = BarberiaPalette.PureWhite
                )
                HorizontalDivider(color = BarberiaPalette.BorderSubtle, modifier = Modifier.padding(vertical = 8.dp))
                ScheduleSummaryLine(
                    label = "Sábados",
                    detail = if (sat?.isOpen == true) {
                        sat.shifts.joinToString(" · ") { it.label() }
                    } else "Cerrado",
                    highlightColor = BarberiaPalette.PureWhite
                )
                HorizontalDivider(color = BarberiaPalette.BorderSubtle, modifier = Modifier.padding(vertical = 8.dp))
                ScheduleSummaryLine(
                    label = "Domingos",
                    detail = if (sun?.isOpen == true) {
                        sun.shifts.joinToString(" · ") { it.label() }
                    } else "Cerrado",
                    highlightColor = BarberiaPalette.StatusCancelled
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onOpenManualWhatsApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BarberiaPalette.WhatsAppGreen,
                        contentColor = BarberiaPalette.ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dashboard_whatsapp_cta")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar WhatsApp", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Últimas actividades
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Últimas Actividades",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Spacer(Modifier.height(10.dp))
                if (recentActivities.isEmpty()) {
                    Text(
                        text = "Sin movimientos recientes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextSecondary
                    )
                } else {
                    recentActivities.take(6).forEachIndexed { index, log ->
                        val dotColor = when {
                            log.type.contains("CANCEL") -> BarberiaPalette.StatusCancelled
                            log.type.contains("WHATSAPP") -> BarberiaPalette.WhatsAppGreen
                            log.type.contains("RATING") -> BarberiaPalette.StarGold
                            else -> BarberiaPalette.StatusConfirmed
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BarberiaPalette.PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = log.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BarberiaPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = ArgentinaTimeUtils.formatRelativeTime(log.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = BarberiaPalette.TextMuted
                            )
                        }
                        if (index < recentActivities.take(6).lastIndex) {
                            HorizontalDivider(color = BarberiaPalette.BorderSubtle.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    appointmentToCancel?.let { target ->
        ConfirmationDialog(
            title = "Cancelar Turno",
            message = "¿Confirmás cancelar el turno de ${target.clientNameSnapshot} el ${ArgentinaTimeUtils.formatIsoToDisplay(target.dateIso)} a las ${ArgentinaTimeUtils.formatMinutes(target.startMinuteOfDay)} hs? El horario volverá a quedar libre.",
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
private fun DashboardAppointmentRow(
    appointment: AppointmentEntity,
    showDate: Boolean = false,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val status = AppointmentStatus.fromRaw(appointment.status)
    BarberiaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BarberiaPalette.CharcoalElevated,
                border = BorderStroke(1.dp, BarberiaPalette.BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ArgentinaTimeUtils.formatMinutes(appointment.startMinuteOfDay),
                        style = MaterialTheme.typography.titleMedium,
                        color = BarberiaPalette.PureWhite
                    )
                    if (showDate) {
                        Text(
                            text = ArgentinaTimeUtils.formatIsoToShort(appointment.dateIso),
                            style = MaterialTheme.typography.labelSmall,
                            color = BarberiaPalette.TextSecondary
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appointment.clientNameSnapshot,
                    style = MaterialTheme.typography.titleSmall,
                    color = BarberiaPalette.PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${appointment.serviceNameSnapshot} · ${appointment.serviceDurationMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = BarberiaPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                StatusBadge(status = status)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onWhatsApp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = "Enviar WhatsApp",
                        tint = BarberiaPalette.WhatsAppGreen
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Modificar turno",
                        tint = BarberiaPalette.PureWhite
                    )
                }
                if (status != AppointmentStatus.CANCELADO && status != AppointmentStatus.FINALIZADO) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cancelar turno",
                            tint = BarberiaPalette.StatusCancelled
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSummaryLine(
    label: String,
    detail: String,
    highlightColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = BarberiaPalette.TextSecondary
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = highlightColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}
