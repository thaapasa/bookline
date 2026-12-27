package fi.pomeranssi.bookline.data.network

/** Why a sync failed. The UI turns this into text, because the text depends on the language. */
sealed interface SyncError {
    /** No answer from Hardcover, such as without a network connection. */
    data object Network : SyncError

    /** The token is wrong, or it has expired. */
    data object InvalidToken : SyncError

    /** The token is fine but doesn't have the permission [scope]. */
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

/** Has no cause, because the message of the original exception can contain the user's data. */
class SyncException(
    val error: SyncError,
) : Exception(error.toString())
