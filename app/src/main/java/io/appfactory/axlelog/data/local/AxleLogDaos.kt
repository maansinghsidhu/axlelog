@file:Suppress("TooManyFunctions")

package io.appfactory.axlelog.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY archived ASC, createdAtMs ASC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY archived ASC, createdAtMs ASC")
    suspend fun getAllSnapshot(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VehicleEntity?

    @Upsert
    suspend fun upsert(entity: VehicleEntity)

    @Upsert
    suspend fun upsertAll(entities: List<VehicleEntity>)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FuelLogDao {
    @Query("SELECT * FROM fuel_logs ORDER BY odometer DESC, loggedAtMs DESC")
    fun observeAll(): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs WHERE vehicleId = :vehicleId ORDER BY odometer DESC, loggedAtMs DESC")
    fun observeForVehicle(vehicleId: String): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs ORDER BY odometer DESC, loggedAtMs DESC")
    suspend fun getAllSnapshot(): List<FuelLogEntity>

    @Query("SELECT * FROM fuel_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FuelLogEntity?

    @Query("SELECT MAX(odometer) FROM fuel_logs WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometerForVehicle(vehicleId: String): Double?

    @Upsert
    suspend fun upsert(entity: FuelLogEntity)

    @Upsert
    suspend fun upsertAll(entities: List<FuelLogEntity>)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ServiceLogDao {
    @Query("SELECT * FROM service_logs ORDER BY servicedAtMs DESC, odometer DESC")
    fun observeAll(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs WHERE vehicleId = :vehicleId ORDER BY servicedAtMs DESC, odometer DESC")
    fun observeForVehicle(vehicleId: String): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs ORDER BY servicedAtMs DESC, odometer DESC")
    suspend fun getAllSnapshot(): List<ServiceLogEntity>

    @Query("SELECT * FROM service_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ServiceLogEntity?

    @Query("SELECT MAX(odometer) FROM service_logs WHERE vehicleId = :vehicleId")
    suspend fun getMaxOdometerForVehicle(vehicleId: String): Double?

    @Upsert
    suspend fun upsert(entity: ServiceLogEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ServiceLogEntity>)

    @Query("DELETE FROM service_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ServiceIntervalDao {
    @Query("SELECT * FROM service_intervals ORDER BY title ASC")
    fun observeAll(): Flow<List<ServiceIntervalEntity>>

    @Query("SELECT * FROM service_intervals ORDER BY title ASC")
    suspend fun getAllSnapshot(): List<ServiceIntervalEntity>

    @Query("SELECT * FROM service_intervals WHERE vehicleId = :vehicleId ORDER BY title ASC")
    suspend fun getForVehicle(vehicleId: String): List<ServiceIntervalEntity>

    @Upsert
    suspend fun upsert(entity: ServiceIntervalEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ServiceIntervalEntity>)

    @Query("DELETE FROM service_intervals WHERE id = :id")
    suspend fun deleteById(id: String)
}
