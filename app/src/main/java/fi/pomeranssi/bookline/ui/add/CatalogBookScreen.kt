package fi.pomeranssi.bookline.ui.add

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.LoadingContent
import fi.pomeranssi.bookline.ui.components.SyncErrorBanner
import fi.pomeranssi.bookline.ui.components.syncErrorText
import fi.pomeranssi.bookline.ui.detail.BookHeader
import fi.pomeranssi.bookline.ui.detail.DescriptionAndLink
import fi.pomeranssi.bookline.ui.detail.EditionMetaRow
import fi.pomeranssi.bookline.ui.detail.EditionSheet
import fi.pomeranssi.bookline.ui.detail.MetaRows
import fi.pomeranssi.bookline.ui.detail.editionText
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

/** The details of a book that isn't in the library. Calls [onAdded] when the library has the book. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogBookScreen(
    viewModel: CatalogBookViewModel,
    onNavigateBack: () -> Unit,
    onAdded: (bookId: Int) -> Unit,
    onSeriesClick: (seriesId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val libraryBookId by viewModel.libraryBookId.collectAsState()
    val librarySeriesIds by viewModel.librarySeriesIds.collectAsState()
    val isAdding by viewModel.isAdding.collectAsState()
    val chosenEdition by viewModel.chosenEdition.collectAsState()
    var showEditions by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(libraryBookId) {
        libraryBookId?.let(onAdded)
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
        Box(modifier = Modifier.padding(innerPadding)) {
            when (val state = uiState) {
                CatalogBookUiState.Loading -> {
                    LoadingContent()
                }

                is CatalogBookUiState.Failed -> {
                    val error = state.error
                    SyncErrorBanner(
                        error = error,
                        text =
                            if (error is SyncError.Other) {
                                stringResource(
                                    R.string.book_load_failed,
                                    error.reason,
                                )
                            } else {
                                syncErrorText(error)
                            },
                        onRetry = viewModel::load,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                is CatalogBookUiState.Success -> {
                    CatalogBookContent(
                        book = state.book,
                        chosenEdition = chosenEdition,
                        librarySeriesIds = librarySeriesIds,
                        canAdd = !isAdding && libraryBookId == null,
                        onAddClick = viewModel::add,
                        onEditionClick = { showEditions = true },
                        onSeriesClick = onSeriesClick,
                    )
                    if (isAdding) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (showEditions) {
                        EditionSheet(
                            picker = viewModel.editionPicker,
                            hardcoverBookId = state.book.hardcoverBookId,
                            bookTitle = state.book.title,
                            chosenEditionId = chosenEdition?.id,
                            onChoose = viewModel::chooseEdition,
                            onDismiss = { showEditions = false },
                        )
                    }
                }
            }
        }
    }
}

/** [chosenEdition] is null when Hardcover chooses the edition. */
@Composable
private fun CatalogBookContent(
    book: CatalogBook,
    chosenEdition: Edition?,
    librarySeriesIds: Set<Int>,
    canAdd: Boolean,
    onAddClick: () -> Unit,
    onEditionClick: () -> Unit,
    onSeriesClick: (seriesId: Int) -> Unit,
) {
    val shownBook = chosenEdition?.let(book::withEdition) ?: book
    val items =
        buildList {
            shownBook.isbn?.let { add(stringResource(R.string.meta_isbn) to it) }
            shownBook.pages?.let { add(stringResource(R.string.meta_pages) to it.toString()) }
            book.publishedYear?.let { add(stringResource(R.string.meta_published) to it.toString()) }
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
    ) {
        BookHeader(
            title = shownBook.title,
            authors = book.authors,
            series = book.series,
            coverUrl = shownBook.coverUrl,
            onSeriesClick = onSeriesClick,
            isSeriesLinked = { it in librarySeriesIds },
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onAddClick, enabled = canAdd) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_add_to_library))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))
        MetaRows(averageRating = book.averageRating, items = items)
        EditionMetaRow(
            value =
                if (chosenEdition != null) {
                    editionText(chosenEdition.language, chosenEdition.format)
                } else {
                    stringResource(R.string.edition_by_hardcover)
                },
            enabled = canAdd,
            onClick = onEditionClick,
        )

        DescriptionAndLink(description = book.description, hardcoverUrl = book.hardcoverUrl)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CatalogBookContentPreview() {
    val book = PreviewData.bookRead
    BooklineTheme(dynamicColor = false) {
        CatalogBookContent(
            book =
                CatalogBook(
                    hardcoverBookId = book.hardcoverBookId,
                    title = book.title,
                    authors = book.authors,
                    publishedYear = book.publishedYear,
                    coverUrl = book.coverUrl,
                    pages = book.pages,
                    averageRating = book.averageRating,
                    description = book.description,
                    series = book.series,
                ),
            chosenEdition = null,
            librarySeriesIds = emptySet(),
            canAdd = true,
            onAddClick = {},
            onEditionClick = {},
            onSeriesClick = {},
        )
    }
}
