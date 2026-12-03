package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppointmentStatus
import com.example.domain.PendingWhatsAppDispatch
import com.example.ui.theme.BarberiaPalette
import java.io.File

@Composable
fun BarberiaLogo(
    logoPath: String?,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(BarberiaPalette.CharcoalElevated)
            .border(1.dp, BarberiaPalette.BorderSubtle, shape),
        contentAlignment = Alignment.Center
    ) {
        val file = logoPath?.let { File(it) }
        if (file != null && file.exists()) {
            AsyncImage(
                model = file,
                contentDescription = "Logo de la barbería",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.barberia_icon_fg_1794880957244),
                contentDescription = "Emblema Barbería",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun BarberiaCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BarberiaPalette.BorderSubtle,
    containerColor: Color = BarberiaPalette.CharcoalCard,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.16f),
            BarberiaPalette.CharcoalCard
        )
    )
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = BarberiaPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BarberiaPalette.PureWhite
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(
    status: AppointmentStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        AppointmentStatus.CONFIRMADO -> Triple(
            BarberiaPalette.StatusConfirmedBg,
            BarberiaPalette.StatusConfirmed,
            Icons.Filled.CheckCircle
        )
        AppointmentStatus.PENDIENTE -> Triple(
            BarberiaPalette.StatusPendingBg,
            BarberiaPalette.StatusPending,
            Icons.Filled.Schedule
        )
        AppointmentStatus.CANCELADO -> Triple(
            BarberiaPalette.StatusCancelledBg,
            BarberiaPalette.StatusCancelled,
            Icons.Filled.Cancel
        )
        AppointmentStatus.FINALIZADO -> Triple(
            BarberiaPalette.StatusFinishedBg,
            BarberiaPalette.StatusFinished,
            Icons.Filled.DoneAll
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

fun statusColor(status: AppointmentStatus): Color = when (status) {
    AppointmentStatus.CONFIRMADO -> BarberiaPalette.StatusConfirmed
    AppointmentStatus.PENDIENTE -> BarberiaPalette.StatusPending
    AppointmentStatus.CANCELADO -> BarberiaPalette.StatusCancelled
    AppointmentStatus.FINALIZADO -> BarberiaPalette.StatusFinished
}

@Composable
fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, BarberiaPalette.BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    confirmColor: Color = BarberiaPalette.CrimsonPrimary,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BarberiaPalette.CharcoalCard,
        titleContentColor = BarberiaPalette.PureWhite,
        textContentColor = BarberiaPalette.TextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = confirmColor,
                modifier = Modifier.size(28.dp)
            )
        },
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = confirmColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_dialog_primary_button")
                ) {
                    Text(confirmLabel, color = BarberiaPalette.PureWhite)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        border = BorderStroke(1.dp, BarberiaPalette.StatusPending),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(secondaryActionLabel, color = BarberiaPalette.StatusPending)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Volver", color = BarberiaPalette.TextSecondary)
            }
        }
    )
}

@Composable
fun WhatsAppConfirmationDialog(
    pending: PendingWhatsAppDispatch,
    onConfirmSent: () -> Unit,
    onMarkNotSent: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onMarkNotSent,
        containerColor = BarberiaPalette.CharcoalCard,
        titleContentColor = BarberiaPalette.PureWhite,
        textContentColor = BarberiaPalette.TextSecondary,
        title = {
            Text(
                text = "Confirmar envío por WhatsApp",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Se abrió WhatsApp para ${pending.clientName} (${pending.messageKind.label}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "¿Confirmás que enviaste el mensaje correctamente en WhatsApp?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BarberiaPalette.PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSent,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BarberiaPalette.WhatsAppGreen,
                    contentColor = BarberiaPalette.ObsidianBg
                ),
                modifier = Modifier.testTag("whatsapp_confirm_sent_button")
            ) {
                Text("Sí, mensaje enviado", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onMarkNotSent) {
                Text("No se envió", color = BarberiaPalette.TextSecondary)
            }
        }
    )
}

@Composable
fun StarRatingSelector(
    selectedStars: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 40.dp,
    interactive: Boolean = true
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { star ->
            val filled = star <= selectedStars
            if (interactive) {
                IconButton(
                    onClick = { onSelect(star) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("star_rating_$star")
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "$star estrellas",
                        tint = if (filled) BarberiaPalette.StarGold else BarberiaPalette.TextMuted,
                        modifier = Modifier.size(starSize)
                    )
                }
            } else {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "$star estrellas",
                    tint = if (filled) BarberiaPalette.StarGold else BarberiaPalette.TextMuted,
                    modifier = Modifier.size(starSize)
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    BarberiaCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(BarberiaPalette.CharcoalElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = BarberiaPalette.TextSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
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
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
