package io.appfactory.axlelog.data.preferences

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.axleLogPrefsStore by preferencesDataStore(
    name = "axlelog_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class UserPreferencesSnapshot(
    val activeVehicleId: String? = null,
    val preferredEconomyUnit: EconomyDisplayUnit? = null,
    val currencyCode: String = "USD",
    val dynamicColor: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val serviceRemindersEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val lastCloudSyncAtMs: Long = 0L,
    val lastCloudSyncSummary: String = "",
)

/**
 * Local DataStore preferences repository isolated strictly to AxleLog.
 */
class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val activeVehicleId = stringPreferencesKey("active_vehicle_id")
        val economyUnit = stringPreferencesKey("preferred_economy_unit")
        val currencyCode = stringPreferencesKey("currency_code")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val themePreference = stringPreferencesKey("theme_preference")
        val serviceReminders = booleanPreferencesKey("service_reminders_enabled")
        val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val lastCloudSyncAtMs = longPreferencesKey("last_cloud_sync_at_ms")
        val lastCloudSyncSummary = stringPreferencesKey("last_cloud_sync_summary")
    }

    val preferences: Flow<UserPreferencesSnapshot> =
        context.axleLogPrefsStore.data
            .catch { err ->
                if (err is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw err
                }
            }
            .map { prefs ->
                UserPreferencesSnapshot(
                    activeVehicleId = prefs[Keys.activeVehicleId],
                    preferredEconomyUnit =
                    prefs[Keys.economyUnit]?.let { raw ->
                        runCatching { EconomyDisplayUnit.valueOf(raw) }.getOrNull()
                    },
                    currencyCode = prefs[Keys.currencyCode] ?: "USD",
                    dynamicColor = prefs[Keys.dynamicColor] ?: false,
                    themePreference =
                    prefs[Keys.themePreference]?.let { raw ->
                        runCatching { ThemePreference.valueOf(raw) }.getOrDefault(ThemePreference.SYSTEM)
                    } ?: ThemePreference.SYSTEM,
                    serviceRemindersEnabled = prefs[Keys.serviceReminders] ?: false,
                    hapticsEnabled = prefs[Keys.hapticsEnabled] ?: true,
                    lastCloudSyncAtMs = prefs[Keys.lastCloudSyncAtMs] ?: 0L,
                    lastCloudSyncSummary = prefs[Keys.lastCloudSyncSummary] ?: "",
                )
            }

    suspend fun getSnapshot(): UserPreferencesSnapshot = preferences.first()

    suspend fun setActiveVehicleId(vehicleId: String?) {
        context.axleLogPrefsStore.edit { prefs ->
            if (vehicleId.isNullOrBlank()) {
                prefs.remove(Keys.activeVehicleId)
            } else {
                prefs[Keys.activeVehicleId] = vehicleId
            }
        }
    }

    suspend fun setPreferredEconomyUnit(unit: EconomyDisplayUnit?) {
        context.axleLogPrefsStore.edit { prefs ->
            if (unit == null) {
                prefs.remove(Keys.economyUnit)
            } else {
                prefs[Keys.economyUnit] = unit.name
            }
        }
    }

    suspend fun setCurrencyCode(code: String) {
        val normalized = code.trim().uppercase().take(3).ifEmpty { "USD" }
        context.axleLogPrefsStore.edit { it[Keys.currencyCode] = normalized }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.axleLogPrefsStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.axleLogPrefsStore.edit { it[Keys.themePreference] = preference.name }
    }

    suspend fun setServiceRemindersEnabled(enabled: Boolean) {
        context.axleLogPrefsStore.edit { it[Keys.serviceReminders] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.axleLogPrefsStore.edit { it[Keys.hapticsEnabled] = enabled }
    }

    suspend fun recordCloudSync(syncedAtMs: Long, summary: String) {
        context.axleLogPrefsStore.edit { prefs ->
            prefs[Keys.lastCloudSyncAtMs] = syncedAtMs
            prefs[Keys.lastCloudSyncSummary] = summary
        }
    }
}
