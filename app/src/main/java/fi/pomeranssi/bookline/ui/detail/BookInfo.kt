package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.SeriesEntry
import fi.pomeranssi.bookline.ui.components.BookCover
import fi.pomeranssi.bookline.ui.components.HtmlText
import fi.pomeranssi.bookline.ui.components.RatingStars
import java.util.Locale

// The parts that the page of a book in the library shares with the page of a book in the catalog.

/** The cover and the title. [content] goes below the authors. */
@Composable
internal fun BookHeader(
    title: String,
    authors: List<String>,
    series: List<SeriesEntry>,
    coverUrl: String?,
    onSeriesClick: (seriesId: Int) -> Unit,
    isSeriesLinked: (seriesId: Int) -> Boolean = { true },
    content: @Composable ColumnScope.() -> Unit,
) {
    var showCoverDialog by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxWidth()) {
        BookCover(
            imageUrl = coverUrl,
            contentDescription = stringResource(R.string.cover_of_book, title),
            modifier =
                Modifier
                    .size(width = 120.dp, height = 180.dp)
                    .clickable { showCoverDialog = true },
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )

            series.forEach { entry ->
                val isLinked = isSeriesLinked(entry.seriesId)
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isLinked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (isLinked) Modifier.clickable { onSeriesClick(entry.seriesId) } else Modifier,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = authors.joinToString(", "),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            content()
        }
    }

    if (showCoverDialog && coverUrl != null) {
        FullScreenCoverDialog(
            imageUrl = coverUrl,
            title = title,
            onDismiss = { showCoverDialog = false },
        )
    }
}

/** The average rating, and [items] as labels and values. */
@Composable
internal fun MetaRows(
    averageRating: Double?,
    items: List<Pair<String, String>>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (averageRating != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.meta_average_rating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(120.dp),
                )
                RatingStars(
                    rating = averageRating,
                    starSize = 14.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    showEmptyStars = true,
                    // The number next to the stars tells the same.
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = String.format(Locale.getDefault(), "%.2f", averageRating),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items.forEach { (label, value) ->
            Row {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(120.dp),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/**
 * The edition of the book, below [MetaRows]. A tap lets the user choose another one. [value] is null
 * when Hardcover has neither the language nor the format.
 */
@Composable
internal fun EditionMetaRow(
    value: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) = EditableMetaRow(
    label = stringResource(R.string.meta_edition),
    value = value ?: stringResource(R.string.edition_unknown),
    clickLabel = stringResource(R.string.action_change_edition),
    enabled = enabled,
    onClick = onClick,
)

/** A label and a value that the user can change with a tap, below [MetaRows]. */
@Composable
internal fun EditableMetaRow(
    label: String,
    value: String,
    clickLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = enabled,
                    onClickLabel = clickLabel,
                    role = Role.Button,
                    onClick = onClick,
                ).heightIn(min = 48.dp)
                .dimUnless(enabled),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The end of the page: the description, if there is one, and the link to Hardcover. */
@Composable
internal fun DescriptionAndLink(
    description: String?,
    hardcoverUrl: String,
) {
    val uriHandler = LocalUriHandler.current

    if (description != null) {
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.description_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))
        HtmlText(
            html = description,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider()
    Spacer(modifier = Modifier.height(8.dp))
    TextButton(onClick = { uriHandler.openUri(hardcoverUrl) }) {
        Icon(
            imageVector = Icons.Default.AutoStories,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(stringResource(R.string.hardcover))
    }
}

/** Gives a control that has no disabled look of its own the one of Material 3. */
internal fun Modifier.dimUnless(enabled: Boolean): Modifier = if (enabled) this else alpha(DISABLED_ALPHA)

private const val DISABLED_ALPHA = 0.38f
