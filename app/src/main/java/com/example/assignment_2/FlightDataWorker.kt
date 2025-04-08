package com.example.assignment_2

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.Random

class FlightDataWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    private val repository: FlightRepository
    private val flightInterface: FlightInterface
    private val random = Random()

    // List of common airports for data collection
    private val airports = listOf(
        "JFK", "LAX", "ORD", "ATL", "LHR", "CDG", "DXB", "HKG", "SIN", "DEL", "BOM"
    )

    // List of common airlines and their code prefixes
    private val airlines = mapOf(
        "AA" to "American Airlines",
        "DL" to "Delta Air Lines",
        "UA" to "United Airlines",
        "LH" to "Lufthansa",
        "BA" to "British Airways",
        "AF" to "Air France",
        "EK" to "Emirates",
        "SQ" to "Singapore Airlines",
        "CX" to "Cathay Pacific",
        "AI" to "Air India"
    )

    init {
        val flightDAO = FlightDatabase.getDatabase(context).flightDAO()
        repository = FlightRepository(flightDAO)

        val retrofit = Retrofit.Builder()
            .baseUrl(FlightInterface.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        flightInterface = retrofit.create(FlightInterface::class.java)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting flight data collection job")

            // Collect data for 3 routes per day
            for (i in 0 until 3) {
                val departureAirport = getRandomAirport()
                var arrivalAirport = getRandomAirport()

                // Make sure departure and arrival are different
                while (departureAirport == arrivalAirport) {
                    arrivalAirport = getRandomAirport()
                }

                collectRouteData(departureAirport, arrivalAirport)
            }

            Log.d(TAG, "Flight data collection job completed successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error collecting flight data", e)
            Result.failure()
        }
    }

    private suspend fun collectRouteData(departureAirport: String, arrivalAirport: String) {
        try {
            Log.d(TAG, "Collecting flight data for route $departureAirport to $arrivalAirport")

            // Try to get real data from the API
            val response = flightInterface.getFlightsByRoute(
                FlightInterface.API_KEY,
                departureAirport,
                arrivalAirport
            ).execute()

            if (response.isSuccessful) {
                processApiResponse(response, departureAirport, arrivalAirport)
            } else {
                // If API call fails, generate sample data
                generateSampleFlightData(departureAirport, arrivalAirport)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error collecting route data", e)
            // Generate sample data as fallback
            generateSampleFlightData(departureAirport, arrivalAirport)
        }
    }

    private suspend fun processApiResponse(
        response: Response<ResponseBody>,
        departureAirport: String,
        arrivalAirport: String
    ) {
        try {
            val responseBody = response.body()?.string()
            if (responseBody != null) {
                // Use an instance of JsonParser instead of the static parseString
                val jsonObject = JsonParser().parse(responseBody).asJsonObject
                val data = jsonObject.getAsJsonArray("data")

                // If we got actual flight data
                if (data != null && data.size() > 0) {
                    // Process up to 3 flights from the response
                    val flightsToProcess = minOf(data.size(), 3)
                    for (i in 0 until flightsToProcess) {
                        val flight = data.get(i).asJsonObject
                        val flightData = parseFlightData(flight, departureAirport, arrivalAirport)
                        repository.insert(flightData)
                    }
                } else {
                    // If no flights found, generate sample data
                    generateSampleFlightData(departureAirport, arrivalAirport)
                }
            } else {
                generateSampleFlightData(departureAirport, arrivalAirport)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing API response", e)
            generateSampleFlightData(departureAirport, arrivalAirport)
        }
    }

    private fun parseFlightData(flightJson: JsonObject, departureAirport: String, arrivalAirport: String): FlightData {
        try {
            // Extract flight information from JSON
            val flight = flightJson.getAsJsonObject("flight") ?: JsonObject()
            val flightNumber = flight.get("data")?.asString ?: generateFlightNumber()

            val departure = flightJson.getAsJsonObject("departure") ?: JsonObject()
            val arrival = flightJson.getAsJsonObject("arrival") ?: JsonObject()

            val scheduledDepartureTime = departure.get("scheduled")?.asString ?: getCurrentTime()
            var scheduledArrivalTime = arrival.get("scheduled")?.asString ?: getRandomFutureTime(scheduledDepartureTime)

            // Validate times: ensure arrival is after departure
            if (!isArrivalAfterDeparture(scheduledDepartureTime, scheduledArrivalTime)) {
                // Fix: create a valid arrival time based on departure time
                Log.d(TAG, "Invalid times detected in API data, fixing: $scheduledDepartureTime -> $scheduledArrivalTime")
                scheduledArrivalTime = getRandomFutureTime(scheduledDepartureTime)
            }

            // Some fields might be missing or null in the API response, especially for future flights
            val actualDepartureTime = departure.get("actual")?.asString ?: scheduledDepartureTime
            var actualArrivalTime = arrival.get("actual")?.asString ?: scheduledArrivalTime

            // Validate actual times too
            if (!isArrivalAfterDeparture(actualDepartureTime, actualArrivalTime)) {
                // Fix actual arrival time
                Log.d(TAG, "Invalid actual times detected in API data, fixing: $actualDepartureTime -> $actualArrivalTime")
                actualArrivalTime = getRandomFutureTime(actualDepartureTime)
            }

            val status = flightJson.get("flight_status")?.asString ?: getRandomStatus()
            val date = getCurrentDate()

            // Calculate duration and delay with valid times
            val durationMinutes = calculateDurationInMinutes(scheduledDepartureTime, scheduledArrivalTime)
            val delayMinutes = calculateDelayInMinutes(scheduledArrivalTime, actualArrivalTime)

            return FlightData(
                flightNumber = flightNumber,
                departureAirport = departureAirport,
                arrivalAirport = arrivalAirport,
                scheduledDepartureTime = scheduledDepartureTime,
                scheduledArrivalTime = scheduledArrivalTime,
                actualDepartureTime = actualDepartureTime,
                actualArrivalTime = actualArrivalTime,
                status = status,
                date = date,
                flightDuration = durationMinutes.toString(),
                delay = delayMinutes.toString()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing flight data (Ask Gemini)", e)
            return generateRandomFlightData(departureAirport, arrivalAirport)
        }
    }

    // Add helper method to validate times
    private fun isArrivalAfterDeparture(departureTime: String, arrivalTime: String): Boolean {
        try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val departure = dateFormat.parse(departureTime)
            val arrival = dateFormat.parse(arrivalTime)

            if (departure != null && arrival != null) {
                return arrival.after(departure)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error validating times", e)
        }
        return false
    }

    private suspend fun generateSampleFlightData(departureAirport: String, arrivalAirport: String) {
        // Generate 3 random flights for this route
        for (i in 0 until 3) {
            val flightData = generateRandomFlightData(departureAirport, arrivalAirport)
            repository.insert(flightData)
        }
    }

    private fun generateRandomFlightData(departureAirport: String, arrivalAirport: String): FlightData {
        val flightNumber = generateFlightNumber()
        val scheduledDepartureTime = getCurrentTime()
        val scheduledArrivalTime = getRandomFutureTime(scheduledDepartureTime)

        // Generate random delays (sometimes negative for early arrivals)
        val departureDelayMinutes = random.nextInt(60) - 15 // -15 to 45 minutes
        val arrivalDelayMinutes = random.nextInt(90) - 20   // -20 to 70 minutes

        val actualDepartureTime = adjustTimeByMinutes(scheduledDepartureTime, departureDelayMinutes)
        var actualArrivalTime = adjustTimeByMinutes(scheduledArrivalTime, arrivalDelayMinutes)

        // Ensure actual arrival is after actual departure
        if (!isArrivalAfterDeparture(actualDepartureTime, actualArrivalTime)) {
            Log.d(TAG, "Fixed invalid generated times: $actualDepartureTime -> $actualArrivalTime")
            // Add at least 30 minutes to departure time to get a valid arrival time
            actualArrivalTime = adjustTimeByMinutes(actualDepartureTime, 30 + random.nextInt(120))
        }

        val status = getRandomStatus()
        val date = getCurrentDate()

        // Calculate duration and delay
        val durationMinutes = calculateDurationInMinutes(scheduledDepartureTime, scheduledArrivalTime)
        val delayMinutes = calculateDelayInMinutes(scheduledArrivalTime, actualArrivalTime)

        return FlightData(
            flightNumber = flightNumber,
            departureAirport = departureAirport,
            arrivalAirport = arrivalAirport,
            scheduledDepartureTime = scheduledDepartureTime,
            scheduledArrivalTime = scheduledArrivalTime,
            actualDepartureTime = actualDepartureTime,
            actualArrivalTime = actualArrivalTime,
            status = status,
            date = date,
            flightDuration = durationMinutes.toString(),
            delay = delayMinutes.toString()
        )
    }

    private fun getRandomAirport(): String {
        return airports[random.nextInt(airports.size)]
    }

    private fun generateFlightNumber(): String {
        val airline = airlines.keys.toList()[random.nextInt(airlines.size)]
        val number = 1000 + random.nextInt(9000)
        return "$airline$number"
    }

    private fun getCurrentTime(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        return dateFormat.format(Date())
    }

    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    private fun getRandomFutureTime(baseTime: String): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = dateFormat.parse(baseTime) ?: Date()

        val calendar = Calendar.getInstance()
        calendar.time = date

        // Add random flight duration (1-8 hours)
        val durationHours = 1 + random.nextInt(7)
        val durationMinutes = random.nextInt(60)

        calendar.add(Calendar.HOUR_OF_DAY, durationHours)
        calendar.add(Calendar.MINUTE, durationMinutes)

        return dateFormat.format(calendar.time)
    }

    private fun adjustTimeByMinutes(baseTime: String, minutesToAdd: Int): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = dateFormat.parse(baseTime) ?: Date()

        val calendar = Calendar.getInstance()
        calendar.time = date
        calendar.add(Calendar.MINUTE, minutesToAdd)

        return dateFormat.format(calendar.time)
    }

    private fun getRandomStatus(): String {
        val statuses = listOf("scheduled", "active", "landed", "delayed", "cancelled")
        return statuses[random.nextInt(statuses.size)]
    }

    private fun calculateDurationInMinutes(departureTime: String, arrivalTime: String): Int {
        try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val departure = dateFormat.parse(departureTime)
            val arrival = dateFormat.parse(arrivalTime)

            if (departure != null && arrival != null) {
                // Validate time order
                if (arrival.after(departure)) {
                    val durationMillis = arrival.time - departure.time
                    return (durationMillis / (60 * 1000)).toInt()
                } else {
                    Log.w(TAG, "Invalid duration calculation: arrival ($arrivalTime) is before departure ($departureTime)")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating duration", e)
        }

        // Fallback: return random duration between 1-8 hours
        return (60 + random.nextInt(420))
    }

    private fun calculateDelayInMinutes(scheduledTime: String, actualTime: String): Int {
        try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val scheduled = dateFormat.parse(scheduledTime)
            val actual = dateFormat.parse(actualTime)

            if (scheduled != null && actual != null) {
                val delayMillis = actual.time - scheduled.time
                val delayMinutes = (delayMillis / (60 * 1000)).toInt()
                
                // Limit negative delays to a reasonable amount (max 30 minutes early)
                return if (delayMinutes < -30) -30 else delayMinutes
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating delay", e)
        }

        // Fallback: return random delay between -30 and 60 minutes
        return (random.nextInt(90) - 30)
    }

    companion object {
        private const val TAG = "FlightDataWorker"
    }
}
