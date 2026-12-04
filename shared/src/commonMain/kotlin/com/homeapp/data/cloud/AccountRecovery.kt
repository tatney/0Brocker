package com.homeapp.data.cloud

import io.ktor.http.HttpMethod
import io.ktor.http.Url
import kotlinx.serialization.json.JsonObject

/** Recovery sessions are short-lived and never replace the app's signed-in session. */
internal class AccountRecovery(
    private val request: suspend (String, HttpMethod, JsonObject, String?) -> JsonObject,
) {
    suspend fun send(email: String, confirmation: Boolean) {
        require(email.contains('@') && email.length <= 254) { "Enter a valid email address" }
        request(if (confirmation) "resend" else "recover", HttpMethod.Post,
            if (confirmation) json("type" to "signup", "email" to email.trim()) else json("email" to email.trim()), null)
    }

    suspend fun confirm(email: String, code: String) {
        verify(email, code, "signup")
    }

    suspend fun reset(email: String, code: String, password: String) {
        require(password.length >= 8) { "Use at least 8 characters for your new password" }
        val session = verify(email, code, "recovery")
        val access = session.string("access_token")
        require(access.isNotBlank()) { "Request a new recovery code and try again" }
        try {
            request("user", HttpMethod.Put, json("password" to password), access)
        } finally {
            // Revoke this temporary recovery session without affecting other devices.
            runCatching { request("logout?scope=local", HttpMethod.Post, json(), access) }
        }
    }

    private suspend fun verify(email: String, code: String, type: String): JsonObject {
        return request("verify", HttpMethod.Post, recoveryVerificationPayload(email,code,type,CloudRuntime.url), null)
    }
}

/** Consume the hash directly, without following a redirect or accepting bearer tokens from a URL. */
internal fun recoveryVerificationPayload(email: String, proof: String, type: String, baseUrl: String): JsonObject {
    require(type in listOf("signup","recovery") && email.contains('@')) { "Enter a valid email address" }
    val value=proof.trim()
    if(value.length in 6..10 && value.all {it in '0'..'9'}) return json("email" to email.trim(),"token" to value,"type" to type)
    val link=runCatching {Url(value)}.getOrNull()
    val base=runCatching {Url(baseUrl)}.getOrNull()
    require(link!=null && base!=null && link.protocol.name=="https" && link.host==base.host && link.port==base.port && link.encodedPath=="/auth/v1/verify" && link.parameters["type"]==type) { "Paste the original verification link from this app's email, or enter its code" }
    val hash=link.parameters["token"] ?: link.parameters["token_hash"] ?: ""
    require(hash.matches(Regex("[A-Za-z0-9_-]{20,512}"))) { "The verification link is incomplete. Request a new email." }
    return json("token_hash" to hash,"type" to type)
}
