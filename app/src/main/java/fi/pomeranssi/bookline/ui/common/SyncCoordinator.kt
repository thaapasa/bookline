package fi.pomeranssi.bookline.ui.common

import android.util.Log
import fi.pomeranssi.bookline.data.network.HardcoverApi
import fi.pomeranssi.bookline.data.network.HardcoverAuth
import fi.pomeranssi.bookline.data.network.LibraryDto
import fi.pomeranssi.bookline.data.network.PendingSignIn
import fi.pomeranssi.bookline.data.network.Session
import fi.pomeranssi.bookline.data.network.SignInAnswer
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.network.parseSignInAnswer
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
 * Fetches the library from Hardcover, and signs the user in and out. All ViewModels share one
 * instance.
 *
 * The work runs in [scope], which lives as long as the app, so it goes on when the user leaves the
 * screen that started it.
 */
class SyncCoordinator(
    private val settingsRepository: SettingsRepository,
    private val bookRepository: BookRepository,
    private val hardcoverApi: HardcoverApi,
    private val hardcoverAuth: HardcoverAuth,
    private val scope: CoroutineScope,
) {
    /**
     * Held during a sync, so that only one runs at a time. Renewing the tokens is a part of a sync,
     * because Hardcover ends the session if the app uses the same refresh token twice.
     */
    private val fetchLock = Mutex()

    /**
     * Held while changing the saved books or the session, but never during a request. A sync compares
     * sessions inside this lock, so it can't bring back the books of a user who signed out.
     */
    private val storeLock = Mutex()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Why the last sync failed, or null if it succeeded. */
    private val _lastError = MutableStateFlow<SyncError?>(null)
    val lastError: StateFlow<SyncError?> = _lastError.asStateFlow()

    private val _signInState = MutableStateFlow<SignInState>(SignInState.Idle)
    val signInState: StateFlow<SignInState> = _signInState.asStateFlow()

    /** Syncs if the last successful sync is old. Does nothing when a sync is already running. */
    fun checkSync() {
        scope.launch { trySync(onlyIfOld = true) }
    }

    /** Syncs now. Does nothing when a sync is already running. */
    fun requestSync() {
        scope.launch { trySync(onlyIfOld = false) }
    }

    /** Starts a sign-in and returns the address to open in the browser. Replaces an unfinished sign-in. */
    suspend fun startSignIn(): String =
        scope
            .async {
                val pending = PendingSignIn.create()
                storeLock.withLock {
                    settingsRepository.pendingSignIn = pending
                    _signInState.value = SignInState.Idle
                }
                pending.authorizationUrl()
            }.await()

    /** Goes on with the sign-in when the browser opens [uri]. Ignores an address that isn't an answer to it. */
    fun finishSignIn(uri: String) {
        scope.launch {
            var oldSession: Session? = null
            val (pending, answer) =
                storeLock.withLock {
                    val pending = settingsRepository.pendingSignIn ?: return@launch
                    val answer = parseSignInAnswer(uri, pending) ?: return@launch
                    settingsRepository.pendingSignIn = null
                    _signInState.value = SignInState.Working
                    oldSession = settingsRepository.session
                    pending to answer
                }
            when (answer) {
                SignInAnswer.Denied -> {
                    _signInState.value = SignInState.Denied
                }

                is SignInAnswer.Failed -> {
                    _signInState.value = SignInState.Failed(answer.error)
                }

                is SignInAnswer.Approved -> {
                    val error = attempt { signIn(hardcoverAuth.exchangeCode(answer.code, pending), oldSession) }
                    _signInState.value = if (error == null) SignInState.Idle else SignInState.Failed(error)
                    if (error == null) fetchLock.withLock { sync() }
                }
            }
        }
    }

    /** Tells the user that the sign-in page couldn't be opened. */
    fun failSignIn(reason: String) {
        _signInState.value = SignInState.Failed(SyncError.Other(reason))
    }

    /** Removes the session and the saved books. Doesn't wait for a running sync or for the network. */
    suspend fun signOut() {
        scope
            .async {
                storeLock.withLock {
                    settingsRepository.session?.let(::revoke)
                    settingsRepository.removeSession()
                    settingsRepository.pendingSignIn = null
                    bookRepository.deleteAll()
                    _lastError.value = null
                    _signInState.value = SignInState.Idle
                }
            }.await()
    }

    /** Deletes the saved books but keeps the session. The next check for old books fetches them again. */
    suspend fun deleteBooks() {
        scope.async { storeLock.withLock { bookRepository.deleteAll() } }.await()
    }

    /** Saves [newSession], unless the user has signed out during the request. */
    private suspend fun signIn(
        newSession: Session,
        oldSession: Session?,
    ) {
        storeLock.withLock {
            val current = settingsRepository.session
            if (current?.id == oldSession?.id) {
                settingsRepository.saveSession(newSession)
                _lastError.value = null
                current?.let(::revoke)
            } else {
                revoke(newSession)
            }
        }
    }

    /** Ends a session at Hardcover in the background. If this fails, the session expires on its own. */
    private fun revoke(session: Session) {
        scope.launch { attempt { hardcoverAuth.revoke(session) } }
    }

    private suspend fun trySync(onlyIfOld: Boolean) {
        if (!fetchLock.tryLock()) return
        try {
            if (!onlyIfOld || isOld(bookRepository.lastSyncMs())) sync()
        } finally {
            fetchLock.unlock()
        }
    }

    /** The caller must hold [fetchLock]. */
    private suspend fun sync() {
        val session = settingsRepository.session ?: return
        refreshing {
            val error =
                attempt {
                    val books = fetchLibrary(session).toBooks()
                    storeLock.withLock {
                        if (isCurrent(session)) bookRepository.replaceLibrary(books)
                    }
                }
            storeLock.withLock {
                if (isCurrent(session)) _lastError.value = error
            }
        }
    }

    /** Renews the tokens first if they are old, or if Hardcover doesn't accept them. */
    private suspend fun fetchLibrary(session: Session): LibraryDto {
        if (System.currentTimeMillis() < session.expiresAtMs - EXPIRY_MARGIN_MS) {
            try {
                return hardcoverApi.fetchLibrary(session.accessToken)
            } catch (e: SyncException) {
                if (e.error != SyncError.SignInExpired) throw e
            }
        }
        return hardcoverApi.fetchLibrary(renew(session).accessToken)
    }

    private suspend fun renew(session: Session): Session {
        val renewed = hardcoverAuth.refresh(session)
        storeLock.withLock {
            if (isCurrent(session)) {
                settingsRepository.saveSession(renewed)
            } else {
                revoke(renewed)
                throw SyncException(SyncError.SignInExpired)
            }
        }
        return renewed
    }

    private fun isCurrent(session: Session): Boolean = settingsRepository.session?.id == session.id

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
            Log.w(TAG, "A request to Hardcover failed: $error")
            error
        }

    private companion object {
        const val TAG = "SyncCoordinator"
        const val MAX_AGE_MS = 60 * 60 * 1000L

        /** Enough for a slow sync to end before the token expires. */
        const val EXPIRY_MARGIN_MS = 5 * 60 * 1000L

        /** A sync in the future means that the clock of the device has moved back. */
        fun isOld(lastSyncMs: Long?): Boolean = lastSyncMs == null || System.currentTimeMillis() - lastSyncMs !in 0..MAX_AGE_MS
    }
}

sealed interface SignInState {
    data object Idle : SignInState

    /** The user has approved the app, and the app is getting its tokens. */
    data object Working : SignInState

    data object Denied : SignInState

    data class Failed(
        val error: SyncError,
    ) : SignInState
}
