package com.example.data.repository

import com.example.data.local.dao.UserProfileDao
import com.example.data.local.entities.UserProfile
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.GlucoseUnit
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsDataStore
import kotlinx.coroutines.flow.Flow

class UserProfileRepository(
    private val userProfileDao: UserProfileDao
) {
    val profileFlow: Flow<UserProfile?> = userProfileDao.observeProfile()

    suspend fun getProfile(): UserProfile =
        userProfileDao.getProfile() ?: UserProfile()

    suspend fun saveProfile(profile: UserProfile) {
        userProfileDao.upsert(
            profile.copy(
                id = UserProfile.DEFAULT_PROFILE_ID,
                name = profile.name.trim()
            )
        )
    }
}

class SettingsRepository(
    private val settingsDataStore: SettingsDataStore,
    private val userProfileRepository: UserProfileRepository
) {
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    suspend fun setPreferredGlucoseUnit(unit: GlucoseUnit) {
        settingsDataStore.setPreferredGlucoseUnit(unit)
    }

    suspend fun setLanguage(language: AppLanguage) {
        settingsDataStore.setLanguage(language)
        val current = userProfileRepository.getProfile()
        userProfileRepository.saveProfile(current.copy(preferredLanguage = language.code))
    }

    suspend fun setTheme(theme: AppThemeMode) {
        settingsDataStore.setTheme(theme)
        val current = userProfileRepository.getProfile()
        userProfileRepository.saveProfile(current.copy(preferredTheme = theme.code))
    }
}
