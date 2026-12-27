package fi.pomeranssi.bookline.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

private val COVER_WIDTH = 85.dp

private val DESATURATED = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun BookCard(
    book: Book,
    modifier: Modifier = Modifier,
    showSeriesInfo: Boolean = true,
    onClick: () -> Unit = {},
) {
    // Did-not-finish books are toned down: flatter card, grey cover, muted accents
    val didNotFinish = book.status == ReadingStatus.DidNotFinish
    val accentColor =
        if (didNotFinish) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        colors =
            if (didNotFinish) {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            } else {
                CardDefaults.cardColors()
            },
        modifier = modifier.fillMaxWidth(),
    ) {
        // The text sets the height, and the cover fills it
        Box(modifier = Modifier.fillMaxWidth()) {
            // Cover image — flush with the card edge
            BookCover(
                imageUrl = book.coverUrl,
                contentDescription = stringResource(R.string.cover_of_book, book.title),
                colorFilter = if (didNotFinish) DESATURATED else null,
                modifier =
                    Modifier
                        .matchParentSize()
                        .wrapContentWidth(Alignment.Start)
                        .width(COVER_WIDTH),
            )

            // Book info
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .padding(start = COVER_WIDTH + 12.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            ) {
                Column {
                    // Title with optional series suffix
                    val mainSeries = book.mainSeries
                    val titleText =
                        if (showSeriesInfo && mainSeries != null) {
                            val seriesColor = accentColor
                            val titleStyle = MaterialTheme.typography.titleSmall
                            buildAnnotatedString {
                                append(book.title)
                                append(" ")
                                withStyle(titleStyle.toSpanStyle().copy(color = seriesColor)) {
                                    append("(${mainSeries.label})")
                                }
                            }
                        } else {
                            buildAnnotatedString { append(book.title) }
                        }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = book.authors.joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Rating row
                    book.rating?.let { rating ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(rating.toInt()) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = accentColor,
                                )
                            }
                        }
                    }
                }

                Column {
                    ReadingStatusLabel(
                        status = book.status,
                        date = book.statusDate,
                        style = MaterialTheme.typography.labelSmall,
                        iconSize = 14.dp,
                    )

                    // Page count + published year
                    val meta =
                        buildList {
                            book.pages?.let { add(pluralStringResource(R.plurals.page_count, it, it)) }
                            book.publishedYear?.let { add(stringResource(R.string.published_in_year, it)) }
                        }.joinToString(" · ")
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BookCardPreview() {
    BooklineTheme(dynamicColor = false) {
        BookCard(book = PreviewData.bookRead, modifier = Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun BookCardCurrentlyReadingPreview() {
    BooklineTheme(dynamicColor = false) {
        BookCard(
            book = PreviewData.bookCurrentlyReading,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BookCardDidNotFinishPreview() {
    BooklineTheme(dynamicColor = false) {
        BookCard(
            book = PreviewData.bookDidNotFinish,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BookCardDidNotFinishNoDatePreview() {
    BooklineTheme(dynamicColor = false) {
        BookCard(
            book = PreviewData.bookDidNotFinish.copy(readings = emptyList()),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BookCardPausedPreview() {
    BooklineTheme(dynamicColor = false) {
        BookCard(
            book = PreviewData.bookPaused,
            modifier = Modifier.padding(16.dp),
        )
    }
}
