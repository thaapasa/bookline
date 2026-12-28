package fi.pomeranssi.bookline.ui.common

import android.os.SystemClock
import android.util.Log
import fi.pomeranssi.bookline.data.network.HardcoverApi
import fi.pomeranssi.bookline.data.network.HardcoverAuth
import fi.pomeranssi.bookline.data.network.MAX_FIELDS
import fi.pomeranssi.bookline.data.network.PendingSignIn
import fi.pomeranssi.bookline.data.network.Session
import fi.pomeranssi.bookline.data.network.SignInAnswer
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.network.needsSignIn
import fi.pomeranssi.bookline.data.network.parseSignInAnswer
import fi.pomeranssi.bookline.data.network.toLibrary
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Fetches the library from Hardcover, runs the changes to it, and signs the user in and out. All
 * ViewModels share one instance.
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
     * Held during a sync or a change, so that only one runs at a time. A sync that started before a
     * change could otherwise overwrite it. Renewing the tokens happens inside this lock too, because
     * Hardcover ends the session if the app uses the same refresh token twice.
     */
    private val requestLock = Mutex()

    /**
     * Held while changing the saved books or the session, but never during a request. A sync and a
     * change compare sessions inside this lock, so they can't bring back the books of a user who signed
     * out.
     */
    private val storeLock = Mutex()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Why the last sync failed, or null if it succeeded. */
    private val _lastError = MutableStateFlow<SyncError?>(null)
    val lastError: StateFlow<SyncError?> = _lastError.asStateFlow()

    /**
     * Why Hardcover refused a change or a search, when a new sign-in fixes it. [lastError] can't tell this, because
     * a sync can still succeed without the permissions for changes.
     */
    private val _signInProblem = MutableStateFlow<SyncError?>(null)
    val signInProblem: StateFlow<SyncError?> = _signInProblem.asStateFlow()

    /** The end of the last change, in the time of [SystemClock.elapsedRealtime]. Needs [requestLock]. */
    private var lastChangeMs: Long? = null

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

    /**
     * Runs [block] when no sync or other change is running, and returns the reason if it fails. The
     * caller must use a scope that lives as long as the app, so that leaving a screen doesn't cancel the
     * change. Returns null also when the user has signed out, and then [block] may not have finished.
     */
    suspend fun change(block: suspend Change.() -> Unit): SyncError? =
        requestLock.withLock {
            val session = settingsRepository.session ?: return null
            val error = attempt { Change(session).block() }
            lastChangeMs = SystemClock.elapsedRealtime()
            if (error == null) cleanUpOrderList(session)
            error?.let { rememberSignInProblem(session, it) }
            if (!isCurrent(session)) return null
            // Hardcover can have saved the change or a part of it, so only a sync tells what it has.
            if (error == SyncError.NoAnswer || error is SyncError.Other) {
                bookRepository.expireSync()
                sync()
            }
            error
        }

    /**
     * Sends a request that only reads, when no sync or change is running.
     *
     * @throws SyncException when the request fails.
     */
    suspend fun <T> read(send: suspend (accessToken: String) -> T): T =
        // In the scope of the app, because a cancelled renewal of the tokens would sign the user out.
        scope
            .async {
                requestLock.withLock {
                    val session = settingsRepository.session ?: throw SyncException(SyncError.SignInExpired)
                    try {
                        request(session, send)
                    } catch (e: SyncException) {
                        rememberSignInProblem(session, e.error)
                        throw e
                    }
                }
            }.await()

    private suspend fun rememberSignInProblem(
        session: Session,
        error: SyncError,
    ) = storeLock.withLock {
        if (isCurrent(session) && error.needsSignIn) _signInProblem.value = error
    }

    /** What a change can do. */
    inner class Change(
        private val session: Session,
    ) {
        /** Sends one request. Never repeats a request that Hardcover may have run. */
        suspend fun <T> request(send: suspend (accessToken: String) -> T): T = this@SyncCoordinator.request(session, send)

        /** Runs [write], unless the user has signed out during the request. Then the change ends here. */
        suspend fun <T> save(write: suspend () -> T): T =
            storeLock.withLock {
                if (!isCurrent(session)) throw SyncException(SyncError.SignInExpired)
                write()
            }

        /**
         * Waits until a read has the change that ended at [changedAtMs], in the time of
         * [SystemClock.elapsedRealtime]. Without a time, waits for all changes before this one.
         */
        suspend fun waitForReads(changedAtMs: Long? = lastChangeMs) = this@SyncCoordinator.waitForReads(changedAtMs)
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
                    if (error == null) requestLock.withLock { sync() }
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
                    _signInProblem.value = null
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
                _signInProblem.value = null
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
        if (!requestLock.tryLock()) return
        try {
            if (!onlyIfOld || isOld(bookRepository.lastSyncMs())) sync()
        } finally {
            requestLock.unlock()
        }
    }

    /** The caller must hold [requestLock]. */
    private suspend fun sync() {
        val session = settingsRepository.session ?: return
        refreshing {
            val error =
                attempt {
                    waitForReads()
                    val library = request(session, hardcoverApi::fetchLibrary).toLibrary()
                    storeLock.withLock {
                        if (isCurrent(session)) bookRepository.replaceLibrary(library)
                    }
                }
            storeLock.withLock {
                if (isCurrent(session)) _lastError.value = error
            }
            if (error == null) cleanUpOrderList(session)
        }
    }

    /**
     * Takes books that the user doesn't want to read any more off the order list in Hardcover. A
     * failure is only logged, because the sync or the change itself succeeded, and the next one tries
     * again. The caller must hold [requestLock].
     */
    private suspend fun cleanUpOrderList(session: Session) {
        attempt {
            val rowIds = bookRepository.unneededOrderRows().map { it.id }.take(MAX_FIELDS)
            if (rowIds.isNotEmpty()) {
                requestOnce(session) { hardcoverApi.deleteListRows(it, rowIds) }
                lastChangeMs = SystemClock.elapsedRealtime()
                storeLock.withLock { bookRepository.deleteOrderRows(rowIds) }
            }
        }
    }

    /** For a while after a change, a read can return the library as it was before the change. */
    private suspend fun waitForReads(changedAtMs: Long? = lastChangeMs) {
        val sinceChangeMs = SystemClock.elapsedRealtime() - (changedAtMs ?: return)
        if (sinceChangeMs < READ_LAG_MS) delay(READ_LAG_MS - sinceChangeMs)
    }

    /**
     * Sends a request, and sends it again if Hardcover asks the app to slow down. That is safe also for
     * a change, because Hardcover then runs no part of the request.
     */
    private suspend fun <T> request(
        session: Session,
        send: suspend (accessToken: String) -> T,
    ): T {
        repeat(MAX_RATE_LIMIT_WAITS) {
            try {
                return requestOnce(session, send)
            } catch (e: SyncException) {
                val seconds = (e.error as? SyncError.RateLimited)?.retryAfterSeconds
                if (seconds == null || seconds > MAX_RATE_LIMIT_WAIT_S) throw e
                delay(seconds * 1000L + RATE_LIMIT_MARGIN_MS)
            }
        }
        return requestOnce(session, send)
    }

    /** Renews the tokens first if they are old, or if Hardcover doesn't accept them. */
    private suspend fun <T> requestOnce(
        session: Session,
        send: suspend (accessToken: String) -> T,
    ): T {
        // An earlier request can have renewed the tokens.
        val current = settingsRepository.session?.takeIf { it.id == session.id } ?: throw SyncException(SyncError.SignInExpired)
        if (System.currentTimeMillis() < current.expiresAtMs - EXPIRY_MARGIN_MS) {
            try {
                return send(current.accessToken)
            } catch (e: SyncException) {
                if (e.error != SyncError.SignInExpired) throw e
            }
        }
        return send(renew(current).accessToken)
    }

    private suspend fun renew(session: Session): Session {
        val renewed =
            try {
                hardcoverAuth.refresh(session)
            } catch (e: SyncException) {
                // The request that needs the tokens hasn't been sent, so its result isn't in doubt.
                throw if (e.error == SyncError.NoAnswer) SyncException(SyncError.Network) else e
            }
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

    companion object {
        /** In the tests against the API, late reads were right after 1.7 to 4 seconds. */
        const val READ_LAG_MS = 5_000L

        private const val TAG = "SyncCoordinator"
        private const val MAX_AGE_MS = 60 * 60 * 1000L

        /** Enough for a slow sync to end before the token expires. */
        private const val EXPIRY_MARGIN_MS = 5 * 60 * 1000L

        private const val MAX_RATE_LIMIT_WAITS = 3
        private const val MAX_RATE_LIMIT_WAIT_S = 60
        private const val RATE_LIMIT_MARGIN_MS = 300L

        /** A sync in the future means that the clock of the device has moved back. */
        private fun isOld(lastSyncMs: Long?): Boolean = lastSyncMs == null || System.currentTimeMillis() - lastSyncMs !in 0..MAX_AGE_MS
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
