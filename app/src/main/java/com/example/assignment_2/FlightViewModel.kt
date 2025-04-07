package com.example.assignment_2

import android.app.Application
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
}
