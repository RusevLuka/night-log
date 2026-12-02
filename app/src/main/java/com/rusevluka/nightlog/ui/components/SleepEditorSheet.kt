package com.rusevluka.nightlog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.domain.SleepTag
import com.rusevluka.nightlog.ui.SleepEditorMode
import com.rusevluka.nightlog.ui.theme.CalmTeal
import com.rusevluka.nightlog.ui.theme.NightOutline
import com.rusevluka.nightlog.ui.theme.NightSurface
import com.rusevluka.nightlog.ui.theme.NightSurfaceElevated
import com.rusevluka.nightlog.ui.theme.SoftRose
import com.rusevluka.nightlog.ui.theme.StarlightPeriwinkle
import com.rusevluka.nightlog.ui.theme.TextMuted
import com.rusevluka.nightlog.ui.theme.WarmAmber
import com.rusevluka.nightlog.ui.theme.qualityColor
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private enum class ActivePicker {
    NONE, START_DATE, START_TIME, END_DATE, END_TIME
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepEditorSheet(
    mode: SleepEditorMode,
    onDismiss: () -> Unit,
    onSave: (
        sleepStartEpochMillis: Long,
        wakeEndEpochMillis: Long,
        quality: Int,
        tags: Set<SleepTag>,
        notes: String
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val zone = remember { ZoneId.systemDefault() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialStart = remember(mode) {
        val millis = when (mode) {
            is SleepEditorMode.CompletingActive -> mode.startMillis
            is SleepEditorMode.CreatingManual -> mode.defaultStartMillis
            is SleepEditorMode.EditingExisting -> mode.session.sleepStartEpochMillis
        }
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    }

    val initialEnd = remember(mode) {
        val millis = when (mode) {
            is SleepEditorMode.CompletingActive -> mode.endMillis
            is SleepEditorMode.CreatingManual -> mode.defaultEndMillis
            is SleepEditorMode.EditingExisting -> mode.session.wakeEndEpochMillis
        }
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    }

    var startDateTime by remember(mode) { mutableStateOf(initialStart) }
    var endDateTime by remember(mode) { mutableStateOf(initialEnd) }
    var quality by remember(mode) {
        mutableIntStateOf(
            when (mode) {
                is SleepEditorMode.EditingExisting -> mode.session.quality.coerceIn(1, 5)
                else -> 4
            }
        )
    }
    var selectedTags by remember(mode) {
        mutableStateOf(
            when (mode) {
                is SleepEditorMode.EditingExisting -> mode.session.tags().toSet()
                else -> emptySet()
            }
        )
    }
    var notes by remember(mode) {
        mutableStateOf(
            when (mode) {
                is SleepEditorMode.EditingExisting -> mode.session.notes
                else -> ""
            }
        )
    }

    var activePicker by remember { mutableStateOf(ActivePicker.NONE) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val startMillis = startDateTime.atZone(zone).toInstant().toEpochMilli()
    val endMillis = endDateTime.atZone(zone).toInstant().toEpochMilli()
    val durationMinutes = (endMillis - startMillis) / 60_000L
    val isValidDuration = endMillis > startMillis && durationMinutes <= 24L * 60L

    val title = when (mode) {
        is SleepEditorMode.CompletingActive -> "How did you sleep?"
        is SleepEditorMode.CreatingManual -> "Log Sleep"
        is SleepEditorMode.EditingExisting -> "Edit Sleep Entry"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NightSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall
                )
                if (mode is SleepEditorMode.EditingExisting && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete entry",
                            tint = SoftRose
                        )
                    }
                }
            }

            // Bedtime & Wake-up pickers
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateTimeSelectorRow(
                    label = "Went to sleep",
                    icon = Icons.Rounded.Bedtime,
                    accentColor = StarlightPeriwinkle,
                    dateText = SleepFormatters.formatFullDate(startMillis, zone),
                    timeText = SleepFormatters.formatTime(startMillis, zone),
                    onDateClick = { activePicker = ActivePicker.START_DATE },
                    onTimeClick = { activePicker = ActivePicker.START_TIME }
                )

                DateTimeSelectorRow(
                    label = "Woke up",
                    icon = Icons.Rounded.WbSunny,
                    accentColor = WarmAmber,
                    dateText = SleepFormatters.formatFullDate(endMillis, zone),
                    timeText = SleepFormatters.formatTime(endMillis, zone),
                    onDateClick = { activePicker = ActivePicker.END_DATE },
                    onTimeClick = { activePicker = ActivePicker.END_TIME }
                )
            }

            // Duration summary banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isValidDuration) {
                    CalmTeal.copy(alpha = 0.12f)
                } else {
                    SoftRose.copy(alpha = 0.14f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isValidDuration) {
                        CalmTeal.copy(alpha = 0.35f)
                    } else {
                        SoftRose.copy(alpha = 0.45f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isValidDuration) {
                            "Total sleep duration"
                        } else if (endMillis <= startMillis) {
                            "Wake-up time must be after bedtime"
                        } else {
                            "Duration cannot exceed 24 hours"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isValidDuration) CalmTeal else SoftRose
                    )
                    if (isValidDuration) {
                        Text(
                            text = SleepFormatters.formatDuration(durationMinutes),
                            style = MaterialTheme.typography.titleMedium,
                            color = CalmTeal
                        )
                    }
                }
            }

            // Quality Rating Selector (1-5)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sleep Quality",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$quality/5 · ${SleepFormatters.qualityLabel(quality)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = qualityColor(quality)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (rating in 1..5) {
                        val isSelected = rating <= quality
                        val accent = qualityColor(quality)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (rating == quality) {
                                accent.copy(alpha = 0.22f)
                            } else {
                                NightSurfaceElevated
                            },
                            border = BorderStroke(
                                width = if (rating == quality) 1.5.dp else 1.dp,
                                color = if (rating == quality) accent else NightOutline.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { quality = rating }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Rate $rating stars",
                                    tint = if (isSelected) accent else TextMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "$rating",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) accent else TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Tags
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Factors & Feelings",
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SleepTag.entries.forEach { tag ->
                        val selected = selectedTags.contains(tag)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedTags = if (selected) {
                                    selectedTags - tag
                                } else {
                                    selectedTags + tag
                                }
                            },
                            label = {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StarlightPeriwinkle.copy(alpha = 0.22f),
                                selectedLabelColor = StarlightPeriwinkle
                            )
                        )
                    }
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Dreams, interruptions, bedroom temperature...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(startMillis, endMillis, quality, selectedTags, notes)
                    },
                    enabled = isValidDuration,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = when (mode) {
                            is SleepEditorMode.CompletingActive -> "Save Sleep"
                            is SleepEditorMode.CreatingManual -> "Add Entry"
                            is SleepEditorMode.EditingExisting -> "Save Changes"
                        }
                    )
                }
            }
        }
    }

    // Date & Time Pickers
    when (activePicker) {
        ActivePicker.START_DATE -> {
            SleepDatePickerModal(
                initialDate = startDateTime.toLocalDate(),
                onConfirm = { picked ->
                    startDateTime = LocalDateTime.of(picked, startDateTime.toLocalTime())
                    activePicker = ActivePicker.NONE
                },
                onDismiss = { activePicker = ActivePicker.NONE }
            )
        }
        ActivePicker.END_DATE -> {
            SleepDatePickerModal(
                initialDate = endDateTime.toLocalDate(),
                onConfirm = { picked ->
                    endDateTime = LocalDateTime.of(picked, endDateTime.toLocalTime())
                    activePicker = ActivePicker.NONE
                },
                onDismiss = { activePicker = ActivePicker.NONE }
            )
        }
        ActivePicker.START_TIME -> {
            SleepTimePickerModal(
                title = "Bedtime",
                initialTime = startDateTime.toLocalTime(),
                onConfirm = { picked ->
                    startDateTime = LocalDateTime.of(startDateTime.toLocalDate(), picked)
                    activePicker = ActivePicker.NONE
                },
                onDismiss = { activePicker = ActivePicker.NONE }
            )
        }
        ActivePicker.END_TIME -> {
            SleepTimePickerModal(
                title = "Wake-up time",
                initialTime = endDateTime.toLocalTime(),
                onConfirm = { picked ->
                    endDateTime = LocalDateTime.of(endDateTime.toLocalDate(), picked)
                    activePicker = ActivePicker.NONE
                },
                onDismiss = { activePicker = ActivePicker.NONE }
            )
        }
        ActivePicker.NONE -> Unit
    }

    if (showDeleteConfirm && mode is SleepEditorMode.EditingExisting && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete sleep entry?") },
            text = { Text("This sleep session will be permanently removed from your log.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(mode.session.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = SoftRose)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DateTimeSelectorRow(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    dateText: String,
    timeText: String,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NightSurfaceElevated,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightSurface,
                    modifier = Modifier
                        .weight(1.2f)
                        .clickable(onClick = onDateClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightSurface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onTimeClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepDatePickerModal(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val selected = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onConfirm(selected)
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimePickerModal(
    title: String,
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
