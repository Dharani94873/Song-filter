package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.di.AppContainerImpl

/**
 * Custom Application class that initializes our DI container.
 */
class SongVaultApplication : Application() {
    
    // Instance of AppContainer used by other classes to obtain dependencies
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainerImpl(this)
    }
}
