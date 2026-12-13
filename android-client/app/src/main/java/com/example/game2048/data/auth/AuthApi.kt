package com.example.game2048.data.auth

import retrofit2.http.Body
import retrofit2.http.POST

internal class GoogleLoginRequest(val idToken: String, val nonce: String? = null) {
    override fun toString() = "GoogleLoginRequest(REDACTED)"
}

internal class RefreshTokenRequest(val refreshToken: String) {
    override fun toString() = "RefreshTokenRequest(REDACTED)"
}

internal class AuthResponse(
    val accessToken: String?,
    val tokenType: String?,
    val expiresAt: String?,
    val player: PlayerResponse?,
    val refreshToken: String? = null,
    val refreshExpiresAt: String? = null
) {
    override fun toString() = "AuthResponse(REDACTED)"
}

internal class PlayerResponse(val id: String?, val nickname: String?, val createdAt: String?)

internal class LoginChallenge(val nonce: String?)

internal interface AuthApi {
    @POST("api/v1/auth/challenge")
    suspend fun challenge(): LoginChallenge

    @POST("api/v1/auth/google")
    suspend fun login(@Body request: GoogleLoginRequest): AuthResponse

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): AuthResponse

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body request: RefreshTokenRequest): retrofit2.Response<Void>
}
