package fi.pomeranssi.bookline.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCover
import fi.pomeranssi.bookline.ui.components.SearchField
import fi.pomeranssi.bookline.ui.components.SyncErrorBanner
import fi.pomeranssi.bookline.ui.components.syncErrorText
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBookScreen(
    viewModel: AddBookViewModel,
    onNavigateBack: () -> Unit,
    onBookClick: (bookId: Int) -> Unit,
    onCatalogBookClick: (hardcoverBookId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val libraryBookIds by viewModel.libraryBookIds.collectAsState()
    val addingBookIds by viewModel.addingBookIds.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_book_title)) },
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
        AddBookContent(
            uiState = uiState,
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.searchQuery.value = it },
            onSearch = viewModel::search,
            libraryBookIds = libraryBookIds,
            addingBookIds = addingBookIds,
            onAddClick = viewModel::add,
            onBookClick = onBookClick,
            onCatalogBookClick = onCatalogBookClick,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun AddBookContent(
    uiState: AddBookUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    libraryBookIds: Map<Int, Int>,
    addingBookIds: Set<Int>,
    onAddClick: (CatalogBook) -> Unit,
    onBookClick: (bookId: Int) -> Unit,
    onCatalogBookClick: (hardcoverBookId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // Not when the user comes back from a book to the results.
        if (uiState == AddBookUiState.Start) focusRequester.requestFocus()
    }

    Column(modifier = modifier.fillMaxSize()) {
        SearchField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = stringResource(R.string.search_books_placeholder),
            // Searches only when the user asks, because each search counts toward the rate limit.
            onSearch = {
                focusManager.clearFocus()
                onSearch()
            },
            modifier = Modifier.focusRequester(focusRequester),
        )
        when (uiState) {
            AddBookUiState.Start -> {
                Message(stringResource(R.string.add_book_hint))
            }

            AddBookUiState.Searching -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            is AddBookUiState.Failed -> {
                val error = uiState.error
                SyncErrorBanner(
                    error = error,
                    text = if (error is SyncError.Other) stringResource(R.string.search_failed, error.reason) else syncErrorText(error),
                    onRetry = onSearch,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            is AddBookUiState.Results -> {
                if (uiState.books.isEmpty()) {
                    Message(stringResource(R.string.add_book_no_results))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = uiState.books, key = { it.hardcoverBookId }) { book ->
                            CatalogBookCard(
                                book = book,
                                libraryBookId = libraryBookIds[book.hardcoverBookId],
                                isAdding = book.hardcoverBookId in addingBookIds,
                                onAddClick = { onAddClick(book) },
                                onBookClick = onBookClick,
                                onCatalogBookClick = onCatalogBookClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** [libraryBookId] is the id of the saved book, or null if the user's library doesn't have the book. */
@Composable
private fun CatalogBookCard(
    book: CatalogBook,
    libraryBookId: Int?,
    isAdding: Boolean,
    onAddClick: () -> Unit,
    onBookClick: (bookId: Int) -> Unit,
    onCatalogBookClick: (hardcoverBookId: Int) -> Unit,
) {
    Card(
        onClick = { if (libraryBookId != null) onBookClick(libraryBookId) else onCatalogBookClick(book.hardcoverBookId) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BookCover(
                imageUrl = book.coverUrl,
                contentDescription = stringResource(R.string.cover_of_book, book.title),
                modifier = Modifier.size(width = 60.dp, height = 90.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (book.matchingTitle != null) {
                    Text(
                        text = book.matchingTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = book.authors.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (book.publishedYear != null) {
                    Text(
                        text = stringResource(R.string.published_in_year, book.publishedYear),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                libraryBookId != null -> {
                    TextButton(onClick = { onBookClick(libraryBookId) }) {
                        Text(stringResource(R.string.in_library))
                    }
                }

                isAdding -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }

                else -> {
                    TextButton(onClick = onAddClick) {
                        Text(stringResource(R.string.action_add))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun AddBookContentPreview() {
    BooklineTheme(dynamicColor = false) {
        AddBookContent(
            uiState =
                AddBookUiState.Results(
                    PreviewData.toReadBooks.mapIndexed { index, book ->
                        CatalogBook(
                            hardcoverBookId = book.hardcoverBookId,
                            title = book.title,
                            authors = book.authors,
                            publishedYear = book.publishedYear,
                            coverUrl = book.coverUrl,
                            matchingTitle = if (index == 0) "Pienten myrskyjen kenttäopas" else null,
                        )
                    },
                ),
            searchQuery = "storms",
            onSearchQueryChange = {},
            onSearch = {},
            libraryBookIds = mapOf(PreviewData.toReadBooks[0].hardcoverBookId to 1),
            addingBookIds = setOf(PreviewData.toReadBooks[1].hardcoverBookId),
            onAddClick = {},
            onBookClick = {},
            onCatalogBookClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun AddBookContentFailedPreview() {
    BooklineTheme(dynamicColor = false) {
        AddBookContent(
            uiState = AddBookUiState.Failed(SyncError.Network),
            searchQuery = "storms",
            onSearchQueryChange = {},
            onSearch = {},
            libraryBookIds = emptyMap(),
            addingBookIds = emptySet(),
            onAddClick = {},
            onBookClick = {},
            onCatalogBookClick = {},
        )
    }
}
