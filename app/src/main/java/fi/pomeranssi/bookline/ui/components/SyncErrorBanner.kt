package fi.pomeranssi.bookline.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

/**
 * A persistent banner shown when the last sync or a search failed. Shows the reason and a retry button.
 */
@Composable
fun SyncErrorBanner(
    error: SyncError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = syncErrorText(error),
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

/** The reason of a failed sync in the language of the app, except for [SyncError.Other]. */
@Composable
internal fun syncErrorText(error: SyncError): String =
    when (error) {
        SyncError.Network, SyncError.NoAnswer -> {
            stringResource(R.string.sync_error_network)
        }

        SyncError.SignInExpired -> {
            stringResource(R.string.sync_error_sign_in_expired)
        }

        is SyncError.MissingPermission -> {
            stringResource(R.string.sync_error_missing_permission, error.scope)
        }

        is SyncError.RateLimited -> {
            val seconds = error.retryAfterSeconds
            if (seconds == null) {
                stringResource(R.string.sync_error_rate_limited)
            } else {
                val minutes = ((seconds + 59) / 60).coerceAtLeast(1)
                pluralStringResource(R.plurals.sync_error_rate_limited_minutes, minutes, minutes)
            }
        }

        is SyncError.Other -> {
            stringResource(R.string.sync_failed, error.reason)
        }
    }

/** Tells that a change to the library failed, and why. */
@Composable
internal fun changeErrorText(error: SyncError): String =
    when (error) {
        SyncError.NoAnswer -> stringResource(R.string.change_unknown)
        is SyncError.Other -> stringResource(R.string.change_failed, error.reason)
        else -> stringResource(R.string.change_failed, syncErrorText(error))
    }

@Preview(showBackground = true)
@Composable
private fun SyncErrorBannerPreview() {
    BooklineTheme(dynamicColor = false) {
        SyncErrorBanner(
            error = SyncError.SignInExpired,
            onRetry = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
