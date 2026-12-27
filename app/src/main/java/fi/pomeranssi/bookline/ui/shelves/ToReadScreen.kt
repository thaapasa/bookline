package fi.pomeranssi.bookline.ui.shelves

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.ToReadBookItem
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.common.SyncResult
import fi.pomeranssi.bookline.ui.components.BookCard
import fi.pomeranssi.bookline.ui.components.EmptyContent
import fi.pomeranssi.bookline.ui.components.NoFeedConfiguredContent
import fi.pomeranssi.bookline.ui.components.RefreshableContent
import fi.pomeranssi.bookline.ui.components.SyncErrorBanner
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

@Composable
fun ToReadScreen(
    viewModel: ToReadViewModel,
    onBookClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items by viewModel.books.collectAsState(initial = emptyList())
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val lastSyncResult by viewModel.lastSyncResult.collectAsState()

    if (!viewModel.isFeedConfigured) {
        NoFeedConfiguredContent(modifier = modifier)
    } else if (items.isEmpty() && !isRefreshing) {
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
            onRefresh = { viewModel.refresh() },
        )
    } else {
        RefreshableContent(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = modifier,
        ) {
            ToReadList(
                items = items,
                syncErrorMessage = (lastSyncResult as? SyncResult.Error)?.message,
                onRetrySync = { viewModel.refresh() },
                onBookClick = onBookClick,
            )
        }
    }
}

@Composable
private fun ToReadList(
    items: List<ToReadBookItem>,
    syncErrorMessage: String?,
    onRetrySync: () -> Unit,
    onBookClick: (String) -> Unit,
) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }
        if (syncErrorMessage != null) {
            item(key = "__sync_error__") {
                SyncErrorBanner(
                    message = syncErrorMessage,
                    onRetry = onRetrySync,
                )
            }
        }
        items(items = items, key = { it.book.bookId }) { item ->
            BookCard(book = item.book, onClick = { onBookClick(item.book.bookId) })
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun ToReadListPreview() {
    BooklineTheme(dynamicColor = false) {
        ToReadList(
            items = PreviewData.toReadItems,
            syncErrorMessage = null,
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
            items = PreviewData.toReadItems,
            syncErrorMessage = "Could not reach Goodreads: connection timed out",
            onRetrySync = {},
            onBookClick = {},
        )
    }
}
