package com.example.game2048.data.auth

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class EncryptedSessionStoreTest {
    @Test fun encryptedRoundTripAndTampering() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID().toString()
        val file = File(context.noBackupFilesDir, "test-session-$id.bin")
        val alias = "game2048.test.$id"
        val store = EncryptedSessionStore(context, file, alias)
        try {
            val session = AuthSession("unique-secret-test-token", Instant.now().plusSeconds(600), UUID.randomUUID(), "Player", "r".repeat(43), Instant.now().plusSeconds(86400))
            store.save(session)
            assertFalse(String(file.readBytes(), Charsets.ISO_8859_1).contains(session.accessToken))
            val restored = EncryptedSessionStore(context, file, alias).load()!!
            assertEquals(session.accessToken, restored.accessToken)
            assertEquals(session.playerId, restored.playerId)
            assertEquals(session.expiresAt, restored.expiresAt)
            assertEquals(session.nickname, restored.nickname)
            assertEquals(session.refreshToken, restored.refreshToken)
            assertEquals(session.refreshExpiresAt, restored.refreshExpiresAt)
            assertFalse(String(file.readBytes(), Charsets.ISO_8859_1).contains(session.refreshToken!!))
            val bytes = file.readBytes()
            bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
            file.writeBytes(bytes)
            try { store.load(); fail("Tampering accepted") } catch (_: java.security.GeneralSecurityException) { }
        } finally { store.clear() }
        assertNull(store.load())
    }
}
