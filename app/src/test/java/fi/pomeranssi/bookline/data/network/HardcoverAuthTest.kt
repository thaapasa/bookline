package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HardcoverAuthTest {
    /** The verifier and its challenge are the example in RFC 7636. */
    private val pending = PendingSignIn(state = "state-1", verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk")

    @Test
    fun `the authorization URL has the challenge and encoded values`() {
        val url = pending.authorizationUrl()
        assertTrue(url.startsWith("https://hardcover.app/oauth2/authorize?response_type=code&"))
        assertTrue("code_challenge=E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM&" in url)
        assertTrue("redirect_uri=${BuildConfig.APPLICATION_ID}%3A%2Foauth%2Fcallback&" in url)
        assertTrue("scope=read%3Acatalog+read%3Alibrary+" in url)
        assertTrue(pending.verifier !in url)
    }

    @Test
    fun `every sign-in has new random values`() {
        val first = PendingSignIn.create()
        assertEquals(43, first.verifier.length)
        assertNotEquals(first.verifier, first.state)
        assertNotEquals(first.verifier, PendingSignIn.create().verifier)
    }

    @Test
    fun `an approved answer has the code`() {
        val answer = answerTo("code=a%2Bb&state=state-1&iss=https%3A%2F%2Fapi.hardcover.app")
        assertEquals("a+b", (answer as SignInAnswer.Approved).code)
    }

    @Test
    fun `an answer to another sign-in is ignored`() {
        assertNull(answerTo("code=a&state=other&iss=https%3A%2F%2Fapi.hardcover.app"))
        assertNull(answerTo("error=access_denied"))
        assertNull(answerTo("code=%zz&state=state-1"))
        assertNull(parseSignInAnswer("${BuildConfig.APPLICATION_ID}:/other?code=a&state=state-1", pending))
        assertNull(parseSignInAnswer(REDIRECT_URI, pending))
    }

    @Test
    fun `an answer from another issuer fails`() {
        assertTrue(answerTo("code=a&state=state-1&iss=https%3A%2F%2Fexample.com") is SignInAnswer.Failed)
        assertTrue(answerTo("code=a&state=state-1") is SignInAnswer.Failed)
    }

    @Test
    fun `denying is not an error`() {
        assertEquals(SignInAnswer.Denied, answerTo("error=access_denied&state=state-1"))
        assertEquals(SignInAnswer.Failed(SyncError.Other("invalid_scope")), answerTo("error=invalid_scope&state=state-1"))
    }

    @Test
    fun `tokens are read from the answer`() {
        val body = """{"access_token":"at","refresh_token":"rt","expires_in":604800,"token_type":"Bearer"}"""
        assertEquals(TokensDto("at", "rt", 604_800), parseTokens(200, body, retryAfter = null))
    }

    @Test
    fun `a used or old refresh token means an expired sign-in`() {
        assertEquals(SyncError.SignInExpired, tokenErrorOf(400, """{"error":"invalid_grant"}"""))
    }

    @Test
    fun `other token errors don't ask to sign in again`() {
        assertEquals(SyncError.Other("HTTP 401: invalid_client"), tokenErrorOf(401, """{"error":"invalid_client"}"""))
        assertEquals(SyncError.Other("HTTP 503"), tokenErrorOf(503, "<html>Unavailable</html>"))
        assertTrue(tokenErrorOf(200, """{"access_token":"at"}""") is SyncError.Other)
    }

    private fun answerTo(query: String) = parseSignInAnswer("$REDIRECT_URI?$query", pending)

    private fun tokenErrorOf(
        status: Int,
        body: String,
    ): SyncError = assertThrows(SyncException::class.java) { parseTokens(status, body, retryAfter = null) }.error
}
