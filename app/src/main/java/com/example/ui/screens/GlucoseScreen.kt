package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.GlucoseMeasurement
import com.example.data.model.GlucoseMeasurementType
import com.example.data.model.GlucoseUnit
import com.example.domain.GlucoseConverter
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DateTimePickerRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlucoseMeasurementCard
import com.example.ui.components.ScreenHeaderBlock
import com.example.ui.components.SectionHeader
import com.example.ui.components.SehatyDatePickerDialog
import com.example.ui.components.SehatyTimePickerDialog
import com.example.ui.localization.LocalAppStrings
import com.example.ui.viewmodel.GlucoseUiState
import com.example.util.DateTimeFormatters

@Composable
fun GlucoseScreen(
    state: GlucoseUiState,
    onValueChange: (String) -> Unit,
    onUnitChange: (GlucoseUnit) -> Unit,
    onMeasurementTypeChange: (GlucoseMeasurementType) -> Unit,
    onTimestampChange: (Long) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit,
    onEditRecord: (GlucoseMeasurement) -> Unit,
    onRequestDelete: (GlucoseMeasurement) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val form = state.form
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        SehatyDatePickerDialog(
            initialTimestamp = form.timestamp,
            onDateSelectedUtcMillis = { selectedUtc ->
                onTimestampChange(DateTimeFormatters.mergeDateAndTime(form.timestamp, selectedUtc))
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        SehatyTimePickerDialog(
            initialTimestamp = form.timestamp,
            onTimeSelected = { hour, minute ->
                onTimestampChange(DateTimeFormatters.updateTime(form.timestamp, hour, minute))
            },
            onDismiss = { showTimePicker = false }
        )
    }

    state.pendingDelete?.let {
        ConfirmDeleteDialog(
            message = strings.deleteGlucoseDialogMessage,
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete
        )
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "header") {
                ScreenHeaderBlock(
                    title = strings.glucoseScreenTitle,
                    subtitle = strings.glucoseScreenSubtitle
                )
            }

            item(key = "form") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = if (form.isEditing) 2.dp else 1.dp,
                        color = if (form.isEditing) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        }
                    ),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (form.isEditing) strings.editGlucoseTitle else strings.addGlucoseTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (form.isEditing) {
                                TextButton(
                                    onClick = onCancelEdit,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(text = strings.cancel)
                                }
                            }
                        }

                        // Unit Selection Segmented Control
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.unitLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val units = GlucoseUnit.entries
                                units.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = form.unit == unit,
                                        onClick = { onUnitChange(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = units.size
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("glucose_unit_${unit.code.lowercase()}")
                                    ) {
                                        Text(
                                            text = unit.symbolEn,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        // Glucose Value Input
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = form.valueText,
                                onValueChange = onValueChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("glucose_value_input"),
                                label = {
                                    Text("${strings.glucoseValueLabel} (${form.unit.symbolEn})")
                                },
                                placeholder = {
                                    Text(
                                        if (form.unit == GlucoseUnit.MG_DL) {
                                            strings.glucoseValueHintMgDl
                                        } else {
                                            strings.glucoseValueHintMmol
                                        }
                                    )
                                },
                                isError = form.valueError != null,
                                supportingText = form.valueError?.let { err ->
                                    {
                                        Text(
                                            text = strings.validationMessage(err, form.unit),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                },
                                suffix = {
                                    Text(
                                        text = form.unit.symbolEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            val preview = form.convertedPreview
                            AnimatedVisibility(visible = preview != null && form.valueError == null) {
                                if (preview != null) {
                                    val otherUnit = if (form.unit == GlucoseUnit.MG_DL) {
                                        GlucoseUnit.MMOL_L
                                    } else {
                                        GlucoseUnit.MG_DL
                                    }
                                    val convertedText =
                                        "${GlucoseConverter.formatValue(preview, otherUnit)} ${otherUnit.symbolEn}"
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = strings.convertedPreviewLabel(convertedText),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Measurement Context Type Chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.measurementTypeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlucoseMeasurementType.entries.forEach { type ->
                                    val selected = form.measurementType == type
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onMeasurementTypeChange(type) },
                                        label = {
                                            Text(
                                                text = strings.measurementTypeLabel(type),
                                                style = MaterialTheme.typography.labelLarge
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
                                            .testTag("glucose_type_${type.code.lowercase()}")
                                    )
                                }
                            }
                        }

                        // Editable Date & Time
                        DateTimePickerRow(
                            timestamp = form.timestamp,
                            onDateClick = { showDatePicker = true },
                            onTimeClick = { showTimePicker = true },
                            errorText = form.timestampError?.let { strings.validationMessage(it) }
                        )

                        // Optional Notes
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = onNotesChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("glucose_notes_input"),
                            label = { Text(strings.notesLabel) },
                            placeholder = { Text(strings.notesPlaceholder) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp)
                        )

                        // Save Button
                        Button(
                            onClick = onSave,
                            enabled = !form.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("glucose_save_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (form.isEditing) {
                                    strings.updateMeasurement
                                } else {
                                    strings.saveMeasurement
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item(key = "list_header") {
                SectionHeader(title = "${strings.savedGlucoseListTitle} (${state.measurements.size})")
            }

            if (state.measurements.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Bloodtype,
                        title = strings.glucoseEmptyTitle,
                        subtitle = strings.glucoseEmptySubtitle
                    )
                }
            } else {
                items(
                    items = state.measurements,
                    key = { "g_${it.id}" }
                ) { measurement ->
                    GlucoseMeasurementCard(
                        measurement = measurement,
                        displayUnit = state.preferredUnit,
                        onEdit = { onEditRecord(measurement) },
                        onDelete = { onRequestDelete(measurement) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
