package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AppointmentStatus(val label: String) {
    CONFIRMADO("Confirmado"),
    PENDIENTE("Pendiente"),
    CANCELADO("Cancelado"),
    FINALIZADO("Finalizado");

    companion object {
        fun fromRaw(raw: String): AppointmentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDIENTE
    }
}

@Entity(tableName = "shop_config")
data class ShopConfigEntity(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "ValenBarbers",
    val logoPath: String? = null,
    val contactPhone: String = "+54 9 11 4567-8900",
    val whatsappNumber: String = "+54 9 11 4567-8900",
    val adminUsername: String = "admin",
    val adminPasswordHash: String = "",
    val requireLoginOnStart: Boolean = false,
    val scheduleJson: String = "",
    val confirmTemplate: String = "",
    val cancelTemplate: String = "",
    val reminderTemplate: String = "",
    val ratingTemplate: String = "",
    val seeded: Boolean = false
)

@Entity(tableName = "services")
data class BarberServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val priceArs: Double,
    val durationMinutes: Int,
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "clients",
    indices = [Index(value = ["normalizedPhone"])]
)
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val whatsapp: String,
    val normalizedPhone: String,
    val registeredAtMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val active: Boolean = true
)

@Entity(
    tableName = "appointments",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["clientId"]),
        Index(value = ["ratingToken"])
    ]
)
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val clientNameSnapshot: String,
    val clientPhoneSnapshot: String,
    val clientWhatsappSnapshot: String,
    val serviceId: Long,
    val serviceNameSnapshot: String,
    val serviceDurationMinutes: Int,
    val servicePriceArs: Double,
    val dateIso: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val status: String = AppointmentStatus.CONFIRMADO.name,
    val notes: String = "",
    val ratingToken: String? = null,
    val isRated: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ratings",
    indices = [Index(value = ["ratingToken"], unique = true)]
)
data class RatingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appointmentId: Long,
    val ratingToken: String,
    val clientName: String,
    val attendedDateIso: String,
    val serviceName: String,
    val stars: Int,
    val comment: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // APPOINTMENT_CREATED, APPOINTMENT_UPDATED, APPOINTMENT_CANCELLED, APPOINTMENT_FINISHED, CLIENT_ADDED, WHATSAPP_SENT, RATING_RECEIVED
    val title: String,
    val subtitle: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
