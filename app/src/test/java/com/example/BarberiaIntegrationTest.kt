package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BarberiaDatabase
import com.example.data.model.AppointmentStatus
import com.example.data.repository.BarberiaRepository
import com.example.data.repository.ClientDeleteCheck
import com.example.data.repository.RatingLinkCheckResult
import com.example.domain.ArgentinaTimeUtils
import com.example.domain.AvailabilityEngine
import com.example.domain.WaMeWhatsAppGateway
import com.example.domain.WhatsAppMessageKind
import com.example.domain.WhatsAppTemplates
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BarberiaIntegrationTest {

    private lateinit var context: Context
    private lateinit var db: BarberiaDatabase
    private lateinit var repository: BarberiaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, BarberiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = BarberiaRepository(db.barberiaDao(), context)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `1_and_2_client_registration_duplicate_phone_guard_and_safe_deletion`() = runTest {
        repository.ensureSeeded()
        val cfg = repository.shopConfig.first()
        assertEquals("ValenBarbers", cfg?.shopName)
        assertEquals(false, cfg?.requireLoginOnStart)

        val created = repository.saveClient(
            id = null,
            fullName = "Carlos Méndez",
            phone = "11 9988-7766",
            whatsapp = "",
            notes = "Corte clásico"
        )
        assertTrue(created.isSuccess)
        val client = created.getOrThrow()

        // Duplicate phone must be rejected
        val duplicate = repository.saveClient(
            id = null,
            fullName = "Otro Carlos",
            phone = "+54 9 11 9988-7766",
            whatsapp = "",
            notes = ""
        )
        assertTrue(duplicate.isFailure)

        // Clean client without history can be deleted directly
        val checkClean = repository.checkClientDeleteImpact(client.id)
        assertEquals(ClientDeleteCheck.CanDeleteCleanly, checkClean)
        assertTrue(repository.deleteClientPermanently(client).isSuccess)
    }

    @Test
    fun `3_4_5_6_7_appointment_lifecycle_hours_overlap_and_cancellation_frees_slot`() = runTest {
        repository.ensureSeeded()
        val clients = repository.clients.first()
        val services = repository.services.first()
        val client = clients.first()
        val service45 = services.first { it.durationMinutes == 45 }

        // Find a future Monday (day 1) and Sunday (day 7)
        var mondayIso = ArgentinaTimeUtils.addDaysIso(ArgentinaTimeUtils.todayIso(), 1)
        while (ArgentinaTimeUtils.dayOfWeekIso(mondayIso) != 1) {
            mondayIso = ArgentinaTimeUtils.addDaysIso(mondayIso, 1)
        }
        val sundayIso = ArgentinaTimeUtils.addDaysIso(mondayIso, 6)
        val schedules = AvailabilityEngine.parseSchedules(repository.shopConfig.first()!!.scheduleJson)

        // 6a. Sunday must have zero available slots (closed)
        val sundaySlots = AvailabilityEngine.computeSlotsForDate(
            dateIso = sundayIso,
            serviceDurationMinutes = 45,
            schedules = schedules,
            existingAppointments = emptyList()
        )
        assertTrue(sundaySlots.isEmpty())

        // 6b. Outside shift on Monday (e.g. 13:00 during lunch break) must fail
        val outsideShift = repository.saveAppointment(
            editingId = null,
            clientId = client.id,
            serviceId = service45.id,
            dateIso = mondayIso,
            startMinuteOfDay = 13 * 60,
            status = AppointmentStatus.CONFIRMADO,
            notes = ""
        )
        assertTrue(outsideShift.isFailure)

        // 3. Register valid appointment on Monday 09:00
        val created = repository.saveAppointment(
            editingId = null,
            clientId = client.id,
            serviceId = service45.id,
            dateIso = mondayIso,
            startMinuteOfDay = 9 * 60,
            status = AppointmentStatus.CONFIRMADO,
            notes = "Puntual"
        )
        assertTrue(created.isSuccess)
        val appt = created.getOrThrow()

        // 7. Overlapping appointment at 09:30 must be rejected
        val overlap = repository.saveAppointment(
            editingId = null,
            clientId = clients[1].id,
            serviceId = service45.id,
            dateIso = mondayIso,
            startMinuteOfDay = 9 * 60 + 30,
            status = AppointmentStatus.PENDIENTE,
            notes = ""
        )
        assertTrue(overlap.isFailure)

        // 4. Modify appointment to 10:00
        val modified = repository.saveAppointment(
            editingId = appt.id,
            clientId = client.id,
            serviceId = service45.id,
            dateIso = mondayIso,
            startMinuteOfDay = 10 * 60,
            status = AppointmentStatus.CONFIRMADO,
            notes = "Reprogramado"
        )
        assertTrue(modified.isSuccess)
        assertEquals(10 * 60, modified.getOrThrow().startMinuteOfDay)

        // Check client delete protection when client has appointment history
        val historyCheck = repository.checkClientDeleteImpact(client.id)
        assertTrue(historyCheck is ClientDeleteCheck.HasHistory)

        // 5. Cancel appointment -> slot 10:00 becomes available again
        val cancelled = repository.cancelAppointment(modified.getOrThrow())
        assertTrue(cancelled.isSuccess)
        assertEquals(AppointmentStatus.CANCELADO.name, cancelled.getOrThrow().status)

        val rebook = repository.saveAppointment(
            editingId = null,
            clientId = clients[1].id,
            serviceId = service45.id,
            dateIso = mondayIso,
            startMinuteOfDay = 10 * 60,
            status = AppointmentStatus.CONFIRMADO,
            notes = "Tomó el turno liberado"
        )
        assertTrue(rebook.isSuccess)
    }

    @Test
    fun `8_whatsapp_wa_me_uri_and_personalized_templates`() {
        val gateway = WaMeWhatsAppGateway()
        val msg = WhatsAppTemplates.render(
            template = WhatsAppTemplates.DEFAULT_CONFIRMATION,
            clientName = "Juan Pérez",
            shopName = "ValenBarbers",
            dateDisplay = "16/11/2026",
            timeDisplay = "14:00",
            serviceName = "Corte y barba"
        )
        assertTrue(msg.contains("Juan Pérez"))
        assertTrue(msg.contains("ValenBarbers"))
        assertTrue(msg.contains("16/11/2026"))
        assertTrue(msg.contains("14:00"))

        val uri = gateway.buildWaMeUri("11 5432-1098", msg)
        assertNotNull(uri)
        assertTrue(uri.toString().startsWith("https://wa.me/5491154321098?text="))
    }

    @Test
    fun `9_and_10_single_use_rating_link_and_statistics`() = runTest {
        repository.ensureSeeded()
        val client = repository.clients.first().first()
        val service = repository.services.first().first()

        var tuesdayIso = ArgentinaTimeUtils.addDaysIso(ArgentinaTimeUtils.todayIso(), 1)
        while (ArgentinaTimeUtils.dayOfWeekIso(tuesdayIso) != 2) {
            tuesdayIso = ArgentinaTimeUtils.addDaysIso(tuesdayIso, 1)
        }

        val appt = repository.saveAppointment(
            editingId = null,
            clientId = client.id,
            serviceId = service.id,
            dateIso = tuesdayIso,
            startMinuteOfDay = 16 * 60,
            status = AppointmentStatus.CONFIRMADO,
            notes = ""
        ).getOrThrow()

        val finished = repository.finishAppointment(appt).getOrThrow()
        val token = finished.ratingToken
        assertNotNull(token)

        // Deep link token is valid before rating
        val beforeCheck = repository.inspectRatingToken(token!!)
        assertTrue(beforeCheck is RatingLinkCheckResult.Valid)

        // Submit 5-star rating
        val rated = repository.submitRatingForToken(token, 5, "Excelente corte!")
        assertTrue(rated.isSuccess)

        // Re-using same token must be blocked
        val afterCheck = repository.inspectRatingToken(token)
        assertTrue(afterCheck is RatingLinkCheckResult.AlreadyRated)
        val duplicateSubmit = repository.submitRatingForToken(token, 1, "Intento duplicado")
        assertTrue(duplicateSubmit.isFailure)

        // Verify ratings & appointments are persisted for statistics
        val allRatings = repository.ratings.first()
        assertTrue(allRatings.any { it.ratingToken == token && it.stars == 5 })
        val invalidTokenCheck = repository.inspectRatingToken("non-existent-token")
        assertEquals(RatingLinkCheckResult.NotFound, invalidTokenCheck)
        assertNull(appt.ratingToken)
    }
}
