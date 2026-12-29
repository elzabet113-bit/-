package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entities.GlucoseMeasurement
import com.example.data.model.GlucoseMeasurementType
import com.example.data.model.GlucoseUnit
import com.example.data.repository.HealthRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.GlucoseConverter
import com.example.domain.HealthValidator
import com.example.domain.ValidationError
import com.example.domain.ValidationResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GlucoseFormState(
    val editingId: Long? = null,
    val valueText: String = "",
    val unit: GlucoseUnit = GlucoseUnit.MG_DL,
    val measurementType: GlucoseMeasurementType = GlucoseMeasurementType.FASTING,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val valueError: ValidationError? = null,
    val timestampError: ValidationError? = null,
    val isSaving: Boolean = false
) {
    val isEditing: Boolean get() = editingId != null

    val convertedPreview: Double?
        get() {
            val normalized = HealthValidator.normalizeDecimalInput(valueText)
            val parsed = normalized.toDoubleOrNull() ?: return null
            if (!parsed.isFinite() || parsed <= 0.0) return null
            val targetUnit = if (unit == GlucoseUnit.MG_DL) GlucoseUnit.MMOL_L else GlucoseUnit.MG_DL
            return GlucoseConverter.convert(parsed, unit, targetUnit)
        }
}

data class GlucoseUiState(
    val form: GlucoseFormState = GlucoseFormState(),
    val measurements: List<GlucoseMeasurement> = emptyList(),
    val preferredUnit: GlucoseUnit = GlucoseUnit.MG_DL,
    val pendingDelete: GlucoseMeasurement? = null
)

class GlucoseViewModel(
    private val healthRepository: HealthRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val formState = MutableStateFlow(GlucoseFormState())
    private val pendingDelete = MutableStateFlow<GlucoseMeasurement?>(null)
    private var unitInitializedFromSettings = false

    private val _events = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    val uiState: StateFlow<GlucoseUiState> = combine(
        formState,
        healthRepository.allGlucoseMeasurements,
        settingsRepository.settingsFlow,
        pendingDelete
    ) { form, list, settings, toDelete ->
        val syncedForm = if (!unitInitializedFromSettings && !form.isEditing) {
            unitInitializedFromSettings = true
            form.copy(unit = settings.preferredGlucoseUnit)
        } else {
            form
        }
        GlucoseUiState(
            form = syncedForm,
            measurements = list,
            preferredUnit = settings.preferredGlucoseUnit,
            pendingDelete = toDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GlucoseUiState()
    )

    init {
        viewModelScope.launch {
            val initialUnit = settingsRepository.settingsFlow.first().preferredGlucoseUnit
            if (!unitInitializedFromSettings && !formState.value.isEditing) {
                unitInitializedFromSettings = true
                formState.update { it.copy(unit = initialUnit) }
            }
        }
    }

    fun onValueChange(newValue: String) {
        formState.update { it.copy(valueText = newValue, valueError = null) }
    }

    fun onUnitChange(newUnit: GlucoseUnit) {
        formState.update { current ->
            if (current.unit == newUnit) return@update current
            val normalized = HealthValidator.normalizeDecimalInput(current.valueText)
            val parsed = normalized.toDoubleOrNull()
            val convertedText = if (parsed != null && parsed.isFinite() && parsed > 0.0) {
                val converted = GlucoseConverter.convert(parsed, current.unit, newUnit)
                GlucoseConverter.formatInput(converted, newUnit)
            } else {
                current.valueText
            }
            current.copy(
                unit = newUnit,
                valueText = convertedText,
                valueError = null
            )
        }
    }

    fun onMeasurementTypeChange(type: GlucoseMeasurementType) {
        formState.update { it.copy(measurementType = type) }
    }

    fun onTimestampChange(newTimestamp: Long) {
        formState.update { it.copy(timestamp = newTimestamp, timestampError = null) }
    }

    fun onNotesChange(newNotes: String) {
        formState.update { it.copy(notes = newNotes) }
    }

    fun startEditing(measurement: GlucoseMeasurement) {
        val originalUnit = GlucoseUnit.fromCode(measurement.unit)
        formState.value = GlucoseFormState(
            editingId = measurement.id,
            valueText = GlucoseConverter.formatInput(measurement.originalValue, originalUnit),
            unit = originalUnit,
            measurementType = GlucoseMeasurementType.fromCode(measurement.measurementType),
            timestamp = measurement.timestamp,
            notes = measurement.notes
        )
    }

    fun loadForEditingById(id: Long) {
        viewModelScope.launch {
            val existing = healthRepository.getGlucoseById(id) ?: return@launch
            startEditing(existing)
        }
    }

    fun resetForm() {
        val preferredUnit = uiState.value.preferredUnit
        formState.value = GlucoseFormState(
            unit = preferredUnit,
            timestamp = System.currentTimeMillis()
        )
    }

    fun save() {
        val current = formState.value
        val result = HealthValidator.validateGlucose(
            rawValue = current.valueText,
            unit = current.unit,
            timestamp = current.timestamp
        )

        when (result) {
            is ValidationResult.Invalid -> {
                val valueError = result.errors.firstOrNull {
                    it == ValidationError.GLUCOSE_REQUIRED ||
                        it == ValidationError.GLUCOSE_INVALID_NUMBER ||
                        it == ValidationError.GLUCOSE_OUT_OF_RANGE
                }
                val timeError = result.errors.firstOrNull {
                    it == ValidationError.FUTURE_TIMESTAMP
                }
                formState.update {
                    it.copy(
                        valueError = valueError,
                        timestampError = timeError
                    )
                }
            }

            is ValidationResult.Valid -> {
                val valid = result.data
                viewModelScope.launch {
                    formState.update { it.copy(isSaving = true) }
                    val now = System.currentTimeMillis()
                    if (current.editingId != null) {
                        val existing = healthRepository.getGlucoseById(current.editingId)
                        healthRepository.updateGlucose(
                            GlucoseMeasurement(
                                id = current.editingId,
                                value = valid.canonicalMgDl,
                                originalValue = valid.originalValue,
                                unit = valid.unit.code,
                                measurementType = current.measurementType.code,
                                timestamp = current.timestamp,
                                notes = current.notes,
                                createdAt = existing?.createdAt ?: now,
                                updatedAt = now
                            )
                        )
                        _events.emit(SnackbarEvent.GlucoseUpdated)
                    } else {
                        healthRepository.insertGlucose(
                            GlucoseMeasurement(
                                value = valid.canonicalMgDl,
                                originalValue = valid.originalValue,
                                unit = valid.unit.code,
                                measurementType = current.measurementType.code,
                                timestamp = current.timestamp,
                                notes = current.notes,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                        _events.emit(SnackbarEvent.GlucoseSaved)
                    }
                    resetForm()
                }
            }
        }
    }

    fun requestDelete(measurement: GlucoseMeasurement) {
        pendingDelete.value = measurement
    }

    fun cancelDelete() {
        pendingDelete.value = null
    }

    fun confirmDelete() {
        val target = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            healthRepository.deleteGlucose(target)
            if (formState.value.editingId == target.id) {
                resetForm()
            }
            _events.emit(SnackbarEvent.GlucoseDeleted)
        }
    }
}
