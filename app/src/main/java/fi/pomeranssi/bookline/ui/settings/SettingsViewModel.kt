package fi.pomeranssi.bookline.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.needsSignIn
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.ui.common.SignInState
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    settingsRepository: SettingsRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    val connection: StateFlow<Connection> =
        combine(
            settingsRepository.isConnected,
            syncCoordinator.lastError,
            syncCoordinator.signInProblem,
            ::connectionOf,
        ).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            connectionOf(
                settingsRepository.isConnected.value,
                syncCoordinator.lastError.value,
                syncCoordinator.signInProblem.value,
            ),
        )

    val signInState: StateFlow<SignInState> = syncCoordinator.signInState

    /** Whether the user has just deleted the saved books (for a brief confirmation). */
    private val _booksDeleted = MutableStateFlow(false)
    val booksDeleted: StateFlow<Boolean> = _booksDeleted.asStateFlow()

    /** Calls [openBrowser] with the sign-in page. It returns false if the device has no browser. */
    fun signIn(openBrowser: (String) -> Boolean) {
        _booksDeleted.value = false
        viewModelScope.launch {
            if (!openBrowser(syncCoordinator.startSignIn())) syncCoordinator.failSignIn("No browser")
        }
    }

    fun signOut() {
        viewModelScope.launch { syncCoordinator.signOut() }
    }

    fun deleteBooks() {
        viewModelScope.launch {
            syncCoordinator.deleteBooks()
            _booksDeleted.value = true
        }
    }
}

enum class Connection {
    SignedOut,
    SignedIn,

    /** The user has to sign in again before the next sync or change can work. */
    Refused,
}

private fun connectionOf(
    isConnected: Boolean,
    lastError: SyncError?,
    signInProblem: SyncError?,
): Connection =
    when {
        !isConnected -> Connection.SignedOut
        signInProblem != null || lastError?.needsSignIn == true -> Connection.Refused
        else -> Connection.SignedIn
    }
