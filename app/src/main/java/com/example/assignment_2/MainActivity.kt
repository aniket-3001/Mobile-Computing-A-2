package com.example.assignment_2

import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AirplaneTicket
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.assignment_2.ui.theme.Assignment_2Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        super.onCreate(savedInstanceState)

        // Schedule background work for flight data collection
        scheduleFlightDataCollection()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            Assignment_2Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Main()
                }
            }
        }
    }

    private fun scheduleFlightDataCollection() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Schedule periodic work for daily updates
        val flightDataWorkRequest = PeriodicWorkRequestBuilder<FlightDataWorker>(
            24, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "FlightDataCollection",
            ExistingPeriodicWorkPolicy.KEEP,
            flightDataWorkRequest
        )
        
        // Also trigger immediate data collection for initial data
        triggerImmediateDataCollection()
    }

    private fun triggerImmediateDataCollection() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val oneTimeWorkRequest = androidx.work.OneTimeWorkRequestBuilder<FlightDataWorker>()
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueue(oneTimeWorkRequest)
        
        Toast.makeText(
            this,
            "Flight data collection started. Statistics will be available shortly.",
            Toast.LENGTH_LONG
        ).show()
    }
}

@Composable
fun Main() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val connectivityChecker = ConnectivityChecker(context)
    val networkStatus by connectivityChecker.observeStatus()
        .collectAsState(initial = ConnectivityChecker.Status.Lost)

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Track Flight", "Route Statistics")

    // Flight tracking states
    var flightNumber by remember { mutableStateOf("") }
    var trackingEnabled by remember { mutableStateOf(false) }

    // Route statistics states
    var departureAirport by remember { mutableStateOf("") }
    var arrivalAirport by remember { mutableStateOf("") }
    var showRouteStats by remember { mutableStateOf(false) }
    var averageFlightInfo by remember { mutableStateOf<FlightAverageInfo?>(null) }

    val flightViewModel = ViewModelProvider(context as ComponentActivity)[FlightViewModel::class.java]

    // Setup Retrofit for API calls
    val retrofit = Retrofit.Builder()
        .baseUrl(FlightInterface.BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    retrofit.create(FlightInterface::class.java)

    Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        Image(
            painter = painterResource(R.drawable.stary_sky),
            contentDescription = "Sky Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(0.dp),
        ) {
            // App Bar
            Spacer(modifier = Modifier.padding(35.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp)
                    ) {
                        // Replaced the old icons with FlightTakeoff
                        Icon(
                            imageVector = Icons.Default.Flight,
                            contentDescription = "Flight Icon",
                            modifier = Modifier
                                .width(40.dp)
                                .height(40.dp),
                            tint = Color(0xFFFFFFFF)
                        )

                        Text(
                            text = "Flight Tracker",
                            modifier = Modifier.padding(start = 8.dp),
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFFFFF),
                        )
                    }
                }

                Icon(
                    imageVector = if (networkStatus == ConnectivityChecker.Status.Available)
                        ImageVector.vectorResource(id = R.drawable.baseline_wifi_24)
                    else
                        ImageVector.vectorResource(id = R.drawable.baseline_wifi_off_24),
                    contentDescription = "Network Status",
                    modifier = Modifier
                        .width(50.dp)
                        .height(30.dp)
                        .padding(end = 15.dp),
                    tint = Color(0xFFFFFFFF)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tabs
            TabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .background(
                        color = Color(0x33FFFFFF),
                        shape = RoundedCornerShape(8.dp)
                    ),
                containerColor = Color.Transparent,
                contentColor = Color.White,
                indicator = { }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        modifier = Modifier
                            .padding(8.dp)
                            .background(
                                color = if (selectedTabIndex == index) Color(0x77FFFFFF) else Color.Transparent,
                                shape = RoundedCornerShape(4.dp)
                            ),
                        text = {
                            Text(
                                text = title,
                                color = Color.White,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Content based on selected tab
            when (selectedTabIndex) {
                0 -> {
                    // Track Flight UI
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0x33FFFFFF)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Enter Flight Details",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )

                                OutlinedTextField(
                                    value = flightNumber,
                                    onValueChange = { flightNumber = it.uppercase() },
                                    label = { Text("Flight Number (e.g., BA175)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.AirplaneTicket,
                                            contentDescription = "Flight Number"
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Done
                                    ),
                                    // Use textStyle for setting the text color
                                    textStyle = TextStyle(color = Color.White),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        cursorColor = Color.White,
                                        focusedBorderColor = Color.White,
                                        unfocusedBorderColor = Color(0x77FFFFFF),
                                        focusedLabelColor = Color.White,
                                        unfocusedLabelColor = Color(0xBBFFFFFF),
                                    )
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (flightNumber.isNotBlank()) {
                                            trackingEnabled = true
                                        } else {
                                            Toast.makeText(context, "Please enter a flight number", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF4285F4)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Track",
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text("Track Flight")
                                }
                            }
                        }

                        if (trackingEnabled && flightNumber.isNotBlank()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(500.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                FlightTrackingWebView(
                                    flightNumber = flightNumber,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // Route Statistics UI
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0x33FFFFFF)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Check Route Statistics",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )

                                OutlinedTextField(
                                    value = departureAirport,
                                    onValueChange = { departureAirport = it.uppercase() },
                                    label = { Text("Departure Airport (e.g., JFK)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = "Departure Airport"
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    textStyle = TextStyle(color = Color.White),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        cursorColor = Color.White,
                                        focusedBorderColor = Color.White,
                                        unfocusedBorderColor = Color(0x77FFFFFF),
                                        focusedLabelColor = Color.White,
                                        unfocusedLabelColor = Color(0xBBFFFFFF),
                                    )
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = arrivalAirport,
                                    onValueChange = { arrivalAirport = it.uppercase() },
                                    label = { Text("Arrival Airport (e.g., LAX)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = "Arrival Airport"
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Done
                                    ),
                                    textStyle = TextStyle(color = Color.White),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        cursorColor = Color.White,
                                        focusedBorderColor = Color.White,
                                        unfocusedBorderColor = Color(0x77FFFFFF),
                                        focusedLabelColor = Color.White,
                                        unfocusedLabelColor = Color(0xBBFFFFFF),
                                    )
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (departureAirport.isNotBlank() && arrivalAirport.isNotBlank()) {
                                            scope.launch {
                                                try {
                                                    val info = withContext(Dispatchers.IO) {
                                                        flightViewModel.getAverageFlightInfo(
                                                            departureAirport, arrivalAirport
                                                        )
                                                    }
                                                    averageFlightInfo = info
                                                    showRouteStats = true
                                                } catch (e: Exception) {
                                                    Log.e("Main", "Error getting flight stats", e)
                                                    Toast.makeText(
                                                        context,
                                                        "Error retrieving statistics",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Please enter both airports",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF4285F4)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Get Stats",
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text("Get Statistics")
                                }
                            }
                        }

                        if (showRouteStats && averageFlightInfo != null) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xDDFFFFFF)
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Route Statistics",
                                        color = Color.Black,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 16.dp)
                                    )

                                    Text(
                                        text = "$departureAirport → $arrivalAirport",
                                        color = Color.Black,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 16.dp)
                                    )

                                    Divider(color = Color.Gray, thickness = 1.dp)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Average Flight Duration:",
                                            color = Color.Black,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = averageFlightInfo?.averageDuration ?: "N/A",
                                            color = Color.Black
                                        )
                                    }

                                    Divider(color = Color.Gray, thickness = 1.dp)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Average Delay:",
                                            color = Color.Black,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = averageFlightInfo?.averageDelay ?: "N/A",
                                            color = Color.Black
                                        )
                                    }

                                    Text(
                                        text = "* Based on collected flight data over the past week",
                                        color = Color.Gray,
                                        fontSize = 12.sp,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.padding(top = 16.dp)
                                    )
                                }
                            }
                        }

                        // Add Refresh Data button
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        Toast.makeText(
                                            context,
                                            "Collecting flight data. Please wait...",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        
                                        // Trigger immediate data collection
                                        val constraints = Constraints.Builder()
                                            .setRequiredNetworkType(NetworkType.CONNECTED)
                                            .build()
                                
                                        val oneTimeWorkRequest = androidx.work.OneTimeWorkRequestBuilder<FlightDataWorker>()
                                            .setConstraints(constraints)
                                            .build()
                                
                                        WorkManager.getInstance(context).enqueue(oneTimeWorkRequest)
                                        
                                        // Give some time for the worker to execute
                                        withContext(Dispatchers.IO) {
                                            kotlinx.coroutines.delay(5000) // Wait 5 seconds
                                        }
                                        
                                        Toast.makeText(
                                            context,
                                            "Data collection started. Try checking statistics in a few moments.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } catch (e: Exception) {
                                        Log.e("Main", "Error triggering data collection", e)
                                        Toast.makeText(
                                            context,
                                            "Failed to trigger data collection",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF43A047)
                            )
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_refresh),
                                contentDescription = "Refresh Data",
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text("Refresh Flight Data")
                        }
                    }
                }
            }
        }
    }
}