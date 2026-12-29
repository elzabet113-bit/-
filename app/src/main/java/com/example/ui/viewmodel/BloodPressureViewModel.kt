package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entities.BloodPressureMeasurement
import com.example.data.repository.HealthRepository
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BloodPressureFormState(
    val editingId: Long? = null,
    val systolicText: String = "",
    val diastolicText: String = "",
    val pulseText: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val systolicError: ValidationError? = null,
    val diastolicError: ValidationError? = null,
    val pulseError: ValidationError? = null,
    val timestampError: ValidationError? = null,
    val isSaving: Boolean = false
) {
    val isEditing: Boolean get() = editingId != null
}

data class BloodPressureUiState(
    val form: BloodPressureFormState = BloodPressureFormState(),
    val measurements: List<BloodPressureMeasurement> = emptyList(),
    val pendingDelete: BloodPressureMeasurement? = null
)

class BloodPressureViewModel(
    private val healthRepository: HealthRepository
) : ViewModel() {

    private val formState = MutableStateFlow(BloodPressureFormState())
    private val pendingDelete = MutableStateFlow<BloodPressureMeasurement?>(null)

    private val _events = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    val uiState: StateFlow<BloodPressureUiState> = combine(
        formState,
        healthRepository.allBloodPressureMeasurements,
        pendingDelete
    ) { form, list, toDelete ->
        BloodPressureUiState(
            form = form,
            measurements = list,
            pendingDelete = toDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BloodPressureUiState()
    )

    fun onSystolicChange(value: String) {
        formState.update { it.copy(systolicText = value, systolicError = null) }
    }

    fun onDiastolicChange(value: String) {
        formState.update {
            it.copy(
                diastolicText = value,
                diastolicError = null,
                systolicError = if (it.systolicError == ValidationError.SYSTOLIC_NOT_GREATER_THAN_DIASTOLIC) null else it.systolicError
            )
        }
    }

    fun onPulseChange(value: String) {
        formState.update { it.copy(pulseText = value, pulseError = null) }
    }

    fun onTimestampChange(newTimestamp: Long) {
        formState.update { it.copy(timestamp = newTimestamp, timestampError = null) }
    }

    fun onNotesChange(value: String) {
        formState.update { it.copy(notes = value) }
    }

    fun startEditing(measurement: BloodPressureMeasurement) {
        formState.value = BloodPressureFormState(
            editingId = measurement.id,
            systolicText = measurement.systolic.toString(),
            diastolicText = measurement.diastolic.toString(),
            pulseText = measurement.pulse.toString(),
            timestamp = measurement.timestamp,
            notes = measurement.notes
        )
    }

    fun loadForEditingById(id: Long) {
        viewModelScope.launch {
            val existing = healthRepository.getBloodPressureById(id) ?: return@launch
            startEditing(existing)
        }
    }

    fun resetForm() {
        formState.value = BloodPressureFormState(timestamp = System.currentTimeMillis())
    }

    fun save() {
        val current = formState.value
        val result = HealthValidator.validateBloodPressure(
            rawSystolic = current.systolicText,
            rawDiastolic = current.diastolicText,
            rawPulse = current.pulseText,
            timestamp = current.timestamp
        )

        when (result) {
            is ValidationResult.Invalid -> {
                val sysErr = result.errors.firstOrNull {
                    it == ValidationError.SYSTOLIC_REQUIRED ||
                        it == ValidationError.SYSTOLIC_INVALID_NUMBER ||
                        it == ValidationError.SYSTOLIC_OUT_OF_RANGE ||
                        it == ValidationError.SYSTOLIC_NOT_GREATER_THAN_DIASTOLIC
                }
                val diaErr = result.errors.firstOrNull {
                    it == ValidationError.DIASTOLIC_REQUIRED ||
                        it == ValidationError.DIASTOLIC_INVALID_NUMBER ||
                        it == ValidationError.DIASTOLIC_OUT_OF_RANGE
                }
                val pulseErr = result.errors.firstOrNull {
                    it == ValidationError.PULSE_REQUIRED ||
                        it == ValidationError.PULSE_INVALID_NUMBER ||
                        it == ValidationError.PULSE_OUT_OF_RANGE
                }
                val timeErr = result.errors.firstOrNull {
                    it == ValidationError.FUTURE_TIMESTAMP
                }
                formState.update {
                    it.copy(
                        systolicError = sysErr,
                        diastolicError = diaErr,
                        pulseError = pulseErr,
                        timestampError = timeErr
                    )
                }
            }

            is ValidationResult.Valid -> {
                val valid = result.data
                viewModelScope.launch {
                    formState.update { it.copy(isSaving = true) }
                    val now = System.currentTimeMillis()
                    if (current.editingId != null) {
                        val existing = healthRepository.getBloodPressureById(current.editingId)
                        healthRepository.updateBloodPressure(
                            BloodPressureMeasurement(
                                id = current.editingId,
                                systolic = valid.systolic,
                                diastolic = valid.diastolic,
                                pulse = valid.pulse,
                                timestamp = current.timestamp,
                                notes = current.notes,
                                createdAt = existing?.createdAt ?: now,
                                updatedAt = now
                            )
                        )
                        _events.emit(SnackbarEvent.BloodPressureUpdated)
                    } else {
                        healthRepository.insertBloodPressure(
                            BloodPressureMeasurement(
                                systolic = valid.systolic,
                                diastolic = valid.diastolic,
                                pulse = valid.pulse,
                                timestamp = current.timestamp,
                                notes = current.notes,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                        _events.emit(SnackbarEvent.BloodPressureSaved)
                    }
                    resetForm()
                }
            }
        }
    }

    fun requestDelete(measurement: BloodPressureMeasurement) {
        pendingDelete.value = measurement
    }

    fun cancelDelete() {
        pendingDelete.value = null
    }

    fun confirmDelete() {
        val target = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            healthRepository.deleteBloodPressure(target)
            if (formState.value.editingId == target.id) {
                resetForm()
            }
            _events.emit(SnackbarEvent.BloodPressureDeleted)
        }
    }
}
