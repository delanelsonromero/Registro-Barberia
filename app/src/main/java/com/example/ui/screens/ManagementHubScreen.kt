package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.BarberiaCard
import com.example.ui.theme.BarberiaPalette
import java.util.Locale

@Composable
fun ManagementHubScreen(
    activeServicesCount: Int,
    averageRating: Double,
    totalRatings: Int,
    onOpenServices: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Gestión del Negocio",
                style = MaterialTheme.typography.headlineMedium,
                color = BarberiaPalette.PureWhite
            )
        }

        item {
            HubRowCard(
                title = "Servicios y Precios",
                subtitle = "$activeServicesCount servicios activos · Duraciones y tarifas",
                icon = Icons.Filled.ContentCut,
                accentColor = BarberiaPalette.CrimsonPrimary,
                testTag = "hub_services_card",
                onClick = onOpenServices
            )
        }

        item {
            val ratingText = if (totalRatings > 0) {
                "${String.format(Locale.US, "%.1f", averageRating)} ★ ($totalRatings opiniones)"
            } else {
                "Sin opiniones aún"
            }
            HubRowCard(
                title = "Reportes y Calificaciones",
                subtitle = "Turnos, clientes frecuentes y reseñas · $ratingText",
                icon = Icons.Filled.BarChart,
                accentColor = BarberiaPalette.StarGold,
                testTag = "hub_reports_card",
                onClick = onOpenReports
            )
        }

        item {
            HubRowCard(
                title = "Configuración y Horarios",
                subtitle = "Nombre, logo, horarios comerciales, plantillas WhatsApp y clave admin",
                icon = Icons.Filled.Settings,
                accentColor = BarberiaPalette.InfoBlue,
                testTag = "hub_settings_card",
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun HubRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    BarberiaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(30.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BarberiaPalette.TextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = BarberiaPalette.TextSecondary
            )
        }
    }
}
