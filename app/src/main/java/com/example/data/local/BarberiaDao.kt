package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.ActivityLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.BarberServiceEntity
import com.example.data.model.ClientEntity
import com.example.data.model.RatingEntity
import com.example.data.model.ShopConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BarberiaDao {

    // --- Shop Config ---
    @Query("SELECT * FROM shop_config WHERE id = 1")
    fun observeShopConfig(): Flow<ShopConfigEntity?>

    @Query("SELECT * FROM shop_config WHERE id = 1")
    suspend fun getShopConfigOnce(): ShopConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopConfig(config: ShopConfigEntity)

    // --- Services ---
    @Query("SELECT * FROM services ORDER BY active DESC, name ASC")
    fun observeAllServices(): Flow<List<BarberServiceEntity>>

    @Query("SELECT * FROM services WHERE id = :id")
    suspend fun getServiceById(id: Long): BarberServiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: BarberServiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(services: List<BarberServiceEntity>)

    @Update
    suspend fun updateService(service: BarberServiceEntity)

    @Query("DELETE FROM services WHERE id = :id")
    suspend fun deleteServiceById(id: Long)

    // --- Clients ---
    @Query("SELECT * FROM clients ORDER BY active DESC, fullName ASC")
    fun observeAllClients(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE id = :id")
    suspend fun getClientById(id: Long): ClientEntity?

    @Query("SELECT * FROM clients WHERE normalizedPhone = :normalizedPhone LIMIT 1")
    suspend fun findClientByNormalizedPhone(normalizedPhone: String): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertClient(client: ClientEntity): Long

    @Update
    suspend fun updateClient(client: ClientEntity)

    @Query("DELETE FROM clients WHERE id = :id")
    suspend fun deleteClientById(id: Long)

    @Query("SELECT COUNT(*) FROM appointments WHERE clientId = :clientId")
    suspend fun countAppointmentsForClient(clientId: Long): Int

    // --- Appointments ---
    @Query("SELECT * FROM appointments ORDER BY dateIso DESC, startMinuteOfDay ASC")
    fun observeAllAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE dateIso = :dateIso ORDER BY startMinuteOfDay ASC")
    suspend fun getAppointmentsByDate(dateIso: String): List<AppointmentEntity>

    @Query("SELECT * FROM appointments WHERE id = :id")
    suspend fun getAppointmentById(id: Long): AppointmentEntity?

    @Query("SELECT * FROM appointments WHERE ratingToken = :token LIMIT 1")
    suspend fun getAppointmentByRatingToken(token: String): AppointmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)

    @Query("DELETE FROM appointments WHERE id = :id")
    suspend fun deleteAppointmentById(id: Long)

    // --- Ratings ---
    @Query("SELECT * FROM ratings ORDER BY createdAtMillis DESC")
    fun observeAllRatings(): Flow<List<RatingEntity>>

    @Query("SELECT * FROM ratings WHERE ratingToken = :token LIMIT 1")
    suspend fun getRatingByToken(token: String): RatingEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRating(rating: RatingEntity): Long

    @Transaction
    suspend fun submitRatingAndMarkAppointment(rating: RatingEntity, appointment: AppointmentEntity) {
        insertRating(rating)
        updateAppointment(appointment.copy(isRated = true, updatedAtMillis = System.currentTimeMillis()))
    }

    // --- Activity Logs ---
    @Query("SELECT * FROM activity_logs ORDER BY createdAtMillis DESC LIMIT 25")
    fun observeRecentActivities(): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insertActivity(log: ActivityLogEntity)
}
