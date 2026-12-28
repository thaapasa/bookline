package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.ui.common.DateFormatters
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCover
import fi.pomeranssi.bookline.ui.components.ConfirmationDialog
import fi.pomeranssi.bookline.ui.components.HtmlText
import fi.pomeranssi.bookline.ui.components.LoadingContent
import fi.pomeranssi.bookline.ui.components.RatingStars
import fi.pomeranssi.bookline.ui.components.ReadingStatusLabel
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import java.time.LocalDate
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
    val success = uiState as? BookDetailUiState.Success
    var showRemoveConfirmation by remember { mutableStateOf(false) }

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
                actions = {
                    if (success != null) {
                        BookMenu(enabled = !success.isSaving, onRemoveClick = { showRemoveConfirmation = true })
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
                Box(modifier = Modifier.padding(innerPadding)) {
                    BookDetailContent(
                        book = state.book,
                        canEdit = !state.isSaving,
                        onStatusChange = { viewModel.setStatus(state.book, it) },
                        onRatingChange = viewModel::setRating,
                        onReadingChange = viewModel::setReadingDates,
                        onReadingAdd = viewModel::addReading,
                        onReadingRemove = viewModel::removeReading,
                        onSeriesClick = onSeriesClick,
                    )
                    if (state.isSaving) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }

    if (showRemoveConfirmation && success != null) {
        ConfirmationDialog(
            title = stringResource(R.string.book_remove_title),
            text = stringResource(R.string.book_remove_text, success.book.title),
            confirmLabel = stringResource(R.string.action_remove),
            onDismiss = { showRemoveConfirmation = false },
            onConfirm = {
                showRemoveConfirmation = false
                viewModel.removeBook()
            },
        )
    }
}

@Composable
private fun BookMenu(
    enabled: Boolean,
    onRemoveClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    IconButton(onClick = { expanded = true }, enabled = enabled) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.action_menu),
        )
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.book_remove)) },
            onClick = {
                expanded = false
                onRemoveClick()
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                )
            },
        )
    }
}

@Composable
private fun BookDetailContent(
    book: Book,
    canEdit: Boolean,
    onStatusChange: (ReadingStatus) -> Unit,
    onRatingChange: (Double?) -> Unit,
    onReadingChange: (reading: Reading, startedAt: LocalDate?, finishedAt: LocalDate?) -> Unit,
    onReadingAdd: (startedAt: LocalDate?, finishedAt: LocalDate?) -> Unit,
    onReadingRemove: (Reading) -> Unit,
    onSeriesClick: (seriesId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var showCoverDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showNewReadingDialog by remember { mutableStateOf(false) }
    var editedReading by remember { mutableStateOf<Reading?>(null) }
    var readingToRemove by remember { mutableStateOf<Reading?>(null) }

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
            canEdit = canEdit,
            onCoverClick = { showCoverDialog = true },
            onStatusChange = onStatusChange,
            onRatingClick = { showRatingDialog = true },
            onSeriesClick = onSeriesClick,
        )

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        // Meta info
        MetaSection(book)

        // Readings
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.readings_title),
            style = MaterialTheme.typography.titleSmall,
        )
        book.sortedReadings.forEach { reading ->
            ReadingRow(reading = reading, canEdit = canEdit, onClick = { editedReading = reading })
        }
        TextButton(onClick = { showNewReadingDialog = true }, enabled = canEdit) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.reading_add))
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

    if (showRatingDialog) {
        RatingDialog(
            rating = book.rating,
            onDismiss = { showRatingDialog = false },
            onSave = { rating ->
                showRatingDialog = false
                onRatingChange(rating)
            },
        )
    }

    editedReading?.let { reading ->
        val isBeingRead = book.status == ReadingStatus.CurrentlyReading || book.status == ReadingStatus.Paused
        ReadingDialog(
            reading = reading,
            endMarksRead = isBeingRead && reading.finishedAt == null,
            onDismiss = { editedReading = null },
            onSave = { startedAt, finishedAt ->
                editedReading = null
                onReadingChange(reading, startedAt, finishedAt)
            },
            onRemove = {
                editedReading = null
                readingToRemove = reading
            },
        )
    }

    if (showNewReadingDialog) {
        ReadingDialog(
            reading = null,
            endMarksRead = false,
            onDismiss = { showNewReadingDialog = false },
            onSave = { startedAt, finishedAt ->
                showNewReadingDialog = false
                onReadingAdd(startedAt, finishedAt)
            },
        )
    }

    readingToRemove?.let { reading ->
        ConfirmationDialog(
            title = stringResource(R.string.reading_remove_title),
            text = stringResource(R.string.reading_remove_text, readingText(reading)),
            confirmLabel = stringResource(R.string.action_remove),
            onDismiss = { readingToRemove = null },
            onConfirm = {
                readingToRemove = null
                onReadingRemove(reading)
            },
        )
    }
}

@Composable
private fun BookDetailHeader(
    book: Book,
    canEdit: Boolean,
    onCoverClick: () -> Unit,
    onStatusChange: (ReadingStatus) -> Unit,
    onRatingClick: () -> Unit,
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

            RatingButton(rating = book.rating, enabled = canEdit, onClick = onRatingClick)
            StatusButton(book = book, enabled = canEdit, onStatusChange = onStatusChange)
        }
    }
}

@Composable
private fun RatingButton(
    rating: Double?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.action_rate)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp),
    ) {
        if (rating != null) {
            RatingStars(rating = rating, starSize = 20.dp, tint = MaterialTheme.colorScheme.primary)
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** The reading status, which opens a menu with all statuses. */
@Composable
private fun StatusButton(
    book: Book,
    enabled: Boolean,
    onStatusChange: (ReadingStatus) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = enabled,
                        onClickLabel = stringResource(R.string.action_edit_status),
                        role = Role.DropdownList,
                        onClick = { expanded = true },
                    ).heightIn(min = 48.dp),
        ) {
            ReadingStatusLabel(
                status = book.status,
                date = book.statusDate,
                style = MaterialTheme.typography.bodyMedium,
                iconSize = 16.dp,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ReadingStatus.entries.forEach { status ->
                DropdownMenuItem(
                    text = {
                        ReadingStatusLabel(
                            status = status,
                            date = null,
                            style = MaterialTheme.typography.bodyLarge,
                            iconSize = 20.dp,
                        )
                    },
                    onClick = {
                        expanded = false
                        onStatusChange(status)
                    },
                    trailingIcon = {
                        if (status == book.status) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.current_status),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ReadingRow(
    reading: Reading,
    canEdit: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = canEdit,
                    onClickLabel = stringResource(R.string.action_edit_reading),
                    role = Role.Button,
                    onClick = onClick,
                ).heightIn(min = 48.dp),
    ) {
        Text(
            text = readingText(reading),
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
                    // The number next to the stars tells the same.
                    modifier = Modifier.clearAndSetSemantics {},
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

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun BookDetailContentPreview() {
    BooklineTheme(dynamicColor = false) {
        BookDetailContent(
            book = PreviewData.bookRead,
            canEdit = true,
            onStatusChange = {},
            onRatingChange = {},
            onReadingChange = { _, _, _ -> },
            onReadingAdd = { _, _ -> },
            onReadingRemove = {},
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
            canEdit = true,
            onStatusChange = {},
            onRatingChange = {},
            onReadingChange = { _, _, _ -> },
            onReadingAdd = { _, _ -> },
            onReadingRemove = {},
            onSeriesClick = {},
        )
    }
}
