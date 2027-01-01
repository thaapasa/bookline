package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.domain.model.ReadingStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.net.HttpURLConnection

/**
 * Reads and changes the user's library with the Hardcover GraphQL API. Every function throws a
 * [SyncException] when it fails.
 */
class HardcoverApi {
    /** Fetches the whole library in one request. */
    suspend fun fetchLibrary(accessToken: String): LibraryDto = query<MeDto<LibraryDto>>(accessToken, LIBRARY_QUERY).user()

    /** Fetches one row of the library, or null if the user has no such row. */
    suspend fun fetchUserBook(
        accessToken: String,
        userBookId: Int,
    ): UserBookDto? =
        query<MeDto<UserBooksDto>>(accessToken, USER_BOOK_QUERY, buildJsonObject { put("id", userBookId) })
            .user()
            .userBooks
            .firstOrNull()

    /** Finds books in the catalog of Hardcover, with the best match first. Gives at most one page of them. */
    suspend fun search(
        accessToken: String,
        text: String,
    ): List<SearchHitDto> = query<ResultDto<SearchDto>>(accessToken, SEARCH_QUERY, buildJsonObject { put("text", text) }).hits()

    /** Fetches one book of the catalog, or null if Hardcover has no such book. */
    suspend fun fetchCatalogBook(
        accessToken: String,
        hardcoverBookId: Int,
    ): BookDto? = query<BooksDto>(accessToken, CATALOG_BOOK_QUERY, buildJsonObject { put("id", hardcoverBookId) }).books.firstOrNull()

    /**
     * Fetches all editions of a book, in no special order. Leaves out the duplicates, except
     * [chosenEditionId], because the user's library can have one.
     */
    suspend fun fetchEditions(
        accessToken: String,
        hardcoverBookId: Int,
        chosenEditionId: Int?,
    ): List<EditionDto> =
        query<EditionsDto>(
            accessToken,
            EDITIONS_QUERY,
            buildJsonObject {
                put("bookId", hardcoverBookId)
                putJsonArray("chosenIds") { chosenEditionId?.let { add(it) } }
            },
        ).editions

    /**
     * Fetches what the user's library and lists have about one book of the catalog. Unlike
     * [fetchLibrary], this returns the row also when its status is Ignored.
     */
    suspend fun fetchLibraryFor(
        accessToken: String,
        hardcoverBookId: Int,
    ): LibraryDto = query<MeDto<LibraryDto>>(accessToken, BOOK_IN_LIBRARY_QUERY, buildJsonObject { put("bookId", hardcoverBookId) }).user()

    /**
     * Adds a book that the user wants to read. The caller must check that the library doesn't have the
     * book, because Hardcover would overwrite its fields. If [editionId] is null, Hardcover chooses the
     * edition.
     */
    suspend fun addUserBook(
        accessToken: String,
        hardcoverBookId: Int,
        editionId: Int?,
    ): UserBookDto =
        change<UserBookChangeDto>(
            accessToken,
            ADD_USER_BOOK,
            buildJsonObject {
                putJsonObject("object") {
                    put("book_id", hardcoverBookId)
                    if (editionId != null) put("edition_id", editionId)
                    put("status_id", ReadingStatus.WantToRead.id)
                    put("privacy_setting_id", PRIVATE)
                }
            },
        ).row()

    /** Changes the fields in [changes], and returns the row as it is after the change. */
    suspend fun updateUserBook(
        accessToken: String,
        userBookId: Int,
        changes: JsonObject,
    ): UserBookDto =
        change<UserBookChangeDto>(
            accessToken,
            UPDATE_USER_BOOK,
            buildJsonObject {
                put("id", userBookId)
                put("object", changes)
            },
        ).row()

    /** Changes the dates in [changes], and returns the book as it is after the change. */
    suspend fun updateReading(
        accessToken: String,
        readingId: Int,
        changes: JsonObject,
    ): UserBookDto =
        change<ReadingChangeDto>(
            accessToken,
            UPDATE_READING,
            buildJsonObject {
                put("id", readingId)
                put("object", changes)
            },
        ).row(missingReason = "Hardcover didn't find the reading")

    /** Adds a reading with the dates in [dates], and returns the book as it is after the change. */
    suspend fun addReading(
        accessToken: String,
        userBookId: Int,
        dates: JsonObject,
    ): UserBookDto =
        change<ReadingChangeDto>(
            accessToken,
            ADD_READING,
            buildJsonObject {
                put("id", userBookId)
                put("object", dates)
            },
        ).row()

