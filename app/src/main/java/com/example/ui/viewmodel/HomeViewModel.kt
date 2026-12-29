package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entities.BloodPressureMeasurement
import com.example.data.local.entities.GlucoseMeasurement
import com.example.data.local.entities.UserProfile
import com.example.data.preferences.AppSettings
import com.example.data.repository.HealthRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UserProfileRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val userProfile: UserProfile? = null,
    val settings: AppSettings = AppSettings(),
    val latestGlucose: GlucoseMeasurement? = null,
    val latestBloodPressure: BloodPressureMeasurement? = null,
    val recentRecords: List<HistoryRecordItem> = emptyList(),
    val glucoseCount: Int = 0,
    val bloodPressureCount: Int = 0,
    val isLoading: Boolean = true
) {
    val hasAnyRecords: Boolean get() = glucoseCount > 0 || bloodPressureCount > 0
}

class HomeViewModel(
    healthRepository: HealthRepository,
    userProfileRepository: UserProfileRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        userProfileRepository.profileFlow,
        settingsRepository.settingsFlow,
        healthRepository.allGlucoseMeasurements,
        healthRepository.allBloodPressureMeasurements
    ) { profile, settings, glucoseList, bpList ->
        val recent = buildList {
            glucoseList.forEach { add(HistoryRecordItem.Glucose(it)) }
            bpList.forEach { add(HistoryRecordItem.BloodPressure(it)) }
        }
            .sortedByDescending { it.timestamp }
            .take(5)

        HomeUiState(
            userProfile = profile,
            settings = settings,
            latestGlucose = glucoseList.firstOrNull(),
            latestBloodPressure = bpList.firstOrNull(),
            recentRecords = recent,
            glucoseCount = glucoseList.size,
            bloodPressureCount = bpList.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}
