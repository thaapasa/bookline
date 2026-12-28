package fi.pomeranssi.bookline.data.network

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.net.HttpURLConnection

/**
 * Reads and changes the user's library with the Hardcover GraphQL API. Every function throws a
 * [SyncException] when it fails.
 */
class HardcoverApi {
    /** Fetches the whole library in one request. */
    suspend fun fetchLibrary(accessToken: String): LibraryDto = query<MeDto<LibraryDto>>(accessToken, LIBRARY_QUERY).user()

    private suspend inline fun <reified T> query(
        accessToken: String,
        query: String,
        variables: JsonObject = JsonObject(emptyMap()),
    ): T {
        val answer = post(accessToken, query, variables)
        return parseAnswer(status = answer.status, body = answer.body, retryAfter = answer.retryAfter)
    }

    private suspend fun post(
        accessToken: String,
        query: String,
        variables: JsonObject,
    ): HttpAnswer =
        postToHardcover(
            url = ENDPOINT,
            contentType = "application/json",
            body =
                buildJsonObject {
                    put("query", JsonPrimitive(query))
                    put("variables", variables)
                }.toString(),
            accessToken = accessToken,
        )

    private companion object {
        const val ENDPOINT = "https://api.hardcover.app/v1/graphql"
    }
}

/** Reads the data from an answer, or throws a [SyncException] that tells why the answer has none. */
internal inline fun <reified T> parseAnswer(
    status: Int,
    body: String,
    retryAfter: String?,
): T {
    if (status != HttpURLConnection.HTTP_OK) throw SyncException(httpError(status, body, retryAfter))

    val response =
        decodeOrNull<ResponseDto<T>>(body)
            ?: throw SyncException(SyncError.Other("Hardcover sent an answer that the app can't read"))
    // GraphQL reports the errors of a request with the HTTP status 200.
    response.errors.firstOrNull()?.let { throw SyncException(SyncError.Other(it.message)) }
    return response.data ?: throw SyncException(SyncError.Other("Hardcover sent an answer without data"))
}

internal fun <T> MeDto<T>.user(): T = me.singleOrNull() ?: throw SyncException(SyncError.Other("Hardcover sent an answer without a user"))

/** A row of the user's library. Every request asks for the same fields, so that one mapper reads them all. */
private const val LIBRARY_BOOK = """
fragment LibraryBook on user_books {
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
"""

/**
 * The user's own library. The status filter names the statuses that the app knows, so that a status
 * that Hardcover adds later doesn't break the app. The counts show whether Hardcover left out rows.
 */
private const val LIBRARY_QUERY = """
query Library {
  me {
    user_books(where: {status_id: {_in: [1, 2, 3, 4, 5]}}, order_by: {id: asc}) { ...LibraryBook }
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
$LIBRARY_BOOK"""
