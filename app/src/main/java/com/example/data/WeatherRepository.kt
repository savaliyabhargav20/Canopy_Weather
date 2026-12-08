package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val Context.canopyDataStore: DataStore<Preferences> by preferencesDataStore(name = "canopy_weather_prefs")

class WeatherRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val cityListType = Types.newParameterizedType(List::class.java, CityWeather::class.java)
    private val cityListAdapter = moshi.adapter<List<CityWeather>>(cityListType)

    private val savedCitiesKey = stringPreferencesKey("saved_cities_json")
    private val selectedCityIdKey = stringPreferencesKey("selected_city_id")

    val savedCitiesFlow: Flow<List<CityWeather>> = context.canopyDataStore.data.map { prefs ->
        val raw = prefs[savedCitiesKey]
        if (raw.isNullOrBlank()) {
            DefaultWeatherCatalog.initialCities
        } else {
            runCatching { cityListAdapter.fromJson(raw) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: DefaultWeatherCatalog.initialCities
        }
    }

    val selectedCityIdFlow: Flow<String> = context.canopyDataStore.data.map { prefs ->
        prefs[selectedCityIdKey] ?: DefaultWeatherCatalog.seattle.id
    }

    suspend fun selectCity(cityId: String) {
        context.canopyDataStore.edit { prefs ->
            prefs[selectedCityIdKey] = cityId
        }
    }

    suspend fun saveCities(cities: List<CityWeather>) {
        val json = cityListAdapter.toJson(cities)
        context.canopyDataStore.edit { prefs ->
            prefs[savedCitiesKey] = json
        }
    }

    suspend fun addAndSelectCity(suggestion: CitySearchSuggestion, currentCities: List<CityWeather>): CityWeather {
        val existing = currentCities.find { it.id == suggestion.id || it.displayName.equals(suggestion.displayName, ignoreCase = true) }
        if (existing != null) {
            selectCity(existing.id)
            return existing
        }

        val fetchedCity = fetchLiveCityWeather(suggestion) ?: DefaultWeatherCatalog.synthesizeCityWeather(suggestion)
        val updated = currentCities + fetchedCity
        saveCities(updated)
        selectCity(fetchedCity.id)
        return fetchedCity
    }

    suspend fun removeCity(cityId: String, currentCities: List<CityWeather>, currentSelectedId: String) {
        if (currentCities.size <= 1) return
        val updated = currentCities.filterNot { it.id == cityId }
        saveCities(updated)
        if (currentSelectedId == cityId && updated.isNotEmpty()) {
            selectCity(updated.first().id)
        }
    }

    suspend fun searchCities(query: String): List<CitySearchSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext DefaultWeatherCatalog.searchableCityPresets
        }

        val remote = runCatching {
            val response = OpenMeteoClient.geocodingApi.searchCities(trimmed)
            response.results.orEmpty().map { res ->
                val region = listOfNotNull(res.admin1, res.countryCode).joinToString(", ")
                val title = if (!res.admin1.isNullOrBlank() && res.countryCode == "US") {
                    "${res.name}, ${abbreviateState(res.admin1)}"
                } else if (!res.countryCode.isNullOrBlank()) {
                    "${res.name}, ${res.countryCode}"
                } else {
                    res.name
                }
                CitySearchSuggestion(
                    id = "${res.name.lowercase(Locale.US).replace(" ", "_")}_${res.id}",
                    displayName = title,
                    subtitle = region.ifBlank { "Global" },
                    latitude = res.latitude,
                    longitude = res.longitude,
                    timezoneAbbr = res.timezone?.substringAfterLast("/")?.replace("_", " ") ?: "Local",
                )
            }
        }.getOrNull().orEmpty()

        if (remote.isNotEmpty()) {
            remote
        } else {
            DefaultWeatherCatalog.searchableCityPresets.filter {
                it.displayName.contains(trimmed, ignoreCase = true) ||
                    it.subtitle.contains(trimmed, ignoreCase = true)
            }
        }
    }

    suspend fun refreshCityFromLiveApi(city: CityWeather): CityWeather? = withContext(Dispatchers.IO) {
        val suggestion = CitySearchSuggestion(
            id = city.id,
            displayName = city.displayName,
            subtitle = "",
            latitude = city.latitude,
            longitude = city.longitude,
            timezoneAbbr = city.localTimeLabel.substringAfterLast(" "),
        )
        fetchLiveCityWeather(suggestion, preserveTemplate = city)
    }

    private suspend fun fetchLiveCityWeather(
        suggestion: CitySearchSuggestion,
        preserveTemplate: CityWeather? = null,
    ): CityWeather? = withContext(Dispatchers.IO) {
        runCatching {
            val forecast = OpenMeteoClient.forecastApi.getForecast(
                latitude = suggestion.latitude,
                longitude = suggestion.longitude,
            )
            val aq = runCatching {
                OpenMeteoClient.airQualityApi.getAirQuality(
                    latitude = suggestion.latitude,
                    longitude = suggestion.longitude,
                )
            }.getOrNull()

            val current = forecast.current ?: return@runCatching null
            val currentTemp = current.temperature2m?.roundToInt() ?: return@runCatching null
            val feelsLike = current.apparentTemperature?.roundToInt() ?: currentTemp
            val condition = mapWmoCode(current.weatherCode ?: 1)
            val conditionLabel = mapWmoLabel(current.weatherCode ?: 1)

            val dailyTimes = forecast.daily?.time.orEmpty()
            val dailyMax = forecast.daily?.temperature2mMax.orEmpty()
            val dailyMin = forecast.daily?.temperature2mMin.orEmpty()
            val dailyCodes = forecast.daily?.weatherCode.orEmpty()
            val dailyPrecip = forecast.daily?.precipitationProbabilityMax.orEmpty()

            val highTemp = dailyMax.firstOrNull()?.roundToInt() ?: (currentTemp + 6)
            val lowTemp = dailyMin.firstOrNull()?.roundToInt() ?: (currentTemp - 8)

            val dayFmtIn = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dayFmtOut = SimpleDateFormat("EEE", Locale.US)

            val dailyList = dailyTimes.indices.take(7).map { i ->
                val dayName = if (i == 0) {
                    "Today"
                } else {
                    runCatching {
                        val date = dayFmtIn.parse(dailyTimes[i])
                        if (date != null) dayFmtOut.format(date) else "Day ${i + 1}"
                    }.getOrDefault("Day ${i + 1}")
                }
                val dCond = mapWmoCode(dailyCodes.getOrElse(i) { 1 })
                val dHigh = dailyMax.getOrElse(i) { highTemp.toDouble() }.roundToInt()
                val dLow = dailyMin.getOrElse(i) { lowTemp.toDouble() }.roundToInt()
                val dPrecip = dailyPrecip.getOrElse(i) { 10 }
                DailyForecast(
                    dayName = dayName,
                    condition = dCond,
                    precipChance = dPrecip,
                    lowTempF = dLow,
                    highTempF = dHigh,
                    summary = "${mapWmoLabel(dailyCodes.getOrElse(i) { 1 })} · High $dHigh° / Low $dLow°",
                    isWarmAccent = dCond == WeatherCondition.CLEAR_DAY && dHigh >= 65,
                )
            }.ifEmpty { preserveTemplate?.daily ?: DefaultWeatherCatalog.synthesizeCityWeather(suggestion).daily }

            val aqiVal = aq?.current?.usAqi ?: preserveTemplate?.aqi ?: 32
            val aqiCat = when {
                aqiVal <= 50 -> "Good"
                aqiVal <= 100 -> "Moderate"
                else -> "Sensitive"
            }
            val pm25Val = aq?.current?.pm25?.let { String.format(Locale.US, "%.1f µg", it) } ?: preserveTemplate?.pm25 ?: "7.4 µg"
            val pm10Val = aq?.current?.pm10?.let { String.format(Locale.US, "%.1f µg", it) } ?: preserveTemplate?.pm10 ?: "14.2 µg"

            val hourlyTimes = forecast.hourly?.time.orEmpty()
            val hourlyTemps = forecast.hourly?.temperature2m.orEmpty()
            val hourlyPrecip = forecast.hourly?.precipitationProbability.orEmpty()
            val hourlyCodes = forecast.hourly?.weatherCode.orEmpty()
            val hourlyWinds = forecast.hourly?.windSpeed10m.orEmpty()
            val hourlyGusts = forecast.hourly?.windGusts10m.orEmpty()
            val hourlyUv = forecast.hourly?.uvIndex.orEmpty()

            val nowIsoPrefix = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
            val startIdx = hourlyTimes.indexOfFirst { it >= nowIsoPrefix }.coerceAtLeast(0)
            val hourFmtIn = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            val shortFmt = SimpleDateFormat("ha", Locale.US)
            val fullFmt = SimpleDateFormat("h:mm a", Locale.US)

            val hourlyList = (startIdx until (startIdx + 7).coerceAtMost(hourlyTimes.size)).mapIndexed { offset, idx ->
                val date = runCatching { hourFmtIn.parse(hourlyTimes[idx]) }.getOrNull()
                val shortT = if (offset == 0) "Now" else date?.let { shortFmt.format(it).replace("AM", "A").replace("PM", "P") } ?: "+${offset}h"
                val fullT = date?.let { fullFmt.format(it) } ?: "+${offset} hr"
                val wCode = hourlyCodes.getOrElse(idx) { 1 }
                HourlyPoint(
                    shortTime = shortT,
                    fullTime = fullT,
                    condition = mapWmoCode(wCode),
                    conditionLabel = mapWmoLabel(wCode),
                    tempF = hourlyTemps.getOrElse(idx) { currentTemp.toDouble() }.roundToInt(),
                    precipChance = hourlyPrecip.getOrElse(idx) { 10 },
                    windMph = hourlyWinds.getOrElse(idx) { 8.0 }.roundToInt(),
                    windDir = "W",
                    gustMph = hourlyGusts.getOrElse(idx) { 14.0 }.roundToInt(),
                    uvIndex = hourlyUv.getOrElse(idx) { 2.0 }.roundToInt(),
                    aqi = aqiVal,
                )
            }.ifEmpty { preserveTemplate?.hourly ?: DefaultWeatherCatalog.synthesizeCityWeather(suggestion).hourly }

            val uvPeak = hourlyUv.take(12).maxOrNull()?.roundToInt() ?: preserveTemplate?.uvIndex ?: 3
            val uvCat = when {
                uvPeak <= 2 -> "Low"
                uvPeak <= 5 -> "Moderate"
                else -> "High"
            }
            val nowTime = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            val humidity = current.relativeHumidity2m ?: preserveTemplate?.humidityPercent ?: 62
            val pressure = current.surfacePressure?.roundToInt() ?: preserveTemplate?.pressureHpa ?: 1016

            CityWeather(
                id = suggestion.id,
                displayName = suggestion.displayName,
                latitude = suggestion.latitude,
                longitude = suggestion.longitude,
                isCurrentLocation = preserveTemplate?.isCurrentLocation ?: false,
                localTimeLabel = "$nowTime ${suggestion.timezoneAbbr}".trim(),
                updatedLabel = "Now · Updated $nowTime",
                currentTempF = currentTemp,
                feelsLikeF = feelsLike,
                highTempF = highTemp,
                lowTempF = lowTemp,
                condition = condition,
                conditionLabel = conditionLabel,
                commuteSummary = preserveTemplate?.commuteSummary ?: "$conditionLabel expected with winds around ${current.windSpeed10m?.roundToInt() ?: 8} mph.",
                bannerTitle = preserveTemplate?.bannerTitle,
                bannerSubtitle = preserveTemplate?.bannerSubtitle,
                aqi = aqiVal,
                aqiCategory = aqiCat,
                aqiSummary = "Live local air quality reading is $aqiCat ($aqiVal AQI).",
                pm25 = pm25Val,
                pm10 = pm10Val,
                pollen = preserveTemplate?.pollen ?: "Low",
                uvIndex = uvPeak,
                uvCategory = uvCat,
                uvDetail = if (uvPeak >= 3) "SPF 30+ midday" else "Minimal UV risk",
                uvPeakNote = "Peak 12 PM – 2 PM",
                humidityPercent = humidity,
                dewPointF = (currentTemp - ((100 - humidity) / 5)).coerceAtMost(currentTemp),
                pressureHpa = pressure,
                pressureTrend = preserveTemplate?.pressureTrend ?: "Steady",
                visibilityMiles = preserveTemplate?.visibilityMiles ?: 10,
                visibilityNote = preserveTemplate?.visibilityNote ?: "Clear horizon",
                radarSummary = preserveTemplate?.radarSummary ?: "$conditionLabel across ${suggestion.displayName}",
                radarStatusTime = "Live · $nowTime",
                advisories = preserveTemplate?.advisories ?: emptyList(),
                hourly = hourlyList,
                daily = dailyList,
            )
        }.getOrNull()
    }

    private fun mapWmoCode(code: Int): WeatherCondition = when (code) {
        0, 1 -> WeatherCondition.CLEAR_DAY
        2 -> WeatherCondition.PARTLY_CLOUDY
        3, 45, 48 -> WeatherCondition.CLOUDY
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDERSTORM
        else -> WeatherCondition.RAINY
    }

    private fun mapWmoLabel(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light drizzle"
        61, 63, 80 -> "Light rain"
        65, 81, 82 -> "Showers"
        71, 73, 75 -> "Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "Partly cloudy"
    }

    private fun abbreviateState(admin1: String): String = when (admin1) {
        "Washington" -> "WA"
        "Oregon" -> "OR"
        "California" -> "CA"
        "Colorado" -> "CO"
        "New York" -> "NY"
        "Illinois" -> "IL"
        "Texas" -> "TX"
        "Florida" -> "FL"
        "Massachusetts" -> "MA"
        else -> admin1
    }
}
