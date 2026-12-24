package com.example.expirytracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's Room database.
 *
 * It contains one table ([Item]) and gives the rest of the app access to [ItemDao].
 * exportSchema is false because this small project does not keep schema history files.
 */
@Database(entities = [Item::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    /** The ViewModel and the reminder worker use this to reach the items table. */
    abstract fun itemDao(): ItemDao

    companion object {
        private const val DATABASE_NAME = "expiry_tracker.db"

        // The whole app should share one database instance.
        @Volatile
        private var instance: AppDatabase? = null

        /** Returns the shared database, creating it the first time it is needed. */
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}
