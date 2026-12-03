package com.example.ui.screens

import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ShopConfigEntity
import com.example.domain.ArgentinaTimeUtils
import com.example.domain.DaySchedule
import com.example.domain.TimeShift
import com.example.ui.components.BarberiaCard
import com.example.ui.components.BarberiaLogo
import com.example.ui.theme.BarberiaPalette

@Composable
fun SettingsScreen(
    shopConfig: ShopConfigEntity?,
    schedules: List<DaySchedule>,
    onSaveShopInfo: (name: String, phone: String, whatsapp: String, logoPath: String?) -> Unit,
    onImportLogoUri: (Uri) -> Unit,
    onClearLogo: () -> Unit,
    onSaveSchedules: (List<DaySchedule>) -> Unit,
    onSaveTemplates: (confirm: String, cancel: String, reminder: String, rating: String) -> Unit,
    onOpenServicesManager: () -> Unit
) {
    val context = LocalContext.current

    var shopName by remember(shopConfig?.shopName) { mutableStateOf(shopConfig?.shopName ?: "ValenBarbers") }
    var contactPhone by remember(shopConfig?.contactPhone) { mutableStateOf(shopConfig?.contactPhone ?: "") }
    var whatsappNumber by remember(shopConfig?.whatsappNumber) { mutableStateOf(shopConfig?.whatsappNumber ?: "") }

    var editableSchedules by remember(schedules) { mutableStateOf(schedules) }

    var confirmTpl by remember(shopConfig?.confirmTemplate) { mutableStateOf(shopConfig?.confirmTemplate ?: "") }
    var cancelTpl by remember(shopConfig?.cancelTemplate) { mutableStateOf(shopConfig?.cancelTemplate ?: "") }
    var reminderTpl by remember(shopConfig?.reminderTemplate) { mutableStateOf(shopConfig?.reminderTemplate ?: "") }
    var ratingTpl by remember(shopConfig?.ratingTemplate) { mutableStateOf(shopConfig?.ratingTemplate ?: "") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(onImportLogoUri) }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configuración",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BarberiaPalette.PureWhite
                )
                OutlinedButton(
                    onClick = onOpenServicesManager,
                    border = BorderStroke(1.dp, BarberiaPalette.CrimsonPrimary)
                ) {
                    Icon(Icons.Filled.ContentCut, contentDescription = null, tint = BarberiaPalette.CrimsonPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Servicios", color = BarberiaPalette.PureWhite)
                }
            }
        }

        // 1. Datos Generales y Logo
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text("Datos de la Barbería y Logo", style = MaterialTheme.typography.titleMedium, color = BarberiaPalette.PureWhite)
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BarberiaLogo(logoPath = shopConfig?.logoPath, size = 68.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Cambiar Logo")
                        }
                        if (shopConfig?.logoPath != null) {
                            OutlinedButton(onClick = onClearLogo) {
                                Text("Usar emblema predeterminado", color = BarberiaPalette.TextSecondary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Nombre de la barbería") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_shop_name_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Teléfono de contacto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = { whatsappNumber = it },
                    label = { Text("WhatsApp de la barbería") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSaveShopInfo(shopName, contactPhone, whatsappNumber, shopConfig?.logoPath) },
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar Datos del Local")
                }
            }
        }

        // 2. Horarios de Atención
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Horarios de Atención (Argentina)",
                    style = MaterialTheme.typography.titleMedium,
                    color = BarberiaPalette.PureWhite
                )
                Text(
                    text = "Zona horaria: America/Argentina/Buenos_Aires",
                    style = MaterialTheme.typography.labelSmall,
                    color = BarberiaPalette.TextSecondary
                )
                Spacer(Modifier.height(12.dp))

                editableSchedules.forEachIndexed { dayIndex, day ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ArgentinaTimeUtils.dayNameSpanish(day.dayOfWeekIso),
                                style = MaterialTheme.typography.titleSmall,
                                color = BarberiaPalette.PureWhite
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (day.isOpen) "Abierto" else "Cerrado",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (day.isOpen) BarberiaPalette.StatusConfirmed else BarberiaPalette.StatusCancelled
                                )
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = day.isOpen,
                                    onCheckedChange = { open ->
                                        val updatedShifts = if (open && day.shifts.isEmpty()) {
                                            listOf(TimeShift(9 * 60, 18 * 60))
                                        } else day.shifts
                                        editableSchedules = editableSchedules.toMutableList().also {
                                            it[dayIndex] = day.copy(isOpen = open, shifts = updatedShifts)
                                        }
                                    }
                                )
                            }
                        }

                        if (day.isOpen) {
                            day.shifts.forEachIndexed { shiftIdx, shift ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, h, m ->
                                                    val newStart = h * 60 + m
                                                    val newShifts = day.shifts.toMutableList().also {
                                                        it[shiftIdx] = shift.copy(startMinute = newStart)
                                                    }
                                                    editableSchedules = editableSchedules.toMutableList().also {
                                                        it[dayIndex] = day.copy(shifts = newShifts)
                                                    }
                                                },
                                                shift.startMinute / 60,
                                                shift.startMinute % 60,
                                                true
                                            ).show()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Abre ${ArgentinaTimeUtils.formatMinutes(shift.startMinute)}")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, h, m ->
                                                    val newEnd = h * 60 + m
                                                    val newShifts = day.shifts.toMutableList().also {
                                                        it[shiftIdx] = shift.copy(endMinute = newEnd)
                                                    }
                                                    editableSchedules = editableSchedules.toMutableList().also {
                                                        it[dayIndex] = day.copy(shifts = newShifts)
                                                    }
                                                },
                                                shift.endMinute / 60,
                                                shift.endMinute % 60,
                                                true
                                            ).show()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cierra ${ArgentinaTimeUtils.formatMinutes(shift.endMinute)}")
                                    }
                                    if (day.shifts.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val newShifts = day.shifts.toMutableList().also { it.removeAt(shiftIdx) }
                                                editableSchedules = editableSchedules.toMutableList().also {
                                                    it[dayIndex] = day.copy(shifts = newShifts)
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Quitar franja", tint = BarberiaPalette.StatusCancelled)
                                        }
                                    }
                                }
                            }
                            if (day.shifts.size < 2) {
                                OutlinedButton(
                                    onClick = {
                                        val newShifts = day.shifts + TimeShift(16 * 60, 21 * 60)
                                        editableSchedules = editableSchedules.toMutableList().also {
                                            it[dayIndex] = day.copy(shifts = newShifts)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Agregar turno tarde")
                                }
                            }
                        }
                    }
                    if (dayIndex < editableSchedules.lastIndex) {
                        HorizontalDivider(color = BarberiaPalette.BorderSubtle.copy(alpha = 0.5f))
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSaveSchedules(editableSchedules) },
                    colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar Horarios")
                }
            }
        }

        // 3. Mensajes predeterminados WhatsApp
        item {
            BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                Text("Mensajes Predeterminados de WhatsApp", style = MaterialTheme.typography.titleMedium, color = BarberiaPalette.PureWhite)
                Text(
                    text = "Variables disponibles: [NOMBRE], [NOMBRE DE LA BARBERÍA], [FECHA], [HORA], [SERVICIO], [LINK_CALIFICACION]",
                    style = MaterialTheme.typography.labelSmall,
                    color = BarberiaPalette.TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = confirmTpl,
                    onValueChange = { confirmTpl = it },
                    label = { Text("Registro de turno") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cancelTpl,
                    onValueChange = { cancelTpl = it },
                    label = { Text("Cancelación de turno") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = reminderTpl,
                    onValueChange = { reminderTpl = it },
                    label = { Text("Recordatorio de turno") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = ratingTpl,
                    onValueChange = { ratingTpl = it },
                    label = { Text("Enlace único de calificación") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSaveTemplates(confirmTpl, cancelTpl, reminderTpl, ratingTpl) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BarberiaPalette.WhatsAppGreen,
                        contentColor = BarberiaPalette.ObsidianBg
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar Plantillas de WhatsApp")
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
