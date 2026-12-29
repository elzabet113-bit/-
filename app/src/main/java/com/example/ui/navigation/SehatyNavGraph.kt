package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.di.AppContainer
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.BloodPressureScreen
import com.example.ui.screens.GlucoseScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.BloodPressureViewModel
import com.example.ui.viewmodel.GlucoseViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.SehatyViewModelFactory
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.SnackbarEvent
import kotlinx.coroutines.flow.merge

object SehatyRoutes {
    const val HOME = "home"
    const val GLUCOSE = "glucose"
    const val BLOOD_PRESSURE = "blood_pressure"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class BottomDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val labelProvider: @Composable () -> String
)

@Composable
fun SehatyApp(
    appContainer: AppContainer
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val factory = remember(appContainer) { SehatyViewModelFactory(appContainer) }

    val homeViewModel: HomeViewModel = viewModel(factory = factory)
    val glucoseViewModel: GlucoseViewModel = viewModel(factory = factory)
    val bpViewModel: BloodPressureViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val glucoseState by glucoseViewModel.uiState.collectAsStateWithLifecycle()
    val bpState by bpViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(strings.language) {
        merge(
            glucoseViewModel.events,
            bpViewModel.events,
            historyViewModel.events,
            settingsViewModel.events
        ).collect { event ->
            val msg = when (event) {
                SnackbarEvent.GlucoseSaved -> strings.glucoseSavedSnackbar
                SnackbarEvent.GlucoseUpdated -> strings.glucoseUpdatedSnackbar
                SnackbarEvent.GlucoseDeleted -> strings.glucoseDeletedSnackbar
                SnackbarEvent.BloodPressureSaved -> strings.bpSavedSnackbar
                SnackbarEvent.BloodPressureUpdated -> strings.bpUpdatedSnackbar
                SnackbarEvent.BloodPressureDeleted -> strings.bpDeletedSnackbar
                SnackbarEvent.ProfileSaved -> strings.profileSavedSnackbar
                SnackbarEvent.SettingsUpdated -> strings.settingsUpdatedSnackbar
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val destinations = remember {
        listOf(
            BottomDestination(
                route = SehatyRoutes.HOME,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home",
                labelProvider = { LocalAppStrings.current.navHome }
            ),
            BottomDestination(
                route = SehatyRoutes.GLUCOSE,
                selectedIcon = Icons.Rounded.Bloodtype,
                unselectedIcon = Icons.Outlined.Bloodtype,
                testTag = "nav_glucose",
                labelProvider = { LocalAppStrings.current.navGlucose }
            ),
            BottomDestination(
                route = SehatyRoutes.BLOOD_PRESSURE,
                selectedIcon = Icons.Rounded.MonitorHeart,
                unselectedIcon = Icons.Outlined.MonitorHeart,
                testTag = "nav_bp",
                labelProvider = { LocalAppStrings.current.navBloodPressure }
            ),
            BottomDestination(
                route = SehatyRoutes.HISTORY,
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_history",
                labelProvider = { LocalAppStrings.current.navHistory }
            ),
            BottomDestination(
                route = SehatyRoutes.SETTINGS,
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings",
                labelProvider = { LocalAppStrings.current.navSettings }
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: SehatyRoutes.HOME

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = dest.labelProvider()
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = dest.labelProvider()
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = SehatyRoutes.HOME
                    ) {
                        composable(SehatyRoutes.HOME) {
                            HomeScreen(
                                state = homeState,
                                onQuickAddGlucose = {
                                    glucoseViewModel.resetForm()
                                    navigateToTab(SehatyRoutes.GLUCOSE)
                                },
                                onQuickAddBloodPressure = {
                                    bpViewModel.resetForm()
                                    navigateToTab(SehatyRoutes.BLOOD_PRESSURE)
                                },
                                onOpenHistory = { navigateToTab(SehatyRoutes.HISTORY) },
                                onOpenGlucoseRecord = { id ->
                                    glucoseViewModel.loadForEditingById(id)
                                    navigateToTab(SehatyRoutes.GLUCOSE)
                                },
                                onOpenBpRecord = { id ->
                                    bpViewModel.loadForEditingById(id)
                                    navigateToTab(SehatyRoutes.BLOOD_PRESSURE)
                                }
                            )
                        }

                        composable(SehatyRoutes.GLUCOSE) {
                            GlucoseScreen(
                                state = glucoseState,
                                onValueChange = glucoseViewModel::onValueChange,
                                onUnitChange = glucoseViewModel::onUnitChange,
                                onMeasurementTypeChange = glucoseViewModel::onMeasurementTypeChange,
                                onTimestampChange = glucoseViewModel::onTimestampChange,
                                onNotesChange = glucoseViewModel::onNotesChange,
                                onSave = glucoseViewModel::save,
                                onCancelEdit = glucoseViewModel::resetForm,
                                onEditRecord = glucoseViewModel::startEditing,
                                onRequestDelete = glucoseViewModel::requestDelete,
                                onConfirmDelete = glucoseViewModel::confirmDelete,
                                onDismissDelete = glucoseViewModel::cancelDelete
                            )
                        }

                        composable(SehatyRoutes.BLOOD_PRESSURE) {
                            BloodPressureScreen(
                                state = bpState,
                                onSystolicChange = bpViewModel::onSystolicChange,
                                onDiastolicChange = bpViewModel::onDiastolicChange,
                                onPulseChange = bpViewModel::onPulseChange,
                                onTimestampChange = bpViewModel::onTimestampChange,
                                onNotesChange = bpViewModel::onNotesChange,
                                onSave = bpViewModel::save,
                                onCancelEdit = bpViewModel::resetForm,
                                onEditRecord = bpViewModel::startEditing,
                                onRequestDelete = bpViewModel::requestDelete,
                                onConfirmDelete = bpViewModel::confirmDelete,
                                onDismissDelete = bpViewModel::cancelDelete
                            )
                        }

                        composable(SehatyRoutes.HISTORY) {
                            HistoryScreen(
                                state = historyState,
                                onCategoryChange = historyViewModel::setCategory,
                                onGlucoseTypeChange = historyViewModel::setGlucoseType,
                                onDateRangeChange = historyViewModel::setDateRange,
                                onCustomDateSelected = historyViewModel::setCustomDate,
                                onClearFilters = historyViewModel::clearFilters,
                                onOpenDetails = historyViewModel::openDetails,
                                onCloseDetails = historyViewModel::closeDetails,
                                onEditGlucose = { id ->
                                    glucoseViewModel.loadForEditingById(id)
                                    navigateToTab(SehatyRoutes.GLUCOSE)
                                },
                                onEditBloodPressure = { id ->
                                    bpViewModel.loadForEditingById(id)
                                    navigateToTab(SehatyRoutes.BLOOD_PRESSURE)
                                },
                                onRequestDelete = historyViewModel::requestDelete,
                                onConfirmDelete = historyViewModel::confirmDelete,
                                onDismissDelete = historyViewModel::cancelDelete
                            )
                        }

                        composable(SehatyRoutes.SETTINGS) {
                            SettingsScreen(
                                state = settingsState,
                                onLanguageSelected = settingsViewModel::setLanguage,
                                onThemeSelected = settingsViewModel::setTheme,
                                onGlucoseUnitSelected = settingsViewModel::setPreferredGlucoseUnit,
                                onOpenProfileEditor = settingsViewModel::openProfileEditor,
                                onCloseProfileEditor = settingsViewModel::closeProfileEditor,
                                onNameChange = settingsViewModel::onNameChange,
                                onAgeChange = settingsViewModel::onAgeChange,
                                onHeightChange = settingsViewModel::onHeightChange,
                                onWeightChange = settingsViewModel::onWeightChange,
                                onSaveProfile = settingsViewModel::saveProfile
                            )
                        }
                    }
                }
            }
        }
    }
}
