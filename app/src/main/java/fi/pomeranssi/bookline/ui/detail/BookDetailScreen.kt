package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.ui.common.DateFormatters
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCover
import fi.pomeranssi.bookline.ui.components.HtmlText
import fi.pomeranssi.bookline.ui.components.LoadingContent
import fi.pomeranssi.bookline.ui.components.RatingStars
import fi.pomeranssi.bookline.ui.components.ReadingStatusLabel
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    viewModel: BookDetailViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSeriesClick: (seriesId: Int) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState is BookDetailUiState.Gone) {
        LaunchedEffect(Unit) { onNavigateBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.book_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        when (val state = uiState) {
            BookDetailUiState.Loading, BookDetailUiState.Gone -> {
                LoadingContent(modifier = Modifier.padding(innerPadding))
            }

            is BookDetailUiState.Success -> {
                BookDetailContent(
                    book = state.book,
                    onSeriesClick = onSeriesClick,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun BookDetailContent(
    book: Book,
    onSeriesClick: (seriesId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var showCoverDialog by remember { mutableStateOf(false) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
    ) {
        // Cover + title header
        BookDetailHeader(
            book = book,
            onCoverClick = { showCoverDialog = true },
            onSeriesClick = onSeriesClick,
        )

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        // Meta info
        MetaSection(book)

        // Readings
        if (book.readings.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.readings_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                book.sortedReadings.forEach { reading ->
                    Text(
                        text = readingText(reading),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        // Description
        if (book.description != null) {
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.description_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            HtmlText(
                html = book.description,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = { uriHandler.openUri(book.hardcoverUrl) }) {
            Icon(
                imageVector = Icons.Default.AutoStories,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.hardcover))
        }
    }

    // Full-screen cover dialog
    if (showCoverDialog && book.coverUrl != null) {
        FullScreenCoverDialog(
            imageUrl = book.coverUrl,
            title = book.title,
            onDismiss = { showCoverDialog = false },
        )
    }
}

@Composable
private fun BookDetailHeader(
    book: Book,
    onCoverClick: () -> Unit,
    onSeriesClick: (seriesId: Int) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        BookCover(
            imageUrl = book.coverUrl,
            contentDescription = stringResource(R.string.cover_of_book, book.title),
            modifier =
                Modifier
                    .size(width = 120.dp, height = 180.dp)
                    .clickable(onClick = onCoverClick),
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleLarge,
            )

            book.series.forEach { entry ->
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onSeriesClick(entry.seriesId) },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = book.authors.joinToString(", "),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(8.dp))

            book.rating?.let { rating ->
                RatingStars(rating = rating, starSize = 20.dp, tint = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(8.dp))
            ReadingStatusLabel(
                status = book.status,
                date = book.statusDate,
                style = MaterialTheme.typography.bodyMedium,
                iconSize = 16.dp,
            )
        }
    }
}

@Composable
private fun MetaSection(book: Book) {
    val items =
        buildList {
            book.isbn?.let { add(stringResource(R.string.meta_isbn) to it) }
            book.pages?.let { add(stringResource(R.string.meta_pages) to it.toString()) }
            book.publishedYear?.let { add(stringResource(R.string.meta_published) to it.toString()) }
            add(stringResource(R.string.meta_date_added) to book.dateAdded.format(DateFormatters.displayDate))
            if (book.lists.isNotEmpty()) {
                add(stringResource(R.string.meta_lists) to book.lists.joinToString(", ") { it.name })
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Average rating with stars
        book.averageRating?.let { rating ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.meta_average_rating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(120.dp),
                )
                RatingStars(
                    rating = rating,
                    starSize = 14.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    showEmptyStars = true,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = String.format(Locale.getDefault(), "%.2f", rating),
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

/** The start and end dates of a reading, or the one that Hardcover has. */
@Composable
private fun readingText(reading: Reading): String {
    val start = reading.startedAt?.format(DateFormatters.displayDate)
    val end = reading.finishedAt?.format(DateFormatters.displayDate)
    return when {
        start != null && end != null -> stringResource(R.string.reading_period, start, end)
        start != null -> stringResource(R.string.reading_started, start)
        end != null -> stringResource(R.string.reading_ended, end)
        else -> stringResource(R.string.reading_without_dates)
    }
}

@Composable
private fun FullScreenCoverDialog(
    imageUrl: String,
    title: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.9f))
                    .clickable { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = stringResource(R.string.cover_of_book, title),
                contentScale = ContentScale.Fit,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(32.dp),
            )
            IconButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun BookDetailContentPreview() {
    BooklineTheme(dynamicColor = false) {
        BookDetailContent(
            book = PreviewData.bookRead,
            onSeriesClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 480)
@Composable
private fun BookDetailContentToReadPreview() {
    BooklineTheme(dynamicColor = false) {
        BookDetailContent(
            book = PreviewData.bookToRead,
            onSeriesClick = {},
        )
    }
}
