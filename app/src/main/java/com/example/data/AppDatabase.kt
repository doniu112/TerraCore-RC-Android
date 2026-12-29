package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.ChannelConfig
import com.example.domain.ChassisPreset
import com.example.domain.ChassisType
import com.example.domain.GamepadConfig
import com.example.domain.GearboxMode
import com.example.domain.SmartPadConfig
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetrySample
import com.example.domain.TelemetrySensor
import com.example.domain.TelemetrySession
import com.example.domain.TransportProtocol
import com.example.domain.VehicleProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity(tableName = "vehicle_profiles")
data class VehicleProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val chassisType: String,
    val protocolId: String,
    val endpoint: String,
    val port: Int,
    val cellCount: Int,
    val batteryCapacityMah: Int = 5000,
    val lowVoltAlert: Float,
    val criticalVoltAlert: Float,
    val maxMotorTempC: Float,
    val throttleLimitPct: Int,
    val steeringTrim: Float,
    val gearboxMode: String = GearboxMode.AUTO.id,
    val enabledSensorsCsv: String = "",
    val channelsJson: String = "",
    val gamepadConfigJson: String = "",
    val smartPadConfigJson: String = "",
    val customImagePath: String = "",
    val createdAtMs: Long,
) {
    fun toDomain(): VehicleProfile {
        val chassis = ChassisType.fromId(chassisType)
        return VehicleProfile(
            id = id,
            name = name,
            chassisType = chassis,
            protocol = TransportProtocol.fromId(protocolId),
            endpoint = endpoint,
            port = port,
            cellCount = cellCount,
            batteryCapacityMah = batteryCapacityMah.coerceIn(500, 25000),
            lowVoltAlert = lowVoltAlert,
            criticalVoltAlert = criticalVoltAlert,
            maxMotorTempC = maxMotorTempC,
            throttleLimitPct = throttleLimitPct,
            steeringTrim = steeringTrim,
            gearboxMode = GearboxMode.fromId(gearboxMode),
            enabledSensors = TelemetryCodec.deserializeSensors(enabledSensorsCsv, chassis),
            channels = TelemetryCodec.deserializeChannels(channelsJson),
            gamepadConfig = TelemetryCodec.deserializeGamepadConfig(gamepadConfigJson),
            smartPadConfig = TelemetryCodec.deserializeSmartPadConfig(smartPadConfigJson, chassis),
            customImagePath = customImagePath,
            createdAtMs = createdAtMs,
        )
    }

    companion object {
        fun fromDomain(v: VehicleProfile) = VehicleProfileEntity(
            id = v.id,
            name = v.name,
            chassisType = v.chassisType.id,
            protocolId = v.protocol.id,
            endpoint = v.endpoint,
            port = v.port,
            cellCount = v.cellCount,
            batteryCapacityMah = v.batteryCapacityMah.coerceIn(500, 25000),
            lowVoltAlert = v.lowVoltAlert,
            criticalVoltAlert = v.criticalVoltAlert,
            maxMotorTempC = v.maxMotorTempC,
            throttleLimitPct = v.throttleLimitPct,
            steeringTrim = v.steeringTrim,
            gearboxMode = v.gearboxMode.id,
            enabledSensorsCsv = TelemetryCodec.serializeSensors(v.enabledSensors),
            channelsJson = TelemetryCodec.serializeChannels(v.channels),
            gamepadConfigJson = TelemetryCodec.serializeGamepadConfig(v.gamepadConfig),
            smartPadConfigJson = TelemetryCodec.serializeSmartPadConfig(v.smartPadConfig),
            customImagePath = v.customImagePath,
            createdAtMs = v.createdAtMs,
        )
    }
}

