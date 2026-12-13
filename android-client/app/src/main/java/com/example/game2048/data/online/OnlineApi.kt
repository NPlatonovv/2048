package com.example.game2048.data.online

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag
import java.util.UUID

internal interface OnlineApi {
    @GET("api/v1/boards/standard")
    suspend fun standard(): List<BoardDto>

    @GET("api/v1/boards/my")
    suspend fun mine(@Tag player: UUID): List<BoardDto>

    @GET("api/v1/boards")
    suspend fun browse(@Query("search") search: String, @Query("page") page: Int,
                       @Query("size") size: Int): BoardPageDto

    @GET("api/v1/boards/{id}")
    suspend fun board(@Path("id") id: String, @Tag player: UUID? = null): BoardDto

    @POST("api/v1/boards")
    suspend fun publish(@Body body: PublishBoardDto, @Tag player: UUID): BoardDto

    @POST("api/v1/boards/{id}/hide")
    suspend fun hide(@Path("id") id: String, @Tag player: UUID): BoardDto

    @POST("api/v1/boards/{id}/publish")
    suspend fun republish(@Path("id") id: String, @Tag player: UUID): BoardDto

    @GET("api/v1/boards/{id}/leaderboard")
    suspend fun leaderboard(@Path("id") id: String, @Tag player: UUID? = null): LeaderboardDto

    @POST("api/v1/boards/{id}/leaderboard")
    suspend fun submit(@Path("id") id: String, @Body body: ScoreDto,
                       @Tag player: UUID): LeaderboardDto
}

internal data class CellDto(val x: Int?, val y: Int?)
internal data class BoardDto(
    val id: String?, val name: String?, val gridType: String?, val boardType: String?,
    val status: String?, val ownerId: String?, val ownerNickname: String?,
    val cellCount: Int?, val cells: List<CellDto?>?
)
internal data class BoardPageDto(
    val items: List<BoardDto?>?, val page: Int?, val size: Int?,
    val totalElements: Long?, val totalPages: Int?
)
internal data class PublishBoardDto(val id: String, val name: String,
                                    val gridType: String, val cells: List<CellDto>)
internal data class ScoreProofDto(val version: Int, val seed: String, val actions: String)
internal data class ScoreDto(val score: Long, val proof: ScoreProofDto? = null)
internal data class LeaderboardEntryDto(val position: Long?, val playerId: String?,
                                        val nickname: String?, val bestScore: Long?,
                                        val achievedAt: String?)
internal data class LeaderboardDto(val boardId: String?, val topEntries: List<LeaderboardEntryDto?>?,
                                   val currentPlayerEntry: LeaderboardEntryDto?, val totalPlayers: Long?)
