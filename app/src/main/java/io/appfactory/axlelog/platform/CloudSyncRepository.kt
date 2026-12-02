package io.appfactory.axlelog.platform

import io.appfactory.axlelog.domain.model.AppStatsSummary
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle

data class CloudSyncRequest(
    val accountState: AccountState,
    val vehicles: List<Vehicle>,
    val fuelLogs: List<FuelLog>,
    val serviceLogs: List<ServiceLog>,
    val stats: AppStatsSummary,
    val appVersion: String,
)

data class CloudSyncOutcome(
    val syncedAtMs: Long,
    val destinationPath: String,
    val vehiclesSynced: Int,
    val fuelLogsSynced: Int,
    val serviceLogsSynced: Int,
    val summary: String,
    val isPreviewOnly: Boolean,
)

/**
 * Optional tenant-isolated cloud metadata sync.
 * Strictly scoped to `/tenants/axlelog/users/{uid}/...` in Play builds (named DB `axlelog`)
 * and offline-only in FOSS builds. Never uploads PII (VIN, plate, email) or entitlements.
 */
interface CloudSyncRepository {
    val isCloudSyncSupported: Boolean

    suspend fun syncGarage(request: CloudSyncRequest): Result<CloudSyncOutcome>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>
}
