package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

/**
 * Fetches the user's library from the Hardcover GraphQL API.
 *
 * Nothing here logs the token or an answer. The answers have the user's data.
 */
class HardcoverApi {
    /**
     * Fetches the whole library in one request.
     *
     * @throws SyncException when the library can't be fetched.
     */
    suspend fun fetchLibrary(token: String): LibraryDto =
        withContext(Dispatchers.IO) {
            try {
                val connection = URI(ENDPOINT).toURL().openConnection() as HttpURLConnection
                try {
                    connection.send(token)
                    val status = connection.responseCode
                    val stream = if (status < HttpURLConnection.HTTP_BAD_REQUEST) connection.inputStream else connection.errorStream
                    val body = stream?.use { it.readBytes().decodeToString() }.orEmpty()
                    parseLibrary(status = status, body = body, retryAfter = connection.getHeaderField("Retry-After"))
                } finally {
                    connection.disconnect()
                }
            } catch (_: IOException) {
                throw SyncException(SyncError.Network)
            }
        }

    private fun HttpURLConnection.send(token: String) {
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        // A redirect could send the token to another host.
        instanceFollowRedirects = false
        requestMethod = "POST"
        doOutput = true
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("User-Agent", "Bookline/${BuildConfig.VERSION_NAME}")
        val body = buildJsonObject { put("query", JsonPrimitive(LIBRARY_QUERY)) }.toString()
        outputStream.use { it.write(body.encodeToByteArray()) }
    }

    private companion object {
        const val ENDPOINT = "https://api.hardcover.app/v1/graphql"
        const val CONNECT_TIMEOUT_MS = 15_000

        /** Hardcover stops a query after 30 seconds. */
        const val READ_TIMEOUT_MS = 40_000
    }
}

private val json = Json { ignoreUnknownKeys = true }

/** Reads the library from an answer, or throws a [SyncException] that tells why the answer has none. */
internal fun parseLibrary(
    status: Int,
    body: String,
    retryAfter: String?,
): LibraryDto {
    if (status != HttpURLConnection.HTTP_OK) throw SyncException(httpError(status, body, retryAfter))

    val response =
        decodeOrNull<ResponseDto>(body)
            ?: throw SyncException(SyncError.Other("Hardcover sent an answer that the app can't read"))
    // GraphQL reports the errors of a query with the HTTP status 200.
    response.errors.firstOrNull()?.let { throw SyncException(SyncError.Other(it.message)) }
    return response.data?.me?.singleOrNull()
        ?: throw SyncException(SyncError.Other("Hardcover sent an answer without a user"))
}

private fun httpError(
    status: Int,
    body: String,
    retryAfter: String?,
): SyncError {
    val details = decodeOrNull<HttpErrorDto>(body)
    val scope = details?.scope
    return when {
        status == HttpURLConnection.HTTP_UNAUTHORIZED -> SyncError.InvalidToken
        status == HttpURLConnection.HTTP_FORBIDDEN && scope != null -> SyncError.MissingPermission(scope)
        status == HTTP_TOO_MANY_REQUESTS -> SyncError.RateLimited(retryAfter?.trim()?.toIntOrNull())
        else -> SyncError.Other(listOfNotNull("HTTP $status", details?.error).joinToString(": "))
    }
}

private inline fun <reified T> decodeOrNull(body: String): T? =
    try {
        json.decodeFromString<T>(body)
    } catch (_: IllegalArgumentException) {
        null
    }

private const val HTTP_TOO_MANY_REQUESTS = 429

/**
 * The user's own library. The status filter names the statuses that the app knows, so that a status
 * that Hardcover adds later doesn't break the app. The counts show whether Hardcover left out rows.
 */
private const val LIBRARY_QUERY = """
query Library {
  me {
    user_books(where: {status_id: {_in: [1, 2, 3, 4, 5]}}, order_by: {id: asc}) {
      id
      status_id
      rating
      date_added
      user_book_reads(order_by: {id: asc}) { id started_at finished_at }
      edition { title pages release_date isbn_13 isbn_10 image { url } }
      book {
        id
        title
        description
        pages
        release_date
        rating
        image { url }
        contributions(order_by: {id: asc}) { contribution author { name } }
        featured_book_series_id
        book_series(order_by: {id: asc}) { id position details series { id name } }
      }
    }
    user_books_aggregate(where: {status_id: {_in: [1, 2, 3, 4, 5]}}) { aggregate { count } }
    lists(order_by: {id: asc}) {
      id
      name
      slug
      list_books { book_id }
      list_books_aggregate { aggregate { count } }
    }
  }
}
"""
