package com.example.di

import android.content.Context
import com.example.data.local.SehatyDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.HealthRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UserProfileRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SehatyDatabase by lazy {
        SehatyDatabase.getInstance(appContext)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val healthRepository: HealthRepository by lazy {
        HealthRepository(
            glucoseDao = database.glucoseDao(),
            bloodPressureDao = database.bloodPressureDao()
        )
    }

    val userProfileRepository: UserProfileRepository by lazy {
        UserProfileRepository(
            userProfileDao = database.userProfileDao()
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(
            settingsDataStore = settingsDataStore,
            userProfileRepository = userProfileRepository
        )
    }
}
