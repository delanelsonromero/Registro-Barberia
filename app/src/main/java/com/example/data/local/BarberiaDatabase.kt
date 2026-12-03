package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ActivityLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.BarberServiceEntity
import com.example.data.model.ClientEntity
import com.example.data.model.RatingEntity
import com.example.data.model.ShopConfigEntity

@Database(
    entities = [
        ShopConfigEntity::class,
        BarberServiceEntity::class,
        ClientEntity::class,
        AppointmentEntity::class,
        RatingEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BarberiaDatabase : RoomDatabase() {
    abstract fun barberiaDao(): BarberiaDao

    companion object {
        @Volatile
        private var INSTANCE: BarberiaDatabase? = null

        fun getInstance(context: Context): BarberiaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BarberiaDatabase::class.java,
                    "barberia_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
