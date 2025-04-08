package com.example.assignment_2

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel

class FlightViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FlightRepository

    init {
        val flightDAO = FlightDatabase.getDatabase(application).flightDAO()
        repository = FlightRepository(flightDAO)
    }

    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        return repository.getAverageFlightInfo(departureAirport, arrivalAirport)
    }
    
    suspend fun getAllFlightData(): List<FlightData> {
        return repository.getAllFlightData()
    }
    
    suspend fun insertFlight(flightData: FlightData) {
        Log.d("FlightViewModel", "Inserting flight: ${flightData.flightNumber}")
        repository.insert(flightData)
    }
}