@Entity(tableName = "telemetry_sessions")
data class TelemetrySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val vehicleName: String,
    val protocolId: String,
    val isBenchTest: Boolean,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long,
    val sampleCount: Int,
    val peakSpeedKmh: Float,
    val minVoltageV: Float,
    val peakMotorTempC: Float,
    val minRssiDbm: Int,
    val notes: String,
) {
    fun toDomain() = TelemetrySession(
        id = id,
        vehicleId = vehicleId,
        vehicleName = vehicleName,
        protocolId = protocolId,
        isBenchTest = isBenchTest,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        durationMs = durationMs,
        sampleCount = sampleCount,
        peakSpeedKmh = peakSpeedKmh,
        minVoltageV = minVoltageV,
        peakMotorTempC = peakMotorTempC,
        minRssiDbm = minRssiDbm,
        notes = notes,
    )

    companion object {
        fun fromDomain(s: TelemetrySession) = TelemetrySessionEntity(
            id = s.id,
            vehicleId = s.vehicleId,
            vehicleName = s.vehicleName,
            protocolId = s.protocolId,
            isBenchTest = s.isBenchTest,
            startTimeMs = s.startTimeMs,
            endTimeMs = s.endTimeMs,
            durationMs = s.durationMs,
            sampleCount = s.sampleCount,
            peakSpeedKmh = s.peakSpeedKmh,
            minVoltageV = s.minVoltageV,
            peakMotorTempC = s.peakMotorTempC,
            minRssiDbm = s.minRssiDbm,
            notes = s.notes,
        )
    }
}

