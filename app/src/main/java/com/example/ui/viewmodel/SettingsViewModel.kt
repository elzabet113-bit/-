package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entities.UserProfile
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.GlucoseUnit
import com.example.data.preferences.AppSettings
import com.example.data.repository.SettingsRepository
import com.example.data.repository.UserProfileRepository
import com.example.domain.HealthValidator
import com.example.domain.ValidationError
import com.example.domain.ValidationResult
import java.util.Locale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileFormState(
    val nameText: String = "",
    val ageText: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val nameError: ValidationError? = null,
    val ageError: ValidationError? = null,
    val heightError: ValidationError? = null,
    val weightError: ValidationError? = null,
    val isEditing: Boolean = false
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val profile: UserProfile = UserProfile(),
    val profileForm: ProfileFormState = ProfileFormState()
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {

    private val profileForm = MutableStateFlow(ProfileFormState())
    private val _events = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        userProfileRepository.profileFlow,
        profileForm
    ) { settings, profileOrNull, form ->
        SettingsUiState(
            settings = settings,
            profile = profileOrNull ?: UserProfile(),
            profileForm = form
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            _events.emit(SnackbarEvent.SettingsUpdated)
        }
    }

    fun setTheme(theme: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.setTheme(theme)
            _events.emit(SnackbarEvent.SettingsUpdated)
        }
    }

    fun setPreferredGlucoseUnit(unit: GlucoseUnit) {
        viewModelScope.launch {
            settingsRepository.setPreferredGlucoseUnit(unit)
            _events.emit(SnackbarEvent.SettingsUpdated)
        }
    }

    fun openProfileEditor() {
        val current = uiState.value.profile
        profileForm.value = ProfileFormState(
            nameText = current.name,
            ageText = current.age?.toString().orEmpty(),
            heightText = current.height?.let { formatCleanDouble(it) }.orEmpty(),
            weightText = current.weight?.let { formatCleanDouble(it) }.orEmpty(),
            isEditing = true
        )
    }

    fun closeProfileEditor() {
        profileForm.update { it.copy(isEditing = false) }
    }

    fun onNameChange(value: String) {
        profileForm.update { it.copy(nameText = value, nameError = null) }
    }

    fun onAgeChange(value: String) {
        profileForm.update { it.copy(ageText = value, ageError = null) }
    }

    fun onHeightChange(value: String) {
        profileForm.update { it.copy(heightText = value, heightError = null) }
    }

    fun onWeightChange(value: String) {
        profileForm.update { it.copy(weightText = value, weightError = null) }
    }

    fun saveProfile() {
        val form = profileForm.value
        val result = HealthValidator.validateProfile(
            rawName = form.nameText,
            rawAge = form.ageText,
            rawHeight = form.heightText,
            rawWeight = form.weightText
        )

        when (result) {
            is ValidationResult.Invalid -> {
                profileForm.update {
                    it.copy(
                        nameError = result.errors.firstOrNull { e -> e == ValidationError.NAME_TOO_LONG },
                        ageError = result.errors.firstOrNull { e -> e == ValidationError.AGE_INVALID },
                        heightError = result.errors.firstOrNull { e -> e == ValidationError.HEIGHT_INVALID },
                        weightError = result.errors.firstOrNull { e -> e == ValidationError.WEIGHT_INVALID }
                    )
                }
            }

            is ValidationResult.Valid -> {
                val valid = result.data
                val settings = uiState.value.settings
                viewModelScope.launch {
                    userProfileRepository.saveProfile(
                        UserProfile(
                            id = UserProfile.DEFAULT_PROFILE_ID,
                            name = valid.name,
                            age = valid.age,
                            height = valid.height,
                            weight = valid.weight,
                            preferredLanguage = settings.language.code,
                            preferredTheme = settings.theme.code
                        )
                    )
                    profileForm.update { it.copy(isEditing = false) }
                    _events.emit(SnackbarEvent.ProfileSaved)
                }
            }
        }
    }

    private fun formatCleanDouble(value: Double): String {
        val intVal = value.toInt()
        return if (kotlin.math.abs(value - intVal) < 0.05) intVal.toString()
        else String.format(Locale.US, "%.1f", value)
    }
}
