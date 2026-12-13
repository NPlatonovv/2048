package com.example.game2048.data.auth

import com.example.game2048.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.URI
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

class AuthSession(
    val accessToken: String,
    val expiresAt: Instant,
    val playerId: UUID,
    val nickname: String,
    val refreshToken: String? = null,
    val refreshExpiresAt: Instant? = null
) {
    override fun toString() = "AuthSession(REDACTED)"
}

class AuthRepository internal constructor(private val api: AuthApi) {
    suspend fun challenge(): String = requireNotNull(api.challenge().nonce).also {
        require(it.matches(Regex("[A-Za-z0-9_-]{43}")))
    }

    suspend fun login(idToken: String, nonce: String): AuthSession =
        parseAuthResponse(api.login(GoogleLoginRequest(idToken, nonce)))

    suspend fun refresh(token: String): AuthSession = parseAuthResponse(api.refresh(RefreshTokenRequest(token)))

    suspend fun logout(token: String) {
        val response = api.logout(RefreshTokenRequest(token))
        if (!response.isSuccessful) throw retrofit2.HttpException(response)
    }

    companion object {
        fun create(): AuthRepository {
            val url = validatedBaseUrl()
            val http = httpBuilder().retryOnConnectionFailure(false).build()
            val api = Retrofit.Builder()
                .baseUrl(url)
                .client(http)
                .addConverterFactory(GsonConverterFactory.create())
                .build().create(AuthApi::class.java)
            return AuthRepository(api)
        }

        internal fun authenticatedClient(sessions: SessionManager): OkHttpClient = httpBuilder()
            .addInterceptor(SessionAuthorizationInterceptor(validatedBaseUrl().toHttpUrl(), sessions))
            .build()

        internal fun validatedBaseUrl(): String {
            val url = BuildConfig.API_BASE_URL
            val uri = URI(url)
            require(uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null)
            require(uri.scheme == "https" || (BuildConfig.DEBUG && uri.scheme == "http"))
            return url.trimEnd('/') + "/"
        }

        private fun httpBuilder() = OkHttpClient.Builder()
                .retryOnConnectionFailure(false)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
    }
}

internal fun parseAuthResponse(response: AuthResponse): AuthSession {
    val token = requireNotNull(response.accessToken)
    require(token.isNotBlank() && token.length <= 4096 && response.tokenType == "Bearer")
    val expiry = Instant.parse(requireNotNull(response.expiresAt))
    require(expiry.isAfter(Instant.now()))
    val player = requireNotNull(response.player)
    val id = UUID.fromString(requireNotNull(player.id))
    val nickname = requireNotNull(player.nickname)
    require(nickname.isNotBlank())
    val refresh = requireNotNull(response.refreshToken)
    require(refresh.matches(Regex("[A-Za-z0-9_-]{43}")))
    val refreshExpiry = Instant.parse(requireNotNull(response.refreshExpiresAt))
    require(refreshExpiry.isAfter(Instant.now()))
    return AuthSession(token, expiry, id, nickname, refresh, refreshExpiry)
}
