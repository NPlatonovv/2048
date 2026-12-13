package com.example.game2048.data.auth

import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class ProfileRepositoryTest {
    @Test fun trimsNicknameAndAcceptsBoundary() {
        assertEquals("Player", normalizeNickname("  Player  "))
        assertEquals("x".repeat(50), normalizeNickname("x".repeat(50)))
    }

    @Test fun rejectsInvalidNickname() {
        for (value in listOf("", "   ", "x".repeat(51), "a\nb")) {
            assertTrue(runCatching { normalizeNickname(value) }.isFailure)
        }
    }

    @Test fun rejectsProfileForAnotherPlayer() {
        val id = UUID.randomUUID()
        val response = PlayerResponse(id.toString(), "Player", null)
        assertEquals("Player", validatedNickname(response, id))
        assertTrue(runCatching { validatedNickname(response, UUID.randomUUID()) }.isFailure)
    }
}
