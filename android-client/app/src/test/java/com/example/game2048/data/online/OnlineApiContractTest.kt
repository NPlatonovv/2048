package com.example.game2048.data.online

import com.google.gson.Gson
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
            val api = Retrofit.Builder().baseUrl("http://127.0.0.1:${server.address.port}/")
                .client(client).addConverterFactory(GsonConverterFactory.create()).build().create(OnlineApi::class.java)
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
            api.submit(id, ScoreDto(4096), player)
            assertEquals(4096L, Gson().fromJson(next("POST", "/api/v1/boards/$id/leaderboard", player).body, ScoreDto::class.java).score)
        } finally {
            server.stop(0)
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }
}
