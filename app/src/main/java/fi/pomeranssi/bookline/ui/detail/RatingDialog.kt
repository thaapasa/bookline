package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.ui.components.ratingText
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val MAX_HALVES = 10

/** Lets the user choose a rating with half stars. [onSave] gets null when the user clears the rating. */
@Composable
internal fun RatingDialog(
    rating: Double?,
    onDismiss: () -> Unit,
    onSave: (rating: Double?) -> Unit,
) {
    var halves by remember { mutableStateOf(((rating ?: 0.0) * 2).roundToInt()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rating_title)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                StarPicker(halves = halves, onHalvesChange = { halves = it })
                if (rating != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(stringResource(R.string.rating_clear))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(halves / 2.0) }, enabled = halves > 0) {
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

/** Five stars. A tap on the left half of a star gives a half. */
@Composable
private fun StarPicker(
    halves: Int,
    onHalvesChange: (Int) -> Unit,
) {
    val title = stringResource(R.string.rating_title)
    val state = if (halves > 0) ratingText(halves / 2.0) else stringResource(R.string.not_set)
    Row(
        modifier =
            Modifier
                .widthIn(max = 280.dp)
                .pointerInput(onHalvesChange) {
                    detectTapGestures { tap ->
                        onHalvesChange(ceil(tap.x / size.width * MAX_HALVES).toInt().coerceIn(1, MAX_HALVES))
                    }
                }.clearAndSetSemantics {
                    contentDescription = title
                    stateDescription = state
                    progressBarRangeInfo =
                        ProgressBarRangeInfo(
                            current = halves.toFloat(),
                            range = 0f..MAX_HALVES.toFloat(),
                            steps = MAX_HALVES - 1,
                        )
                    setProgress { target ->
                        onHalvesChange(target.roundToInt().coerceIn(1, MAX_HALVES))
                        true
                    }
                },
    ) {
        repeat(MAX_HALVES / 2) { index ->
            Icon(
                imageVector =
                    when {
                        halves >= index * 2 + 2 -> Icons.Default.Star
                        halves == index * 2 + 1 -> Icons.AutoMirrored.Filled.StarHalf
                        else -> Icons.Default.StarBorder
                    },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RatingDialogPreview() {
    BooklineTheme(dynamicColor = false) {
        RatingDialog(rating = 3.5, onDismiss = {}, onSave = {})
    }
}
