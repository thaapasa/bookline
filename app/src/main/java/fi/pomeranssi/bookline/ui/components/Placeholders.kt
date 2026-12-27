package fi.pomeranssi.bookline.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

@Composable
fun LoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

/** Shows [syncError] too when the list is empty because of a failed sync. */
@Composable
fun EmptyContent(
    message: String,
    modifier: Modifier = Modifier,
    syncError: SyncError? = null,
    icon: @Composable (() -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.mipmap.ic_no_books),
            contentDescription = null,
            contentScale = ContentScale.None,
            modifier = Modifier.padding(bottom = 24.dp),
        )
        if (icon != null) {
            icon()
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
        if (syncError != null) {
            Text(
                text = syncErrorText(syncError),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp, start = 32.dp, end = 32.dp),
            )
        }
        if (onRefresh != null) {
            TextButton(
                onClick = onRefresh,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(stringResource(if (syncError != null) R.string.action_retry else R.string.action_refresh))
            }
        }
    }
}

/** Shared empty state for the time before the user has signed in to Hardcover. */
@Composable
fun NotConnectedContent(modifier: Modifier = Modifier) {
    EmptyContent(
        message = stringResource(R.string.not_connected),
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Default.Key,
                contentDescription = null,
                modifier = Modifier.padding(bottom = 16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
    )
}

@Preview(showBackground = true, heightDp = 240)
@Composable
private fun LoadingContentPreview() {
    BooklineTheme(dynamicColor = false) {
        LoadingContent()
    }
}

@Preview(showBackground = true, heightDp = 400)
@Composable
private fun EmptyContentPreview() {
    BooklineTheme(dynamicColor = false) {
        EmptyContent(
            message = "No books here yet.",
            onRefresh = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 400)
@Composable
private fun EmptyContentWithErrorPreview() {
    BooklineTheme(dynamicColor = false) {
        EmptyContent(
            message = "No books here yet.",
            syncError = SyncError.Network,
            onRefresh = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 400)
@Composable
private fun NotConnectedContentPreview() {
    BooklineTheme(dynamicColor = false) {
        NotConnectedContent()
    }
}
