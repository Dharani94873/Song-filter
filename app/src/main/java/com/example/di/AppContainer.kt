package com.example.di

import android.content.Context
import com.example.data.local.SongDatabase
import com.example.data.repository.SongRepository
import com.example.data.service.GeminiService

/**
 * AppContainer defines the dependencies that are required by the application.
 * It acts as a lightweight, compile-safe dependency injection container.
 */
interface AppContainer {
    val songRepository: SongRepository
    val geminiService: GeminiService
}

/**
 * Implementation of [AppContainer] providing dependencies.
 */
class AppContainerImpl(private val context: Context) : AppContainer {

    private val database: SongDatabase by lazy {
        SongDatabase.getDatabase(context)
    }

    override val songRepository: SongRepository by lazy {
        SongRepository(database.songDao())
    }

    override val geminiService: GeminiService by lazy {
        GeminiService()
    }
}
