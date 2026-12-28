package fi.pomeranssi.bookline.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncErrorTest {
    @Test
    fun `401 means an expired sign-in`() {
        assertEquals(SyncError.SignInExpired, errorOf(401, """{"error":"invalid_token","error_description":"No"}"""))
    }

    @Test
    fun `403 with a scope means a missing permission`() {
        assertEquals(
            SyncError.MissingPermission("read:lists"),
            errorOf(403, """{"error":"insufficient_scope","error_description":"No","scope":"read:lists"}"""),
        )
    }

    @Test
    fun `403 for another reason is not a missing permission`() {
        assertEquals(SyncError.Other("HTTP 403: unsupported_operation"), errorOf(403, """{"error":"unsupported_operation"}"""))
    }

    @Test
    fun `429 tells how long to wait`() {
        val body = """{"error":"Too Many Requests","message":"Slow down"}"""
        assertEquals(SyncError.RateLimited(42), errorOf(429, body, retryAfter = "42"))
        assertEquals(SyncError.RateLimited(null), errorOf(429, body))
    }

    @Test
    fun `status 200 with errors fails`() {
        assertEquals(
            SyncError.Other("field 'x' not found"),
            errorOf(200, """{"errors":[{"message":"field 'x' not found","extensions":{"code":"validation-failed"}}]}"""),
        )
    }

    @Test
    fun `a body that is not JSON fails`() {
        assertEquals(SyncError.Other("HTTP 503"), errorOf(503, "<html>Unavailable</html>"))
        assertTrue(errorOf(200, "<html>Hello</html>") is SyncError.Other)
        assertTrue(errorOf(200, "") is SyncError.Other)
    }

    @Test
    fun `an answer without exactly one user fails`() {
        assertTrue(errorOf(200, """{"data":{"me":[]}}""") is SyncError.Other)
        assertTrue(errorOf(200, """{"data":null}""") is SyncError.Other)
    }

    @Test
    fun `an answer with a user is the library`() {
        val body =
            """
            {"data":{"me":[{"user_books":[],"user_books_aggregate":{"aggregate":{"count":0}},"lists":[]}]}}
            """.trimIndent()
        assertEquals(0, parseLibrary(status = 200, body = body).userBooks.size)
    }

    @Test
    fun `an unclear answer to a change counts as a lost one`() {
        assertEquals(SyncError.NoAnswer, changeErrorOf(502, "<html>Bad gateway</html>"))
        assertEquals(SyncError.NoAnswer, changeErrorOf(200, "<html>Hello</html>"))
        assertEquals(SyncError.NoAnswer, changeErrorOf(200, """{"data":{"result":{"error":null,"user_book":{"id":1}}}}"""))
    }

    @Test
    fun `a refused change keeps its reason`() {
        assertEquals(SyncError.RateLimited(7), changeErrorOf(429, "{}", retryAfter = "7"))
        assertEquals(SyncError.Other("No"), changeErrorOf(200, """{"errors":[{"message":"No"}]}"""))
        assertEquals(
            SyncError.Other("Record not found"),
            changeErrorOf(200, """{"data":{"result":{"error":"Record not found","user_book":null}}}"""),
        )
    }

    @Test
    fun `an answer to a change without a row fails`() {
        assertTrue(changeErrorOf(200, """{"data":{"result":{"error":null,"user_book":null}}}""") is SyncError.Other)
        assertTrue(errorOf { ReadingChangeDto(error = null, reading = null).row() } is SyncError.Other)
        assertEquals(SyncError.Other("No"), errorOf { CreatedListDto(errors = listOf("No")).newId() })
        assertTrue(errorOf { DeletedDto(id = null).check() } is SyncError.Other)
    }

    @Test
    fun `a failed search keeps its reason`() {
        assertEquals(SyncError.Other("No"), errorOf { ResultDto(SearchDto(error = "No")).books() })
        assertTrue(errorOf { ResultDto<SearchDto>().books() } is SyncError.Other)
    }

    private fun changeErrorOf(
        status: Int,
        body: String,
        retryAfter: String? = null,
    ): SyncError = errorOf { parseChange<ResultDto<UserBookChangeDto>>(status, body, retryAfter).result!!.row() }

    private fun errorOf(block: () -> Unit): SyncError = assertThrows(SyncException::class.java) { block() }.error

    private fun errorOf(
        status: Int,
        body: String,
        retryAfter: String? = null,
    ): SyncError = errorOf { parseLibrary(status, body, retryAfter) }

    private fun parseLibrary(
        status: Int,
        body: String,
        retryAfter: String? = null,
    ): LibraryDto = parseAnswer<MeDto<LibraryDto>>(status, body, retryAfter).user()
}
