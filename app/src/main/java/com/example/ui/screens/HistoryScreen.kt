package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DateRangeFilter
import com.example.data.model.GlucoseMeasurementType
import com.example.data.model.GlucoseUnit
import com.example.data.model.HistoryCategory
import com.example.domain.GlucoseConverter
import com.example.ui.components.BloodPressureMeasurementCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlucoseMeasurementCard
import com.example.ui.components.LtrNumberText
import com.example.ui.components.ScreenHeaderBlock
import com.example.ui.components.SehatyDatePickerDialog
import com.example.ui.localization.LocalAppStrings
import com.example.ui.viewmodel.HistoryRecordItem
import com.example.ui.viewmodel.HistoryUiState
import com.example.util.DateTimeFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onCategoryChange: (HistoryCategory) -> Unit,
    onGlucoseTypeChange: (GlucoseMeasurementType?) -> Unit,
    onDateRangeChange: (DateRangeFilter) -> Unit,
    onCustomDateSelected: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onOpenDetails: (HistoryRecordItem) -> Unit,
    onCloseDetails: () -> Unit,
    onEditGlucose: (Long) -> Unit,
    onEditBloodPressure: (Long) -> Unit,
    onRequestDelete: (HistoryRecordItem) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        SehatyDatePickerDialog(
            initialTimestamp = state.filters.customDateMillis ?: System.currentTimeMillis(),
            onDateSelectedUtcMillis = { selectedUtc ->
                val localDate = DateTimeFormatters.mergeDateAndTime(
                    existingTimestamp = System.currentTimeMillis(),
                    selectedUtcDateMillis = selectedUtc,
                    hour = 12,
                    minute = 0
                )
                onCustomDateSelected(localDate)
            },
            onDismiss = { showDatePicker = false }
        )
    }

    state.pendingDelete?.let { target ->
        val msg = when (target) {
            is HistoryRecordItem.Glucose -> strings.deleteGlucoseDialogMessage
            is HistoryRecordItem.BloodPressure -> strings.deleteBpDialogMessage
        }
        ConfirmDeleteDialog(
            message = msg,
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete
        )
    }

    state.selectedItem?.let { item ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseDetails,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            MeasurementDetailSheetContent(
                item = item,
                displayUnit = state.settings.preferredGlucoseUnit,
                onEdit = {
                    onCloseDetails()
                    when (item) {
                        is HistoryRecordItem.Glucose -> onEditGlucose(item.measurement.id)
                        is HistoryRecordItem.BloodPressure -> onEditBloodPressure(item.measurement.id)
                    }
                },
                onDelete = { onRequestDelete(item) },
                onClose = onCloseDetails
            )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                ScreenHeaderBlock(
                    title = strings.historyScreenTitle,
                    subtitle = strings.historyScreenSubtitle
                )
            }

            // Category Segmented Control
            item(key = "category_filter") {
                val categories = HistoryCategory.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    categories.forEachIndexed { index, category ->
                        val label = when (category) {
                            HistoryCategory.ALL -> strings.filterAll
                            HistoryCategory.GLUCOSE -> strings.filterGlucose
                            HistoryCategory.BLOOD_PRESSURE -> strings.filterBp
                        }
                        SegmentedButton(
                            selected = state.filters.category == category,
                            onClick = { onCategoryChange(category) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = categories.size
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_cat_${category.name.lowercase()}")
                        ) {
                            Text(text = label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Date Filter Row
            item(key = "date_filter") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.filterByDateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateRangeFilter.entries.forEach { range ->
                            val selected = state.filters.dateRange == range
                            val chipText = if (range == DateRangeFilter.CUSTOM_DATE &&
                                state.filters.customDateMillis != null
                            ) {
                                DateTimeFormatters.formatShortDate(
                                    state.filters.customDateMillis,
                                    strings.language
                                )
                            } else {
                                strings.dateRangeLabel(range)
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (range == DateRangeFilter.CUSTOM_DATE) {
                                        showDatePicker = true
                                    } else {
                                        onDateRangeChange(range)
                                    }
                                },
                                label = {
                                    Text(
                                        text = chipText,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = if (range == DateRangeFilter.CUSTOM_DATE) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = strings.pickDateAction,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("history_date_${range.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Glucose Measurement Type Filter (contextual — never mixes types!)
            item(key = "glucose_type_filter") {
                AnimatedVisibility(visible = state.filters.category != HistoryCategory.BLOOD_PRESSURE) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.filterByTypeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.filters.glucoseType == null,
                                onClick = { onGlucoseTypeChange(null) },
                                label = {
                                    Text(
                                        text = strings.filterAll,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("history_type_all")
                            )
                            GlucoseMeasurementType.entries.forEach { type ->
                                val selected = state.filters.glucoseType == type
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onGlucoseTypeChange(if (selected) null else type)
                                    },
                                    label = {
                                        Text(
                                            text = strings.measurementTypeLabel(type),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                                            )
                                        }
                                    } else null,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("history_type_${type.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Summary count & clear filters row
            item(key = "summary_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.historyCountLabel(state.items.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val activeType = state.filters.glucoseType
                        val contextCount = state.glucoseContextCount
                        if (activeType != null && contextCount != null) {
                            Text(
                                text = strings.contextCountNote(
                                    strings.measurementTypeLabel(activeType),
                                    contextCount
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    if (state.hasActiveFilters) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_clear_filters")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FilterAltOff,
                                contentDescription = strings.clearFilters,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.clearFilters)
                        }
                    }
                }
            }

            if (state.items.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = if (state.hasActiveFilters && state.totalStoredCount > 0) {
                            strings.historyEmptyFilteredTitle
                        } else {
                            strings.historyEmptyTitle
                        },
                        subtitle = strings.historyEmptySubtitle,
                        actionLabel = if (state.hasActiveFilters) strings.clearFilters else null,
                        onActionClick = if (state.hasActiveFilters) onClearFilters else null
                    )
                }
            } else {
                items(
                    items = state.items,
                    key = { it.stableKey }
                ) { record ->
                    when (record) {
                        is HistoryRecordItem.Glucose -> {
                            GlucoseMeasurementCard(
                                measurement = record.measurement,
                                displayUnit = state.settings.preferredGlucoseUnit,
                                onClick = { onOpenDetails(record) },
                                onEdit = { onEditGlucose(record.measurement.id) },
                                onDelete = { onRequestDelete(record) }
                            )
                        }

                        is HistoryRecordItem.BloodPressure -> {
                            BloodPressureMeasurementCard(
                                measurement = record.measurement,
                                onClick = { onOpenDetails(record) },
                                onEdit = { onEditBloodPressure(record.measurement.id) },
                                onDelete = { onRequestDelete(record) }
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MeasurementDetailSheetContent(
    item: HistoryRecordItem,
    displayUnit: GlucoseUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isGlucose = item is HistoryRecordItem.Glucose
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isGlucose) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Icon(
                    imageVector = if (isGlucose) Icons.Rounded.Bloodtype else Icons.Rounded.MonitorHeart,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(26.dp),
                    tint = if (isGlucose) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
            Column {
                Text(
                    text = strings.measurementDetailsTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (isGlucose) strings.glucoseLabel else strings.bloodPressureLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        when (item) {
            is HistoryRecordItem.Glucose -> {
                val m = item.measurement
                val origUnit = GlucoseUnit.fromCode(m.unit)
                val type = GlucoseMeasurementType.fromCode(m.measurementType)
                val preferredFormatted = "${GlucoseConverter.formatCanonical(m.value, displayUnit)} ${displayUnit.symbolEn}"
                val originalFormatted = "${GlucoseConverter.formatInput(m.originalValue, origUnit)} ${origUnit.symbolEn}"
                val canonicalFormatted = "${GlucoseConverter.formatValue(m.value, GlucoseUnit.MG_DL)} ${GlucoseUnit.MG_DL.symbolEn}"

                DetailRow(label = strings.glucoseValueLabel, value = preferredFormatted, isLtrValue = true)
                DetailRow(label = strings.measurementTypeLabel, value = strings.measurementTypeLabel(type))
                DetailRow(label = strings.enteredValueLabel, value = originalFormatted, isLtrValue = true)
                DetailRow(label = strings.canonicalValueLabel, value = canonicalFormatted, isLtrValue = true)
                DetailRow(
                    label = strings.recordedAtLabel,
                    value = DateTimeFormatters.formatDateTime(m.timestamp, strings.language)
                )
                DetailRow(
                    label = strings.updatedAtLabel,
                    value = DateTimeFormatters.formatDateTime(m.updatedAt, strings.language)
                )
                DetailRow(
                    label = strings.notesLabel,
                    value = m.notes.ifBlank { strings.noNotesAdded }
                )
            }

            is HistoryRecordItem.BloodPressure -> {
                val m = item.measurement
                DetailRow(
                    label = strings.bloodPressureLabel,
                    value = "${m.systolic} / ${m.diastolic} ${strings.mmHgUnit}",
                    isLtrValue = true
                )
                DetailRow(
                    label = strings.heartRateLabel,
                    value = "${m.pulse} ${strings.bpmUnit}",
                    isLtrValue = true
                )
                DetailRow(
                    label = strings.recordedAtLabel,
                    value = DateTimeFormatters.formatDateTime(m.timestamp, strings.language)
                )
                DetailRow(
                    label = strings.updatedAtLabel,
                    value = DateTimeFormatters.formatDateTime(m.updatedAt, strings.language)
                )
                DetailRow(
                    label = strings.notesLabel,
                    value = m.notes.ifBlank { strings.noNotesAdded }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onEdit,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("detail_edit_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.edit)
            }
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("detail_delete_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.delete)
            }
        }

        TextButton(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(text = strings.close)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isLtrValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        if (isLtrValue) {
            LtrNumberText(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1.1f)
            )
        }
    }
}
