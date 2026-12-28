package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Signs the user in to Hardcover with OAuth: the authorization code flow with PKCE, which Hardcover
 * describes in https://docs.hardcover.app/api/oauth/.
 */
class HardcoverAuth {
    /** Trades the code from the browser for a session. */
    suspend fun exchangeCode(
        code: String,
        pending: PendingSignIn,
    ): Session =
        requestTokens(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to REDIRECT_URI,
            "code_verifier" to pending.verifier,
        ).toSession(id = pending.state)

    /**
     * Gets new tokens for [session]. This uses up its refresh token, so the caller must save the
     * result, and must never call this twice for the same tokens.
     */
    suspend fun refresh(session: Session): Session =
        requestTokens(
            "grant_type" to "refresh_token",
            "refresh_token" to session.refreshToken,
        ).toSession(id = session.id)

    /** Ends [session] at Hardcover. */
    suspend fun revoke(session: Session) {
        postToHardcover(
            url = REVOKE_URL,
            contentType = FORM,
            body =
                formEncode(
                    "token" to session.refreshToken,
                    "token_type_hint" to "refresh_token",
                    "client_id" to CLIENT_ID,
                ),
        )
    }

    private suspend fun requestTokens(vararg parameters: Pair<String, String>): TokensDto {
        val answer =
            postToHardcover(
                url = TOKEN_URL,
                contentType = FORM,
                body = formEncode(*parameters, "client_id" to CLIENT_ID),
            )
        return parseTokens(status = answer.status, body = answer.body, retryAfter = answer.retryAfter)
    }

    private fun TokensDto.toSession(id: String) =
        Session(
            id = id,
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtMs = System.currentTimeMillis() + expiresIn * 1000,
        )

    private companion object {
        const val TOKEN_URL = "https://api.hardcover.app/oauth2/token"
        const val REVOKE_URL = "https://api.hardcover.app/oauth2/revoke"
        const val FORM = "application/x-www-form-urlencoded"
    }
}

/** The tokens of a signed-in user. [id] stays the same when the tokens are renewed. */
@Serializable
class Session(
    val id: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMs: Long,
)

/** What the app must remember while the user is in the browser. */
@Serializable
class PendingSignIn(
    val state: String,
    val verifier: String,
) {
    /** The page where the user approves the app. */
    fun authorizationUrl(): String {
        val challenge = MessageDigest.getInstance("SHA-256").digest(verifier.encodeToByteArray())
        return AUTHORIZE_URL + "?" +
            formEncode(
                "response_type" to "code",
                "client_id" to CLIENT_ID,
                "redirect_uri" to REDIRECT_URI,
                "state" to state,
                "code_challenge" to base64Url.encodeToString(challenge),
                "code_challenge_method" to "S256",
                "scope" to SCOPES,
            )
    }

    companion object {
        fun create(): PendingSignIn = PendingSignIn(state = randomString(), verifier = randomString())

        private fun randomString(): String = base64Url.encodeToString(ByteArray(32).also(SecureRandom()::nextBytes))
    }
}

sealed interface SignInAnswer {
    class Approved(
        val code: String,
    ) : SignInAnswer

    data object Denied : SignInAnswer

    data class Failed(
        val error: SyncError,
    ) : SignInAnswer
}

/**
 * Reads the address that the browser opened. Returns null if it doesn't belong to [pending], because
 * any app or web page can open such an address.
 */
internal fun parseSignInAnswer(
    uri: String,
    pending: PendingSignIn,
): SignInAnswer? {
    if (uri.substringBefore('?') != REDIRECT_URI) return null
    val parameters = queryParameters(uri)
    if (parameters["state"] != pending.state) return null

    val error = parameters["error"]
    val code = parameters["code"]
    return when {
        error == "access_denied" -> SignInAnswer.Denied
        error != null -> SignInAnswer.Failed(SyncError.Other(error))
        parameters["iss"] != ISSUER -> SignInAnswer.Failed(SyncError.Other("The answer isn't from Hardcover"))
        code.isNullOrEmpty() -> SignInAnswer.Failed(SyncError.Other("Hardcover sent an answer without a code"))
        else -> SignInAnswer.Approved(code)
    }
}

@Serializable
internal data class TokensDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
) {
    override fun toString() = "TokensDto"
}

/** Reads the tokens from an answer, or throws a [SyncException] that tells why the answer has none. */
internal fun parseTokens(
    status: Int,
    body: String,
    retryAfter: String?,
): TokensDto {
    if (status == HttpURLConnection.HTTP_OK) {
        return decodeOrNull<TokensDto>(body)
            ?: throw SyncException(SyncError.Other("Hardcover sent an answer that the app can't read"))
    }
    val reason = decodeOrNull<HttpErrorDto>(body)?.error
    throw SyncException(
        when {
            reason == "invalid_grant" -> SyncError.SignInExpired

            // Here 401 means that Hardcover doesn't know the app, so signing in again wouldn't help.
            status == HttpURLConnection.HTTP_UNAUTHORIZED -> SyncError.Other("HTTP 401: $reason")

            else -> httpError(status, body, retryAfter)
        },
    )
}

private fun queryParameters(uri: String): Map<String, String> =
    try {
        URI(uri)
            .rawQuery
            .orEmpty()
            .split('&')
            .associate { decode(it.substringBefore('=')) to decode(it.substringAfter('=', "")) }
    } catch (_: URISyntaxException) {
        emptyMap()
    } catch (_: IllegalArgumentException) {
        emptyMap()
    }

private fun decode(text: String): String = URLDecoder.decode(text, "UTF-8")

private fun formEncode(vararg parameters: Pair<String, String>): String =
    parameters.joinToString("&") { (name, value) -> name + "=" + URLEncoder.encode(value, "UTF-8") }

private val base64Url = Base64.getUrlEncoder().withoutPadding()

/** Identifies Bookline to Hardcover. An app on a device can't keep a secret, so this is public. */
private const val CLIENT_ID = "e2d31d2b-db0f-468c-9482-e17ce0ff9935"

/**
 * The debug build has its own address, so that the browser returns to the right app. The registration
 * at Hardcover must have both, and the manifest has the scheme.
 */
internal const val REDIRECT_URI = "${BuildConfig.APPLICATION_ID}:/oauth/callback"

private const val AUTHORIZE_URL = "https://hardcover.app/oauth2/authorize"
private const val ISSUER = "https://api.hardcover.app"

/** What the requests of [HardcoverApi] need. The registration at Hardcover must allow these. */
private const val SCOPES = "read:catalog read:library read:lists read:me:content write:library write:lists"
