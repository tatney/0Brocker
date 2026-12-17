package com.homeapp.features.auth

import com.homeapp.data.cloud.AccountRecovery
import com.homeapp.data.cloud.json
import com.homeapp.data.cloud.string
import com.homeapp.data.cloud.recoveryVerificationPayload
import io.ktor.http.HttpMethod
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class AccountRecoveryTest {
    @Test fun linksAreBoundToProjectAndPurposeWithoutFollowingRedirects() {
        val base="https://test-project.supabase.co"
        val hash="a".repeat(64)
        val link="$base/auth/v1/verify?token=$hash&type=recovery&redirect_to=https%3A%2F%2Fexample.test"
        val payload=recoveryVerificationPayload("qa@example.test",link,"recovery",base)
        assertEquals(hash,payload.string("token_hash"));assertEquals("recovery",payload.string("type"))
        assertFailsWith<IllegalArgumentException>{recoveryVerificationPayload("qa@example.test",link.replace("test-project.supabase.co","evil.example"),"recovery",base)}
        assertFailsWith<IllegalArgumentException>{recoveryVerificationPayload("qa@example.test",link,"signup",base)}
        assertFailsWith<IllegalArgumentException>{recoveryVerificationPayload("qa@example.test",link.replace("https://test-project","http://test-project"),"recovery",base)}
        assertFailsWith<IllegalArgumentException>{recoveryVerificationPayload("qa@example.test","$base/#access_token=untrusted&type=recovery","recovery",base)}
    }
    @Test fun resetUsesVerifiedTemporaryTokenAndRevokesIt() = runBlocking<Unit> {
        val calls=mutableListOf<Pair<String,String?>>()
        val recovery=AccountRecovery {path,method,body,bearer->
            calls+=path to bearer
            when(path) {
                "verify"->{assertEquals("recovery",body.string("type"));assertNull(bearer);json("access_token" to "temporary-only")}
                "user"->{assertEquals(HttpMethod.Put,method);assertEquals("new-password",body.string("password"));json()}
                else->json()
            }
        }
        recovery.reset("qa@example.test","123456","new-password")
        assertEquals(listOf("verify" to null,"user" to "temporary-only","logout?scope=local" to "temporary-only"),calls)
    }
    @Test fun invalidCodeCannotUpdatePassword() = runBlocking<Unit> {
        val calls=mutableListOf<String>()
        val recovery=AccountRecovery {path,_,_,_->calls+=path;error("Expired code")}
        assertFailsWith<IllegalStateException>{recovery.reset("qa@example.test","123456","new-password")}
        assertEquals(listOf("verify"),calls)
        assertFailsWith<IllegalArgumentException>{recovery.reset("qa@example.test","123","new-password")}
    }
    @Test fun confirmationDoesNotAdoptSessionOrUpdatePassword() = runBlocking<Unit> {
        val calls=mutableListOf<String>()
        val recovery=AccountRecovery {path,_,body,bearer->calls+=path;assertNull(bearer);assertEquals("signup",body.string("type"));json("access_token" to "unused")}
        recovery.confirm("qa@example.test","123456")
        assertEquals(listOf("verify"),calls)
    }
}
