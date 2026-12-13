package com.example.game2048.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.time.Instant
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class EncryptedSessionStore(
    context: Context,
    private val file: File = File(context.noBackupFilesDir, "auth-session.bin"),
    private val alias: String = "game2048.auth.session.v1"
) : SessionStore {
    private val atomic = AtomicFile(file)
    private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun key(create: Boolean): SecretKey {
        val existing = keyStore().getKey(alias, null)
        if (existing is SecretKey) return existing
        check(create && existing == null) { "Session key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build())
        }.generateKey()
    }

    override fun save(session: AuthSession) {
        val json = JSONObject().put("token", session.accessToken)
            .put("expiresAt", session.expiresAt.toString())
            .put("playerId", session.playerId.toString()).put("nickname", session.nickname)
            .put("refreshToken", session.refreshToken)
            .put("refreshExpiresAt", session.refreshExpiresAt?.toString())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(true))
        cipher.updateAAD(byteArrayOf(1))
        check(cipher.iv.size == 12)
        val encrypted = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        val stream = atomic.startWrite()
        try {
            stream.write(byteArrayOf(1) + cipher.iv + encrypted)
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }

    override fun load(): AuthSession? {
        if (!file.exists() && !File(file.path + ".bak").exists()) return null
        val bytes = atomic.openRead().use { it.readNBytesCompat(32769) }
        require(bytes.size in 29..32768 && bytes[0] == 1.toByte())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, bytes.copyOfRange(1, 13)))
        cipher.updateAAD(byteArrayOf(1))
        val json = JSONObject(String(cipher.doFinal(bytes.copyOfRange(13, bytes.size)), Charsets.UTF_8))
        val token = json.getString("token")
        val nickname = json.getString("nickname")
        require(token.isNotBlank() && token.length <= 4096 && nickname.isNotBlank() && nickname.length <= 50)
        val refresh = if (json.has("refreshToken") && !json.isNull("refreshToken")) json.getString("refreshToken") else null
        val refreshExpiry = if (json.has("refreshExpiresAt") && !json.isNull("refreshExpiresAt")) Instant.parse(json.getString("refreshExpiresAt")) else null
        require((refresh == null) == (refreshExpiry == null))
        require(refresh == null || refresh.matches(Regex("[A-Za-z0-9_-]{43}")))
        return AuthSession(token, Instant.parse(json.getString("expiresAt")), UUID.fromString(json.getString("playerId")), nickname, refresh, refreshExpiry)
    }

    override fun clear() {
        try { keyStore().deleteEntry(alias) } finally { atomic.delete() }
        check(!file.exists() && !File(file.path + ".bak").exists()) { "Session file could not be deleted" }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (output.size() < limit) {
            val count = read(buffer, 0, minOf(buffer.size, limit - output.size()))
            if (count < 0) break
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}
