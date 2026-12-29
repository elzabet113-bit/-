package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DateRangeFilter
import com.example.data.model.GlucoseMeasurementType
import com.example.data.model.HistoryCategory
import com.example.data.preferences.AppSettings
import com.example.data.repository.HealthRepository
import com.example.data.repository.SettingsRepository
import com.example.util.DateTimeFormatters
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

data class HistoryFilterState(
    val category: HistoryCategory = HistoryCategory.ALL,
    val glucoseType: GlucoseMeasurementType? = null,
    val dateRange: DateRangeFilter = DateRangeFilter.ALL,
    val customDateMillis: Long? = null
)

data class HistoryUiState(
    val items: List<HistoryRecordItem> = emptyList(),
    val filters: HistoryFilterState = HistoryFilterState(),
    val settings: AppSettings = AppSettings(),
    val totalStoredCount: Int = 0,
    val selectedItem: HistoryRecordItem? = null,
    val pendingDelete: HistoryRecordItem? = null,
    val glucoseContextCount: Int? = null
) {
    val hasActiveFilters: Boolean
        get() = filters.category != HistoryCategory.ALL ||
            filters.glucoseType != null ||
            filters.dateRange != DateRangeFilter.ALL
}

class HistoryViewModel(
    private val healthRepository: HealthRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val filters = MutableStateFlow(HistoryFilterState())
    private val selectedItem = MutableStateFlow<HistoryRecordItem?>(null)
    private val pendingDelete = MutableStateFlow<HistoryRecordItem?>(null)

    private val _events = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        healthRepository.allGlucoseMeasurements,
        healthRepository.allBloodPressureMeasurements,
        filters,
        settingsRepository.settingsFlow,
        combine(selectedItem, pendingDelete) { sel, del -> sel to del }
    ) { glucoseList, bpList, filter, settings, dialogPair ->
        val now = System.currentTimeMillis()
        val (rangeStart, rangeEnd) = computeDateBounds(filter.dateRange, filter.customDateMillis, now)

        val filteredGlucose = if (filter.category == HistoryCategory.BLOOD_PRESSURE) {
            emptyList()
        } else {
            glucoseList.filter { item ->
                val matchesType = filter.glucoseType == null ||
                    item.measurementType == filter.glucoseType.code
                val matchesDate = item.timestamp in rangeStart..rangeEnd
                matchesType && matchesDate
            }
        }

        val filteredBp = if (filter.category == HistoryCategory.GLUCOSE || filter.glucoseType != null) {
            emptyList()
        } else {
            bpList.filter { item -> item.timestamp in rangeStart..rangeEnd }
        }

        val merged = buildList {
            filteredGlucose.forEach { add(HistoryRecordItem.Glucose(it)) }
            filteredBp.forEach { add(HistoryRecordItem.BloodPressure(it)) }
        }.sortedByDescending { it.timestamp }

        val contextCount = filter.glucoseType?.let { filteredGlucose.size }

        HistoryUiState(
            items = merged,
            filters = filter,
            settings = settings,
            totalStoredCount = glucoseList.size + bpList.size,
            selectedItem = dialogPair.first,
            pendingDelete = dialogPair.second,
            glucoseContextCount = contextCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun setCategory(category: HistoryCategory) {
        filters.update {
            it.copy(
                category = category,
                glucoseType = if (category == HistoryCategory.BLOOD_PRESSURE) null else it.glucoseType
            )
        }
    }

    fun setGlucoseType(type: GlucoseMeasurementType?) {
        filters.update {
            it.copy(
                category = if (type != null && it.category == HistoryCategory.BLOOD_PRESSURE) {
                    HistoryCategory.GLUCOSE
                } else it.category,
                glucoseType = type
            )
        }
    }

    fun setDateRange(range: DateRangeFilter) {
        filters.update {
            it.copy(
                dateRange = range,
                customDateMillis = if (range == DateRangeFilter.CUSTOM_DATE) {
                    it.customDateMillis ?: System.currentTimeMillis()
                } else null
            )
        }
    }

    fun setCustomDate(localDateMillis: Long) {
        filters.update {
            it.copy(
                dateRange = DateRangeFilter.CUSTOM_DATE,
                customDateMillis = localDateMillis
            )
        }
    }

    fun clearFilters() {
        filters.value = HistoryFilterState()
    }

    fun openDetails(item: HistoryRecordItem) {
        selectedItem.value = item
    }

    fun closeDetails() {
        selectedItem.value = null
    }

    fun requestDelete(item: HistoryRecordItem) {
        pendingDelete.value = item
    }

    fun cancelDelete() {
        pendingDelete.value = null
    }

    fun confirmDelete() {
        val target = pendingDelete.value ?: return
        pendingDelete.value = null
        if (selectedItem.value?.stableKey == target.stableKey) {
            selectedItem.value = null
        }
        viewModelScope.launch {
            when (target) {
                is HistoryRecordItem.Glucose -> {
                    healthRepository.deleteGlucose(target.measurement)
                    _events.emit(SnackbarEvent.GlucoseDeleted)
                }

                is HistoryRecordItem.BloodPressure -> {
                    healthRepository.deleteBloodPressure(target.measurement)
                    _events.emit(SnackbarEvent.BloodPressureDeleted)
                }
            }
        }
    }

    private fun computeDateBounds(
        filter: DateRangeFilter,
        customDateMillis: Long?,
        now: Long
    ): Pair<Long, Long> = when (filter) {
        DateRangeFilter.ALL -> Long.MIN_VALUE to Long.MAX_VALUE
        DateRangeFilter.TODAY -> DateTimeFormatters.startOfDay(now) to DateTimeFormatters.endOfDay(now)
        DateRangeFilter.LAST_7_DAYS -> DateTimeFormatters.daysAgoStart(6, now) to DateTimeFormatters.endOfDay(now)
        DateRangeFilter.LAST_30_DAYS -> DateTimeFormatters.daysAgoStart(29, now) to DateTimeFormatters.endOfDay(now)
        DateRangeFilter.CUSTOM_DATE -> {
            val date = customDateMillis ?: now
            DateTimeFormatters.startOfDay(date) to DateTimeFormatters.endOfDay(date)
        }
    }
}
