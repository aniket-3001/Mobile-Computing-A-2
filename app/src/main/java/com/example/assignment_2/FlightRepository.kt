package com.example.assignment_2

class FlightRepository(private val flightDAO: FlightDAO) {

    suspend fun insert(flight: FlightData) {
        flightDAO.insertFlightData(flight)
    }

    suspend fun getFlightByNumberAndDate(flightNumber: String, date: String): FlightData? {
        return flightDAO.getFlightDataByNumberAndDate(flightNumber, date)
    }
    
    suspend fun getAllFlights(): List<FlightData> {
        return flightDAO.getAllFlightData()
    }
    
    suspend fun getFlightsForRoute(departureAirport: String, arrivalAirport: String): List<FlightData> {
        return flightDAO.getFlightsForRoute(departureAirport, arrivalAirport)
    }
    
    suspend fun getAverageFlightInfo(departureAirport: String, arrivalAirport: String): FlightAverageInfo {
        return flightDAO.getAverageFlightInfo(departureAirport, arrivalAirport)
    }
}