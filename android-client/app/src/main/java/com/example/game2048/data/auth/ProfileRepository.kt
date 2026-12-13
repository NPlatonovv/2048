package com.example.game2048.data.auth

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Tag
import java.util.UUID

internal class NicknameRequest(val nickname: String)

internal interface ProfileApi {
    @GET("api/v1/players/me")
    suspend fun profile(@Tag player: UUID): PlayerResponse

    @PATCH("api/v1/players/me/nickname")
    suspend fun changeNickname(@Body request: NicknameRequest, @Tag player: UUID): PlayerResponse
}

class ProfileRepository internal constructor(private val api: ProfileApi) {
    suspend fun profile(expected: UUID): String = validatedNickname(api.profile(expected), expected)

    suspend fun changeNickname(expected: UUID, nickname: String): String =
        validatedNickname(api.changeNickname(NicknameRequest(normalizeNickname(nickname)), expected), expected)

    companion object {
        internal fun create(client: OkHttpClient): ProfileRepository = ProfileRepository(
            Retrofit.Builder().baseUrl(AuthRepository.validatedBaseUrl()).client(client)
                .addConverterFactory(GsonConverterFactory.create()).build().create(ProfileApi::class.java)
        )
    }
}

internal fun normalizeNickname(value: String): String {
    val nickname = value.trim()
    require(nickname.isNotEmpty() && nickname.length <= 50 && nickname.none { it.isISOControl() })
    return nickname
}

internal fun validatedNickname(response: PlayerResponse, expected: UUID): String {
    require(UUID.fromString(requireNotNull(response.id)) == expected)
    return normalizeNickname(requireNotNull(response.nickname))
}