    suspend fun deleteReading(
        accessToken: String,
        readingId: Int,
    ) {
        change<DeletedDto>(accessToken, DELETE_READING, buildJsonObject { put("id", readingId) }).check()
    }

    suspend fun deleteUserBook(
        accessToken: String,
        userBookId: Int,
    ) {
        change<DeletedDto>(accessToken, DELETE_USER_BOOK, buildJsonObject { put("id", userBookId) }).check()
    }

    /** Finds the list that has the order of the to-read list, or returns null if there is none. */
    suspend fun fetchOrderListId(accessToken: String): Int? =
        query<MeDto<ListIdsDto>>(accessToken, LIST_IDS_QUERY)
            .user()
            .lists
            .filter { it.isOrderList }
            .minOfOrNull { it.id }

    /** Makes the private list that has the order of the to-read list, and returns its id. */
    suspend fun createOrderList(accessToken: String): Int =
        createList(
            accessToken,
            buildJsonObject {
                put("name", "Bookline to read")
                put("description", "The order of your to-read list in Bookline. Keep this mark: $ORDER_LIST_MARKER")
                put("privacy_setting_id", PRIVATE)
                put("ranked", true)
            },
        )

    /** Makes a private list, and returns its id. */
    suspend fun createList(
        accessToken: String,
        name: String,
    ): Int =
        createList(
            accessToken,
            buildJsonObject {
                put("name", name)
                put("privacy_setting_id", PRIVATE)
            },
        )

    private suspend fun createList(
        accessToken: String,
        list: JsonObject,
    ): Int = change<CreatedListDto>(accessToken, CREATE_LIST, buildJsonObject { put("object", list) }).newId()

    /**
     * Adds books to the end of a list, and returns the ids of their rows by the ids of the books.
     * Adding a book that is on the list already returns its old row.
     *
     * Sends no positions, because Hardcover numbers the list again after each add.
     */
    suspend fun addListRows(
        accessToken: String,
        listId: Int,
        hardcoverBookIds: List<Int>,
    ): Map<Int, Int> {
        val parameters = hardcoverBookIds.indices.joinToString("") { ", \$book$it: Int!" }
        val fields =
            hardcoverBookIds.indices.joinToString(" ") {
                "row$it: insert_list_book(object: {list_id: \$listId, book_id: \$book$it}) { list_book { id book_id } }"
            }
        val answer =
            post(
                accessToken,
                "mutation AddListRows(\$listId: Int!$parameters) { $fields }",
                buildJsonObject {
                    put("listId", listId)
                    hardcoverBookIds.forEachIndexed { index, id -> put("book$index", id) }
                },
            )
        val rows = parseChange<Map<String, AddedRowDto?>>(status = answer.status, body = answer.body, retryAfter = answer.retryAfter)
        val rowIds = rows.values.mapNotNull { it?.row }.associate { it.bookId to it.id }
        if (!rowIds.keys.containsAll(hardcoverBookIds)) {
            throw SyncException(SyncError.Other("Hardcover didn't add all books to the list"))
        }
        return rowIds
    }

    /**
     * Gives the rows of a list the positions 0, 1, 2 and so on, or changes nothing. [rowIds] must have
     * every row of the list.
     */
    suspend fun setListOrder(
        accessToken: String,
        listId: Int,
        rowIds: List<Int>,
    ) {
        // Two rows can't have the same position at any moment, so the rows first go to free positions.
        val positions = rowIds.mapIndexed { index, id -> id to TEMPORARY_POSITION + index } + rowIds.mapIndexed { index, id -> id to index }
        val updates =
            buildJsonArray {
                positions.forEach { (rowId, position) ->
                    addJsonObject {
                        putJsonObject("where") {
                            putJsonObject("id") { put("_eq", rowId) }
                            putJsonObject("list_id") { put("_eq", listId) }
                        }
                        putJsonObject("_set") { put("position", position) }
                    }
                }
            }
        val results = change<List<AffectedRowsDto>>(accessToken, SET_LIST_ORDER, buildJsonObject { put("updates", updates) })
        // Hardcover skips a row that is gone without an error.
        if (results.size != positions.size || results.any { it.affectedRows != 1 }) {
            throw SyncException(SyncError.Other("The order list has changed in Hardcover"))
        }
    }

