package fi.pomeranssi.bookline.ui.shelves

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCard
import fi.pomeranssi.bookline.ui.components.EmptyContent
import fi.pomeranssi.bookline.ui.components.NotConnectedContent
import fi.pomeranssi.bookline.ui.components.RefreshableContent
import fi.pomeranssi.bookline.ui.components.SyncErrorBanner
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

@Composable
fun ToReadScreen(
    viewModel: ToReadViewModel,
    onBookClick: (bookId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val syncError by viewModel.lastSyncError.collectAsState()

    LifecycleResumeEffect(viewModel) {
        viewModel.checkSync()
        onPauseOrDispose { }
    }

    when (val state = uiState) {
        ToReadUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        ToReadUiState.NotConnected -> {
            NotConnectedContent(modifier = modifier)
        }

        is ToReadUiState.Success -> {
            if (state.books.isEmpty() && !isRefreshing) {
                EmptyContent(
                    message = stringResource(R.string.empty_reading_list),
                    modifier = modifier,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Book,
                            contentDescription = null,
                            modifier = Modifier.padding(bottom = 16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    syncError = syncError,
                    onRefresh = { viewModel.refresh() },
                )
            } else {
                RefreshableContent(
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.refresh() },
                    modifier = modifier,
                ) {
                    ToReadList(
                        books = state.books,
                        syncError = syncError,
                        onRetrySync = { viewModel.refresh() },
                        onBookClick = onBookClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToReadList(
    books: List<Book>,
    syncError: SyncError?,
    onRetrySync: () -> Unit,
    onBookClick: (bookId: Int) -> Unit,
) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        if (syncError != null) {
            item(key = "__sync_error__") {
                SyncErrorBanner(
                    error = syncError,
                    onRetry = onRetrySync,
                )
            }
        }
        items(items = books, key = { it.id }) { book ->
            BookCard(book = book, onClick = { onBookClick(book.id) })
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun ToReadListPreview() {
    BooklineTheme(dynamicColor = false) {
        ToReadList(
            books = PreviewData.toReadBooks,
            syncError = null,
            onRetrySync = {},
            onBookClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun ToReadListWithErrorPreview() {
    BooklineTheme(dynamicColor = false) {
        ToReadList(
            books = PreviewData.toReadBooks,
            syncError = SyncError.Network,
            onRetrySync = {},
            onBookClick = {},
        )
    }
}
