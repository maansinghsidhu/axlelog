package io.appfactory.axlelog.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.appfactory.axlelog.MainActivity
import io.appfactory.axlelog.R
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.local.toDomain
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.IntervalStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight local service interval reminder scheduler using [AlarmManager] + local notifications.
 * Zero network calls, zero WorkManager network-state permission dependencies.
 */
object ServiceReminderScheduler {
    private const val CHANNEL_ID = "axlelog_service_reminders"
    private const val NOTIF_ID = 7313
    private const val REQ_CODE = 7314

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                }
            manager.createNotificationChannel(channel)
        }
    }

    fun updateSchedule(context: Context, enabled: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ServiceReminderReceiver::class.java)
        val pending =
            PendingIntent.getBroadcast(
                context,
                REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        alarmManager.cancel(pending)
        if (enabled) {
            ensureChannel(context)
            val triggerAt = System.currentTimeMillis() + AlarmManager.INTERVAL_HALF_DAY
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                AlarmManager.INTERVAL_DAY,
                pending,
            )
        }
    }

    suspend fun evaluateAndNotifyNow(context: Context): String {
        ensureChannel(context)
        val db = AxleLogDatabase.getInstance(context)
        val vehicles = db.vehicleDao().getAllSnapshot().map { it.toDomain() }.filterNot { it.archived }
        val serviceLogs = db.serviceLogDao().getAllSnapshot().map { it.toDomain() }
        val rules = db.serviceIntervalDao().getAllSnapshot().map { it.toDomain() }

        val alerts =
            vehicles.flatMap { v ->
                ServiceIntervalEngine.evaluateIntervals(v, rules, serviceLogs)
                    .filter { it.status != IntervalStatus.OK }
                    .map { summary -> "${v.name}: ${summary.formatCountdown(context, v.odometerUnit)}" }
            }

        return when {
            vehicles.isEmpty() -> context.getString(R.string.reminder_add_vehicle_first)
            alerts.isEmpty() -> context.getString(R.string.reminder_all_healthy, vehicles.size)
            else -> {
                postNotificationIfPermitted(context, alerts)
                alerts.first()
            }
        }
    }

    private fun postNotificationIfPermitted(context: Context, alerts: List<String>) {
        val hasNotifPerm =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!hasNotifPerm) return

        val tapIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_LOG_SERVICE
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        val tapPending =
            PendingIntent.getActivity(
                context,
                REQ_CODE + 1,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val body = alerts.take(3).joinToString(" · ")
        val notif =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_axlelog)
                .setContentTitle(context.getString(R.string.reminder_notif_title, alerts.size))
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alerts.joinToString("\n")))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(tapPending)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(context).notify(NOTIF_ID, notif)
    }
}

class ServiceReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ServiceReminderScheduler.evaluateAndNotifyNow(context.applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Keep AlarmManager wakeup receiver resilient against transient SQLite or notification errors
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (UserPreferencesRepository(appCtx).getSnapshot().serviceRemindersEnabled) {
                    ServiceReminderScheduler.updateSchedule(appCtx, enabled = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ignore transient startup reschedule errors
            } finally {
                pendingResult.finish()
            }
        }
    }
}
