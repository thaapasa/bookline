package fi.pomeranssi.bookline.ui.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.domain.model.Series
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class SeriesListViewModel(
    settingsRepository: SettingsRepository,
    bookRepository: BookRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    val isRefreshing: StateFlow<Boolean> = syncCoordinator.isRefreshing
    val lastSyncError: StateFlow<SyncError?> = syncCoordinator.lastError

    val filterText = MutableStateFlow("")

    val uiState: StateFlow<SeriesListUiState> =
        combine(bookRepository.observeMainSeries(), settingsRepository.isConnected) { series, isConnected ->
            if (isConnected) SeriesListUiState.Success(series = series) else SeriesListUiState.NotConnected
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SeriesListUiState.Loading)

    /** Series list filtered by the current search text. */
    val filteredSeries: StateFlow<List<Series>> =
        combine(uiState, filterText) { state, filter ->
            val allSeries = (state as? SeriesListUiState.Success)?.series.orEmpty()
            if (filter.isBlank()) {
                allSeries
            } else {
                allSeries.filter { it.name.contains(filter, ignoreCase = true) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun checkSync() = syncCoordinator.checkSync()

    fun refresh() = syncCoordinator.requestSync()
}

sealed interface SeriesListUiState {
    data object Loading : SeriesListUiState

    data object NotConnected : SeriesListUiState

    data class Success(
        val series: List<Series>,
    ) : SeriesListUiState
}
