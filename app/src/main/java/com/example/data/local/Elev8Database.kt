package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CartItem::class,
        WishlistItem::class,
        SavedAddress::class,
        OrderEntity::class,
        UserProfile::class
    ],
    version = 1,
    exportSchema = false
)
abstract class Elev8Database : RoomDatabase() {
    abstract fun elev8Dao(): Elev8Dao

    companion object {
        @Volatile
        private var INSTANCE: Elev8Database? = null

        fun getDatabase(context: Context): Elev8Database {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    Elev8Database::class.java,
                    "elev8_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
