package io.appfactory.axlelog.platform

import android.content.Context
import android.os.Build
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.model.AppStatsSummary
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Date
import kotlin.math.max

/**
 * Play-flavor tenant-isolated Firestore sync strictly scoped to named database `axlelog`.
 * Every document resides under `/tenants/axlelog/users/{uid}/...` with immutable `tenantId = "axlelog"`
 * and `ownerUid = uid`, zero PII (VIN is never uploaded), and zero entitlement fields.
 */
@Suppress("TooManyFunctions")
class PlatformCloudSyncRepository(private val context: Context) : CloudSyncRepository {
    override val isCloudSyncSupported: Boolean = true

    private fun hasLiveFirebase(): Boolean = PlayFirebaseEnv.ensureFirebaseInitialized(context)

    private fun resolveFirestore(): FirebaseFirestore = PlayFirebaseEnv.isolatedFirestore()

    override suspend fun syncGarage(request: CloudSyncRequest): Result<CloudSyncOutcome> = withContext(Dispatchers.IO) {
        try {
            val signedIn = request.accountState as? AccountState.SignedIn
            val nowMs = System.currentTimeMillis()
            if (hasLiveFirebase() && signedIn != null && !signedIn.isPreviewSession) {
                syncToFirestore(
                    uid = signedIn.uid,
                    vehicles = request.vehicles,
                    fuelLogs = request.fuelLogs,
                    serviceLogs = request.serviceLogs,
                    stats = request.stats,
                    appVersion = request.appVersion,
                    nowMs = nowMs,
                )
            } else {
                writeLocalPreviewSnapshot(
                    signedIn = signedIn,
                    vehicles = request.vehicles,
                    fuelLogs = request.fuelLogs,
                    serviceLogs = request.serviceLogs,
                    nowMs = nowMs,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            previewSnapshotFile().delete()
            if (!hasLiveFirebase() || uid.isBlank()) {
                return@withContext Result.success(Unit)
            }
            val firestore = resolveFirestore()
            val userRoot =
                firestore
                    .collection("tenants")
                    .document(TenantConfig.APP_TENANT_ID)
                    .collection("users")
                    .document(uid)

            val deleted =
                withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                    val subcollections = listOf("vehicles", "fuelLogs", "serviceLogs", "stats")
                    for (name in subcollections) {
                        deleteCollectionInBatches(firestore, userRoot.collection(name))
                    }
                    userRoot.delete().await()
                    true
                } ?: false
            if (!deleted) {
                return@withContext Result.failure(IllegalStateException("Cloud account cleanup timed out."))
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
        }
    }

    private suspend fun deleteCollectionInBatches(
        firestore: FirebaseFirestore,
        collection: com.google.firebase.firestore.CollectionReference,
    ) {
        while (true) {
            val snapshot = collection.limit(DELETE_BATCH_LIMIT).get().await()
            if (snapshot.isEmpty) break
            val batch = firestore.batch()
            snapshot.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.commit().await()
            if (snapshot.size() < DELETE_BATCH_LIMIT) break
        }
    }

    @Suppress("LongParameterList")
    private suspend fun syncToFirestore(
        uid: String,
        vehicles: List<Vehicle>,
        fuelLogs: List<FuelLog>,
        serviceLogs: List<ServiceLog>,
        stats: AppStatsSummary,
        appVersion: String,
        nowMs: Long,
    ): Result<CloudSyncOutcome> {
        val firestore = resolveFirestore()
        val userRoot =
            firestore
                .collection("tenants")
                .document(TenantConfig.APP_TENANT_ID)
                .collection("users")
                .document(uid)

        val nowTs = Timestamp(Date(nowMs))
        val syncedCounts =
            withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                syncUserProfile(userRoot, uid, appVersion, nowTs)
                val vCount = syncVehicles(userRoot, uid, vehicles, nowTs)
                val fCount = syncFuelLogs(userRoot, uid, fuelLogs, nowTs)
                val sCount = syncServiceLogs(userRoot, uid, serviceLogs, nowTs)
                syncStats(userRoot, uid, stats, nowTs)
                Triple(vCount, fCount, sCount)
            } ?: return Result.failure(IllegalStateException("Cloud backup timed out. Try again shortly."))

        val path = "tenants/${TenantConfig.APP_TENANT_ID}/users/$uid"
        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = nowMs,
                destinationPath = path,
                vehiclesSynced = syncedCounts.first,
                fuelLogsSynced = syncedCounts.second,
                serviceLogsSynced = syncedCounts.third,
                summary =
                "Backed up ${syncedCounts.first} vehicle(s), ${syncedCounts.second} fill-up(s), " +
                    "and ${syncedCounts.third} service record(s) to cloud.",
                isPreviewOnly = false,
            ),
        )
    }

    private suspend fun syncUserProfile(
        userRoot: DocumentReference,
        uid: String,
        appVersion: String,
        nowTs: Timestamp,
    ) {
        val existingCreated = fetchCreatedAt(userRoot, nowTs)
        val deviceLabel = Build.MODEL.orEmpty().trim().ifEmpty { "Android" }.take(64)
        val payload =
            mapOf(
                "tenantId" to TenantConfig.APP_TENANT_ID,
                "ownerUid" to uid,
                "schemaVersion" to TenantConfig.SCHEMA_VERSION,
                "syncEnabled" to true,
                "appVersion" to appVersion.trim().ifEmpty { "1.0.0" }.take(32),
                "lastDeviceLabel" to deviceLabel,
                "createdAt" to existingCreated,
                "updatedAt" to nowTs,
            )
        userRoot.set(payload).await()
    }

    private suspend fun syncVehicles(
        userRoot: DocumentReference,
        uid: String,
        vehicles: List<Vehicle>,
        nowTs: Timestamp,
    ): Int {
        val col = userRoot.collection("vehicles")
        var count = 0
        for (v in vehicles) {
            val docId = v.id.trim().take(128)
            if (docId.isEmpty()) continue
            val docRef = col.document(docId)
            val created = fetchCreatedAt(docRef, timestampOrNow(v.createdAtMs, nowTs))
            val initOdo = v.initialOdometer.coerceIn(0.0, 10_000_000.0)
            val curOdo = max(initOdo, v.currentOdometer.coerceIn(0.0, 10_000_000.0))
            val payload =
                mutableMapOf<String, Any>(
                    "tenantId" to TenantConfig.APP_TENANT_ID,
                    "ownerUid" to uid,
                    "vehicleId" to docId,
                    "name" to v.name.trim().ifEmpty { "Vehicle" }.take(80),
                    "vehicleType" to v.vehicleType.firestoreValue,
                    "fuelType" to v.fuelType.firestoreValue,
                    "odometerUnit" to v.odometerUnit.firestoreValue,
                    "initialOdometer" to initOdo,
                    "currentOdometer" to curOdo,
                    "archived" to v.archived,
                    "createdAt" to created,
                    "updatedAt" to nowTs,
                )
            // Omit VIN strictly per PII rule; include optional strings only when non-blank.
            v.make.trim().take(60).takeIf { it.isNotEmpty() }?.let { payload["make"] = it }
            v.model.trim().take(60).takeIf { it.isNotEmpty() }?.let { payload["model"] = it }
            v.modelYear?.takeIf { it in 1900..2100 }?.let { payload["modelYear"] = it }
            v.tankCapacity?.takeIf { it in 1.0..2000.0 }?.let { payload["tankCapacity"] = it }
            if (v.notes.isNotEmpty()) payload["notes"] = v.notes.take(1000)

            docRef.set(payload).await()
            count++
        }
        return count
    }

    private suspend fun syncFuelLogs(
        userRoot: DocumentReference,
        uid: String,
        fuelLogs: List<FuelLog>,
        nowTs: Timestamp,
    ): Int {
        val col = userRoot.collection("fuelLogs")
        var count = 0
        for (log in fuelLogs) {
            val docId = log.id.trim().take(128)
            val vehId = log.vehicleId.trim().take(128)
            if (docId.isEmpty() || vehId.isEmpty()) continue
            val docRef = col.document(docId)
            val created = fetchCreatedAt(docRef, timestampOrNow(log.createdAtMs, nowTs))
            val payload =
                mutableMapOf<String, Any>(
                    "tenantId" to TenantConfig.APP_TENANT_ID,
                    "ownerUid" to uid,
                    "logId" to docId,
                    "vehicleId" to vehId,
                    "loggedAt" to Timestamp(Date(log.loggedAtMs.coerceAtLeast(1L))),
                    "odometer" to log.odometer.coerceIn(0.0, 10_000_000.0),
                    "volume" to log.volume.coerceIn(0.01, 5000.0),
                    "volumeUnit" to log.volumeUnit.firestoreValue,
                    "fullTank" to log.fullTank,
                    "missedPrevious" to log.missedPrevious,
                    "createdAt" to created,
                    "updatedAt" to nowTs,
                )
            log.totalCostCents?.coerceIn(0, 100_000_000)?.let { payload["totalCostCents"] = it }
            val code = log.currencyCode.trim().uppercase()
            if (Regex("^[A-Z]{3}$").matches(code)) payload["currencyCode"] = code
            log.fuelGrade.trim().take(32).takeIf { it.isNotEmpty() }?.let { payload["fuelGrade"] = it }
            if (log.notes.isNotEmpty()) payload["notes"] = log.notes.take(500)

            docRef.set(payload).await()
            count++
        }
        return count
    }

    private suspend fun syncServiceLogs(
        userRoot: DocumentReference,
        uid: String,
        serviceLogs: List<ServiceLog>,
        nowTs: Timestamp,
    ): Int {
        val col = userRoot.collection("serviceLogs")
        var count = 0
        for (svc in serviceLogs) {
            val docId = svc.id.trim().take(128)
            val vehId = svc.vehicleId.trim().take(128)
            if (docId.isEmpty() || vehId.isEmpty()) continue
            val docRef = col.document(docId)
            val created = fetchCreatedAt(docRef, timestampOrNow(svc.createdAtMs, nowTs))
            val payload =
                mutableMapOf<String, Any>(
                    "tenantId" to TenantConfig.APP_TENANT_ID,
                    "ownerUid" to uid,
                    "serviceId" to docId,
                    "vehicleId" to vehId,
                    "serviceType" to svc.serviceType.firestoreValue,
                    "title" to svc.title.trim().ifEmpty { "Service" }.take(120),
                    "servicedAt" to Timestamp(Date(svc.servicedAtMs.coerceAtLeast(1L))),
                    "odometer" to svc.odometer.coerceIn(0.0, 10_000_000.0),
                    "createdAt" to created,
                    "updatedAt" to nowTs,
                )
            svc.costCents?.coerceIn(0, 1_000_000_000)?.let { payload["costCents"] = it }
            val code = svc.currencyCode.trim().uppercase()
            if (Regex("^[A-Z]{3}$").matches(code)) payload["currencyCode"] = code
            svc.nextDueOdometer?.coerceIn(0.0, 10_000_000.0)?.let { payload["nextDueOdometer"] = it }
            svc.nextDueDateYmd?.takeIf { Regex("""^\d{4}-\d{2}-\d{2}$""").matches(it) }?.let {
                payload["nextDueDate"] = it
            }
            if (svc.notes.isNotEmpty()) payload["notes"] = svc.notes.take(2000)

            docRef.set(payload).await()
            count++
        }
        return count
    }

    private suspend fun syncStats(userRoot: DocumentReference, uid: String, stats: AppStatsSummary, nowTs: Timestamp) {
        val statsRef = userRoot.collection("stats").document("summary")
        val existingCreated = fetchCreatedAt(statsRef, nowTs)
        val payload =
            mutableMapOf<String, Any>(
                "tenantId" to TenantConfig.APP_TENANT_ID,
                "ownerUid" to uid,
                "totalVehicles" to stats.totalVehicles.coerceIn(0, 500),
                "totalFuelLogs" to stats.totalFuelLogs.coerceIn(0, 1_000_000),
                "totalServiceLogs" to stats.totalServiceLogs.coerceIn(0, 1_000_000),
                "totalDistanceTracked" to stats.totalDistanceTracked.coerceIn(0.0, 100_000_000.0),
                "createdAt" to existingCreated,
                "updatedAt" to nowTs,
            )
        stats.lastLoggedAtMs?.takeIf { it > 0L }?.let {
            payload["lastLoggedAt"] = Timestamp(Date(it))
        }
        statsRef.set(payload).await()
    }

    private fun previewSnapshotFile(): File {
        val dir = File(context.filesDir, "tenant_preview").apply { mkdirs() }
        return File(dir, "${TenantConfig.APP_TENANT_ID}-sync-preview.json")
    }

    private fun writeLocalPreviewSnapshot(
        signedIn: AccountState.SignedIn?,
        vehicles: List<Vehicle>,
        fuelLogs: List<FuelLog>,
        serviceLogs: List<ServiceLog>,
        nowMs: Long,
    ): Result<CloudSyncOutcome> {
        val previewJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = vehicles.map { it.copy(vin = "") },
                fuelLogs = fuelLogs,
                serviceLogs = serviceLogs,
                intervalRules = emptyList(),
                nowMs = nowMs,
            )
        previewSnapshotFile().writeText(previewJson, Charsets.UTF_8)
        val uid = signedIn?.uid ?: "local-preview"
        val path = "tenants/${TenantConfig.APP_TENANT_ID}/users/$uid"
        return Result.success(
            CloudSyncOutcome(
                syncedAtMs = nowMs,
                destinationPath = path,
                vehiclesSynced = vehicles.size,
                fuelLogsSynced = fuelLogs.size,
                serviceLogsSynced = serviceLogs.size,
                summary =
                "Saved backup snapshot of ${vehicles.size} vehicle(s), ${fuelLogs.size} fill-up(s), " +
                    "and ${serviceLogs.size} service record(s).",
                isPreviewOnly = true,
            ),
        )
    }

    private suspend fun fetchCreatedAt(docRef: DocumentReference, fallback: Timestamp): Timestamp = runCatching {
        docRef.get().await().getTimestamp("createdAt") ?: fallback
    }.getOrDefault(fallback)

    private fun timestampOrNow(ms: Long, fallback: Timestamp): Timestamp =
        if (ms > 0L) Timestamp(Date(ms)) else fallback

    private companion object {
        const val SYNC_TIMEOUT_MS = 18_000L
        const val DELETE_BATCH_LIMIT = 400L
    }
}
