package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.entities.BloodPressureMeasurement
import com.example.ui.components.BloodPressureMeasurementCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DateTimePickerRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScreenHeaderBlock
import com.example.ui.components.SectionHeader
import com.example.ui.components.SehatyDatePickerDialog
import com.example.ui.components.SehatyTimePickerDialog
import com.example.ui.localization.LocalAppStrings
import com.example.ui.viewmodel.BloodPressureUiState
import com.example.util.DateTimeFormatters

@Composable
fun BloodPressureScreen(
    state: BloodPressureUiState,
    onSystolicChange: (String) -> Unit,
    onDiastolicChange: (String) -> Unit,
    onPulseChange: (String) -> Unit,
    onTimestampChange: (Long) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit,
    onEditRecord: (BloodPressureMeasurement) -> Unit,
    onRequestDelete: (BloodPressureMeasurement) -> Unit,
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
            message = strings.deleteBpDialogMessage,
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
                    title = strings.bpScreenTitle,
                    subtitle = strings.bpScreenSubtitle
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
                            MaterialTheme.colorScheme.primary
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
                                text = if (form.isEditing) strings.editBpTitle else strings.addBpTitle,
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

                        // Systolic & Diastolic side-by-side
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = form.systolicText,
                                onValueChange = onSystolicChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bp_systolic_input"),
                                label = { Text(strings.systolicLabel) },
                                placeholder = { Text(strings.systolicHint) },
                                isError = form.systolicError != null,
                                supportingText = form.systolicError?.let { err ->
                                    {
                                        Text(
                                            text = strings.validationMessage(err),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                },
                                suffix = {
                                    Text(
                                        text = strings.mmHgUnit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(16.dp),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            OutlinedTextField(
                                value = form.diastolicText,
                                onValueChange = onDiastolicChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bp_diastolic_input"),
                                label = { Text(strings.diastolicLabel) },
                                placeholder = { Text(strings.diastolicHint) },
                                isError = form.diastolicError != null,
                                supportingText = form.diastolicError?.let { err ->
                                    {
                                        Text(
                                            text = strings.validationMessage(err),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                },
                                suffix = {
                                    Text(
                                        text = strings.mmHgUnit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(16.dp),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // Heart Rate / Pulse
                        OutlinedTextField(
                            value = form.pulseText,
                            onValueChange = onPulseChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bp_pulse_input"),
                            label = { Text(strings.pulseLabel) },
                            placeholder = { Text(strings.pulseHint) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = strings.heartRateLabel,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            },
                            suffix = {
                                Text(
                                    text = strings.bpmUnit,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            },
                            isError = form.pulseError != null,
                            supportingText = form.pulseError?.let { err ->
                                {
                                    Text(
                                        text = strings.validationMessage(err),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )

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
                                .testTag("bp_notes_input"),
                            label = { Text(strings.notesLabel) },
                            placeholder = { Text(strings.notesPlaceholder) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp)
                        )

                        // Non-diagnostic safety note
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = strings.bpNoteNonDiagnostic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        // Save Button
                        Button(
                            onClick = onSave,
                            enabled = !form.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("bp_save_button"),
                            shape = RoundedCornerShape(16.dp)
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
                SectionHeader(title = "${strings.savedBpListTitle} (${state.measurements.size})")
            }

            if (state.measurements.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.MonitorHeart,
                        title = strings.bpEmptyTitle,
                        subtitle = strings.bpEmptySubtitle
                    )
                }
            } else {
                items(
                    items = state.measurements,
                    key = { "bp_${it.id}" }
                ) { measurement ->
                    BloodPressureMeasurementCard(
                        measurement = measurement,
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
