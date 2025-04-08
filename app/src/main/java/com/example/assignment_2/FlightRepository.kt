package com.example.assignment_2

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Locale

class FlightRepository(private val flightDAO: FlightDAO) {

    suspend fun insert(flightData: FlightData) {
        // Validate flight data before insertion
        if (isValidFlightData(flightData)) {
            flightDAO.insertFlightData(flightData)
        } else {
            Log.w("RouteStats", "Skipping insertion of invalid flight data: $flightData")
        }
    }

    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        Log.d("RouteStats", "Repository: Getting average flight info for $departureAirport to $arrivalAirport")
        val result = flightDAO.getAverageFlightInfo(departureAirport, arrivalAirport)
        Log.d("RouteStats", "Repository: Result from DAO: $result")
        return result
    }
    
    suspend fun getAllFlightData(): List<FlightData> {
        val allFlights = flightDAO.getAllFlightData()
        Log.d("RouteStats", "Repository: Found ${allFlights.size} flights total")
        return allFlights
    }
    
    // Validate flight data before insertion
    private fun isValidFlightData(flightData: FlightData): Boolean {
        try {
            // Check for missing essential data
            if (flightData.flightNumber.isBlank() || 
                flightData.departureAirport.isBlank() || 
                flightData.arrivalAirport.isBlank()) {
                return false
            }
            
            // Parse the times
            val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val scheduledDeparture = dateFormat.parse(flightData.scheduledDepartureTime)
            val scheduledArrival = dateFormat.parse(flightData.scheduledArrivalTime)
            val actualDeparture = dateFormat.parse(flightData.actualDepartureTime)
            val actualArrival = dateFormat.parse(flightData.actualArrivalTime)
            
            // Check if times are valid and arrival is after departure
            if (scheduledDeparture == null || scheduledArrival == null || 
                actualDeparture == null || actualArrival == null) {
                return false
            }
            
            if (!scheduledArrival.after(scheduledDeparture) || !actualArrival.after(actualDeparture)) {
                Log.w("RouteStats", "Invalid flight times: arrival not after departure for ${flightData.flightNumber}")
                return false
            }
            
            // Validate duration is positive and reasonable (less than 24 hours)
            val duration = flightData.flightDuration.toIntOrNull() ?: -1
            if (duration <= 0 || duration > 24 * 60) {
                Log.w("RouteStats", "Invalid flight duration: $duration minutes for ${flightData.flightNumber}")
                return false
            }
            
            // Validate delay is reasonable (between -30 and 180 minutes)
            val delay = flightData.delay.toIntOrNull() ?: -1
            if (delay < -30 || delay > 180) {
                Log.w("RouteStats", "Invalid flight delay: $delay minutes for ${flightData.flightNumber}")
                return false
            }
            
            return true
        } catch (e: Exception) {
            Log.e("RouteStats", "Error validating flight data", e)
            return false
        }
    }
}