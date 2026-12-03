package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.BarberServiceEntity
import com.example.data.model.ClientEntity
import com.example.data.model.RatingEntity
import com.example.data.model.ShopConfigEntity
import com.example.data.repository.BarberiaRepository
import com.example.data.repository.ClientDeleteCheck
import com.example.data.repository.RatingLinkCheckResult
import com.example.domain.ArgentinaTimeUtils
import com.example.domain.AvailabilityEngine
import com.example.domain.DaySchedule
import com.example.domain.ExistingSlotInterval
import com.example.domain.PendingWhatsAppDispatch
import com.example.domain.SlotAvailability
import com.example.domain.WaMeWhatsAppGateway
import com.example.domain.WhatsAppMessageKind
import com.example.domain.WhatsAppMessagingGateway
import com.example.domain.WhatsAppTemplates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiFeedback(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val isError: Boolean = false
)

data class DashboardSummary(
    val todayAppointments: List<AppointmentEntity> = emptyList(),
    val upcomingAppointments: List<AppointmentEntity> = emptyList(),
    val todayCount: Int = 0,
    val upcomingCount: Int = 0,
    val confirmedCount: Int = 0,
    val pendingCount: Int = 0,
    val cancelledCount: Int = 0,
    val totalClientsCount: Int = 0
)

data class ServicePopularityStat(
    val serviceName: String,
    val count: Int,
    val revenueArs: Double
)

data class ClientFrequencyStat(
    val clientId: Long,
    val clientName: String,
    val visitsCount: Int,
    val phone: String
)

data class DailyChartPoint(
    val label: String,
    val count: Int
)

data class ReportsSummary(
    val dayTotal: Int = 0,
    val weekTotal: Int = 0,
    val monthTotal: Int = 0,
    val cancelledTotal: Int = 0,
    val newClientsMonth: Int = 0,
    val frequentClients: List<ClientFrequencyStat> = emptyList(),
    val topServices: List<ServicePopularityStat> = emptyList(),
    val weeklySeries: List<DailyChartPoint> = emptyList(),
    val averageRating: Double = 0.0,
    val totalRatings: Int = 0,
    val starDistribution: Map<Int, Int> = mapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0),
    val latestRatings: List<RatingEntity> = emptyList()
)

sealed interface RatingScreenState {
    data object Idle : RatingScreenState
    data object Loading : RatingScreenState
    data class Ready(val appointment: AppointmentEntity, val shopName: String) : RatingScreenState
    data class AlreadyRated(val existingRating: RatingEntity?, val shopName: String) : RatingScreenState
    data class Submitted(val rating: RatingEntity, val shopName: String) : RatingScreenState
    data object NotFound : RatingScreenState
}

