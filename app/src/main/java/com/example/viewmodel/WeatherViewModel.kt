package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CitySearchSuggestion
import com.example.data.CityWeather
import com.example.data.DefaultWeatherCatalog
import com.example.data.HourlyMetricTab
import com.example.data.RadarLayer
import com.example.data.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeatherUiState(
    val cities: List<CityWeather> = DefaultWeatherCatalog.initialCities,
    val selectedCity: CityWeather = DefaultWeatherCatalog.seattle,
    val selectedRadarLayer: RadarLayer = RadarLayer.PRECIPITATION,
    val radarOverlayEnabled: Boolean = true,
    val radarTimelineProgress: Float = 0.66f, // Matches 8:55 PM on 8:00 PM -> 10:00 PM bar
    val isRadarPlaying: Boolean = false,
    val radarRecenterTrigger: Int = 0,
    val selectedHourlyTab: HourlyMetricTab = HourlyMetricTab.TEMP_RAIN,
    val selectedHourlyIndex: Int = 0,
    val citySearchQuery: String = "",
    val citySearchSuggestions: List<CitySearchSuggestion> = DefaultWeatherCatalog.searchableCityPresets,
    val isSearchingRemote: Boolean = false,
    val isRefreshing: Boolean = false,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var radarPlaybackJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                repository.savedCitiesFlow,
                repository.selectedCityIdFlow,
            ) { cities, selectedId ->
                val active = cities.find { it.id == selectedId } ?: cities.firstOrNull() ?: DefaultWeatherCatalog.seattle
                cities to active
            }.collect { (cities, active) ->
                _uiState.update { state ->
                    state.copy(
                        cities = cities,
                        selectedCity = active,
                    )
                }
            }
        }
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch {
            repository.selectCity(cityId)
        }
    }

    fun selectRadarLayer(layer: RadarLayer) {
        _uiState.update { it.copy(selectedRadarLayer = layer) }
    }

    fun toggleRadarOverlay() {
        _uiState.update { it.copy(radarOverlayEnabled = !it.radarOverlayEnabled) }
    }

    fun recenterRadar() {
        _uiState.update { it.copy(radarRecenterTrigger = it.radarRecenterTrigger + 1) }
    }

    fun setRadarProgress(progress: Float) {
        _uiState.update { it.copy(radarTimelineProgress = progress.coerceIn(0f, 1f)) }
    }

    fun toggleRadarPlayback() {
        val willPlay = !_uiState.value.isRadarPlaying
        _uiState.update { it.copy(isRadarPlaying = willPlay) }
        radarPlaybackJob?.cancel()
        if (willPlay) {
            radarPlaybackJob = viewModelScope.launch {
                while (true) {
                    delay(80)
                    _uiState.update { current ->
                        val next = current.radarTimelineProgress + 0.015f
                        current.copy(radarTimelineProgress = if (next > 1f) 0f else next)
                    }
                }
            }
        }
    }

    fun selectHourlyTab(tab: HourlyMetricTab) {
        _uiState.update { it.copy(selectedHourlyTab = tab) }
    }

    fun selectHourlyIndex(index: Int) {
        _uiState.update { it.copy(selectedHourlyIndex = index) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(citySearchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.trim().length >= 2) {
                _uiState.update { it.copy(isSearchingRemote = true) }
                delay(250)
            }
            val suggestions = repository.searchCities(query)
            _uiState.update {
                it.copy(
                    citySearchSuggestions = suggestions,
                    isSearchingRemote = false,
                )
            }
        }
    }

    fun addCity(suggestion: CitySearchSuggestion) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            repository.addAndSelectCity(suggestion, _uiState.value.cities)
            _uiState.update { it.copy(isRefreshing = false, citySearchQuery = "") }
        }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch {
            repository.removeCity(
                cityId = cityId,
                currentCities = _uiState.value.cities,
                currentSelectedId = _uiState.value.selectedCity.id,
            )
        }
    }

    fun refreshSelectedCity() {
        val currentCity = _uiState.value.selectedCity
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val updated = repository.refreshCityFromLiveApi(currentCity)
            if (updated != null) {
                val newList = _uiState.value.cities.map { if (it.id == updated.id) updated else it }
                repository.saveCities(newList)
            }
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun formatRadarTime(progress: Float): String {
        // Maps 0f..1f across 8:00 PM .. 10:00 PM (120 minutes; 0.66 is ~8:55 PM)
        val totalMinutes = (progress * 120f).toInt().coerceIn(0, 120)
        val hour24 = 20 + (totalMinutes / 60)
        val minute = totalMinutes % 60
        val hour12 = if (hour24 > 12) hour24 - 12 else hour24
        return String.format("%d:%02d PM", hour12, minute)
    }
}
