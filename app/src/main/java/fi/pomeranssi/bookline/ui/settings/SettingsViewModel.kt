package fi.pomeranssi.bookline.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    settingsRepository: SettingsRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    val isConnected: StateFlow<Boolean> = settingsRepository.isConnected

    /** The new token that the user is typing. The app never shows the saved token. */
    private val _tokenField = MutableStateFlow("")
    val tokenField: StateFlow<String> = _tokenField.asStateFlow()

    private val _saveState = MutableStateFlow<TokenSaveState>(TokenSaveState.Idle)
    val saveState: StateFlow<TokenSaveState> = _saveState.asStateFlow()

    /** Whether the user has just deleted the saved books (for a brief confirmation). */
    private val _booksDeleted = MutableStateFlow(false)
    val booksDeleted: StateFlow<Boolean> = _booksDeleted.asStateFlow()

    fun onTokenChanged(value: String) {
        _tokenField.value = value
        _saveState.value = TokenSaveState.Idle
    }

    fun saveToken() {
        _saveState.value = TokenSaveState.Saving
        _booksDeleted.value = false
        viewModelScope.launch {
            val error = syncCoordinator.connect(_tokenField.value)
            if (error == null) {
                _tokenField.value = ""
                _saveState.value = TokenSaveState.Saved
            } else {
                _saveState.value = TokenSaveState.Failed(error)
            }
        }
    }

    fun removeToken() {
        viewModelScope.launch {
            syncCoordinator.disconnect()
            _saveState.value = TokenSaveState.Idle
        }
    }

    fun deleteBooks() {
        viewModelScope.launch {
            syncCoordinator.deleteBooks()
            _booksDeleted.value = true
        }
    }
}

sealed interface TokenSaveState {
    data object Idle : TokenSaveState

    data object Saving : TokenSaveState

    data object Saved : TokenSaveState

    data class Failed(
        val error: SyncError,
    ) : TokenSaveState
}
