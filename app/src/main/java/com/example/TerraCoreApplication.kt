package com.example

import android.app.Application
import com.example.data.PreferencesRepository
import com.example.data.TerraCoreDatabase
import com.example.data.TerraCoreRepository
import com.example.transport.TelemetryTransportManager

class AppContainer(application: Application) {
    val database: TerraCoreDatabase = TerraCoreDatabase.getInstance(application)
    val repository: TerraCoreRepository = TerraCoreRepository(
        vehicleDao = database.vehicleProfileDao(),
        sessionDao = database.telemetrySessionDao(),
        sampleDao = database.telemetrySampleDao(),
    )
    val preferencesRepository: PreferencesRepository = PreferencesRepository(application)
    val transportManager: TelemetryTransportManager = TelemetryTransportManager(application)
}

class TerraCoreApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
