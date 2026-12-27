package fi.pomeranssi.bookline.ui.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.Series
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SeriesDetailViewModel(
    bookRepository: BookRepository,
    seriesId: Int,
) : ViewModel() {
    val uiState: StateFlow<SeriesDetailUiState> =
        bookRepository
            .observeSeries(seriesId)
            .map { series -> if (series != null) SeriesDetailUiState.Success(series) else SeriesDetailUiState.Gone }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SeriesDetailUiState.Loading)
}

sealed interface SeriesDetailUiState {
    data object Loading : SeriesDetailUiState

    /** A sync has removed the last book of the series. */
    data object Gone : SeriesDetailUiState

    data class Success(
        val series: Series,
    ) : SeriesDetailUiState
}
