package io.appfactory.axlelog.platform

/**
 * 100% offline FOSS stub: zero network calls, zero Firebase or GMS dependencies.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncGarage(request: CloudSyncRequest): Result<CloudSyncOutcome> = Result.success(
        CloudSyncOutcome(
            syncedAtMs = System.currentTimeMillis(),
            destinationPath = "Local Device Only (FOSS)",
            vehiclesSynced = request.vehicles.size,
            fuelLogsSynced = request.fuelLogs.size,
            serviceLogsSynced = request.serviceLogs.size,
            summary = "FOSS build keeps all ${request.vehicles.size} vehicle(s) & logs 100% offline.",
            isPreviewOnly = true,
        ),
    )

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)
}
