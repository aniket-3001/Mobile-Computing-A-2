package com.example.assignment_2

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface FlightInterface {

    @GET("flights")
    fun getFlightByNumber(
        @Query("access_key") accessKey: String,
        @Query("flight_number") flightNumber: String
    ): Call<ResponseBody>
    
    @GET("flights")
    fun getFlightsByRoute(
        @Query("access_key") accessKey: String,
        @Query("dep_iata") departureAirport: String,
        @Query("arr_iata") arrivalAirport: String
    ): Call<ResponseBody>
    
    companion object {
        const val API_KEY = "YOUR_API_KEY"
        const val BASE_URL = "http://api.aviationstack.com/v1/"
    }
}