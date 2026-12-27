package fi.pomeranssi.bookline.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Month

class TimelineViewModel(
    settingsRepository: SettingsRepository,
    bookRepository: BookRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    private companion object {
        const val KEY_CURRENTLY_READING = "currently-reading"
        const val KEY_NO_DATE = "no-date"

        fun yearKey(year: Int) = "year-$year"

        fun monthKey(
            year: Int,
            monthValue: Int,
        ) = "month-$year-$monthValue"
    }

    val isRefreshing: StateFlow<Boolean> = syncCoordinator.isRefreshing
    val lastSyncError: StateFlow<SyncError?> = syncCoordinator.lastError

    private val collapsedSections = MutableStateFlow<Set<String>>(emptySet())
    val allCollapsed: StateFlow<Boolean> =
        collapsedSections
            .map { it.isNotEmpty() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Books from Room, grouped into collapsible timeline sections. */
    val uiState: StateFlow<TimelineUiState> =
        combine(
            bookRepository.observeBooks(),
            settingsRepository.isConnected,
            collapsedSections,
        ) { allBooks, isConnected, collapsed ->
            if (isConnected) {
                val books =
                    allBooks
                        .filter { it.status != ReadingStatus.WantToRead }
                        .sortedWith(
                            compareByDescending<Book> { it.statusDate }
                                .thenByDescending { it.dateAdded }
                                .thenByDescending { it.id },
                        )
                TimelineUiState.Success(sections = groupIntoSections(books, collapsed), totalBookCount = books.size)
            } else {
                TimelineUiState.NotConnected
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimelineUiState.Loading)

    /** Re-check whether a sync is needed (e.g. after returning from settings). */
    fun checkSync() = syncCoordinator.checkSync()

    /** Trigger a manual refresh (e.g. pull-to-refresh). */
    fun refresh() = syncCoordinator.requestSync()

    /** Toggle the collapsed state of a section. */
    fun toggleSection(key: String) {
        collapsedSections.update { current ->
            if (key in current) current - key else current + key
        }
    }

    /**
     * Toggle a year section. When collapsing a year, also collapse all its months.
     * When expanding a year, also expand all its months.
     */
    fun toggleYear(
        yearKey: String,
        monthKeys: List<String>,
    ) {
        collapsedSections.update { current ->
            if (yearKey in current) {
                current - yearKey - monthKeys.toSet()
            } else {
                current + yearKey + monthKeys.toSet()
            }
        }
    }

    /** Collapse all sections. */
    fun collapseAll() {
        val state = uiState.value
        if (state is TimelineUiState.Success) {
            val allKeys =
                state.sections
                    .filterIsInstance<TimelineSection.Header>()
                    .map { it.key }
                    .toSet()
            collapsedSections.value = allKeys
        }
    }

    /** Expand all sections. */
    fun expandAll() {
        collapsedSections.value = emptySet()
    }

    private fun groupIntoSections(
        books: List<Book>,
        collapsed: Set<String>,
    ): List<TimelineSection> =
        buildList {
            addCurrentlyReadingSection(books, collapsed)
            addReadDateSections(books, collapsed)
            addNoDateSection(books, collapsed)
        }

    private fun MutableList<TimelineSection>.addCurrentlyReadingSection(
        books: List<Book>,
        collapsed: Set<String>,
    ) {
        val currentlyReading = books.filter { it.isInProgress }
        if (currentlyReading.isEmpty()) return

        add(
            TimelineSection.Header(
                key = KEY_CURRENTLY_READING,
                title = SectionTitle.CurrentlyReading,
                level = SectionLevel.Top,
                isCollapsed = KEY_CURRENTLY_READING in collapsed,
                bookCount = currentlyReading.size,
            ),
        )
        if (KEY_CURRENTLY_READING !in collapsed) {
            currentlyReading.forEach { add(TimelineSection.BookItem(it)) }
        }
    }

    private fun MutableList<TimelineSection>.addReadDateSections(
        books: List<Book>,
        collapsed: Set<String>,
    ) {
        val withDate =
            books.filter {
                !it.isInProgress && it.statusDate != null
            }
        val byYear =
            withDate
                .groupBy { it.statusDate!!.year }
                .toSortedMap(compareByDescending { it })

        for ((year, yearBooks) in byYear) {
            val yKey = yearKey(year)
            val byMonth =
                yearBooks
                    .groupBy { it.statusDate!!.month }
                    .toSortedMap(compareByDescending { it.value })
            val monthKeys = byMonth.keys.map { monthKey(year, it.value) }

            add(
                TimelineSection.Header(
                    key = yKey,
                    title = SectionTitle.Text(year.toString()),
                    level = SectionLevel.Year,
                    isCollapsed = yKey in collapsed,
                    bookCount = yearBooks.size,
                    childKeys = monthKeys,
                ),
            )
            if (yKey !in collapsed) {
                for ((month, monthBooks) in byMonth) {
                    val mKey = monthKey(year, month.value)
                    add(
                        TimelineSection.Header(
                            key = mKey,
                            title = SectionTitle.MonthName(month),
                            level = SectionLevel.Month,
                            isCollapsed = mKey in collapsed,
                            bookCount = monthBooks.size,
                        ),
                    )
                    if (mKey !in collapsed) {
                        monthBooks.forEach { add(TimelineSection.BookItem(it)) }
                    }
                }
            }
        }
    }

    private fun MutableList<TimelineSection>.addNoDateSection(
        books: List<Book>,
        collapsed: Set<String>,
    ) {
        val noDate =
            books.filter {
                !it.isInProgress && it.statusDate == null
            }
        if (noDate.isEmpty()) return

        add(
            TimelineSection.Header(
                key = KEY_NO_DATE,
                title = SectionTitle.DateUnknown,
                level = SectionLevel.Top,
                isCollapsed = KEY_NO_DATE in collapsed,
                bookCount = noDate.size,
            ),
        )
        if (KEY_NO_DATE !in collapsed) {
            noDate.forEach { add(TimelineSection.BookItem(it)) }
        }
    }
}

private val Book.isInProgress: Boolean
    get() = status == ReadingStatus.CurrentlyReading || status == ReadingStatus.Paused

sealed interface TimelineUiState {
    data object Loading : TimelineUiState

    data object NotConnected : TimelineUiState

    data class Success(
        val sections: List<TimelineSection>,
        val totalBookCount: Int,
    ) : TimelineUiState
}

enum class SectionLevel { Top, Year, Month }

/**
 * Section title as data rather than display text, so the UI layer can resolve
 * it against the current locale (the ViewModel outlives locale changes).
 */
sealed interface SectionTitle {
    data class Text(
        val value: String,
    ) : SectionTitle

    data class MonthName(
        val month: Month,
    ) : SectionTitle

    data object CurrentlyReading : SectionTitle

    data object DateUnknown : SectionTitle
}

sealed interface TimelineSection {
    data class Header(
        val key: String,
        val title: SectionTitle,
        val level: SectionLevel,
        val isCollapsed: Boolean,
        val bookCount: Int,
        val childKeys: List<String> = emptyList(),
    ) : TimelineSection

    data class BookItem(
        val book: Book,
    ) : TimelineSection
}
