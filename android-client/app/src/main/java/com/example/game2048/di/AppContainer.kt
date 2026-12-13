package com.example.game2048.di

import android.content.Context
import com.example.game2048.data.auth.ProfileRepository
import com.example.game2048.data.online.OnlineRepository
import com.example.game2048.data.auth.AuthRepository
import com.example.game2048.data.auth.EncryptedSessionStore
import com.example.game2048.data.auth.SessionManager
import com.example.game2048.data.board.RoomBoardRepository
import com.example.game2048.data.game.GameSaveCoordinator
import com.example.game2048.data.game.RoomLocalRecordRepository
import com.example.game2048.data.game.RoomSavedGameRepository
import com.example.game2048.data.local.GameDatabase
import com.example.game2048.data.settings.DataStoreSettingsRepository
import com.example.game2048.data.settings.settingsDataStore
import com.example.game2048.domain.board.BoardRepository
import com.example.game2048.domain.game.LocalRecordRepository
import com.example.game2048.domain.game.SavedGameRepository
import com.example.game2048.domain.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(
    context: Context
) {

    private val applicationContext =
        context.applicationContext

    private val applicationScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default
    )

    private val authRepository by lazy { AuthRepository.create() }

    val sessionManager: SessionManager by lazy {
        SessionManager(EncryptedSessionStore(applicationContext), applicationScope,
            refresh = { authRepository.refresh(it) })
    }

    val authenticatedHttpClient by lazy {
        AuthRepository.authenticatedClient(sessionManager)
    }

    val profileRepository: ProfileRepository by lazy {
        ProfileRepository.create(authenticatedHttpClient)
    }

    val onlineRepository: OnlineRepository by lazy {
        OnlineRepository.create(database, sessionManager) { authenticatedHttpClient }
    }

    val database: GameDatabase by lazy {
        GameDatabase.getInstance(
            applicationContext
        )
    }

    val boardRepository: BoardRepository by lazy {
        RoomBoardRepository(
            database = database
        )
    }

    val savedGameRepository: SavedGameRepository by lazy {
        RoomSavedGameRepository(
            dao = database.savedGameDao()
        )
    }

    val localRecordRepository: LocalRecordRepository by lazy {
        RoomLocalRecordRepository(
            dao = database.localRecordDao()
        )
    }

    val gameSaveCoordinator: GameSaveCoordinator by lazy {
        GameSaveCoordinator(
            repository = savedGameRepository,
            scope = applicationScope,
            recordRepository = localRecordRepository
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(
            dataStore =
                applicationContext.settingsDataStore
        )
    }
}