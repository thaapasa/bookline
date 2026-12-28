package fi.pomeranssi.bookline.ui.detail

import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.domain.model.EditionLanguage
import fi.pomeranssi.bookline.ui.common.LibraryEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The list of editions on the page of a book. The ViewModel of the page owns this, and gives its own
 * scope. The list and the filter stay as long as the page, so opening the list again sends no request.
 */
class EditionPicker(
    private val scope: CoroutineScope,
    private val libraryEditor: LibraryEditor,
) {
    private val _uiState = MutableStateFlow<EditionsUiState>(EditionsUiState.Loading)
    val uiState: StateFlow<EditionsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** Loads the editions, unless they are loaded or on their way. */
    fun load(
        hardcoverBookId: Int,
        chosenEditionId: Int?,
    ) {
        if (loadJob?.isActive == true || _uiState.value is EditionsUiState.Success) return
        _uiState.value = EditionsUiState.Loading
        loadJob =
            scope.launch {
                _uiState.value =
                    try {
                        EditionsUiState.Success(libraryEditor.fetchEditions(hardcoverBookId, chosenEditionId))
                    } catch (e: SyncException) {
                        EditionsUiState.Failed(e.error)
                    }
            }
    }

    /** Null shows the editions in all languages. */
    fun setFilter(filter: LanguageFilter?) = _uiState.update { if (it is EditionsUiState.Success) it.copy(filter = filter) else it }
}

/** Shows only the editions in [language]. Null means the editions whose language Hardcover doesn't know. */
data class LanguageFilter(
    val language: EditionLanguage?,
)

sealed interface EditionsUiState {
    data object Loading : EditionsUiState

    data class Success(
        val editions: List<Edition>,
        /** Null when the editions in all languages are shown. */
        val filter: LanguageFilter? = null,
    ) : EditionsUiState {
        val shownEditions: List<Edition> = editions.filter { filter == null || it.language == filter.language }

        /** The filters that match some edition. */
        val filters: List<LanguageFilter> = editions.map { LanguageFilter(it.language) }.distinct()
    }

    data class Failed(
        val error: SyncError,
    ) : EditionsUiState
}
