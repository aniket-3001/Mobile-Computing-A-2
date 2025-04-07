package com.example.assignment_2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FlightViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FlightRepository

    init {
        val flightDAO = FlightDatabase.getDatabase(application).flightDAO()
        repository = FlightRepository(flightDAO)
    }

    fun insert(flight: FlightData) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insert(flight)
        }
    }

    suspend fun getFlightByNumberAndDate(flightNumber: String, date: String): FlightData? {
        return repository.getFlightByNumberAndDate(flightNumber, date)
    }
    
    suspend fun getAllFlights(): List<FlightData> {
        return repository.getAllFlights()
    }
    
    suspend fun getFlightsForRoute(departureAirport: String, arrivalAirport: String): List<FlightData> {
        return repository.getFlightsForRoute(departureAirport, arrivalAirport)
    }
    
    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        return repository.getAverageFlightInfo(departureAirport, arrivalAirport)
    }
}