    /** Takes rows off lists. A row that is gone already is not an error. */
    suspend fun deleteListRows(
        accessToken: String,
        rowIds: List<Int>,
    ) {
        val parameters = rowIds.indices.joinToString { "\$id$it: Int!" }
        val fields = rowIds.indices.joinToString(" ") { "row$it: delete_list_book(id: \$id$it) { id }" }
        val answer =
            post(
                accessToken,
                "mutation DeleteListRows($parameters) { $fields }",
                buildJsonObject { rowIds.forEachIndexed { index, id -> put("id$index", id) } },
            )
        parseChange<JsonObject>(status = answer.status, body = answer.body, retryAfter = answer.retryAfter)
    }

    private suspend inline fun <reified T> query(
        accessToken: String,
        query: String,
        variables: JsonObject = JsonObject(emptyMap()),
    ): T {
        val answer = post(accessToken, query, variables)
        return parseAnswer(status = answer.status, body = answer.body, retryAfter = answer.retryAfter)
    }

    /** Sends a mutation that gives its field the alias `result`. */
    private suspend inline fun <reified T> change(
        accessToken: String,
        mutation: String,
        variables: JsonObject,
    ): T {
        val answer = post(accessToken, mutation, variables)
        return parseChange<ResultDto<T>>(status = answer.status, body = answer.body, retryAfter = answer.retryAfter).result
            ?: throw SyncException(SyncError.Other("Hardcover sent an answer without data"))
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

        /** The privacy setting of what only the user can see. */
        const val PRIVATE = 3

        /** Higher than any real position. */
        const val TEMPORARY_POSITION = 1_000_000
    }
}

/** Hardcover refuses a request with more top-level fields. */
const val MAX_FIELDS = 10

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

/**
 * Reads the answer to a change. An answer that says nothing about the change counts as a lost one,
 * because Hardcover may have saved the change.
 */
internal inline fun <reified T> parseChange(
    status: Int,
    body: String,
    retryAfter: String?,
): T {
    val isUnclear =
        status >= HttpURLConnection.HTTP_INTERNAL_ERROR ||
            (status == HttpURLConnection.HTTP_OK && decodeOrNull<ResponseDto<T>>(body) == null)
    if (isUnclear) throw SyncException(SyncError.NoAnswer)
    return parseAnswer(status, body, retryAfter)
}

/** Hardcover reports some failures only in a field of the answer, and leaves the row out. */
internal fun UserBookChangeDto.row(): UserBookDto = rowOrThrow(error, userBook)

/** Hardcover gives no error for the dates of a reading that is gone, so [missingReason] tells it. */
internal fun ReadingChangeDto.row(missingReason: String? = null): UserBookDto =
    rowOrThrow(error ?: missingReason.takeIf { reading == null }, reading?.userBook)

internal fun DeletedDto.check() {
    rowOrThrow(error, id)
}

internal fun CreatedListDto.newId(): Int = rowOrThrow(errors?.firstOrNull(), id)

internal fun ResultDto<SearchDto>.hits(): List<SearchHitDto> {
    val error = if (result == null) "Hardcover sent an answer without data" else result.error
    if (error != null) throw SyncException(SyncError.Other(error))
    return result
        ?.results
        ?.hits
        .orEmpty()
}

private fun <T : Any> rowOrThrow(
    error: String?,
    row: T?,
): T {
    if (error != null ||
        row == null
    ) {
        throw SyncException(SyncError.Other(error ?: "Hardcover sent an answer without the result of the change"))
    }
    return row
}

internal fun <T> MeDto<T>.user(): T = me.singleOrNull() ?: throw SyncException(SyncError.Other("Hardcover sent an answer without a user"))

private const val CATALOG_BOOK = """
fragment CatalogBook on books {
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
"""

private const val BOOK_EDITION = """
fragment BookEdition on editions {
  id
  book_id
  title
  pages
  release_date
  isbn_13
  isbn_10
  edition_format
  reading_format_id
  users_count
  language { code2 language }
  image { url }
}
"""

