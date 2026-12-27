package fi.pomeranssi.bookline.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.ui.common.DateFormatters
import java.time.LocalDate

/** The reading status with its icon. Shows [date] when the user has finished the book or given it up. */
@Composable
fun ReadingStatusLabel(
    status: ReadingStatus,
    date: LocalDate?,
    style: TextStyle,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    val dateText = date?.format(DateFormatters.displayDate)
    val text =
        when (status) {
            ReadingStatus.WantToRead -> {
                stringResource(R.string.status_to_read)
            }

            ReadingStatus.CurrentlyReading -> {
                stringResource(R.string.status_currently_reading)
            }

            ReadingStatus.Paused -> {
                stringResource(R.string.status_paused)
            }

            ReadingStatus.Read -> {
                if (dateText != null) {
                    stringResource(R.string.status_read_on, dateText)
                } else {
                    stringResource(R.string.status_read)
                }
            }

            ReadingStatus.DidNotFinish -> {
                if (dateText != null) {
                    stringResource(R.string.status_did_not_finish_on, dateText)
                } else {
                    stringResource(R.string.status_did_not_finish)
                }
            }
        }
    val icon =
        when (status) {
            ReadingStatus.WantToRead -> Icons.Default.Book
            ReadingStatus.CurrentlyReading -> Icons.AutoMirrored.Filled.MenuBook
            ReadingStatus.Paused -> Icons.Default.Pause
            ReadingStatus.Read -> null
            ReadingStatus.DidNotFinish -> Icons.Default.Block
        }
    val color =
        when (status) {
            ReadingStatus.WantToRead -> MaterialTheme.colorScheme.secondary
            ReadingStatus.CurrentlyReading, ReadingStatus.Paused -> MaterialTheme.colorScheme.tertiary
            ReadingStatus.Read, ReadingStatus.DidNotFinish -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = color,
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(text = text, style = style, color = color)
    }
}