class BarberiaViewModel(
    private val repository: BarberiaRepository,
    private val whatsAppGateway: WhatsAppMessagingGateway = WaMeWhatsAppGateway()
) : ViewModel() {

    private val _isBootstrapping = MutableStateFlow(true)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

    private val _feedback = MutableStateFlow<UiFeedback?>(null)
    val feedback: StateFlow<UiFeedback?> = _feedback.asStateFlow()

    private val _postActionWhatsAppOffer = MutableStateFlow<Pair<AppointmentEntity, WhatsAppMessageKind>?>(null)
    val postActionWhatsAppOffer: StateFlow<Pair<AppointmentEntity, WhatsAppMessageKind>?> =
        _postActionWhatsAppOffer.asStateFlow()

    private val _pendingWhatsAppConfirmation = MutableStateFlow<PendingWhatsAppDispatch?>(null)
    val pendingWhatsAppConfirmation: StateFlow<PendingWhatsAppDispatch?> =
        _pendingWhatsAppConfirmation.asStateFlow()

    private val _activeRatingToken = MutableStateFlow<String?>(null)
    val activeRatingToken: StateFlow<String?> = _activeRatingToken.asStateFlow()

    private val _ratingScreenState = MutableStateFlow<RatingScreenState>(RatingScreenState.Idle)
    val ratingScreenState: StateFlow<RatingScreenState> = _ratingScreenState.asStateFlow()

    val shopConfig: StateFlow<ShopConfigEntity?> = repository.shopConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val schedules: StateFlow<List<DaySchedule>> = repository.shopConfig
        .map { cfg -> AvailabilityEngine.parseSchedules(cfg?.scheduleJson.orEmpty()) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            AvailabilityEngine.defaultSchedules()
        )

    val services: StateFlow<List<BarberServiceEntity>> = repository.services
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val clients: StateFlow<List<ClientEntity>> = repository.clients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appointments: StateFlow<List<AppointmentEntity>> = repository.appointments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ratings: StateFlow<List<RatingEntity>> = repository.ratings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentActivities: StateFlow<List<ActivityLogEntity>> = repository.recentActivities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dashboardSummary: StateFlow<DashboardSummary> = combine(appointments, clients) { appts, cls ->
        val today = ArgentinaTimeUtils.todayIso()
        val nowMinute = ArgentinaTimeUtils.currentMinuteOfDay()
        val todayList = appts.filter { it.dateIso == today }.sortedBy { it.startMinuteOfDay }
        val upcomingList = appts.filter {
            it.status != AppointmentStatus.CANCELADO.name &&
                it.status != AppointmentStatus.FINALIZADO.name &&
                (it.dateIso > today || (it.dateIso == today && it.startMinuteOfDay >= nowMinute))
        }.sortedWith(compareBy({ it.dateIso }, { it.startMinuteOfDay }))

        DashboardSummary(
            todayAppointments = todayList,
            upcomingAppointments = upcomingList,
            todayCount = todayList.count { it.status != AppointmentStatus.CANCELADO.name },
            upcomingCount = upcomingList.size,
            confirmedCount = appts.count { it.status == AppointmentStatus.CONFIRMADO.name },
            pendingCount = appts.count { it.status == AppointmentStatus.PENDIENTE.name },
            cancelledCount = appts.count { it.status == AppointmentStatus.CANCELADO.name },
            totalClientsCount = cls.count { it.active }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardSummary())

    val reportsSummary: StateFlow<ReportsSummary> = combine(appointments, clients, ratings) { appts, cls, rts ->
        val today = ArgentinaTimeUtils.todayIso()
        val (weekStart, weekEnd) = ArgentinaTimeUtils.weekRangeIso(today)
        val (monthStart, monthEnd) = ArgentinaTimeUtils.monthRangeIso(today)
        val thirtyDaysAgo = System.currentTimeMillis() - 30L * 86_400_000L

        val nonCancelled = appts.filter { it.status != AppointmentStatus.CANCELADO.name }
        val dayTotal = nonCancelled.count { it.dateIso == today }
        val weekTotal = nonCancelled.count { it.dateIso in weekStart..weekEnd }
        val monthTotal = nonCancelled.count { it.dateIso in monthStart..monthEnd }
        val cancelledTotal = appts.count { it.status == AppointmentStatus.CANCELADO.name }
        val newClientsMonth = cls.count { it.registeredAtMillis >= thirtyDaysAgo }

        val visitsByClient = nonCancelled.groupBy { it.clientId }
        val frequentClients = cls.mapNotNull { c ->
            val count = visitsByClient[c.id]?.size ?: 0
            if (count > 0) ClientFrequencyStat(c.id, c.fullName, count, c.phone) else null
        }.sortedByDescending { it.visitsCount }.take(6)

        val topServices = nonCancelled.groupBy { it.serviceNameSnapshot }
            .map { (name, list) ->
                ServicePopularityStat(
                    serviceName = name,
                    count = list.size,
                    revenueArs = list.sumOf { it.servicePriceArs }
                )
            }
            .sortedByDescending { it.count }

        val weekDates = ArgentinaTimeUtils.weekDatesIso(today)
        val weeklySeries = weekDates.map { dateIso ->
            val dow = ArgentinaTimeUtils.dayOfWeekIso(dateIso)
            val shortLabel = ArgentinaTimeUtils.dayNameSpanish(dow).take(3)
            DailyChartPoint(
                label = shortLabel,
                count = nonCancelled.count { it.dateIso == dateIso }
            )
        }

        val totalRatings = rts.size
        val averageRating = if (totalRatings > 0) rts.map { it.stars }.average() else 0.0
        val dist = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
        rts.forEach { r ->
            val s = r.stars.coerceIn(1, 5)
            dist[s] = (dist[s] ?: 0) + 1
        }

        ReportsSummary(
            dayTotal = dayTotal,
            weekTotal = weekTotal,
            monthTotal = monthTotal,
            cancelledTotal = cancelledTotal,
            newClientsMonth = newClientsMonth,
            frequentClients = frequentClients,
            topServices = topServices,
            weeklySeries = weeklySeries,
            averageRating = averageRating,
            totalRatings = totalRatings,
            starDistribution = dist,
            latestRatings = rts.take(10)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ReportsSummary())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.shopConfig.collect { loaded ->
                if (loaded != null && _isBootstrapping.value) {
                    _isBootstrapping.value = false
                }
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun postFeedback(message: String, isError: Boolean = false) {
        _feedback.value = UiFeedback(message = message, isError = isError)
    }

    // --- Slot Calculation ---
    fun computeAvailableSlots(
        dateIso: String,
        serviceDurationMinutes: Int,
        editingAppointmentId: Long? = null
    ): List<SlotAvailability> {
        val currentAppointments = appointments.value
            .filter { it.dateIso == dateIso }
            .map { ExistingSlotInterval(it.id, it.startMinuteOfDay, it.endMinuteOfDay, it.status) }
        return AvailabilityEngine.computeSlotsForDate(
            dateIso = dateIso,
            serviceDurationMinutes = serviceDurationMinutes,
            schedules = schedules.value,
            existingAppointments = currentAppointments,
            ignoreAppointmentId = editingAppointmentId,
            allowPastToday = editingAppointmentId != null
        )
    }

    // --- Appointment Actions ---
    fun saveAppointment(
        editingId: Long?,
        clientId: Long,
        serviceId: Long,
        dateIso: String,
        startMinuteOfDay: Int,
        status: AppointmentStatus,
        notes: String,
        onSaved: (AppointmentEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.saveAppointment(
                editingId = editingId,
                clientId = clientId,
                serviceId = serviceId,
                dateIso = dateIso,
                startMinuteOfDay = startMinuteOfDay,
                status = status,
                notes = notes
            )
            res.onSuccess { saved ->
                val isNew = editingId == null || editingId == 0L
                postFeedback(if (isNew) "Turno registrado correctamente." else "Turno actualizado correctamente.")
                if (isNew && saved.status != AppointmentStatus.CANCELADO.name) {
                    _postActionWhatsAppOffer.value = saved to WhatsAppMessageKind.CONFIRMATION
                }
                onSaved(saved)
            }.onFailure { err ->
                postFeedback(err.message ?: "No se pudo guardar el turno.", isError = true)
            }
        }
    }

    fun cancelAppointment(appointment: AppointmentEntity) {
        viewModelScope.launch {
            repository.cancelAppointment(appointment)
                .onSuccess { cancelled ->
                    postFeedback("Turno cancelado. El horario quedó disponible nuevamente.")
                    _postActionWhatsAppOffer.value = cancelled to WhatsAppMessageKind.CANCELLATION
                }
                .onFailure { err ->
                    postFeedback(err.message ?: "Error al cancelar el turno.", isError = true)
                }
        }
    }

    fun confirmAppointment(appointment: AppointmentEntity) {
        viewModelScope.launch {
            repository.confirmAppointment(appointment)
                .onSuccess { confirmed ->
                    postFeedback("Turno confirmado.")
                    _postActionWhatsAppOffer.value = confirmed to WhatsAppMessageKind.CONFIRMATION
                }
                .onFailure { err ->
                    postFeedback(err.message ?: "Error al confirmar el turno.", isError = true)
                }
        }
    }

    fun finishAppointment(appointment: AppointmentEntity) {
        viewModelScope.launch {
            repository.finishAppointment(appointment)
                .onSuccess { finished ->
                    postFeedback("Turno finalizado. Enlace individual de calificación listo para WhatsApp.")
                    _postActionWhatsAppOffer.value = finished to WhatsAppMessageKind.RATING
                }
                .onFailure { err ->
                    postFeedback(err.message ?: "Error al finalizar el turno.", isError = true)
                }
        }
    }

    fun dismissWhatsAppOffer() {
        _postActionWhatsAppOffer.value = null
    }

    // --- Client Actions ---
    fun saveClient(
        id: Long?,
        fullName: String,
        phone: String,
        whatsapp: String,
        notes: String,
        onSaved: (ClientEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveClient(id, fullName, phone, whatsapp, notes)
                .onSuccess { client ->
                    postFeedback(if (id == null) "Cliente registrado correctamente." else "Cliente actualizado.")
                    onSaved(client)
                }
                .onFailure { err ->
                    postFeedback(err.message ?: "No se pudo guardar el cliente.", isError = true)
                }
        }
    }

    fun checkClientDeleteImpact(clientId: Long, onResult: (ClientDeleteCheck) -> Unit) {
        viewModelScope.launch {
            onResult(repository.checkClientDeleteImpact(clientId))
        }
    }

    fun deactivateClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.deactivateClient(client)
                .onSuccess { postFeedback("Cliente desactivado. Su historial fue conservado.") }
                .onFailure { postFeedback(it.message ?: "Error al desactivar.", isError = true) }
        }
    }

    fun reactivateClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.reactivateClient(client)
                .onSuccess { postFeedback("Cliente reactivado.") }
                .onFailure { postFeedback(it.message ?: "Error al reactivar.", isError = true) }
        }
    }

    fun deleteClientPermanently(client: ClientEntity) {
        viewModelScope.launch {
            repository.deleteClientPermanently(client)
                .onSuccess { postFeedback("Cliente eliminado permanentemente.") }
                .onFailure { postFeedback(it.message ?: "Error al eliminar cliente.", isError = true) }
        }
    }

    // --- Services ---
    fun saveService(
        id: Long?,
        name: String,
        description: String,
        priceArs: Double,
        durationMinutes: Int,
        active: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveService(id, name, description, priceArs, durationMinutes, active)
                .onSuccess {
                    postFeedback(if (id == null) "Servicio creado." else "Servicio actualizado.")
                    onSaved()
                }
                .onFailure { err ->
                    postFeedback(err.message ?: "No se pudo guardar el servicio.", isError = true)
                }
        }
    }

    fun toggleServiceActive(service: BarberServiceEntity) {
        viewModelScope.launch {
            repository.toggleServiceActive(service)
                .onSuccess {
                    postFeedback(if (!service.active) "Servicio activado." else "Servicio desactivado.")
                }
                .onFailure { postFeedback(it.message ?: "Error al cambiar estado.", isError = true) }
        }
    }

    fun deleteService(service: BarberServiceEntity) {
        viewModelScope.launch {
            repository.deleteService(service)
                .onSuccess { postFeedback("Servicio eliminado.") }
                .onFailure { postFeedback(it.message ?: "Error al eliminar servicio.", isError = true) }
        }
    }

    // --- Settings ---
    fun saveShopInfo(
        shopName: String,
        contactPhone: String,
        whatsappNumber: String,
        logoPath: String?
    ) {
        viewModelScope.launch {
            repository.saveShopInfo(shopName, contactPhone, whatsappNumber, logoPath)
                .onSuccess { postFeedback("Datos de la barbería guardados.") }
                .onFailure { postFeedback(it.message ?: "Error al guardar.", isError = true) }
        }
    }

    fun importCustomLogo(uri: Uri) {
        viewModelScope.launch {
            repository.saveCustomLogoFromUri(uri)
                .onSuccess { postFeedback("Logo actualizado correctamente.") }
                .onFailure { postFeedback(it.message ?: "No se pudo guardar el logo.", isError = true) }
        }
    }

    fun clearCustomLogo() {
        viewModelScope.launch {
            repository.clearCustomLogo()
                .onSuccess { postFeedback("Logo restaurado al emblema predeterminado.") }
        }
    }

    fun saveSchedules(schedules: List<DaySchedule>) {
        viewModelScope.launch {
            repository.saveSchedules(schedules)
                .onSuccess { postFeedback("Horarios comerciales actualizados.") }
                .onFailure { postFeedback(it.message ?: "Error en horarios.", isError = true) }
        }
    }

    fun saveTemplates(
        confirmTemplate: String,
        cancelTemplate: String,
        reminderTemplate: String,
        ratingTemplate: String
    ) {
        viewModelScope.launch {
            repository.saveTemplates(confirmTemplate, cancelTemplate, reminderTemplate, ratingTemplate)
                .onSuccess { postFeedback("Plantillas de WhatsApp actualizadas.") }
                .onFailure { postFeedback(it.message ?: "Error en plantillas.", isError = true) }
        }
    }

    // --- WhatsApp Flows ---
    fun buildMessageForAppointment(
        appointment: AppointmentEntity,
        kind: WhatsAppMessageKind
    ): String {
        val cfg = shopConfig.value
        val shopName = cfg?.shopName ?: "ValenBarbers"
        val dateDisplay = ArgentinaTimeUtils.formatIsoToDisplay(appointment.dateIso)
        val timeDisplay = ArgentinaTimeUtils.formatMinutes(appointment.startMinuteOfDay)
        val template = when (kind) {
            WhatsAppMessageKind.CONFIRMATION -> cfg?.confirmTemplate?.ifBlank { null }
                ?: WhatsAppTemplates.DEFAULT_CONFIRMATION
            WhatsAppMessageKind.CANCELLATION -> cfg?.cancelTemplate?.ifBlank { null }
                ?: WhatsAppTemplates.DEFAULT_CANCELLATION
            WhatsAppMessageKind.REMINDER -> cfg?.reminderTemplate?.ifBlank { null }
                ?: WhatsAppTemplates.DEFAULT_REMINDER
            WhatsAppMessageKind.RATING -> cfg?.ratingTemplate?.ifBlank { null }
                ?: WhatsAppTemplates.DEFAULT_RATING
            WhatsAppMessageKind.MANUAL -> "Hola, [NOMBRE]. Te escribimos de [NOMBRE DE LA BARBERÍA]."
        }
        val ratingLink = appointment.ratingToken?.let { WhatsAppTemplates.buildRatingDeepLink(it) }.orEmpty()
        return WhatsAppTemplates.render(
            template = template,
            clientName = appointment.clientNameSnapshot,
            shopName = shopName,
            dateDisplay = dateDisplay,
            timeDisplay = timeDisplay,
            serviceName = appointment.serviceNameSnapshot,
            ratingLink = ratingLink
        )
    }

    fun launchWhatsAppDispatch(
        context: Context,
        appointmentId: Long?,
        clientId: Long?,
        clientName: String,
        phoneNumber: String,
        kind: WhatsAppMessageKind,
        message: String
    ) {
        val result = whatsAppGateway.launchExternalWhatsApp(context, phoneNumber, message)
        result.onSuccess {
            // Do NOT simulate successful delivery: ask admin to confirm after returning from WhatsApp!
            _pendingWhatsAppConfirmation.value = PendingWhatsAppDispatch(
                appointmentId = appointmentId,
                clientId = clientId,
                clientName = clientName,
                phoneNumber = phoneNumber,
                messageKind = kind,
                preparedMessage = message
            )
        }.onFailure { err ->
            postFeedback(err.message ?: "No se pudo abrir WhatsApp.", isError = true)
        }
    }

    fun confirmWhatsAppSent(wasSent: Boolean) {
        val pending = _pendingWhatsAppConfirmation.value ?: return
        _pendingWhatsAppConfirmation.value = null
        if (wasSent) {
            viewModelScope.launch {
                repository.recordWhatsAppConfirmed(pending.clientName, pending.messageKind.label)
                postFeedback("Envío a ${pending.clientName} confirmado y registrado.")
            }
        } else {
            postFeedback("El mensaje no se marcó como enviado.", isError = false)
        }
    }

    // --- Deep Link Single-Use Rating ---
    fun openRatingDeepLink(token: String) {
        _activeRatingToken.value = token
        _ratingScreenState.value = RatingScreenState.Loading
        viewModelScope.launch {
            when (val res = repository.inspectRatingToken(token)) {
                is RatingLinkCheckResult.Valid -> {
                    _ratingScreenState.value = RatingScreenState.Ready(res.appointment, res.shopName)
                }
                is RatingLinkCheckResult.AlreadyRated -> {
                    _ratingScreenState.value = RatingScreenState.AlreadyRated(res.existingRating, res.shopName)
                }
                RatingLinkCheckResult.NotFound -> {
                    _ratingScreenState.value = RatingScreenState.NotFound
                }
            }
        }
    }

    fun submitRating(stars: Int, comment: String) {
        val token = _activeRatingToken.value ?: return
        val shopName = shopConfig.value?.shopName ?: "ValenBarbers"
        viewModelScope.launch {
            repository.submitRatingForToken(token, stars, comment)
                .onSuccess { rating ->
                    _ratingScreenState.value = RatingScreenState.Submitted(rating, shopName)
                    postFeedback("¡Calificación registrada con éxito!")
                }
                .onFailure { err ->
                    postFeedback(err.message ?: "No se pudo registrar la calificación.", isError = true)
                    // Refresh state in case it was already rated
                    openRatingDeepLink(token)
                }
        }
    }

    fun closeRatingDeepLink() {
        _activeRatingToken.value = null
        _ratingScreenState.value = RatingScreenState.Idle
    }

    class Factory(private val repository: BarberiaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BarberiaViewModel(repository) as T
        }
    }
}
