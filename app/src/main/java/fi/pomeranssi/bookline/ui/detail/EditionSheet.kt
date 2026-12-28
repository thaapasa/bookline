package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.domain.model.EditionFormat
import fi.pomeranssi.bookline.domain.model.EditionLanguage
import fi.pomeranssi.bookline.domain.model.rank
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCover
import fi.pomeranssi.bookline.ui.components.SyncErrorBanner
import fi.pomeranssi.bookline.ui.components.syncErrorText
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import kotlinx.coroutines.launch
import java.util.Locale

/** Lets the user choose one of the editions of a book. [chosenEditionId] is null before the first choice. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditionSheet(
    picker: EditionPicker,
    hardcoverBookId: Int,
    bookTitle: String,
    chosenEditionId: Int?,
    onChoose: (Edition) -> Unit,
    onDismiss: () -> Unit,
) {
    val uiState by picker.uiState.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { picker.load(hardcoverBookId, chosenEditionId) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        EditionSheetContent(
            uiState = uiState,
            bookTitle = bookTitle,
            chosenEditionId = chosenEditionId,
            onFilterChange = picker::setFilter,
            onRetry = { picker.load(hardcoverBookId, chosenEditionId) },
            onChoose = { edition ->
                onChoose(edition)
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            },
        )
    }
}

@Composable
private fun EditionSheetContent(
    uiState: EditionsUiState,
    bookTitle: String,
    chosenEditionId: Int?,
    onFilterChange: (LanguageFilter?) -> Unit,
    onRetry: () -> Unit,
    onChoose: (Edition) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.edition_choose_title),
            style = MaterialTheme.typography.titleLarge,
            modifier =
                Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    .semantics { heading() },
        )
        when (uiState) {
            EditionsUiState.Loading -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
            }

            is EditionsUiState.Failed -> {
                val error = uiState.error
                SyncErrorBanner(
                    error = error,
                    text =
                        if (error is SyncError.Other) {
                            stringResource(
                                R.string.editions_load_failed,
                                error.reason,
                            )
                        } else {
                            syncErrorText(error)
                        },
                    onRetry = onRetry,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }

            is EditionsUiState.Success -> {
                if (uiState.editions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.editions_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    )
                } else {
                    EditionList(
                        uiState = uiState,
                        bookTitle = bookTitle,
                        chosenEditionId = chosenEditionId,
                        onFilterChange = onFilterChange,
                        onChoose = onChoose,
                    )
                }
            }
        }
    }
}

/** Starts at the chosen edition. After the user picks a language, starts from the top. */
@Composable
private fun EditionList(
    uiState: EditionsUiState.Success,
    bookTitle: String,
    chosenEditionId: Int?,
    onFilterChange: (LanguageFilter?) -> Unit,
    onChoose: (Edition) -> Unit,
) {
    val hasChips = uiState.filters.size > 1
    var startsAtTop by remember { mutableStateOf(false) }

    if (hasChips) {
        LanguageChips(
            filters = uiState.filters,
            selected = uiState.filter,
            onSelect = {
                startsAtTop = true
                onFilterChange(it)
            },
        )
    }
    // The key gives each language its own scroll position.
    key(uiState.filter) {
        val chosenIndex = uiState.shownEditions.indexOfFirst { it.id == chosenEditionId }
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = if (startsAtTop) 0 else chosenIndex.coerceAtLeast(0)),
            contentPadding = PaddingValues(bottom = 16.dp),
            // A shorter list must not make the sheet lower, because the chips would move.
            modifier = Modifier.selectableGroup().then(if (hasChips) Modifier.fillMaxHeight() else Modifier),
        ) {
            items(items = uiState.shownEditions, key = { it.id }) { edition ->
                EditionRow(
                    edition = edition,
                    bookTitle = bookTitle,
                    isChosen = edition.id == chosenEditionId,
                    onClick = { onChoose(edition) },
                )
            }
        }
    }
}

