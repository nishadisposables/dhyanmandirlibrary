package com.dhyanmandir.library.sync

import android.util.Base64
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Implements the Google OAuth2 "JWT bearer" flow for a service account, using only
 * okhttp + java.security (no heavyweight Google client library).
 *
 * Flow:
 *  1. Build a signed RS256 JWT (issuer + subject = client_email, audience = token endpoint).
 *  2. Exchange it at the token endpoint for a short-lived access token.
 *  3. Cache the token until shortly before it expires.
 */
class SheetsAuth(
    private val clientEmailProvider: () -> String?,
    private val privateKeyProvider: () -> String?,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var expiryMillis: Long = 0L

    /** Returns a valid OAuth2 access token, refreshing if needed. */
    @Synchronized
    fun getAccessToken(): String {
        val now = System.currentTimeMillis()
        cachedToken?.let { token ->
            if (now < expiryMillis - 60_000) return token
        }
        val email = clientEmailProvider() ?: error("Service account email not configured")
        val pemKey = privateKeyProvider() ?: error("Service account private key not configured")

        val jwt = buildSignedJwt(email, pemKey)
        val token = exchangeForToken(jwt)
        cachedToken = token
        // Default service-account tokens last 3600s; cache for a little less.
        expiryMillis = now + 3500_000L
        return token
    }

    private fun buildSignedJwt(email: String, pemKey: String): String {
        val nowSec = System.currentTimeMillis() / 1000
        val header = JSONObject()
            .put("alg", "RS256")
            .put("typ", "JWT")
        val claims = JSONObject()
            .put("iss", email)
            .put("scope", SHEETS_SCOPE)
            .put("aud", TOKEN_ENDPOINT)
            .put("iat", nowSec)
            .put("exp", nowSec + 3600)

        val signingInput = base64Url(header.toString().toByteArray()) + "." +
                base64Url(claims.toString().toByteArray())

        val signature = sign(signingInput.toByteArray(), pemKey)
        return signingInput + "." + base64Url(signature)
    }

    private fun sign(data: ByteArray, pemKey: String): ByteArray {
        val privateKey = decodePrivateKey(pemKey)
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(privateKey)
        signature.update(data)
        return signature.sign()
    }

    private fun decodePrivateKey(pem: String): PrivateKey {
        // Strip PEM armour and newlines; the body is base64 (PKCS#8).
        val cleaned = pem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")
        val decoded = Base64.decode(cleaned, Base64.DEFAULT)
        val spec = PKCS8EncodedKeySpec(decoded)
        return KeyFactory.getInstance("RSA").generatePrivate(spec)
    }

    private fun exchangeForToken(jwt: String): String {
        val body = FormBody.Builder()
            .add("grant_type", GRANT_TYPE)
            .add("assertion", jwt)
            .build()
        val request = Request.Builder().url(TOKEN_ENDPOINT).post(body).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Token request failed: HTTP ${response.code}")
            }
            val payload = JSONObject(response.body?.string() ?: error("Empty token response"))
            return payload.getString("access_token")
        }
    }

    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private companion object {
        const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
        const val SHEETS_SCOPE = "https://www.googleapis.com/auth/spreadsheets"
        const val GRANT_TYPE = "urn:ietf:params:oauth:grant-type:jwt-bearer"
    }
}
