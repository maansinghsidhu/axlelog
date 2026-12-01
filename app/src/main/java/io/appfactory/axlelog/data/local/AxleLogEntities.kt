package io.appfactory.axlelog.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val vehicleType: String,
    val make: String,
    val model: String,
    val modelYear: Int?,
    val fuelType: String,
    val odometerUnit: String,
    val initialOdometer: Double,
    val currentOdometer: Double,
    val tankCapacity: Double?,
    val vin: String,
    val notes: String,
    val archived: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "fuel_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId"), Index("odometer")],
)
data class FuelLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val loggedAtMs: Long,
    val odometer: Double,
    val volume: Double,
    val volumeUnit: String,
    val totalCostCents: Int?,
    val currencyCode: String,
    val fullTank: Boolean,
    val missedPrevious: Boolean,
    val fuelGrade: String,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "service_logs",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId"), Index("servicedAtMs")],
)
data class ServiceLogEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val serviceType: String,
    val title: String,
    val servicedAtMs: Long,
    val odometer: Double,
    val costCents: Int?,
    val currencyCode: String,
    val nextDueOdometer: Double?,
    val nextDueDateYmd: String?,
    val notes: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "service_intervals",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vehicleId")],
)
data class ServiceIntervalEntity(
    @PrimaryKey val id: String,
    val vehicleId: String,
    val serviceType: String,
    val title: String,
    val intervalDistance: Double?,
    val intervalMonths: Int?,
    val enabled: Boolean,
)
