package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.BarberiaDao
import com.example.data.model.ActivityLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.BarberServiceEntity
import com.example.data.model.ClientEntity
import com.example.data.model.RatingEntity
import com.example.data.model.ShopConfigEntity
import com.example.domain.ArgentinaTimeUtils
import com.example.domain.AvailabilityEngine
import com.example.domain.DaySchedule
import com.example.domain.ExistingSlotInterval
import com.example.domain.WaMeWhatsAppGateway
import com.example.domain.WhatsAppTemplates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID

sealed interface RatingLinkCheckResult {
    data class Valid(val appointment: AppointmentEntity, val shopName: String) : RatingLinkCheckResult
    data class AlreadyRated(val existingRating: RatingEntity?, val shopName: String) : RatingLinkCheckResult
    data object NotFound : RatingLinkCheckResult
}

sealed interface ClientDeleteCheck {
    data object CanDeleteCleanly : ClientDeleteCheck
    data class HasHistory(val appointmentCount: Int) : ClientDeleteCheck
}

class BarberiaRepository(
    private val dao: BarberiaDao,
    private val appContext: Context
) {
    val shopConfig: Flow<ShopConfigEntity?> = dao.observeShopConfig()
    val services: Flow<List<BarberServiceEntity>> = dao.observeAllServices()
    val clients: Flow<List<ClientEntity>> = dao.observeAllClients()
    val appointments: Flow<List<AppointmentEntity>> = dao.observeAllAppointments()
    val ratings: Flow<List<RatingEntity>> = dao.observeAllRatings()
    val recentActivities: Flow<List<ActivityLogEntity>> = dao.observeRecentActivities()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existingConfig = dao.getShopConfigOnce()
        if (existingConfig != null && existingConfig.seeded) {
            val needsNameUpgrade = existingConfig.shopName == "BARBERÍA"
            val needsAuthDisable = existingConfig.requireLoginOnStart
            if (needsNameUpgrade || needsAuthDisable) {
                dao.upsertShopConfig(
                    existingConfig.copy(
                        shopName = if (needsNameUpgrade) "ValenBarbers" else existingConfig.shopName,
                        requireLoginOnStart = false
                    )
                )
            }
            return@withContext
        }

        val defaultSchedules = AvailabilityEngine.defaultSchedules()
        val config = ShopConfigEntity(
            id = 1,
            shopName = "ValenBarbers",
            logoPath = null,
            contactPhone = "+54 9 11 4567-8900",
            whatsappNumber = "+54 9 11 4567-8900",
            adminUsername = "admin",
            adminPasswordHash = hashPassword("barberia123"),
            requireLoginOnStart = false,
            scheduleJson = AvailabilityEngine.serializeSchedules(defaultSchedules),
            confirmTemplate = WhatsAppTemplates.DEFAULT_CONFIRMATION,
            cancelTemplate = WhatsAppTemplates.DEFAULT_CANCELLATION,
            reminderTemplate = WhatsAppTemplates.DEFAULT_REMINDER,
            ratingTemplate = WhatsAppTemplates.DEFAULT_RATING,
            seeded = true
        )
        dao.upsertShopConfig(config)

        val now = System.currentTimeMillis()
        val servicesList = listOf(
            BarberServiceEntity(
                name = "Corte de cabello",
                description = "Corte clásico o fade con terminación a navaja y lavado.",
                priceArs = 12000.0,
                durationMinutes = 45,
                active = true,
                createdAtMillis = now
            ),
            BarberServiceEntity(
                name = "Corte y barba",
                description = "Servicio completo de corte degradé, perfilado de barba y toalla caliente.",
                priceArs = 18000.0,
                durationMinutes = 60,
                active = true,
                createdAtMillis = now
            ),
            BarberServiceEntity(
                name = "Barba",
                description = "Recorte, perfilado a navaja e hidratación con aceites.",
                priceArs = 9000.0,
                durationMinutes = 30,
                active = true,
                createdAtMillis = now
            ),
            BarberServiceEntity(
                name = "Perfilado",
                description = "Diseño y limpieza precisa de contornos y cejas.",
                priceArs = 6000.0,
                durationMinutes = 20,
                active = true,
                createdAtMillis = now
            ),
            BarberServiceEntity(
                name = "Corte infantil",
                description = "Corte prolijo y cómodo para chicos hasta 12 años.",
                priceArs = 10000.0,
                durationMinutes = 30,
                active = true,
                createdAtMillis = now
            ),
            BarberServiceEntity(
                name = "Otros servicios",
                description = "Tratamientos capilares, tintura o limpieza facial express.",
                priceArs = 14000.0,
                durationMinutes = 45,
                active = true,
                createdAtMillis = now
            )
        )
        dao.insertServices(servicesList)
        // Retrieve generated IDs
        val insertedServiceIds = listOf(1L, 2L, 3L, 4L, 5L, 6L)

        val sampleClients = listOf(
            ClientEntity(
                fullName = "Juan Pérez",
                phone = "11 5432-1098",
                whatsapp = "+54 9 11 5432-1098",
                normalizedPhone = WaMeWhatsAppGateway.normalizePhoneForStorage("11 5432-1098"),
                registeredAtMillis = now - 25 * 86_400_000L,
                notes = "Prefiere fade bajo y barba marcada."
            ),
            ClientEntity(
                fullName = "Marcos Ruiz",
                phone = "11 6214-8821",
                whatsapp = "+54 9 11 6214-8821",
                normalizedPhone = WaMeWhatsAppGateway.normalizePhoneForStorage("11 6214-8821"),
                registeredAtMillis = now - 18 * 86_400_000L,
                notes = "Cliente frecuente cada 15 días."
            ),
            ClientEntity(
                fullName = "Lucas Gómez",
                phone = "11 3349-7710",
                whatsapp = "+54 9 11 3349-7710",
                normalizedPhone = WaMeWhatsAppGateway.normalizePhoneForStorage("11 3349-7710"),
                registeredAtMillis = now - 12 * 86_400_000L,
                notes = "Pide turno por la tarde."
            ),
            ClientEntity(
                fullName = "Fabián Torres",
                phone = "11 4981-2254",
                whatsapp = "+54 9 11 4981-2254",
                normalizedPhone = WaMeWhatsAppGateway.normalizePhoneForStorage("11 4981-2254"),
                registeredAtMillis = now - 6 * 86_400_000L,
                notes = "Corte clásico con tijera."
            ),
            ClientEntity(
                fullName = "Nicolás Díaz",
                phone = "11 5109-4430",
                whatsapp = "+54 9 11 5109-4430",
                normalizedPhone = WaMeWhatsAppGateway.normalizePhoneForStorage("11 5109-4430"),
                registeredAtMillis = now - 4 * 86_400_000L,
                notes = "Corte y perfilado de cejas."
            ),
            ClientEntity(
                fullName = "Matías Sosa",
                phone = "11 6780-1122",
                whatsapp = "+54 9 11 6780-1122",
                normalizedPhone = WaMeWhatsAppGateway.normalizePhoneForStorage("11 6780-1122"),
                registeredAtMillis = now - 2 * 86_400_000L,
                notes = "Nuevo cliente recomendado."
            )
        )
        val clientIds = sampleClients.map { dao.insertClient(it) }

        val today = ArgentinaTimeUtils.todayIso()
        // Pick today if open, otherwise next open day for active schedule display
        val activeDayIso = if (ArgentinaTimeUtils.dayOfWeekIso(today) == 7) {
            ArgentinaTimeUtils.addDaysIso(today, 1)
        } else {
            today
        }
        val activeDow = ArgentinaTimeUtils.dayOfWeekIso(activeDayIso)
        val baseStart = if (activeDow == 6) 14 * 60 else 16 * 60 // 14:00 Sat or 16:00 Mon-Fri

        val pastDay1 = ArgentinaTimeUtils.addDaysIso(today, -2).let {
            if (ArgentinaTimeUtils.dayOfWeekIso(it) == 7) ArgentinaTimeUtils.addDaysIso(it, -1) else it
        }
        val pastDay2 = ArgentinaTimeUtils.addDaysIso(today, -5).let {
            if (ArgentinaTimeUtils.dayOfWeekIso(it) == 7) ArgentinaTimeUtils.addDaysIso(it, -1) else it
        }
        val nextDay = ArgentinaTimeUtils.addDaysIso(activeDayIso, 1).let {
            if (ArgentinaTimeUtils.dayOfWeekIso(it) == 7) ArgentinaTimeUtils.addDaysIso(it, 1) else it
        }
        val nextDow = ArgentinaTimeUtils.dayOfWeekIso(nextDay)
        val nextBase = if (nextDow == 6) 14 * 60 else 9 * 60

        val sampleAppointments = listOf(
            // Today / Active day slots
            AppointmentEntity(
                clientId = clientIds[0],
                clientNameSnapshot = sampleClients[0].fullName,
                clientPhoneSnapshot = sampleClients[0].phone,
                clientWhatsappSnapshot = sampleClients[0].whatsapp,
                serviceId = insertedServiceIds[1],
                serviceNameSnapshot = "Corte y barba",
                serviceDurationMinutes = 60,
                servicePriceArs = 18000.0,
                dateIso = activeDayIso,
                startMinuteOfDay = baseStart,
                endMinuteOfDay = baseStart + 60,
                status = AppointmentStatus.CONFIRMADO.name,
                notes = "Degradé medio con terminación limpia."
            ),
            AppointmentEntity(
                clientId = clientIds[1],
                clientNameSnapshot = sampleClients[1].fullName,
                clientPhoneSnapshot = sampleClients[1].phone,
                clientWhatsappSnapshot = sampleClients[1].whatsapp,
                serviceId = insertedServiceIds[0],
                serviceNameSnapshot = "Corte de cabello",
                serviceDurationMinutes = 45,
                servicePriceArs = 12000.0,
                dateIso = activeDayIso,
                startMinuteOfDay = baseStart + 60,
                endMinuteOfDay = baseStart + 105,
                status = AppointmentStatus.CONFIRMADO.name,
                notes = ""
            ),
            AppointmentEntity(
                clientId = clientIds[2],
                clientNameSnapshot = sampleClients[2].fullName,
                clientPhoneSnapshot = sampleClients[2].phone,
                clientWhatsappSnapshot = sampleClients[2].whatsapp,
                serviceId = insertedServiceIds[1],
                serviceNameSnapshot = "Corte y barba",
                serviceDurationMinutes = 60,
                servicePriceArs = 18000.0,
                dateIso = activeDayIso,
                startMinuteOfDay = baseStart + 120,
                endMinuteOfDay = baseStart + 180,
                status = AppointmentStatus.PENDIENTE.name,
                notes = "Confirmar por WhatsApp antes de las 15 hs."
            ),
            AppointmentEntity(
                clientId = clientIds[3],
                clientNameSnapshot = sampleClients[3].fullName,
                clientPhoneSnapshot = sampleClients[3].phone,
                clientWhatsappSnapshot = sampleClients[3].whatsapp,
                serviceId = insertedServiceIds[0],
                serviceNameSnapshot = "Corte de cabello",
                serviceDurationMinutes = 45,
                servicePriceArs = 12000.0,
                dateIso = activeDayIso,
                startMinuteOfDay = baseStart + 180,
                endMinuteOfDay = baseStart + 225,
                status = AppointmentStatus.CONFIRMADO.name,
                notes = ""
            ),
            AppointmentEntity(
                clientId = clientIds[4],
                clientNameSnapshot = sampleClients[4].fullName,
                clientPhoneSnapshot = sampleClients[4].phone,
                clientWhatsappSnapshot = sampleClients[4].whatsapp,
                serviceId = insertedServiceIds[3],
                serviceNameSnapshot = "Perfilado",
                serviceDurationMinutes = 20,
                servicePriceArs = 6000.0,
                dateIso = activeDayIso,
                startMinuteOfDay = baseStart + 240,
                endMinuteOfDay = baseStart + 260,
                status = AppointmentStatus.PENDIENTE.name,
                notes = "Perfilado + cejas."
            ),
            // Upcoming day
            AppointmentEntity(
                clientId = clientIds[5],
                clientNameSnapshot = sampleClients[5].fullName,
                clientPhoneSnapshot = sampleClients[5].phone,
                clientWhatsappSnapshot = sampleClients[5].whatsapp,
                serviceId = insertedServiceIds[0],
                serviceNameSnapshot = "Corte de cabello",
                serviceDurationMinutes = 45,
                servicePriceArs = 12000.0,
                dateIso = nextDay,
                startMinuteOfDay = nextBase,
                endMinuteOfDay = nextBase + 45,
                status = AppointmentStatus.CONFIRMADO.name,
                notes = "Primera visita."
            ),
            // Past finished & rated
            AppointmentEntity(
                clientId = clientIds[0],
                clientNameSnapshot = sampleClients[0].fullName,
                clientPhoneSnapshot = sampleClients[0].phone,
                clientWhatsappSnapshot = sampleClients[0].whatsapp,
                serviceId = insertedServiceIds[1],
                serviceNameSnapshot = "Corte y barba",
                serviceDurationMinutes = 60,
                servicePriceArs = 18000.0,
                dateIso = pastDay1,
                startMinuteOfDay = 17 * 60,
                endMinuteOfDay = 18 * 60,
                status = AppointmentStatus.FINALIZADO.name,
                notes = "Excelente atención.",
                ratingToken = "demo-token-1",
                isRated = true
            ),
            AppointmentEntity(
                clientId = clientIds[1],
                clientNameSnapshot = sampleClients[1].fullName,
                clientPhoneSnapshot = sampleClients[1].phone,
                clientWhatsappSnapshot = sampleClients[1].whatsapp,
                serviceId = insertedServiceIds[0],
                serviceNameSnapshot = "Corte de cabello",
                serviceDurationMinutes = 45,
                servicePriceArs = 12000.0,
                dateIso = pastDay2,
                startMinuteOfDay = 18 * 60,
                endMinuteOfDay = 18 * 60 + 45,
                status = AppointmentStatus.FINALIZADO.name,
                notes = "",
                ratingToken = "demo-token-2",
                isRated = true
            ),
            AppointmentEntity(
                clientId = clientIds[3],
                clientNameSnapshot = sampleClients[3].fullName,
                clientPhoneSnapshot = sampleClients[3].phone,
                clientWhatsappSnapshot = sampleClients[3].whatsapp,
                serviceId = insertedServiceIds[2],
                serviceNameSnapshot = "Barba",
                serviceDurationMinutes = 30,
                servicePriceArs = 9000.0,
                dateIso = pastDay1,
                startMinuteOfDay = 19 * 60,
                endMinuteOfDay = 19 * 60 + 30,
                status = AppointmentStatus.CANCELADO.name,
                notes = "Reprograma para esta semana."
            )
        )
        val apptIds = sampleAppointments.map { dao.insertAppointment(it) }

        dao.insertRating(
            RatingEntity(
                appointmentId = apptIds[6],
                ratingToken = "demo-token-1",
                clientName = sampleClients[0].fullName,
                attendedDateIso = pastDay1,
                serviceName = "Corte y barba",
                stars = 5,
                comment = "Impecable el degrade y la atención con toalla caliente.",
                createdAtMillis = now - 2 * 86_400_000L
            )
        )
        dao.insertRating(
            RatingEntity(
                appointmentId = apptIds[7],
                ratingToken = "demo-token-2",
                clientName = sampleClients[1].fullName,
                attendedDateIso = pastDay2,
                serviceName = "Corte de cabello",
                stars = 5,
                comment = "Puntualidad total y muy buena onda.",
                createdAtMillis = now - 5 * 86_400_000L
            )
        )

        dao.insertActivity(
            ActivityLogEntity(
                type = "APPOINTMENT_CREATED",
                title = "Turno registrado: Juan Pérez",
                subtitle = "${ArgentinaTimeUtils.formatIsoToDisplay(activeDayIso)} · ${ArgentinaTimeUtils.formatMinutes(baseStart)} hs · Corte y barba",
                createdAtMillis = now - 5 * 60_000L
            )
        )
        dao.insertActivity(
            ActivityLogEntity(
                type = "APPOINTMENT_CANCELLED",
                title = "Turno cancelado: Fabián Torres",
                subtitle = "${ArgentinaTimeUtils.formatIsoToDisplay(pastDay1)} · 19:00 hs · Barba",
                createdAtMillis = now - 18 * 60_000L
            )
        )
        dao.insertActivity(
            ActivityLogEntity(
                type = "CLIENT_ADDED",
                title = "Cliente agregado: Matías Sosa",
                subtitle = "Tel: 11 6780-1122",
                createdAtMillis = now - 35 * 60_000L
            )
        )
    }

    // --- Authentication ---
    suspend fun verifyAdminCredentials(username: String, password: String): Boolean {
        val config = dao.getShopConfigOnce() ?: return false
        return config.adminUsername.equals(username.trim(), ignoreCase = false) &&
            config.adminPasswordHash == hashPassword(password)
    }

    suspend fun updateAdminCredentials(
        newUsername: String,
        newPassword: String?,
        requireLoginOnStart: Boolean
    ): Result<Unit> = runSafe {
        val current = dao.getShopConfigOnce() ?: error("Configuración no inicializada")
        val cleanUser = newUsername.trim()
        require(cleanUser.length >= 3) { "El usuario debe tener al menos 3 caracteres." }
        val passwordHash = if (!newPassword.isNullOrBlank()) {
            require(newPassword.length >= 4) { "La contraseña debe tener al menos 4 caracteres." }
            hashPassword(newPassword)
        } else {
            current.adminPasswordHash
        }
        dao.upsertShopConfig(
            current.copy(
                adminUsername = cleanUser,
                adminPasswordHash = passwordHash,
                requireLoginOnStart = requireLoginOnStart
            )
        )
        logActivity("CONFIG_UPDATED", "Seguridad actualizada", "Usuario admin: $cleanUser")
    }

    // --- Shop Settings ---
    suspend fun saveShopInfo(
        shopName: String,
        contactPhone: String,
        whatsappNumber: String,
        logoPath: String?
    ): Result<Unit> = runSafe {
        val current = dao.getShopConfigOnce() ?: error("Configuración no inicializada")
        val cleanName = shopName.trim()
        require(cleanName.isNotEmpty()) { "El nombre de la barbería no puede estar vacío." }
        require(contactPhone.filter { it.isDigit() }.length >= 8) { "Ingresá un teléfono de contacto válido." }
        require(whatsappNumber.filter { it.isDigit() }.length >= 8) { "Ingresá un WhatsApp de contacto válido." }
        dao.upsertShopConfig(
            current.copy(
                shopName = cleanName,
                contactPhone = contactPhone.trim(),
                whatsappNumber = whatsappNumber.trim(),
                logoPath = logoPath
            )
        )
        logActivity("CONFIG_UPDATED", "Datos del local actualizados", cleanName)
    }

    suspend fun saveCustomLogoFromUri(uri: Uri): Result<String> = runSafe {
        val inputStream = appContext.contentResolver.openInputStream(uri)
            ?: error("No se pudo abrir la imagen seleccionada.")
        val targetFile = File(appContext.filesDir, "barberia_custom_logo_${System.currentTimeMillis()}.jpg")
        // Remove previous custom logos
        appContext.filesDir.listFiles { f -> f.name.startsWith("barberia_custom_logo_") }?.forEach {
            it.delete()
        }
        inputStream.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val current = dao.getShopConfigOnce()
        if (current != null) {
            dao.upsertShopConfig(current.copy(logoPath = targetFile.absolutePath))
        }
        targetFile.absolutePath
    }

    suspend fun clearCustomLogo(): Result<Unit> = runSafe {
        val current = dao.getShopConfigOnce() ?: return@runSafe
        current.logoPath?.let { path -> File(path).takeIf { it.exists() }?.delete() }
        dao.upsertShopConfig(current.copy(logoPath = null))
    }

    suspend fun saveSchedules(schedules: List<DaySchedule>): Result<Unit> = runSafe {
        val current = dao.getShopConfigOnce() ?: error("Configuración no inicializada")
        schedules.forEach { day ->
            if (day.isOpen) {
                require(day.shifts.isNotEmpty()) {
                    "Agregá al menos una franja horaria para ${ArgentinaTimeUtils.dayNameSpanish(day.dayOfWeekIso)}."
                }
                day.shifts.forEach { s ->
                    require(s.endMinute > s.startMinute) {
                        "La hora de cierre debe ser posterior a la apertura (${ArgentinaTimeUtils.dayNameSpanish(day.dayOfWeekIso)})."
                    }
                }
            }
        }
        val json = AvailabilityEngine.serializeSchedules(schedules)
        dao.upsertShopConfig(current.copy(scheduleJson = json))
        logActivity("CONFIG_UPDATED", "Horarios de atención actualizados", "Reglas semanales guardadas")
    }

    suspend fun saveTemplates(
        confirmTemplate: String,
        cancelTemplate: String,
        reminderTemplate: String,
        ratingTemplate: String
    ): Result<Unit> = runSafe {
        val current = dao.getShopConfigOnce() ?: error("Configuración no inicializada")
        require(confirmTemplate.isNotBlank() && cancelTemplate.isNotBlank()) {
            "Las plantillas principales no pueden estar vacías."
        }
        dao.upsertShopConfig(
            current.copy(
                confirmTemplate = confirmTemplate.trim(),
                cancelTemplate = cancelTemplate.trim(),
                reminderTemplate = reminderTemplate.trim(),
                ratingTemplate = ratingTemplate.trim()
            )
        )
        logActivity("CONFIG_UPDATED", "Mensajes de WhatsApp actualizados", "Plantillas guardadas")
    }

    // --- Services ---
    suspend fun saveService(
        id: Long?,
        name: String,
        description: String,
        priceArs: Double,
        durationMinutes: Int,
        active: Boolean
    ): Result<Long> = runSafe {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "El nombre del servicio es obligatorio." }
        require(priceArs >= 0) { "El precio debe ser mayor o igual a 0." }
        require(durationMinutes in 5..360) { "La duración debe estar entre 5 y 360 minutos." }

        if (id == null || id == 0L) {
            val newId = dao.insertService(
                BarberServiceEntity(
                    name = cleanName,
                    description = description.trim(),
                    priceArs = priceArs,
                    durationMinutes = durationMinutes,
                    active = active
                )
            )
            logActivity("SERVICE_ADDED", "Servicio creado: $cleanName", "${durationMinutes} min · ${ArgentinaTimeUtils.formatArs(priceArs)}")
            newId
        } else {
            val existing = dao.getServiceById(id) ?: error("Servicio no encontrado.")
            dao.updateService(
                existing.copy(
                    name = cleanName,
                    description = description.trim(),
                    priceArs = priceArs,
                    durationMinutes = durationMinutes,
                    active = active
                )
            )
            logActivity("SERVICE_UPDATED", "Servicio actualizado: $cleanName", "${durationMinutes} min · ${ArgentinaTimeUtils.formatArs(priceArs)}")
            id
        }
    }

    suspend fun toggleServiceActive(service: BarberServiceEntity): Result<Unit> = runSafe {
        dao.updateService(service.copy(active = !service.active))
    }

    suspend fun deleteService(service: BarberServiceEntity): Result<Unit> = runSafe {
        dao.deleteServiceById(service.id)
        logActivity("SERVICE_DELETED", "Servicio eliminado: ${service.name}", "Catálogo actualizado")
    }

    // --- Clients ---
    suspend fun saveClient(
        id: Long?,
        fullName: String,
        phone: String,
        whatsapp: String,
        notes: String,
        active: Boolean = true
    ): Result<ClientEntity> = runSafe {
        val cleanName = fullName.trim()
        require(cleanName.length >= 2) { "Ingresá el nombre y apellido del cliente." }
        val cleanPhone = phone.trim()
        val normalized = WaMeWhatsAppGateway.normalizePhoneForStorage(cleanPhone)
        require(normalized.length >= 8) { "Ingresá un número de teléfono válido (mínimo 8 dígitos)." }

        val cleanWa = whatsapp.trim().ifBlank { cleanPhone }
        require(WaMeWhatsAppGateway.normalizePhoneForStorage(cleanWa).length >= 8) {
            "Ingresá un número de WhatsApp válido."
        }

        val duplicate = dao.findClientByNormalizedPhone(normalized)
        if (duplicate != null && duplicate.id != (id ?: 0L)) {
            throw IllegalStateException(
                "Ya existe un cliente registrado con ese teléfono (${duplicate.fullName})."
            )
        }

        if (id == null || id == 0L) {
            val entity = ClientEntity(
                fullName = cleanName,
                phone = cleanPhone,
                whatsapp = cleanWa,
                normalizedPhone = normalized,
                notes = notes.trim(),
                active = active
            )
            val newId = dao.insertClient(entity)
            logActivity("CLIENT_ADDED", "Cliente agregado: $cleanName", "Tel: $cleanPhone")
            entity.copy(id = newId)
        } else {
            val existing = dao.getClientById(id) ?: error("Cliente no encontrado.")
            val updated = existing.copy(
                fullName = cleanName,
                phone = cleanPhone,
                whatsapp = cleanWa,
                normalizedPhone = normalized,
                notes = notes.trim(),
                active = active
            )
            dao.updateClient(updated)
            logActivity("CLIENT_UPDATED", "Cliente editado: $cleanName", "Tel: $cleanPhone")
            updated
        }
    }

    suspend fun checkClientDeleteImpact(clientId: Long): ClientDeleteCheck = withContext(Dispatchers.IO) {
        val count = dao.countAppointmentsForClient(clientId)
        if (count > 0) ClientDeleteCheck.HasHistory(count) else ClientDeleteCheck.CanDeleteCleanly
    }

    suspend fun deactivateClient(client: ClientEntity): Result<Unit> = runSafe {
        dao.updateClient(client.copy(active = false))
        logActivity("CLIENT_DEACTIVATED", "Cliente desactivado: ${client.fullName}", "Se conservó su historial de turnos")
    }

    suspend fun reactivateClient(client: ClientEntity): Result<Unit> = runSafe {
        dao.updateClient(client.copy(active = true))
        logActivity("CLIENT_REACTIVATED", "Cliente reactivado: ${client.fullName}", "Disponible para nuevos turnos")
    }

    suspend fun deleteClientPermanently(client: ClientEntity): Result<Unit> = runSafe {
        dao.deleteClientById(client.id)
        logActivity("CLIENT_DELETED", "Cliente eliminado: ${client.fullName}", "Registro removido")
    }

    // --- Appointments ---
    suspend fun saveAppointment(
        editingId: Long?,
        clientId: Long,
        serviceId: Long,
        dateIso: String,
        startMinuteOfDay: Int,
        status: AppointmentStatus,
        notes: String
    ): Result<AppointmentEntity> = runSafe {
        val client = dao.getClientById(clientId) ?: error("Seleccioná un cliente válido.")
        require(client.active) { "El cliente está desactivado. Reactivalo antes de agendar." }
        val service = dao.getServiceById(serviceId) ?: error("Seleccioná un servicio válido.")
        val config = dao.getShopConfigOnce() ?: error("Configuración no inicializada.")
        val schedules = AvailabilityEngine.parseSchedules(config.scheduleJson)

        val sameDayAppointments = dao.getAppointmentsByDate(dateIso).map {
            ExistingSlotInterval(it.id, it.startMinuteOfDay, it.endMinuteOfDay, it.status)
        }

        if (status != AppointmentStatus.CANCELADO) {
            val validationError = AvailabilityEngine.validateSlotSelection(
                dateIso = dateIso,
                startMinute = startMinuteOfDay,
                durationMinutes = service.durationMinutes,
                schedules = schedules,
                existingAppointments = sameDayAppointments,
                ignoreAppointmentId = editingId
            )
            if (validationError != null) {
                throw IllegalStateException(validationError)
            }
        }

        val endMinute = startMinuteOfDay + service.durationMinutes
        val now = System.currentTimeMillis()

        if (editingId == null || editingId == 0L) {
            val token = if (status == AppointmentStatus.FINALIZADO) generateRatingToken() else null
            val entity = AppointmentEntity(
                clientId = client.id,
                clientNameSnapshot = client.fullName,
                clientPhoneSnapshot = client.phone,
                clientWhatsappSnapshot = client.whatsapp,
                serviceId = service.id,
                serviceNameSnapshot = service.name,
                serviceDurationMinutes = service.durationMinutes,
                servicePriceArs = service.priceArs,
                dateIso = dateIso,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinute,
                status = status.name,
                notes = notes.trim(),
                ratingToken = token,
                isRated = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val newId = dao.insertAppointment(entity)
            logActivity(
                "APPOINTMENT_CREATED",
                "Turno registrado: ${client.fullName}",
                "${ArgentinaTimeUtils.formatIsoToDisplay(dateIso)} · ${ArgentinaTimeUtils.formatMinutes(startMinuteOfDay)} hs · ${service.name}"
            )
            entity.copy(id = newId)
        } else {
            val existing = dao.getAppointmentById(editingId) ?: error("Turno no encontrado.")
            val token = existing.ratingToken ?: if (status == AppointmentStatus.FINALIZADO) generateRatingToken() else null
            val updated = existing.copy(
                clientId = client.id,
                clientNameSnapshot = client.fullName,
                clientPhoneSnapshot = client.phone,
                clientWhatsappSnapshot = client.whatsapp,
                serviceId = service.id,
                serviceNameSnapshot = service.name,
                serviceDurationMinutes = service.durationMinutes,
                servicePriceArs = service.priceArs,
                dateIso = dateIso,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinute,
                status = status.name,
                notes = notes.trim(),
                ratingToken = token,
                updatedAtMillis = now
            )
            dao.updateAppointment(updated)
            logActivity(
                "APPOINTMENT_UPDATED",
                "Turno modificado: ${client.fullName}",
                "${ArgentinaTimeUtils.formatIsoToDisplay(dateIso)} · ${ArgentinaTimeUtils.formatMinutes(startMinuteOfDay)} hs · ${status.label}"
            )
            updated
        }
    }

    suspend fun cancelAppointment(appointment: AppointmentEntity): Result<AppointmentEntity> = runSafe {
        val updated = appointment.copy(
            status = AppointmentStatus.CANCELADO.name,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateAppointment(updated)
        logActivity(
            "APPOINTMENT_CANCELLED",
            "Turno cancelado: ${appointment.clientNameSnapshot}",
            "${ArgentinaTimeUtils.formatIsoToDisplay(appointment.dateIso)} · ${ArgentinaTimeUtils.formatMinutes(appointment.startMinuteOfDay)} hs · Horario liberado"
        )
        updated
    }

    suspend fun confirmAppointment(appointment: AppointmentEntity): Result<AppointmentEntity> = runSafe {
        val updated = appointment.copy(
            status = AppointmentStatus.CONFIRMADO.name,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateAppointment(updated)
        logActivity(
            "APPOINTMENT_UPDATED",
            "Turno confirmado: ${appointment.clientNameSnapshot}",
            "${ArgentinaTimeUtils.formatIsoToDisplay(appointment.dateIso)} · ${ArgentinaTimeUtils.formatMinutes(appointment.startMinuteOfDay)} hs"
        )
        updated
    }

    suspend fun finishAppointment(appointment: AppointmentEntity): Result<AppointmentEntity> = runSafe {
        val token = appointment.ratingToken ?: generateRatingToken()
        val updated = appointment.copy(
            status = AppointmentStatus.FINALIZADO.name,
            ratingToken = token,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateAppointment(updated)
        logActivity(
            "APPOINTMENT_FINISHED",
            "Turno finalizado: ${appointment.clientNameSnapshot}",
            "${appointment.serviceNameSnapshot} · Enlace de calificación generado"
        )
        updated
    }

    // --- WhatsApp Audit ---
    suspend fun recordWhatsAppConfirmed(
        clientName: String,
        kindLabel: String
    ): Result<Unit> = runSafe {
        logActivity("WHATSAPP_SENT", "WhatsApp confirmado: $clientName", kindLabel)
    }

    // --- Single-Use Ratings ---
    suspend fun inspectRatingToken(token: String): RatingLinkCheckResult = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        val shopName = dao.getShopConfigOnce()?.shopName ?: "ValenBarbers"
        if (cleanToken.isEmpty()) return@withContext RatingLinkCheckResult.NotFound

        val existingRating = dao.getRatingByToken(cleanToken)
        if (existingRating != null) {
            return@withContext RatingLinkCheckResult.AlreadyRated(existingRating, shopName)
        }
        val appointment = dao.getAppointmentByRatingToken(cleanToken)
            ?: return@withContext RatingLinkCheckResult.NotFound

        if (appointment.isRated) {
            return@withContext RatingLinkCheckResult.AlreadyRated(null, shopName)
        }
        RatingLinkCheckResult.Valid(appointment, shopName)
    }

    suspend fun submitRatingForToken(
        token: String,
        stars: Int,
        comment: String
    ): Result<RatingEntity> = runSafe {
        require(stars in 1..5) { "Elegí entre 1 y 5 estrellas." }
        val cleanToken = token.trim()
        require(cleanToken.isNotEmpty()) { "Enlace de calificación inválido." }

        val existingRating = dao.getRatingByToken(cleanToken)
        if (existingRating != null) {
            throw IllegalStateException("Este turno ya fue calificado anteriormente.")
        }
        val appointment = dao.getAppointmentByRatingToken(cleanToken)
            ?: throw IllegalStateException("No encontramos un turno asociado a este enlace.")

        if (appointment.isRated) {
            throw IllegalStateException("Este servicio ya recibió su calificación.")
        }

        val rating = RatingEntity(
            appointmentId = appointment.id,
            ratingToken = cleanToken,
            clientName = appointment.clientNameSnapshot,
            attendedDateIso = appointment.dateIso,
            serviceName = appointment.serviceNameSnapshot,
            stars = stars,
            comment = comment.trim()
        )
        dao.submitRatingAndMarkAppointment(rating, appointment)
        logActivity(
            "RATING_RECEIVED",
            "Nueva calificación ($stars★): ${appointment.clientNameSnapshot}",
            appointment.serviceNameSnapshot
        )
        rating
    }

    private suspend fun logActivity(type: String, title: String, subtitle: String) {
        dao.insertActivity(
            ActivityLogEntity(
                type = type,
                title = title,
                subtitle = subtitle
            )
        )
    }

    private fun generateRatingToken(): String =
        UUID.randomUUID().toString().replace("-", "").take(12)

    private suspend fun <T> runSafe(block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    companion object {
        fun hashPassword(raw: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(raw.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
