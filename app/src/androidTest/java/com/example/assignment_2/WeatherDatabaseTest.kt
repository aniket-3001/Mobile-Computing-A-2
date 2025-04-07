package com.example.assignment_2

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class WeatherDatabaseTest {
    private lateinit var weatherDao: WeatherDAO
    private lateinit var db: WeatherDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(
            context, WeatherDatabase::class.java
        ).build()
        weatherDao = db.weatherDAO()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    @Throws(Exception::class)
    fun insertAndReadWeatherData() = runBlocking {
        val weatherData = WeatherData(
            date = "2024-04-07",
            curTemp = "25°C",
            minTemp = "20°C",
            maxTemp = "30°C"
        )
        
        // Insert the weather data
        weatherDao.insertWeatherData(weatherData)
        
        // Read the weather data back
        val retrievedData = weatherDao.getWeatherDataByDate("2024-04-07")
        
        // Verify the data
        assert(retrievedData != null)
        assert(retrievedData?.date == "2024-04-07")
        assert(retrievedData?.curTemp == "25°C")
        assert(retrievedData?.minTemp == "20°C")
        assert(retrievedData?.maxTemp == "30°C")
    }
} 