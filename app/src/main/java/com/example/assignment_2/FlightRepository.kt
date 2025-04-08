package com.example.assignment_2

class FlightRepository(private val flightDAO: FlightDAO) {

    suspend fun insert(flight: FlightData) {
        flightDAO.insertFlightData(flight)
    }

    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        return flightDAO.getAverageFlightInfo(departureAirport, arrivalAirport)
    }
}