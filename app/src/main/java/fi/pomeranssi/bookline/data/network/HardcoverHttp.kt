package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

internal class HttpAnswer(
    val status: Int,
    val body: String,
    val retryAfter: String?,
)

/**
 * Sends a POST request to Hardcover. Nothing here logs the request or the answer, because they have
 * tokens and the user's data.
 *
 * @throws SyncException when there is no answer.
 */
internal suspend fun postToHardcover(
    url: String,
    contentType: String,
    body: String,
    accessToken: String? = null,
): HttpAnswer =
    withContext(Dispatchers.IO) {
        var isSent = false
        try {
            val connection = URI(url).toURL().openConnection() as HttpURLConnection
            try {
                connection.send(contentType, body.encodeToByteArray(), accessToken)
                isSent = true
                val status = connection.responseCode
                val stream = if (status < HttpURLConnection.HTTP_BAD_REQUEST) connection.inputStream else connection.errorStream
                HttpAnswer(
                    status = status,
                    body = stream?.use { it.readBytes().decodeToString() }.orEmpty(),
                    retryAfter = connection.getHeaderField("Retry-After"),
                )
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            throw SyncException(if (isSent) SyncError.NoAnswer else SyncError.Network)
        }
    }

private fun HttpURLConnection.send(
    contentType: String,
    body: ByteArray,
    accessToken: String?,
) {
    connectTimeout = CONNECT_TIMEOUT_MS
    readTimeout = READ_TIMEOUT_MS
    // A redirect could send the tokens to another host.
    instanceFollowRedirects = false
    requestMethod = "POST"
    doOutput = true
    // Without a fixed length, HttpURLConnection can send a request again on its own. Hardcover ends
    // the user's session if it gets the same refresh token twice.
    setFixedLengthStreamingMode(body.size)
    accessToken?.let { setRequestProperty("Authorization", "Bearer $it") }
    setRequestProperty("Content-Type", contentType)
    setRequestProperty("User-Agent", "Bookline/${BuildConfig.VERSION_NAME}")
    outputStream.use { it.write(body) }
}

/** Turns an answer whose status isn't 200 into the reason. */
internal fun httpError(
    status: Int,
    body: String,
    retryAfter: String?,
): SyncError {
    val details = decodeOrNull<HttpErrorDto>(body)
    val scope = details?.scope
    return when {
        status == HttpURLConnection.HTTP_UNAUTHORIZED -> SyncError.SignInExpired
        status == HttpURLConnection.HTTP_FORBIDDEN && scope != null -> SyncError.MissingPermission(scope)
        status == HTTP_TOO_MANY_REQUESTS -> SyncError.RateLimited(retryAfter?.trim()?.toIntOrNull())
        else -> SyncError.Other(listOfNotNull("HTTP $status", details?.error).joinToString(": "))
    }
}

internal inline fun <reified T> decodeOrNull(body: String): T? =
    try {
        json.decodeFromString<T>(body)
    } catch (_: IllegalArgumentException) {
        null
    }

internal val json = Json { ignoreUnknownKeys = true }

private const val HTTP_TOO_MANY_REQUESTS = 429
private const val CONNECT_TIMEOUT_MS = 15_000

/** Hardcover stops a query after 30 seconds. */
private const val READ_TIMEOUT_MS = 40_000
