package com.example.assignment_2

import android.util.Log
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Dao
interface FlightDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlightData(flightData: FlightData) {
        Log.d("FlightDAO", "Inserting flight data: $flightData")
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
    suspend fun getFlightsForRoute(departureAirport: String, arrivalAirport: String): List<FlightData>

    @Query("SELECT * FROM flight_data WHERE flightNumber = :flightNumber AND date = :date")
    suspend fun getFlightDataByNumberAndDateInternal(flightNumber: String, date: String): FlightData?

    @Query("SELECT * FROM flight_data")
    suspend fun getAllFlightDataInternal(): List<FlightData>
    
    @Query("SELECT AVG(CAST(flightDuration AS REAL)) FROM flight_data WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport")
    suspend fun getAverageFlightDuration(departureAirport: String, arrivalAirport: String): Double?
    
    @Query("SELECT AVG(CAST(delay AS REAL)) FROM flight_data WHERE departureAirport = :departureAirport AND arrivalAirport = :arrivalAirport")
    suspend fun getAverageDelay(departureAirport: String, arrivalAirport: String): Double?

    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        val avgDuration = getAverageFlightDuration(departureAirport, arrivalAirport) ?: 0.0
        val avgDelay = getAverageDelay(departureAirport, arrivalAirport) ?: 0.0
        
        return FlightAverageInfo(
            averageDuration = formatMinutes(avgDuration),
            averageDelay = formatMinutes(avgDelay)
        )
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