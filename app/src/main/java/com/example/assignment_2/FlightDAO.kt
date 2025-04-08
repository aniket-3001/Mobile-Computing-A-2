package com.example.assignment_2

import android.util.Log
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FlightDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlightDataInternal(flightData: FlightData)
    
    suspend fun insertFlightData(flightData: FlightData) {
        try {
            Log.d("FlightDAO", "Attempting to insert flight data: $flightData")
            insertFlightDataInternal(flightData)
            Log.d("FlightDAO", "Successfully inserted flight data for ${flightData.flightNumber}")
            
            // Verify insertion by querying the database
            val routeFlights = getFlightsForRoute(flightData.departureAirport, flightData.arrivalAirport)
            Log.d("FlightDAO", "After insert: ${routeFlights.size} flights for route ${flightData.departureAirport} to ${flightData.arrivalAirport}")
        } catch (e: Exception) {
            Log.e("FlightDAO", "Error inserting flight data", e)
        }
    }

    @Query("SELECT * FROM flight_data WHERE flightNumber = :flightNumber AND date = :date")
    suspend fun getFlightDataByNumberAndDate(flightNumber: String, date: String): FlightData? {
        val result = getFlightDataByNumberAndDateInternal(flightNumber, date)
        Log.d("FlightDAO", "Retrieved flight data for flight $flightNumber on date $date: $result")
        return result
    }

    @Query("SELECT * FROM flight_data")
    suspend fun getAllFlightData(): List<FlightData> {
        val result = getAllFlightDataInternal()
        Log.d("FlightDAO", "Retrieved all flight data: $result")
        return result
    }

    @Query("SELECT * FROM flight_data WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport")
    suspend fun getFlightsForRouteInternal(departureAirport: String, arrivalAirport: String): List<FlightData>
    
    suspend fun getFlightsForRoute(departureAirport: String, arrivalAirport: String): List<FlightData> {
        val flights = getFlightsForRouteInternal(departureAirport, arrivalAirport)
        Log.d("RouteStats", "Found ${flights.size} flights for route $departureAirport to $arrivalAirport")
        if (flights.isEmpty()) {
            // Let's also check all flights to see what routes are actually in the database
            val allFlights = getAllFlightData()
            val routes = allFlights.map { "${it.departureAirport} to ${it.arrivalAirport}" }.distinct()
            Log.d("RouteStats", "Available routes in database: $routes")
        } else {
            Log.d("RouteStats", "First few flights: ${flights.take(3)}")
        }
        return flights
    }

    @Query("SELECT * FROM flight_data WHERE flightNumber = :flightNumber AND date = :date")
    suspend fun getFlightDataByNumberAndDateInternal(flightNumber: String, date: String): FlightData?

    @Query("SELECT * FROM flight_data")
    suspend fun getAllFlightDataInternal(): List<FlightData>
    
    @Query("SELECT AVG(CAST(flightDuration AS REAL)) FROM flight_data WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport")
    suspend fun getAverageFlightDuration(departureAirport: String, arrivalAirport: String): Double?
    
    @Query("SELECT AVG(CAST(delay AS REAL)) FROM flight_data WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport")
    suspend fun getAverageDelay(departureAirport: String, arrivalAirport: String): Double?

    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        Log.d("RouteStats", "DAO: Getting average flight info for $departureAirport to $arrivalAirport")
        
        // First check if there's any data for this route
        val routeFlights = getFlightsForRoute(departureAirport, arrivalAirport)
        Log.d("RouteStats", "DAO: Found ${routeFlights.size} flights for route $departureAirport to $arrivalAirport")
        
        // Filter out invalid data with negative durations or extreme values
        val validFlights = routeFlights.filter { flight -> 
            val duration = flight.flightDuration.toDoubleOrNull() ?: 0.0
            duration > 0 && duration < 1500 // Reasonable limits: > 0 minutes and < 25 hours
        }
        
        Log.d("RouteStats", "DAO: Using ${validFlights.size} valid flights for calculations after filtering")
        
        // Calculate based on valid flights only
        var avgDuration = 0.0
        var avgDelay = 0.0
        
        if (validFlights.isNotEmpty()) {
            avgDuration = validFlights.map { it.flightDuration.toDoubleOrNull() ?: 0.0 }.average()
            avgDelay = validFlights.map { it.delay.toDoubleOrNull() ?: 0.0 }.average()
        }
        
        Log.d("RouteStats", "DAO: Raw values - avgDuration: $avgDuration, avgDelay: $avgDelay")
        
        val result = FlightAverageInfo(
            averageDuration = formatMinutes(avgDuration),
            averageDelay = formatMinutes(avgDelay)
        )
        
        Log.d("RouteStats", "DAO: Returning result: $result")
        return result
    }
    
    private fun formatMinutes(minutes: Double): String {
        val hours = (minutes / 60).toInt()
        val mins = (minutes % 60).toInt()
        return if (hours > 0) {
            "${hours}h ${mins}m"
        } else {
            "${mins}m"
        }
    }
}

data class FlightAverageInfo(
    val averageDuration: String,
    val averageDelay: String
)