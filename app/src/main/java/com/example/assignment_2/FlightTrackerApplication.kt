package com.example.assignment_2

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FlightTrackerApplication : Application(), Configuration.Provider {
    
    // For application-wide coroutines
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    // Lazily initialize database
    val database by lazy { FlightDatabase.getDatabase(this) }
    val repository by lazy { FlightRepository(database.flightDAO()) }
    
    override fun onCreate() {
        super.onCreate()
        Log.d("FlightApp", "Application starting up")
        
        // Initialize the database early
        applicationScope.launch {
            try {
                // Add some test data to ensure database is working
                addTestDataIfEmpty()
            } catch (e: Exception) {
                Log.e("FlightApp", "Error initializing database", e)
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
    
    private suspend fun addTestDataIfEmpty() {
        Log.d("FlightApp", "Checking if test data is needed")
        val allFlights = repository.getAllFlightData()
        
        if (allFlights.isEmpty()) {
            Log.d("FlightApp", "Database is empty, adding test data")
            
            // Create a couple of test flights
            val testFlight1 = FlightData(
                flightNumber = "TEST123",
                departureAirport = "DEL",
                arrivalAirport = "SIN",
                scheduledDepartureTime = "2025-04-08T10:00:00",
                scheduledArrivalTime = "2025-04-08T14:00:00",
                actualDepartureTime = "2025-04-08T10:15:00",
                actualArrivalTime = "2025-04-08T14:30:00",
                status = "landed",
                date = "2025-04-08",
                flightDuration = "240",
                delay = "30"
            )
            
            val testFlight2 = FlightData(
                flightNumber = "TEST456",
                departureAirport = "DEL",
                arrivalAirport = "SIN",
                scheduledDepartureTime = "2025-04-08T16:00:00",
                scheduledArrivalTime = "2025-04-08T20:00:00",
                actualDepartureTime = "2025-04-08T16:30:00",
                actualArrivalTime = "2025-04-08T20:15:00",
                status = "landed",
                date = "2025-04-08",
                flightDuration = "240",
                delay = "15"
            )
            
            // Insert test flights
            try {
                repository.insert(testFlight1)
                repository.insert(testFlight2)
                Log.d("FlightApp", "Added test flights to database")
                
                // Verify
                val routeFlights = database.flightDAO().getFlightsForRoute("DEL", "SIN")
                Log.d("FlightApp", "Now there are ${routeFlights.size} flights for DEL to SIN")
            } catch (e: Exception) {
                Log.e("FlightApp", "Failed to add test data", e)
            }
        } else {
            Log.d("FlightApp", "Database already has ${allFlights.size} flights, no test data needed")
        }
    }
}