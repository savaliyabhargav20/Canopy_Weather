package com.example.data

import com.squareup.moshi.JsonClass

enum class WeatherCondition {
    CLEAR_DAY,
    PARTLY_CLOUDY,
    CLOUDY,
    RAINY,
    THUNDERSTORM,
    SNOW,
}

enum class RadarLayer(val label: String) {
    PRECIPITATION("Precipitation"),
    WIND("Wind"),
    TEMP("Temp"),
    AQI("AQI"),
}

enum class HourlyMetricTab(val label: String) {
    TEMP_RAIN("Temp & rain"),
    WIND_GUSTS("Wind & gusts"),
    UV_AQI("UV & AQI"),
}

@JsonClass(generateAdapter = true)
data class HourlyPoint(
    val shortTime: String,
    val fullTime: String,
    val condition: WeatherCondition,
    val conditionLabel: String,
    val tempF: Int,
    val precipChance: Int,
    val windMph: Int,
    val windDir: String,
    val gustMph: Int,
    val uvIndex: Int,
    val aqi: Int,
)

@JsonClass(generateAdapter = true)
data class DailyForecast(
    val dayName: String,
    val condition: WeatherCondition,
    val precipChance: Int,
    val lowTempF: Int,
    val highTempF: Int,
    val summary: String,
    val isWarmAccent: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class WeatherAdvisory(
    val id: String,
    val badgeLabel: String,
    val timeLabel: String,
    val description: String,
    val isSevere: Boolean,
)

@JsonClass(generateAdapter = true)
data class CityWeather(
    val id: String,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean,
    val localTimeLabel: String,
    val updatedLabel: String,
    val currentTempF: Int,
    val feelsLikeF: Int,
    val highTempF: Int,
    val lowTempF: Int,
    val condition: WeatherCondition,
    val conditionLabel: String,
    val commuteSummary: String,
    val bannerTitle: String?,
    val bannerSubtitle: String?,
    val aqi: Int,
    val aqiCategory: String,
    val aqiSummary: String,
    val pm25: String,
    val pm10: String,
    val pollen: String,
    val uvIndex: Int,
    val uvCategory: String,
    val uvDetail: String,
    val uvPeakNote: String,
    val humidityPercent: Int,
    val dewPointF: Int,
    val pressureHpa: Int,
    val pressureTrend: String,
    val visibilityMiles: Int,
    val visibilityNote: String,
    val radarSummary: String,
    val radarStatusTime: String,
    val advisories: List<WeatherAdvisory>,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyForecast>,
)

data class CitySearchSuggestion(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneAbbr: String,
)
