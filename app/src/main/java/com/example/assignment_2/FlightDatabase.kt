package com.example.assignment_2

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [FlightData::class], version = 1, exportSchema = false)
abstract class FlightDatabase : RoomDatabase() {

    abstract fun flightDAO(): FlightDAO

    companion object {
        @Volatile
        private var INSTANCE: FlightDatabase? = null

        fun getDatabase(context: Context): FlightDatabase {
            val tempInstance = INSTANCE
            if (tempInstance != null) {
                Log.d("FlightDatabase", "Returning existing database instance")
                return tempInstance
            }
            synchronized(this) {
                Log.d("FlightDatabase", "Creating new database instance")
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FlightDatabase::class.java,
                    "Flight_DB"
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        Log.d("FlightDatabase", "Database created!")
                    }
                    
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        Log.d("FlightDatabase", "Database opened!")
                        db.query("SELECT COUNT(*) FROM flight_data").use { cursor ->
                            if (cursor.moveToFirst()) {
                                val count = cursor.getInt(0)
                                Log.d("FlightDatabase", "flight_data table has $count records")
                            }
                        }
                    }
                })
                .build()
                INSTANCE = instance
                return instance
            }
        }
    }
}