package fi.pomeranssi.bookline.ui.timeline

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCard
import fi.pomeranssi.bookline.ui.components.EmptyContent
import fi.pomeranssi.bookline.ui.components.NotConnectedContent
import fi.pomeranssi.bookline.ui.components.RefreshableContent
import fi.pomeranssi.bookline.ui.components.SyncErrorBanner
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    viewModel: TimelineViewModel,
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
        is TimelineUiState.NotConnected -> {
            NotConnectedContent(
                modifier = modifier,
            )
        }

        is TimelineUiState.Loading,
        is TimelineUiState.Success,
        -> {
            val sections = (state as? TimelineUiState.Success)?.sections.orEmpty()
            if (state is TimelineUiState.Success && sections.isEmpty() && !isRefreshing) {
                EmptyContent(
                    message = stringResource(R.string.empty_no_books),
                    modifier = modifier,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            modifier = Modifier.padding(bottom = 16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onRefresh = viewModel::refresh,
                    syncError = syncError,
                )
            } else {
                RefreshableContent(
                    isRefreshing = isRefreshing || state is TimelineUiState.Loading,
                    onRefresh = viewModel::refresh,
                    modifier = modifier,
                ) {
                    TimelineContent(
                        sections = sections,
                        syncError = syncError,
                        onRetrySync = viewModel::refresh,
                        onToggleYear = viewModel::toggleYear,
                        onToggleSection = viewModel::toggleSection,
                        onBookClick = onBookClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineContent(
    sections: List<TimelineSection>,
    syncError: SyncError?,
    onRetrySync: () -> Unit,
    onToggleYear: (key: String, childKeys: List<String>) -> Unit,
    onToggleSection: (key: String) -> Unit,
    onBookClick: (bookId: Int) -> Unit,
) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
        items(
            items = sections,
            key = { section ->
                when (section) {
                    is TimelineSection.Header -> section.key
                    is TimelineSection.Item -> section.entry.key
                }
            },
        ) { section ->
            when (section) {
                is TimelineSection.Header -> {
                    SectionHeader(
                        header = section,
                        onToggle = {
                            if (section.level == SectionLevel.Year) {
                                onToggleYear(section.key, section.childKeys)
                            } else {
                                onToggleSection(section.key)
                            }
                        },
                    )
                }

                is TimelineSection.Item -> {
                    val entry = section.entry
                    BookCard(
                        book = entry.book,
                        status = entry.status,
                        date = entry.date,
                        onClick = { onBookClick(entry.book.id) },
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}

@Composable
private fun SectionHeader(
    header: TimelineSection.Header,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (header.isCollapsed) -90f else 0f,
        label = "chevron",
    )

    val style =
        when (header.level) {
            SectionLevel.Top -> MaterialTheme.typography.titleLarge
            SectionLevel.Year -> MaterialTheme.typography.titleLarge
            SectionLevel.Month -> MaterialTheme.typography.titleMedium
        }

    val topPadding =
        when (header.level) {
            SectionLevel.Top, SectionLevel.Year -> 12.dp
            SectionLevel.Month -> 4.dp
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                // Without an indication, a pressed or focused header has no background.
                .clickable(interactionSource = null, indication = null, onClick = onToggle)
                .padding(top = topPadding, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = sectionTitleText(header.title),
            style = style,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${header.entryCount}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 4.dp),
        )
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription =
                if (header.isCollapsed) {
                    stringResource(R.string.action_expand)
                } else {
                    stringResource(R.string.action_collapse)
                },
            modifier =
                Modifier
                    .size(24.dp)
                    .rotate(rotation),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Resolves a [SectionTitle] to display text in the current locale. */
@Composable
private fun sectionTitleText(title: SectionTitle): String =
    when (title) {
        is SectionTitle.Text -> {
            title.value
        }

        is SectionTitle.MonthName -> {
            val locale = Locale.getDefault()
            title.month
                .getDisplayName(TextStyle.FULL_STANDALONE, locale)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }

        SectionTitle.CurrentlyReading -> {
            stringResource(R.string.timeline_currently_reading)
        }

        SectionTitle.DateUnknown -> {
            stringResource(R.string.timeline_date_unknown)
        }
    }

/** The books in progress, an open and a collapsed month, and a collapsed year. */
private val previewSections: List<TimelineSection> =
    buildList {
        val entries = timelineEntries(PreviewData.books)

        fun addItems(filter: (TimelineEntry) -> Boolean) {
            entries.filter(filter).forEach { add(TimelineSection.Item(it)) }
        }

        fun entryCount(
            year: Int,
            month: Month? = null,
        ) = entries.count { it.date?.year == year && (month == null || it.date?.month == month) }

        add(
            TimelineSection.Header(
                key = "currently-reading",
                title = SectionTitle.CurrentlyReading,
                level = SectionLevel.Top,
                isCollapsed = false,
                entryCount = entries.count { it.isInProgress },
            ),
        )
        addItems { it.isInProgress }
        add(
            TimelineSection.Header(
                key = "2026",
                title = SectionTitle.Text("2026"),
                level = SectionLevel.Year,
                isCollapsed = false,
                entryCount = entryCount(year = 2026),
                childKeys = listOf("2026-3", "2026-2", "2026-1"),
            ),
        )
        for (month in listOf(Month.MARCH, Month.FEBRUARY, Month.JANUARY)) {
            val isCollapsed = month == Month.FEBRUARY
            add(
                TimelineSection.Header(
                    key = "2026-${month.value}",
                    title = SectionTitle.MonthName(month),
                    level = SectionLevel.Month,
                    isCollapsed = isCollapsed,
                    entryCount = entryCount(year = 2026, month = month),
                ),
            )
            if (!isCollapsed) addItems { it.date?.year == 2026 && it.date?.month == month }
        }
        add(
            TimelineSection.Header(
                key = "2025",
                title = SectionTitle.Text("2025"),
                level = SectionLevel.Year,
                isCollapsed = true,
                entryCount = entryCount(year = 2025),
            ),
        )
    }

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun TimelineContentPreview() {
    BooklineTheme(dynamicColor = false) {
        TimelineContent(
            sections = previewSections,
            syncError = null,
            onRetrySync = {},
            onToggleYear = { _, _ -> },
            onToggleSection = {},
            onBookClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun TimelineContentWithErrorPreview() {
    BooklineTheme(dynamicColor = false) {
        TimelineContent(
            sections = previewSections,
            syncError = SyncError.Network,
            onRetrySync = {},
            onToggleYear = { _, _ -> },
            onToggleSection = {},
            onBookClick = {},
        )
    }
}
