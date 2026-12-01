package io.appfactory.axlelog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import io.appfactory.axlelog.AxleLogApplication

@Database(
    entities = [
        VehicleEntity::class,
        FuelLogEntity::class,
        ServiceLogEntity::class,
        ServiceIntervalEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AxleLogDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao

    abstract fun fuelLogDao(): FuelLogDao

    abstract fun serviceLogDao(): ServiceLogDao

    abstract fun serviceIntervalDao(): ServiceIntervalDao

    companion object {
        private const val DATABASE_NAME = "axlelog.db"

        @Volatile
        private var sharedInstance: AxleLogDatabase? = null

        fun getInstance(context: Context): AxleLogDatabase =
            (context.applicationContext as? AxleLogApplication)?.appContainer?.database
                ?: sharedInstance
                ?: synchronized(this) {
                    sharedInstance ?: build(context).also { sharedInstance = it }
                }

        fun build(context: Context): AxleLogDatabase = Room.databaseBuilder(
            context.applicationContext,
            AxleLogDatabase::class.java,
            DATABASE_NAME,
        ).build()

        fun buildInMemory(context: Context): AxleLogDatabase = Room.inMemoryDatabaseBuilder(
            context.applicationContext,
            AxleLogDatabase::class.java,
        ).allowMainThreadQueries().build()
    }
}
