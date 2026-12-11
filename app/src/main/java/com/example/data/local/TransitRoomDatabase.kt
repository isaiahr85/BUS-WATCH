package com.example.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sighting_reports")
data class SightingReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routeId: String,
    val stopId: String,
    val stopName: String,
    val lat: Double,
    val lon: Double,
    val direction: String,
    val busTypeColor: String,
    val passengerLoad: String,
    val notes: String,
    val observedAtMs: Long = System.currentTimeMillis(),
    val confidenceScore: Int,
    val isDuplicateMerged: Boolean = false,
    val hasPhotoVerified: Boolean = false
)

@Entity(tableName = "vision_verifications")
data class VisionVerificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routeId: String,
    val detectedRouteCode: String,
    val busDetected: Boolean,
    val busColorAndType: String,
    val timestampConsistent: Boolean,
    val gpsConsistent: Boolean,
    val confidenceScore: Int,
    val verificationStatus: String,
    val estimatedCorrectionMeters: Int,
    val delayAdjustmentMinutes: Int,
    val analysisSummary: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "pedestrian_reports")
data class PedestrianReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stopId: String,
    val stopName: String,
    val waitingCount: Int,
    val boardingCount: Int,
    val crowdingLevel: String,
    val missedConnection: Boolean,
    val accessibilityIssue: String,
    val notes: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "route_calibrations")
data class RouteCalibrationEntity(
    @PrimaryKey val routeId: String,
    val delayOffsetMin: Int,
    val speedFactor: Double,
    val historicalAvgDelayMin: Double,
    val lastDeviationMeters: Int,
    val recalibrationCount: Int,
    val lastSource: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "service_alerts")
data class ServiceAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: String,
    val affectedRoutesCsv: String,
    val severity: String,
    val headline: String,
    val summary: String,
    val delayPenaltyMin: Int,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface TransitDao {
    @Query("SELECT * FROM sighting_reports ORDER BY observedAtMs DESC LIMIT 50")
    fun observeSightings(): Flow<List<SightingReportEntity>>

    @Query("SELECT * FROM sighting_reports WHERE routeId = :routeId AND stopId = :stopId AND observedAtMs >= :sinceMs LIMIT 1")
    suspend fun findRecentDuplicate(routeId: String, stopId: String, sinceMs: Long): SightingReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSighting(report: SightingReportEntity): Long

    @Query("SELECT * FROM vision_verifications ORDER BY createdAtMs DESC LIMIT 30")
    fun observeVisionVerifications(): Flow<List<VisionVerificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisionVerification(verification: VisionVerificationEntity): Long

    @Query("SELECT * FROM pedestrian_reports ORDER BY createdAtMs DESC LIMIT 50")
    fun observePedestrianReports(): Flow<List<PedestrianReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPedestrianReport(report: PedestrianReportEntity): Long

    @Query("SELECT * FROM route_calibrations ORDER BY updatedAtMs DESC")
    fun observeRouteCalibrations(): Flow<List<RouteCalibrationEntity>>

    @Query("SELECT * FROM route_calibrations WHERE routeId = :routeId LIMIT 1")
    suspend fun getRouteCalibration(routeId: String): RouteCalibrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRouteCalibration(calibration: RouteCalibrationEntity)

    @Query("SELECT * FROM service_alerts ORDER BY createdAtMs DESC LIMIT 25")
    fun observeServiceAlerts(): Flow<List<ServiceAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceAlert(alert: ServiceAlertEntity): Long
}

@Database(
    entities = [
        SightingReportEntity::class,
        VisionVerificationEntity::class,
        PedestrianReportEntity::class,
        RouteCalibrationEntity::class,
        ServiceAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TransitDatabase : RoomDatabase() {
    abstract fun transitDao(): TransitDao

    companion object {
        @Volatile
        private var INSTANCE: TransitDatabase? = null

        fun getInstance(context: Context): TransitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TransitDatabase::class.java,
                    "heleon_digital_twin.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class TransitRepository(private val dao: TransitDao) {
    val sightings: Flow<List<SightingReportEntity>> = dao.observeSightings()
    val visionVerifications: Flow<List<VisionVerificationEntity>> = dao.observeVisionVerifications()
    val pedestrianReports: Flow<List<PedestrianReportEntity>> = dao.observePedestrianReports()
    val routeCalibrations: Flow<List<RouteCalibrationEntity>> = dao.observeRouteCalibrations()
    val serviceAlerts: Flow<List<ServiceAlertEntity>> = dao.observeServiceAlerts()

    suspend fun findRecentDuplicate(routeId: String, stopId: String, windowMs: Long = 180_000L): SightingReportEntity? {
        return dao.findRecentDuplicate(routeId, stopId, System.currentTimeMillis() - windowMs)
    }

    suspend fun saveSighting(report: SightingReportEntity): Long = dao.insertSighting(report)

    suspend fun saveVisionVerification(entity: VisionVerificationEntity): Long =
        dao.insertVisionVerification(entity)

    suspend fun savePedestrianReport(report: PedestrianReportEntity): Long =
        dao.insertPedestrianReport(report)

    suspend fun getCalibration(routeId: String): RouteCalibrationEntity? =
        dao.getRouteCalibration(routeId)

    suspend fun saveCalibration(calibration: RouteCalibrationEntity) =
        dao.upsertRouteCalibration(calibration)

    suspend fun saveServiceAlert(alert: ServiceAlertEntity): Long =
        dao.insertServiceAlert(alert)
}
