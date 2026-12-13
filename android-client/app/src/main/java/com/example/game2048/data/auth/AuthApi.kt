package com.example.game2048.data.auth

import retrofit2.http.Body
import retrofit2.http.POST

internal class GoogleLoginRequest(val idToken: String) {
    override fun toString() = "GoogleLoginRequest(REDACTED)"
}

internal class AuthResponse(
    val accessToken: String?,
    val tokenType: String?,
    val expiresAt: String?,
    val player: PlayerResponse?
) {
    override fun toString() = "AuthResponse(REDACTED)"
}

internal class PlayerResponse(val id: String?, val nickname: String?, val createdAt: String?)

internal interface AuthApi {
    @POST("api/v1/auth/google")
    suspend fun login(@Body request: GoogleLoginRequest): AuthResponse
}
