package com.example.ui.viewmodel

import com.example.data.local.entities.BloodPressureMeasurement
import com.example.data.local.entities.GlucoseMeasurement

sealed interface HistoryRecordItem {
    val stableKey: String
    val timestamp: Long

    data class Glucose(val measurement: GlucoseMeasurement) : HistoryRecordItem {
        override val stableKey: String = "glucose_${measurement.id}"
        override val timestamp: Long = measurement.timestamp
    }

    data class BloodPressure(val measurement: BloodPressureMeasurement) : HistoryRecordItem {
        override val stableKey: String = "bp_${measurement.id}"
        override val timestamp: Long = measurement.timestamp
    }
}

sealed interface SnackbarEvent {
    data object GlucoseSaved : SnackbarEvent
    data object GlucoseUpdated : SnackbarEvent
    data object GlucoseDeleted : SnackbarEvent
    data object BloodPressureSaved : SnackbarEvent
    data object BloodPressureUpdated : SnackbarEvent
    data object BloodPressureDeleted : SnackbarEvent
    data object ProfileSaved : SnackbarEvent
    data object SettingsUpdated : SnackbarEvent
}
