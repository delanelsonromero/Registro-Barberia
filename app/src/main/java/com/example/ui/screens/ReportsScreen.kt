package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ArgentinaTimeUtils
import com.example.ui.components.BarberiaCard
import com.example.ui.components.HorizontalBarDistributionChart
import com.example.ui.components.KpiCard
import com.example.ui.components.RatingDistributionBars
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.WeeklyAppointmentsBarChart
import com.example.ui.theme.BarberiaPalette
import com.example.ui.viewmodel.ReportsSummary
import java.util.Locale

@Composable
fun ReportsScreen(
    reports: ReportsSummary
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Estadísticas y Calificaciones",
                style = MaterialTheme.typography.headlineMedium,
                color = BarberiaPalette.PureWhite
            )
        }

        // KPI Grid: Day, Week, Month, Cancelled, New Clients
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Turnos Hoy",
                        value = reports.dayTotal.toString(),
                        icon = Icons.Filled.Today,
                        accentColor = BarberiaPalette.InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Esta Semana",
                        value = reports.weekTotal.toString(),
                        icon = Icons.Filled.DateRange,
                        accentColor = BarberiaPalette.StatusConfirmed,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Este Mes",
                        value = reports.monthTotal.toString(),
                        icon = Icons.Filled.BarChart,
                        accentColor = BarberiaPalette.CrimsonPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Cancelados",
                        value = reports.cancelledTotal.toString(),
                        icon = Icons.Filled.Cancel,
                        accentColor = BarberiaPalette.StatusCancelled,
                        modifier = Modifier.weight(1f)
                    )
                }
                KpiCard(
                    title = "Clientes Nuevos (últimos 30 días)",
                    value = reports.newClientsMonth.toString(),
                    icon = Icons.Filled.PersonAdd,
                    accentColor = BarberiaPalette.StarGold,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Weekly Appointments Bar Chart
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Turnos por Día (Semana Actual)",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Spacer(Modifier.height(12.dp))
                WeeklyAppointmentsBarChart(points = reports.weeklySeries)
            }
        }

        // Most Requested Services
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Servicios Más Solicitados",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Spacer(Modifier.height(12.dp))
                if (reports.topServices.isEmpty()) {
                    Text(
                        text = "Sin datos de servicios aún.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextSecondary
                    )
                } else {
                    HorizontalBarDistributionChart(items = reports.topServices.take(6))
                }
            }
        }

        // Frequent Clients
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Clientes Frecuentes",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Spacer(Modifier.height(10.dp))
                if (reports.frequentClients.isEmpty()) {
                    Text(
                        text = "Sin visitas suficientes todavía.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextSecondary
                    )
                } else {
                    reports.frequentClients.forEachIndexed { idx, fc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${idx + 1}. ${fc.clientName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BarberiaPalette.PureWhite
                                )
                                Text(
                                    text = fc.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BarberiaPalette.TextSecondary
                                )
                            }
                            Text(
                                text = "${fc.visitsCount} turnos",
                                style = MaterialTheme.typography.labelLarge,
                                color = BarberiaPalette.StatusConfirmed
                            )
                        }
                        if (idx < reports.frequentClients.lastIndex) {
                            HorizontalDivider(color = BarberiaPalette.BorderSubtle.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Ratings Overview & Distribution
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Calificaciones de Atención",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (reports.totalRatings > 0) {
                                String.format(Locale.US, "%.1f", reports.averageRating)
                            } else "—",
                            style = MaterialTheme.typography.displaySmall,
                            color = BarberiaPalette.StarGold
                        )
                        StarRatingSelector(
                            selectedStars = reports.averageRating.toInt(),
                            onSelect = {},
                            starSize = 16.dp,
                            interactive = false
                        )
                        Text(
                            text = "${reports.totalRatings} opiniones",
                            style = MaterialTheme.typography.labelMedium,
                            color = BarberiaPalette.TextSecondary
                        )
                    }
                    RatingDistributionBars(
                        distribution = reports.starDistribution,
                        totalRatings = reports.totalRatings,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Latest Reviews
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Últimas Opiniones Recibidas",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Spacer(Modifier.height(10.dp))
                if (reports.latestRatings.isEmpty()) {
                    Text(
                        text = "Todavía no hay opiniones. Enviá el enlace de calificación por WhatsApp al finalizar un turno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.TextSecondary
                    )
                } else {
                    reports.latestRatings.forEachIndexed { idx, r ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = r.clientName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BarberiaPalette.PureWhite
                                )
                                Text(
                                    text = "${r.stars} ★",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BarberiaPalette.StarGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${r.serviceName} · ${ArgentinaTimeUtils.formatIsoToDisplay(r.attendedDateIso)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BarberiaPalette.TextSecondary
                            )
                            if (r.comment.isNotBlank()) {
                                Text(
                                    text = "\"${r.comment}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BarberiaPalette.PureWhite
                                )
                            }
                        }
                        if (idx < reports.latestRatings.lastIndex) {
                            HorizontalDivider(color = BarberiaPalette.BorderSubtle.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
