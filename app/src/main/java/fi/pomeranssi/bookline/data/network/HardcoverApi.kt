package fi.pomeranssi.bookline.data.network

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.net.HttpURLConnection

/** Fetches the user's library from the Hardcover GraphQL API. */
class HardcoverApi {
    /**
     * Fetches the whole library in one request.
     *
     * @throws SyncException when the library can't be fetched.
     */
    suspend fun fetchLibrary(accessToken: String): LibraryDto {
        val answer =
            postToHardcover(
                url = ENDPOINT,
                contentType = "application/json",
                body = buildJsonObject { put("query", JsonPrimitive(LIBRARY_QUERY)) }.toString(),
                accessToken = accessToken,
            )
        return parseLibrary(status = answer.status, body = answer.body, retryAfter = answer.retryAfter)
    }

    private companion object {
        const val ENDPOINT = "https://api.hardcover.app/v1/graphql"
    }
}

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
