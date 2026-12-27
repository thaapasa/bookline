package fi.pomeranssi.bookline.ui.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.Series
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCard
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailScreen(
    viewModel: SeriesDetailViewModel,
    onNavigateBack: () -> Unit,
    onBookClick: (bookId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState is SeriesDetailUiState.Gone) {
        LaunchedEffect(Unit) { onNavigateBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = (uiState as? SeriesDetailUiState.Success)?.series?.name.orEmpty()
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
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
        when (val state = uiState) {
            SeriesDetailUiState.Loading, SeriesDetailUiState.Gone -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.padding(top = 2.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            is SeriesDetailUiState.Success -> {
                SeriesDetailContent(
                    series = state.series,
                    onBookClick = onBookClick,
                    contentPadding =
                        PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = innerPadding.calculateBottomPadding() + 8.dp,
                        ),
                )
            }
        }
    }
}

@Composable
private fun SeriesDetailContent(
    series: Series,
    onBookClick: (bookId: Int) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = series.books,
            key = { it.id },
        ) { book ->
            val number = book.series.firstOrNull { it.seriesId == series.id }?.number

            BookCard(
                book = if (number != null) book.copy(title = "#$number — ${book.title}") else book,
                showSeriesInfo = false,
                onClick = { onBookClick(book.id) },
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun SeriesDetailContentPreview() {
    BooklineTheme(dynamicColor = false) {
        SeriesDetailContent(
            series = PreviewData.series,
            onBookClick = {},
            contentPadding = PaddingValues(16.dp),
        )
    }
}
