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

    private fun errorOf(
        status: Int,
        body: String,
        retryAfter: String? = null,
    ): SyncError = assertThrows(SyncException::class.java) { parseLibrary(status, body, retryAfter) }.error

    private fun parseLibrary(
        status: Int,
        body: String,
        retryAfter: String? = null,
    ): LibraryDto = parseAnswer<MeDto<LibraryDto>>(status, body, retryAfter).user()
}
