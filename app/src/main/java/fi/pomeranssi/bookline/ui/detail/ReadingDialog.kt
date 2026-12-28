package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.ui.common.DateFormatters
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Lets the user change the dates of [reading], or give the dates of a new one if it is null.
 * [endMarksRead] tells that Hardcover marks the book as read when the reading gets an end date.
 */
@Composable
internal fun ReadingDialog(
    reading: Reading?,
    endMarksRead: Boolean,
    onDismiss: () -> Unit,
    onSave: (startedAt: LocalDate?, finishedAt: LocalDate?) -> Unit,
    onRemove: () -> Unit = {},
) {
    var start by remember { mutableStateOf(reading?.startedAt) }
    var end by remember { mutableStateOf(reading?.finishedAt) }
    val endIsBeforeStart = start?.let { end?.isBefore(it) } == true
    val hasDate = start != null || end != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (reading != null) R.string.reading_edit_title else R.string.reading_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField(label = stringResource(R.string.reading_start), date = start, onDateChange = { start = it })
                DateField(label = stringResource(R.string.reading_end), date = end, onDateChange = { end = it })
                if (endIsBeforeStart) {
                    Text(
                        text = stringResource(R.string.reading_end_before_start),
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (endMarksRead && end != null) {
                    Text(stringResource(R.string.reading_end_marks_read))
                }
                if (reading != null) {
                    TextButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(R.string.reading_remove))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(start, end) }, enabled = !endIsBeforeStart && (hasDate || reading != null)) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun DateField(
    label: String,
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, modifier = Modifier.weight(1f))
        TextButton(onClick = { showPicker = true }) {
            Text(date?.format(DateFormatters.displayDate) ?: stringResource(R.string.not_set))
        }
        IconButton(onClick = { onDateChange(null) }, enabled = date != null) {
            Icon(
                imageVector = Icons.Default.Clear,
                contentDescription = stringResource(R.string.action_clear_date),
            )
        }
    }

    if (showPicker) {
        PastDatePicker(
            date = date,
            onDismiss = { showPicker = false },
            onSelect = {
                showPicker = false
                onDateChange(it)
            },
        )
    }
}

/** A date picker without the days in the future. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastDatePicker(
    date: LocalDate?,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val years = DatePickerDefaults.YearRange.first..today.year
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = date?.takeIf { it.year in years }?.toUtcMillis(),
            yearRange = years,
            selectableDates =
                remember {
                    object : SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today.toUtcMillis()
                    }
                },
        )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onSelect(it.toUtcDate()) } },
                enabled = state.selectedDateMillis != null,
            ) {
                Text(stringResource(R.string.action_select))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = state)
    }
}

// The date picker of Material gives a day as its midnight in UTC, also when the device is elsewhere.
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Preview(showBackground = true)
@Composable
private fun ReadingDialogPreview() {
    BooklineTheme(dynamicColor = false) {
        ReadingDialog(
            reading = Reading(id = 1, startedAt = LocalDate.of(2026, 1, 4), finishedAt = LocalDate.of(2026, 1, 20)),
            endMarksRead = true,
            onDismiss = {},
            onSave = { _, _ -> },
        )
    }
}
