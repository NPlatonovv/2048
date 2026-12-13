package com.example.game2048.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Instant
import java.util.UUID

class AuthResponseTest {
    private val id = UUID.randomUUID().toString()
    private fun response(token: String? = "test-token", expiry: String = Instant.now().plusSeconds(600).toString()) =
        AuthResponse(token, "Bearer", expiry, PlayerResponse(id, "Player", null))

    @Test fun mapsValidResponse() {
        val session = parseAuthResponse(response())
        assertEquals(UUID.fromString(id), session.playerId)
        assertEquals("Player", session.nickname)
        assertEquals("test-token", session.accessToken)
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsMissingToken() {
        parseAuthResponse(response(token = null))
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsExpiredToken() {
        parseAuthResponse(response(expiry = Instant.EPOCH.toString()))
    }

    @Test fun doesNotPrintToken() {
        assertFalse(response().toString().contains("test-token"))
        assertFalse(parseAuthResponse(response()).toString().contains("test-token"))
        assertFalse(GoogleLoginRequest("test-token").toString().contains("test-token"))
    }
}
