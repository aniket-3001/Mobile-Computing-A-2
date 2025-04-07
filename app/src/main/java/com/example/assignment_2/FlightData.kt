package com.example.assignment_2

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flight_data", primaryKeys = ["flightNumber", "date"])
data class FlightData(
    val flightNumber: String,
    val departureAirport: String,
    val arrivalAirport: String,
    val scheduledDepartureTime: String,
    val scheduledArrivalTime: String,
    val actualDepartureTime: String,
    val actualArrivalTime: String,
    val status: String,
    val date: String,
    val flightDuration: String,
    val delay: String
)