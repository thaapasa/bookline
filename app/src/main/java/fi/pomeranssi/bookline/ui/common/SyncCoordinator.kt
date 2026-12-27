package fi.pomeranssi.bookline.ui.common

import android.util.Log
import fi.pomeranssi.bookline.data.network.HardcoverApi
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.network.toBooks
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Fetches the library from Hardcover, and changes the token. All ViewModels share one instance.
 *
 * The work runs in [scope], which lives as long as the app, so it goes on when the user leaves the
 * screen that started it.
 */
class SyncCoordinator(
    private val settingsRepository: SettingsRepository,
    private val bookRepository: BookRepository,
    private val hardcoverApi: HardcoverApi,
    private val scope: CoroutineScope,
) {
    /** Held during a request to Hardcover, so that only one runs at a time. */
    private val fetchLock = Mutex()

    /**
     * Held while changing the saved books or the token, but never during a request. A sync compares
     * tokens inside this lock, so it can't bring back the books of a token that the user removed.
     */
    private val storeLock = Mutex()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Why the last sync failed, or null if it succeeded. */
    private val _lastError = MutableStateFlow<SyncError?>(null)
    val lastError: StateFlow<SyncError?> = _lastError.asStateFlow()

    /** Syncs if the last successful sync is old. Does nothing when a sync is already running. */
    fun checkSync() {
        scope.launch { sync(onlyIfOld = true) }
    }

    /** Syncs now. Does nothing when a sync is already running. */
    fun requestSync() {
        scope.launch { sync(onlyIfOld = false) }
    }

    /**
     * Fetches the library with a new token. If that works, saves the token and replaces the books.
     * Otherwise changes nothing and returns the reason.
     */
    suspend fun connect(input: String): SyncError? {
        val newToken = parseToken(input) ?: return SyncError.InvalidToken
        return scope
            .async {
                fetchLock.withLock {
                    val oldToken = settingsRepository.token
                    refreshing {
                        attempt {
                            val books = hardcoverApi.fetchLibrary(newToken).toBooks()
                            storeLock.withLock {
                                // The user can remove the old token during the request.
                                if (settingsRepository.token == oldToken) {
                                    settingsRepository.saveToken(newToken)
                                    bookRepository.replaceLibrary(books)
                                    _lastError.value = null
                                }
                            }
                        }
                    }
                }
            }.await()
    }

    /** Removes the token and the saved books. Doesn't wait for a running sync. */
    suspend fun disconnect() {
        scope
            .async {
                storeLock.withLock {
                    settingsRepository.removeToken()
                    bookRepository.deleteAll()
                    _lastError.value = null
                }
            }.await()
    }

    /** Deletes the saved books but keeps the token. The next check for old books fetches them again. */
    suspend fun deleteBooks() {
        scope.async { storeLock.withLock { bookRepository.deleteAll() } }.await()
    }

    private suspend fun sync(onlyIfOld: Boolean) {
        if (!fetchLock.tryLock()) return
        try {
            val token = settingsRepository.token ?: return
            if (onlyIfOld && !isOld(bookRepository.lastSyncMs())) return
            refreshing {
                val error =
                    attempt {
                        val books = hardcoverApi.fetchLibrary(token).toBooks()
                        storeLock.withLock {
                            if (settingsRepository.token == token) bookRepository.replaceLibrary(books)
                        }
                    }
                storeLock.withLock {
                    if (settingsRepository.token == token) _lastError.value = error
                }
            }
        } finally {
            fetchLock.unlock()
        }
    }

    private suspend fun <T> refreshing(block: suspend () -> T): T {
        _isRefreshing.value = true
        try {
            return block()
        } finally {
            _isRefreshing.value = false
        }
    }

    /** Runs [block] and returns the reason if it fails. */
    private suspend fun attempt(block: suspend () -> Unit): SyncError? =
        try {
            block()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The message of another exception can contain the user's data, so leave it out.
            val error = (e as? SyncException)?.error ?: SyncError.Other(e.javaClass.simpleName)
            Log.w(TAG, "Fetching the library failed: $error")
            error
        }

    private companion object {
        const val TAG = "SyncCoordinator"
        const val MAX_AGE_MS = 60 * 60 * 1000L

        /** A sync in the future means that the clock of the device has moved back. */
        fun isOld(lastSyncMs: Long?): Boolean = lastSyncMs == null || System.currentTimeMillis() - lastSyncMs !in 0..MAX_AGE_MS

        /**
         * Removes the spaces around the token and "Bearer" before it. Returns null if the rest has
         * characters that an HTTP header can't have, because the exception would show the token.
         */
        fun parseToken(input: String): String? =
            input
                .trim()
                .replace(Regex("^Bearer\\s+", RegexOption.IGNORE_CASE), "")
                .takeIf { token -> token.isNotEmpty() && token.all { it in '!'..'~' } }
    }
}
