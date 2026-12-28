package fi.pomeranssi.bookline.ui.shelves

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.delay

/** Saving takes this long only when many books get their first place. */
private const val SLOW_SAVE_MS = 3_000L

@Composable
fun ToReadScreen(
    viewModel: ToReadViewModel,
    onBookClick: (bookId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val syncError by viewModel.lastSyncError.collectAsState()

    BackHandler(enabled = (uiState as? ToReadUiState.Success)?.isReordering == true) {
        viewModel.setReordering(false)
    }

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
            } else if (state.isReordering) {
                Column(modifier = modifier) {
                    OrderProgress(isSaving = state.isSavingOrder, isRefreshing = isRefreshing)
                    ReorderList(books = state.books, onMove = viewModel::move)
                }
            } else {
                RefreshableContent(
                    isRefreshing = isRefreshing || state.isSavingOrder,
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

/**
 * Shows a hint when nothing is being saved. Has the same height at all times, so that the list below
 * stays in place during a drag.
 */
@Composable
private fun OrderProgress(
    isSaving: Boolean,
    isRefreshing: Boolean,
) {
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(isSaving) {
        isSlow = false
        if (isSaving) {
            delay(SLOW_SAVE_MS)
            isSlow = true
        }
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp),
    ) {
        if (isSaving || isRefreshing) {
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
            )
        }
        if (!isSaving) {
            // Hidden from screen readers, which move the books with actions instead.
            Text(
                text = stringResource(R.string.reorder_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp)
                        .clearAndSetSemantics {},
            )
        }
        Text(
            text =
                when {
                    !isSaving -> ""
                    isSlow -> stringResource(R.string.order_saving_slow)
                    else -> stringResource(R.string.order_saving)
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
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