@Entity(
    tableName = "telemetry_samples",
    foreignKeys = [
        ForeignKey(
            entity = TelemetrySessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class TelemetrySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val offsetMs: Long,
    val speedKmh: Float,
    val voltageV: Float,
    val currentA: Float,
    val motorTempC: Float,
    val escTempC: Float,
    val rssiDbm: Int,
    val pitchDeg: Float,
    val rollDeg: Float,
    val headingDeg: Float,
    val throttleCmd: Float,
    val steeringCmd: Float,
) {
    fun toDomain() = TelemetrySample(
        id = id,
        sessionId = sessionId,
        offsetMs = offsetMs,
        speedKmh = speedKmh,
        voltageV = voltageV,
        currentA = currentA,
        motorTempC = motorTempC,
        escTempC = escTempC,
        rssiDbm = rssiDbm,
        pitchDeg = pitchDeg,
        rollDeg = rollDeg,
        headingDeg = headingDeg,
        throttleCmd = throttleCmd,
        steeringCmd = steeringCmd,
    )

    companion object {
        fun fromDomain(s: TelemetrySample) = TelemetrySampleEntity(
            id = s.id,
            sessionId = s.sessionId,
            offsetMs = s.offsetMs,
            speedKmh = s.speedKmh,
            voltageV = s.voltageV,
            currentA = s.currentA,
            motorTempC = s.motorTempC,
            escTempC = s.escTempC,
            rssiDbm = s.rssiDbm,
            pitchDeg = s.pitchDeg,
            rollDeg = s.rollDeg,
            headingDeg = s.headingDeg,
            throttleCmd = s.throttleCmd,
            steeringCmd = s.steeringCmd,
        )
    }
}

@Dao
interface VehicleProfileDao {
    @Query("SELECT * FROM vehicle_profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<VehicleProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: VehicleProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<VehicleProfileEntity>)

    @Update
    suspend fun update(entity: VehicleProfileEntity)

    @Query("DELETE FROM vehicle_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM vehicle_profiles ORDER BY id ASC")
    suspend fun getAll(): List<VehicleProfileEntity>

    @Query("SELECT COUNT(*) FROM vehicle_profiles")
    suspend fun count(): Int
}

@Dao
interface TelemetrySessionDao {
    @Query("SELECT * FROM telemetry_sessions ORDER BY startTimeMs DESC")
    fun observeAll(): Flow<List<TelemetrySessionEntity>>

    @Query("SELECT * FROM telemetry_sessions WHERE id = :id")
    fun observeById(id: Long): Flow<TelemetrySessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TelemetrySessionEntity): Long

    @Update
    suspend fun update(entity: TelemetrySessionEntity)

    @Query("UPDATE telemetry_sessions SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String)

    @Query("DELETE FROM telemetry_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TelemetrySampleDao {
    @Query("SELECT * FROM telemetry_samples WHERE sessionId = :sessionId ORDER BY offsetMs ASC")
    fun observeBySession(sessionId: Long): Flow<List<TelemetrySampleEntity>>

    @Query("SELECT * FROM telemetry_samples WHERE sessionId = :sessionId ORDER BY offsetMs ASC")
    suspend fun getBySession(sessionId: Long): List<TelemetrySampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TelemetrySampleEntity>)
}

@Database(
    entities = [
        VehicleProfileEntity::class,
        TelemetrySessionEntity::class,
        TelemetrySampleEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class TerraCoreDatabase : RoomDatabase() {
    abstract fun vehicleProfileDao(): VehicleProfileDao
    abstract fun telemetrySessionDao(): TelemetrySessionDao
    abstract fun telemetrySampleDao(): TelemetrySampleDao

    companion object {
        @Volatile
        private var INSTANCE: TerraCoreDatabase? = null

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicle_profiles ADD COLUMN batteryCapacityMah INTEGER NOT NULL DEFAULT 5000")
            }
        }

        fun getInstance(context: Context): TerraCoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TerraCoreDatabase::class.java,
                    "terracore_rc.db"
                )
                    .addMigrations(MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).vehicleProfileDao().insertAll(defaultProfiles())
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun defaultProfiles(): List<VehicleProfileEntity> {
            val now = System.currentTimeMillis()
            fun seeded(
                name: String,
                chassis: ChassisType,
                protocol: TransportProtocol,
                endpoint: String,
                port: Int,
                offset: Long,
            ): VehicleProfileEntity {
                val p = ChassisPreset.forChassis(chassis)
                return VehicleProfileEntity(
                    name = name,
                    chassisType = chassis.id,
                    protocolId = protocol.id,
                    endpoint = endpoint,
                    port = port,
                    cellCount = p.cellCount,
                    lowVoltAlert = p.lowVoltAlert,
                    criticalVoltAlert = p.criticalVoltAlert,
                    maxMotorTempC = p.maxMotorTempC,
                    throttleLimitPct = p.throttleLimitPct,
                    steeringTrim = 0f,
                    gearboxMode = p.gearboxMode.id,
                    enabledSensorsCsv = TelemetryCodec.serializeSensors(p.enabledSensors),
                    channelsJson = TelemetryCodec.serializeChannels(p.channels),
                    gamepadConfigJson = TelemetryCodec.serializeGamepadConfig(p.gamepadConfig),
                    smartPadConfigJson = TelemetryCodec.serializeSmartPadConfig(p.smartPadConfig),
                    createdAtMs = now + offset,
                )
            }
            return listOf(
                seeded("Volvo A60J Dump Truck", ChassisType.DUMP_TRUCK, TransportProtocol.WIFI_WS, "192.168.4.1", 81, 0),
                seeded("Scania S730 6x4", ChassisType.TRUCK, TransportProtocol.WIFI_WS, "192.168.4.4", 81, 1),
                seeded("Actros 6x4 Lowboy Trailer", ChassisType.TRUCK_TRAILER, TransportProtocol.WIFI_WS, "192.168.4.7", 81, 2),
                seeded("Unimog MOG 6x6", ChassisType.UNIMOG, TransportProtocol.WIFI_WS, "192.168.4.9", 81, 3),
                seeded("Volvo A45G Artic. Hauler", ChassisType.ARTICULATED_HAULER, TransportProtocol.WIFI_UDP, "192.168.4.8", 4211, 4),
                seeded("John Deere 8R 410 Tractor", ChassisType.TRACTOR, TransportProtocol.BLUETOOTH_BLE, "", 0, 5),
                seeded("Linde H50 Forklift", ChassisType.FORKLIFT, TransportProtocol.BLUETOOTH_BLE, "", 0, 6),
                seeded("CAT 349 Excavator", ChassisType.EXCAVATOR, TransportProtocol.WIFI_UDP, "192.168.4.2", 4211, 7),
                seeded("Volvo L260H Loader", ChassisType.LOADER, TransportProtocol.WIFI_UDP, "192.168.4.5", 4211, 8),
                seeded("PistenBully 600 Polar", ChassisType.SNOWCAT, TransportProtocol.BLUETOOTH_BLE, "", 0, 9),
                seeded("BV206 Utility Tracked", ChassisType.TRACKED, TransportProtocol.BLUETOOTH_BLE, "", 0, 10),
                seeded("Kodiak 4x4 Crawler", ChassisType.CRAWLER, TransportProtocol.WIFI_WS, "192.168.4.3", 81, 11),
                seeded("Baja Desert Buggy", ChassisType.BUGGY, TransportProtocol.WIFI_UDP, "192.168.4.6", 4211, 12),
                seeded("Ares 6x6 Rover", ChassisType.ROVER, TransportProtocol.BLUETOOTH_BLE, "", 0, 13),
            )
        }
    }
}
