package com.example.game2048.data.auth

internal interface SessionStore {
    fun load(): AuthSession?
    fun save(session: AuthSession)
    fun clear()
}
