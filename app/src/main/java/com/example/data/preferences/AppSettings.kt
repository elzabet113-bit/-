package com.example.data.preferences

import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.GlucoseUnit

data class AppSettings(
    val preferredGlucoseUnit: GlucoseUnit = GlucoseUnit.MG_DL,
    val language: AppLanguage = AppLanguage.ARABIC,
    val theme: AppThemeMode = AppThemeMode.SYSTEM
)
