package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.CanopyBottomNavBar
import com.example.ui.components.CanopyRoutes
import com.example.ui.components.CanopySideNavRail
import com.example.ui.components.CanopyTopAppBar
import com.example.ui.screens.HomeForecastScreen
import com.example.ui.screens.HourlyHealthScreen
import com.example.ui.screens.InteractiveRadarScreen
import com.example.ui.screens.SavedCitiesScreen
import com.example.viewmodel.WeatherViewModel

@Composable
fun CanopyWeatherApp(
    viewModel: WeatherViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: CanopyRoutes.FORECAST

    fun navigateToTab(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSideRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useSideRail) {
                CanopySideNavRail(
                    currentRoute = currentRoute,
                    onNavigate = ::navigateToTab,
                )
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    CanopyTopAppBar(
                        cityName = uiState.selectedCity.displayName,
                        alertCount = uiState.selectedCity.advisories.size,
                        onLocationClick = { navigateToTab(CanopyRoutes.CITIES) },
                        onSearchClick = { navigateToTab(CanopyRoutes.CITIES) },
                        onAlertsClick = { navigateToTab(CanopyRoutes.RADAR) },
                    )
                },
                bottomBar = {
                    if (!useSideRail) {
                        CanopyBottomNavBar(
                            currentRoute = currentRoute,
                            onNavigate = ::navigateToTab,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = CanopyRoutes.FORECAST,
                    ) {
                        composable(CanopyRoutes.FORECAST) {
                            HomeForecastScreen(
                                city = uiState.selectedCity,
                                selectedHourlyIndex = uiState.selectedHourlyIndex,
                                onSelectHourlyIndex = viewModel::selectHourlyIndex,
                                onOpenRadar = { navigateToTab(CanopyRoutes.RADAR) },
                                onOpenHourly = { navigateToTab(CanopyRoutes.HOURLY) },
                            )
                        }
                        composable(CanopyRoutes.RADAR) {
                            InteractiveRadarScreen(
                                city = uiState.selectedCity,
                                selectedLayer = uiState.selectedRadarLayer,
                                overlayEnabled = uiState.radarOverlayEnabled,
                                timelineProgress = uiState.radarTimelineProgress,
                                formattedTime = viewModel.formatRadarTime(uiState.radarTimelineProgress),
                                isPlaying = uiState.isRadarPlaying,
                                recenterTrigger = uiState.radarRecenterTrigger,
                                onSelectLayer = viewModel::selectRadarLayer,
                                onToggleOverlay = viewModel::toggleRadarOverlay,
                                onRecenter = viewModel::recenterRadar,
                                onTimelineChange = viewModel::setRadarProgress,
                                onTogglePlay = viewModel::toggleRadarPlayback,
                            )
                        }
                        composable(CanopyRoutes.CITIES) {
                            SavedCitiesScreen(
                                cities = uiState.cities,
                                selectedCityId = uiState.selectedCity.id,
                                searchQuery = uiState.citySearchQuery,
                                suggestions = uiState.citySearchSuggestions,
                                isSearchingRemote = uiState.isSearchingRemote,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectCity = { cityId ->
                                    viewModel.selectCity(cityId)
                                    navigateToTab(CanopyRoutes.FORECAST)
                                },
                                onAddCity = { suggestion ->
                                    viewModel.addCity(suggestion)
                                    navigateToTab(CanopyRoutes.FORECAST)
                                },
                                onRemoveCity = viewModel::removeCity,
                            )
                        }
                        composable(CanopyRoutes.HOURLY) {
                            HourlyHealthScreen(
                                city = uiState.selectedCity,
                                selectedTab = uiState.selectedHourlyTab,
                                onSelectTab = viewModel::selectHourlyTab,
                            )
                        }
                    }
                }
            }
        }
    }
}
