package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.di.AppContainer

class SehatyViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(
                    healthRepository = container.healthRepository,
                    userProfileRepository = container.userProfileRepository,
                    settingsRepository = container.settingsRepository
                ) as T

            modelClass.isAssignableFrom(GlucoseViewModel::class.java) ->
                GlucoseViewModel(
                    healthRepository = container.healthRepository,
                    settingsRepository = container.settingsRepository
                ) as T

            modelClass.isAssignableFrom(BloodPressureViewModel::class.java) ->
                BloodPressureViewModel(
                    healthRepository = container.healthRepository
                ) as T

            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(
                    healthRepository = container.healthRepository,
                    settingsRepository = container.settingsRepository
                ) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(
                    settingsRepository = container.settingsRepository,
                    userProfileRepository = container.userProfileRepository
                ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