/** A row of the user's library. Every request asks for the same fields, so that one mapper reads them all. */
private const val LIBRARY_BOOK = """
fragment LibraryBook on user_books {
  id
  status_id
  rating
  date_added
  user_book_reads(order_by: {id: asc}) { id started_at finished_at }
  edition { ...BookEdition }
  book { ...CatalogBook }
}
$BOOK_EDITION$CATALOG_BOOK"""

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
      description
      list_books { id book_id position }
      list_books_aggregate { aggregate { count } }
    }
  }
}
$LIBRARY_BOOK"""

private const val USER_BOOK_QUERY = """
query UserBook(${'$'}id: Int!) {
  me { user_books(where: {id: {_eq: ${'$'}id}}) { ...LibraryBook } }
}
$LIBRARY_BOOK"""

private const val CATALOG_BOOK_QUERY = """
query Book(${'$'}id: Int!) {
  books(where: {id: {_eq: ${'$'}id}}) { ...CatalogBook }
}
$CATALOG_BOOK"""

/** Needs no pages. Hardcover gives up to 5000 editions, and the book with the most had 1394 in December 2026. */
private const val EDITIONS_QUERY = """
query Editions(${'$'}bookId: Int!, ${'$'}chosenIds: [Int!]!) {
  editions(
    where: {book_id: {_eq: ${'$'}bookId}, _or: [{canonical_id: {_is_null: true}}, {id: {_in: ${'$'}chosenIds}}]}
  ) { ...BookEdition }
}
$BOOK_EDITION"""

private const val SEARCH_QUERY = """
query Search(${'$'}text: String!) {
  result: search(query: ${'$'}text, query_type: "Book", per_page: 25, page: 1) { error results }
}
"""

private const val BOOK_IN_LIBRARY_QUERY = """
query BookInLibrary(${'$'}bookId: Int!) {
  me {
    user_books(where: {book_id: {_eq: ${'$'}bookId}}) { ...LibraryBook }
    user_books_aggregate(where: {book_id: {_eq: ${'$'}bookId}}) { aggregate { count } }
    lists(order_by: {id: asc}) {
      id
      name
      slug
      description
      list_books(where: {book_id: {_eq: ${'$'}bookId}}) { id book_id position }
      list_books_aggregate(where: {book_id: {_eq: ${'$'}bookId}}) { aggregate { count } }
    }
  }
}
$LIBRARY_BOOK"""

private const val ADD_USER_BOOK = """
mutation AddUserBook(${'$'}object: UserBookCreateInput!) {
  result: insert_user_book(object: ${'$'}object) { error user_book { ...LibraryBook } }
}
$LIBRARY_BOOK"""

private const val UPDATE_USER_BOOK = """
mutation UpdateUserBook(${'$'}id: Int!, ${'$'}object: UserBookUpdateInput!) {
  result: update_user_book(id: ${'$'}id, object: ${'$'}object) { error user_book { ...LibraryBook } }
}
$LIBRARY_BOOK"""

private const val LIST_IDS_QUERY = """
query ListIds {
  me { lists(order_by: {id: asc}) { id description } }
}
"""

private const val CREATE_LIST = """
mutation CreateList(${'$'}object: ListInput!) {
  result: insert_list(object: ${'$'}object) { errors id }
}
"""

private const val SET_LIST_ORDER = """
mutation SetListOrder(${'$'}updates: [list_books_updates!]!) {
  result: update_list_books_many(updates: ${'$'}updates) { affected_rows }
}
"""

private const val UPDATE_READING = """
mutation UpdateReading(${'$'}id: Int!, ${'$'}object: DatesReadInput!) {
  result: update_user_book_read(id: ${'$'}id, object: ${'$'}object) {
    error
    user_book_read { user_book { ...LibraryBook } }
  }
}
$LIBRARY_BOOK"""

private const val ADD_READING = """
mutation AddReading(${'$'}id: Int!, ${'$'}object: DatesReadInput!) {
  result: insert_user_book_read(user_book_id: ${'$'}id, user_book_read: ${'$'}object) {
    error
    user_book_read { user_book { ...LibraryBook } }
  }
}
$LIBRARY_BOOK"""

private const val DELETE_READING = """
mutation DeleteReading(${'$'}id: Int!) {
  result: delete_user_book_read(id: ${'$'}id) { error id }
}
"""

private const val DELETE_USER_BOOK = """
mutation DeleteUserBook(${'$'}id: Int!) {
  result: delete_user_book(id: ${'$'}id) { id }
}
"""
