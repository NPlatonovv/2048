package com.example.game2048.data.online

import com.google.gson.Gson
import com.example.game2048.data.auth.AuthApi
import com.example.game2048.data.auth.GoogleLoginRequest
import com.example.game2048.data.auth.ProfileApi
import com.example.game2048.data.auth.NicknameRequest
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class OnlineApiContractTest {
    private data class Captured(val method: String, val path: String, val query: String?, val body: String, val tag: UUID?)

    @Test fun retrofitUsesExpectedPathsBodiesAndAccountTags() = runBlocking {
        val player = UUID.fromString("550e8400-e29b-41d4-a716-446655440001")
        val id = "550e8400-e29b-41d4-a716-446655440000"
        val requests = LinkedBlockingQueue<Captured>()
        val tags = LinkedBlockingQueue<UUID>()
        val guest = UUID(0, 0)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            val method = exchange.requestMethod
            val body = exchange.requestBody.bufferedReader().use { it.readText() }
            requests.add(Captured(method, path, exchange.requestURI.query, body, tags.poll(5, TimeUnit.SECONDS)))
            val response = when {
                path == "/api/v1/auth/challenge" -> """{"nonce":"${"A".repeat(43)}"}"""
                path == "/api/v1/auth/google" -> """{"tokenType":"Bearer"}"""
                path.endsWith("/leaderboard") -> """{"boardId":"$id","topEntries":[],"totalPlayers":0}"""
                path.endsWith("/standard") || path.endsWith("/my") -> "[]"
                path == "/api/v1/boards" && method == "GET" -> """{"items":[],"page":2,"size":20,"totalElements":0,"totalPages":0}"""
                else -> """{"id":"$id"}"""
            }.toByteArray()
            exchange.responseHeaders.set("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
            exchange.close()
        }
        server.start()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            tags.add(chain.request().tag(UUID::class.java) ?: guest)
            chain.proceed(chain.request())
        }.build()
        try {
            val retrofit = Retrofit.Builder().baseUrl("http://127.0.0.1:${server.address.port}/")
                .client(client).addConverterFactory(GsonConverterFactory.create()).build()
            val api = retrofit.create(OnlineApi::class.java)
            fun next(method: String, path: String, owner: UUID = guest): Captured {
                val request = requireNotNull(requests.poll(5, TimeUnit.SECONDS))
                assertEquals(method, request.method)
                assertEquals(path, request.path)
                assertEquals(owner, request.tag)
                return request
            }
            api.standard(); next("GET", "/api/v1/boards/standard")
            api.mine(player); next("GET", "/api/v1/boards/my", player)
            api.browse("hex board", 2, 20)
            val browse = next("GET", "/api/v1/boards")
            assertEquals("search=hex board&page=2&size=20", browse.query)
            api.board(id); next("GET", "/api/v1/boards/$id")
            val request = PublishBoardDto(id, "Hex", "HEXAGONAL", listOf(CellDto(1, -1)))
            api.publish(request, player)
            assertEquals(request, Gson().fromJson(next("POST", "/api/v1/boards", player).body, PublishBoardDto::class.java))
            api.hide(id, player); next("POST", "/api/v1/boards/$id/hide", player)
            api.republish(id, player); next("POST", "/api/v1/boards/$id/publish", player)
            api.leaderboard(id); next("GET", "/api/v1/boards/$id/leaderboard")
            api.leaderboard(id, player); next("GET", "/api/v1/boards/$id/leaderboard", player)
            val score = ScoreDto(4096, ScoreProofDto(1, "-9223372036854775808", "ULRX"))
            api.submit(id, score, player)
            assertEquals(score, Gson().fromJson(next("POST", "/api/v1/boards/$id/leaderboard", player).body, ScoreDto::class.java))
            val auth = retrofit.create(AuthApi::class.java)
            val nonce = auth.challenge().nonce!!
            assertEquals("A".repeat(43), nonce)
            next("POST", "/api/v1/auth/challenge")
            auth.login(GoogleLoginRequest("fake.id.token", nonce))
            val login = Gson().fromJson(next("POST", "/api/v1/auth/google").body, GoogleLoginRequest::class.java)
            assertEquals("fake.id.token", login.idToken)
            assertEquals(nonce, login.nonce)
            val profile = retrofit.create(ProfileApi::class.java)
            profile.profile(player); next("GET", "/api/v1/players/me", player)
            profile.changeNickname(NicknameRequest("New name"), player)
            assertEquals("New name", Gson().fromJson(next("PATCH", "/api/v1/players/me/nickname", player).body, NicknameRequest::class.java).nickname)
        } finally {
            server.stop(0)
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }
}
