package com.example.data

import com.example.domain.TelemetrySample
import com.example.domain.TelemetrySession
import com.example.domain.VehicleProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TerraCoreRepository(
    private val vehicleDao: VehicleProfileDao,
    private val sessionDao: TelemetrySessionDao,
    private val sampleDao: TelemetrySampleDao,
) {
    val vehicles: Flow<List<VehicleProfile>> = vehicleDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val sessions: Flow<List<TelemetrySession>> = sessionDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureDefaultProfiles() {
        if (vehicleDao.count() == 0) {
            vehicleDao.insertAll(TerraCoreDatabase.defaultProfiles())
        }
    }

    suspend fun seedMissingTestProfiles(): Int {
        val existingTypes = vehicleDao.getAll().map { it.chassisType }.toSet()
        val missing = TerraCoreDatabase.defaultProfiles().filter { it.chassisType !in existingTypes }
        if (missing.isNotEmpty()) {
            vehicleDao.insertAll(missing)
        }
        return missing.size
    }

    suspend fun saveVehicle(profile: VehicleProfile): Long {
        val entity = VehicleProfileEntity.fromDomain(profile)
        return if (profile.id == 0L) {
            vehicleDao.insert(entity)
        } else {
            vehicleDao.update(entity)
            profile.id
        }
    }

    suspend fun deleteVehicle(id: Long) {
        vehicleDao.deleteById(id)
    }

    fun observeSession(id: Long): Flow<TelemetrySession?> =
        sessionDao.observeById(id).map { it?.toDomain() }

    fun observeSamples(sessionId: Long): Flow<List<TelemetrySample>> =
        sampleDao.observeBySession(sessionId).map { list -> list.map { it.toDomain() } }

    suspend fun getSamples(sessionId: Long): List<TelemetrySample> =
        sampleDao.getBySession(sessionId).map { it.toDomain() }

    suspend fun createSession(session: TelemetrySession): Long =
        sessionDao.insert(TelemetrySessionEntity.fromDomain(session))

    suspend fun updateSession(session: TelemetrySession) {
        sessionDao.update(TelemetrySessionEntity.fromDomain(session))
    }

    suspend fun updateSessionNotes(sessionId: Long, notes: String) {
        sessionDao.updateNotes(sessionId, notes)
    }

    suspend fun deleteSession(sessionId: Long) {
        sessionDao.deleteById(sessionId)
    }

    suspend fun saveSamples(samples: List<TelemetrySample>) {
        if (samples.isEmpty()) return
        sampleDao.insertAll(samples.map { TelemetrySampleEntity.fromDomain(it) })
    }
}
