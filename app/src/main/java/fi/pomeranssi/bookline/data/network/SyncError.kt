package fi.pomeranssi.bookline.data.network

/** Why a sync or a change failed. The UI turns this into text, because the text depends on the language. */
sealed interface SyncError {
    /** The request didn't reach Hardcover, such as without a network connection. */
    data object Network : SyncError

    /** The request was sent, but the answer got lost. A change can have been saved or not. */
    data object NoAnswer : SyncError

    /** Hardcover no longer accepts the user's sign-in, so the user has to sign in again. */
    data object SignInExpired : SyncError

    /** The sign-in is fine but doesn't have the permission [scope]. */
    data class MissingPermission(
        val scope: String,
    ) : SyncError

    data class RateLimited(
        val retryAfterSeconds: Int?,
    ) : SyncError

    /** Anything else, with a technical reason in English. */
    data class Other(
        val reason: String,
    ) : SyncError
}

/** Whether a new sign-in is the way to fix this. */
val SyncError.needsSignIn: Boolean
    get() = this == SyncError.SignInExpired || this is SyncError.MissingPermission

/** Has no cause, because the message of the original exception can contain the user's data. */
class SyncException(
    val error: SyncError,
) : Exception(error.toString())
