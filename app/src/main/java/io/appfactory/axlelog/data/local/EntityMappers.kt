package io.appfactory.axlelog.data.local

import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleType
import io.appfactory.axlelog.domain.model.VolumeUnit

fun VehicleEntity.toDomain(): Vehicle = Vehicle(
    id = id,
    name = name,
    vehicleType = VehicleType.fromString(vehicleType),
    make = make,
    model = model,
    modelYear = modelYear,
    fuelType = FuelType.fromString(fuelType),
    odometerUnit = OdometerUnit.fromString(odometerUnit),
    initialOdometer = initialOdometer,
    currentOdometer = currentOdometer,
    tankCapacity = tankCapacity,
    vin = vin,
    notes = notes,
    archived = archived,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun Vehicle.toEntity(): VehicleEntity = VehicleEntity(
    id = id,
    name = name,
    vehicleType = vehicleType.firestoreValue,
    make = make,
    model = model,
    modelYear = modelYear,
    fuelType = fuelType.firestoreValue,
    odometerUnit = odometerUnit.firestoreValue,
    initialOdometer = initialOdometer,
    currentOdometer = currentOdometer,
    tankCapacity = tankCapacity,
    vin = vin,
    notes = notes,
    archived = archived,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun FuelLogEntity.toDomain(): FuelLog = FuelLog(
    id = id,
    vehicleId = vehicleId,
    loggedAtMs = loggedAtMs,
    odometer = odometer,
    volume = volume,
    volumeUnit = VolumeUnit.fromString(volumeUnit),
    totalCostCents = totalCostCents,
    currencyCode = currencyCode,
    fullTank = fullTank,
    missedPrevious = missedPrevious,
    fuelGrade = fuelGrade,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun FuelLog.toEntity(): FuelLogEntity = FuelLogEntity(
    id = id,
    vehicleId = vehicleId,
    loggedAtMs = loggedAtMs,
    odometer = odometer,
    volume = volume,
    volumeUnit = volumeUnit.firestoreValue,
    totalCostCents = totalCostCents,
    currencyCode = currencyCode,
    fullTank = fullTank,
    missedPrevious = missedPrevious,
    fuelGrade = fuelGrade,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun ServiceLogEntity.toDomain(): ServiceLog = ServiceLog(
    id = id,
    vehicleId = vehicleId,
    serviceType = ServiceType.fromString(serviceType),
    title = title,
    servicedAtMs = servicedAtMs,
    odometer = odometer,
    costCents = costCents,
    currencyCode = currencyCode,
    nextDueOdometer = nextDueOdometer,
    nextDueDateYmd = nextDueDateYmd,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun ServiceLog.toEntity(): ServiceLogEntity = ServiceLogEntity(
    id = id,
    vehicleId = vehicleId,
    serviceType = serviceType.firestoreValue,
    title = title,
    servicedAtMs = servicedAtMs,
    odometer = odometer,
    costCents = costCents,
    currencyCode = currencyCode,
    nextDueOdometer = nextDueOdometer,
    nextDueDateYmd = nextDueDateYmd,
    notes = notes,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

fun ServiceIntervalEntity.toDomain(): ServiceIntervalRule = ServiceIntervalRule(
    id = id,
    vehicleId = vehicleId,
    serviceType = ServiceType.fromString(serviceType),
    title = title,
    intervalDistance = intervalDistance,
    intervalMonths = intervalMonths,
    enabled = enabled,
)

fun ServiceIntervalRule.toEntity(): ServiceIntervalEntity = ServiceIntervalEntity(
    id = id,
    vehicleId = vehicleId,
    serviceType = serviceType.firestoreValue,
    title = title,
    intervalDistance = intervalDistance,
    intervalMonths = intervalMonths,
    enabled = enabled,
)
