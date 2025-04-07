# Flight Tracker Application

A comprehensive Android application for tracking flights and analyzing flight statistics in real-time.

## Features

### Flight Tracking
- **Real-time Flight Tracking**: Enter any flight number to track its current location and status
- **Visual Tracking**: Utilizes Google search integration via WebView to display flight paths and statistics
- **User-friendly Interface**: Simple and intuitive UI for tracking flights

### Route Statistics
- **Historical Data Analysis**: View average flight times and delays between specified airports
- **Data Collection**: Background service collects flight data for multiple routes
- **Statistical Insights**: Provides average flight duration and delay information

## Technical Implementation

### Architecture
- **MVVM Architecture**: Clear separation of UI, business logic, and data
- **Repository Pattern**: Abstraction layer between data sources and the rest of the application
- **Room Database**: Local persistence for flight data
- **WorkManager**: Background data collection job that runs periodically
- **Retrofit**: API communication with AviationStack for flight data

### API Integration
- Integrated with [AviationStack API](https://aviationstack.com/) for flight information
- Fallback mechanism with sample data generation when API is unavailable

### Key Components
- **Flight Data Entity**: Stores comprehensive flight information including delays and duration
- **Background Worker**: Collects flight data for statistical analysis
- **WebView Integration**: Shows real-time flight status via Google search
- **Composable UI**: Modern UI built with Jetpack Compose

## Setup Instructions

1. Clone the repository:
   ```
   git clone https://github.com/yourusername/flight-tracker.git
   ```

2. Open the project in Android Studio

3. Add your AviationStack API key in `FlightInterface.kt` if you want to use your own key:
   ```kotlin
   companion object {
       const val API_KEY = "your_api_key_here"
       // ...
   }
   ```

4. Build and run the application on an emulator or physical device

## Requirements
- Android Studio Arctic Fox or later
- Minimum SDK: API 24 (Android 7.0)
- Target SDK: API 34 (Android 14)
- Kotlin 1.9.0 or later

## Dependencies
- Jetpack Compose
- Room Database
- Retrofit for network calls
- WorkManager for background processing
- Android Architecture Components (ViewModel, LiveData)

## Screenshots

[Add screenshots here]

## Future Improvements
- Add notification system for flight status changes
- Implement flight search functionality
- Add support for saving favorite flights
- Expand statistical analysis with more metrics
- Add multi-language support

## License
This project is licensed under the MIT License - see the LICENSE file for details.

## Acknowledgements
- [AviationStack](https://aviationstack.com/) for the flight data API
- [Jetpack Compose](https://developer.android.com/jetpack/compose) for modern UI toolkit
- [Android Jetpack](https://developer.android.com/jetpack) for architectural components 