/** Starts at the selected language. */
@Composable
private fun LanguageChips(
    filters: List<LanguageFilter>,
    selected: LanguageFilter?,
    onSelect: (LanguageFilter?) -> Unit,
) {
    val unknown = stringResource(R.string.edition_filter_unknown_language)
    val labels = filters.map { it to (it.language?.let { language -> languageName(language) } ?: unknown) }
    val sortedLabels =
        labels.sortedWith(
            compareBy<Pair<LanguageFilter, String>> { (filter, _) -> filter.language == null }
                .thenBy { (filter, _) -> filter.language.rank }
                .thenBy { (_, label) -> label },
        )

    // The first chip is the one for all languages. Without a selected language, the index becomes 0.
    val selectedIndex = sortedLabels.indexOfFirst { (filter, _) -> filter == selected } + 1

    LazyRow(
        state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 4.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.edition_filter_all)) },
            )
        }
        items(sortedLabels) { (filter, label) ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelect(if (selected == filter) null else filter) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun EditionRow(
    edition: Edition,
    bookTitle: String,
    isChosen: Boolean,
    onClick: () -> Unit,
) {
    val title = edition.title ?: bookTitle
    val yearAndPages =
        listOfNotNull(
            edition.publishedYear?.toString(),
            edition.pages?.let { pluralStringResource(R.plurals.page_count, it, it) },
        ).joinToString(SEPARATOR)

    Surface(color = if (isChosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = isChosen, role = Role.RadioButton, onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            BookCover(
                imageUrl = edition.coverUrl,
                contentDescription = stringResource(R.string.cover_of_book, title),
                modifier =
                    Modifier
                        .size(width = 48.dp, height = 72.dp)
                        // The title is next to the cover.
                        .clearAndSetSemantics {},
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                editionText(edition.language, edition.format)?.let { DetailText(it) }
                if (yearAndPages.isNotEmpty()) DetailText(yearAndPages)
            }
            if (isChosen) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DetailText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The language and the format, such as "Finnish · Hardcover", or null if both are unknown. */
@Composable
internal fun editionText(
    language: EditionLanguage?,
    format: EditionFormat?,
): String? =
    listOfNotNull(language?.let { languageName(it) }, format?.let { stringResource(it.label) })
        .joinToString(SEPARATOR)
        .ifEmpty { null }

private val EditionFormat.label: Int
    get() =
        when (this) {
            EditionFormat.Hardcover -> R.string.format_hardcover
            EditionFormat.Paperback -> R.string.format_paperback
            EditionFormat.Print -> R.string.format_print
            EditionFormat.Ebook -> R.string.format_ebook
            EditionFormat.Audiobook -> R.string.format_audiobook
        }

/** The name in the language of the app, or the English name if Android doesn't know the language. */
@Composable
private fun languageName(language: EditionLanguage): String {
    val locale = LocalConfiguration.current.locales[0]
    // Hardcover has its own code for Brazilian Portuguese.
    val tag = if (language.code == "pb") "pt-BR" else language.code
    val translated = Locale.forLanguageTag(tag).getDisplayName(locale)
    // An unknown language gives its code. The name can have a list, such as "Spanish; Castilian".
    val name = if (translated.isEmpty() || translated == tag) language.name.substringBefore(";") else translated
    return name.replaceFirstChar { it.titlecase(locale) }
}

private const val SEPARATOR = " · "

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun EditionSheetContentPreview() {
    BooklineTheme(dynamicColor = false) {
        EditionSheetContent(
            uiState = EditionsUiState.Success(PreviewData.editions),
            bookTitle = PreviewData.bookRead.title,
            chosenEditionId = PreviewData.bookRead.editionId,
            onFilterChange = {},
            onRetry = {},
            onChoose = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 160)
@Composable
private fun EditionSheetContentFailedPreview() {
    BooklineTheme(dynamicColor = false) {
        EditionSheetContent(
            uiState = EditionsUiState.Failed(SyncError.Network),
            bookTitle = PreviewData.bookRead.title,
            chosenEditionId = null,
            onFilterChange = {},
            onRetry = {},
            onChoose = {},
        )
    }
}
