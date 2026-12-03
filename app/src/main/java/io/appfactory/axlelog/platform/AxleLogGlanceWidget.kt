package io.appfactory.axlelog.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.axlelog.MainActivity
import io.appfactory.axlelog.R
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.local.toDomain
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.IntervalStatus
import java.text.NumberFormat
import java.util.Locale

class AxleLogWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AxleLogGlanceWidget()
}

private data class WidgetClusterSummary(
    val vehicleName: String,
    val odometerLabel: String,
    val dueHeadline: String,
    val isUrgent: Boolean,
)

/**
 * Jetpack Glance Home Screen Widget:
 * Shows active vehicle odometer, next due service countdown (e.g. "Oil in 380 mi"),
 * and 1-tap +Fuel / +Service actions.
 */
class AxleLogGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = loadWidgetSummary(context)
        provideContent {
            AxleLogWidgetContent(context = context, summary = summary)
        }
    }

    private suspend fun loadWidgetSummary(context: Context): WidgetClusterSummary {
        val db = AxleLogDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context).getSnapshot()
        val vehicles = db.vehicleDao().getAllSnapshot().map { it.toDomain() }.filterNot { it.archived }
        val active =
            vehicles.firstOrNull { it.id == prefs.activeVehicleId } ?: vehicles.firstOrNull()
                ?: return WidgetClusterSummary(
                    vehicleName = context.getString(R.string.widget_no_vehicle_title),
                    odometerLabel = context.getString(R.string.widget_no_vehicle_odo),
                    dueHeadline = context.getString(R.string.widget_no_vehicle_headline),
                    isUrgent = false,
                )

        val services = db.serviceLogDao().getAllSnapshot().map { it.toDomain() }
        val rules = db.serviceIntervalDao().getForVehicle(active.id).map { it.toDomain() }
        val topDue = ServiceIntervalEngine.evaluateIntervals(active, rules, services).firstOrNull()
        val unitLabel = context.getString(active.odometerUnit.shortLabelRes)
        val formattedOdo =
            "${NumberFormat.getIntegerInstance(Locale.US).format(active.currentOdometer.toLong())} $unitLabel"
        val dueLine =
            topDue?.formatCountdown(context, active.odometerUnit)
                ?: context.getString(R.string.widget_all_clear)
        val urgent = topDue != null && topDue.status != IntervalStatus.OK

        return WidgetClusterSummary(
            vehicleName = active.name.uppercase(),
            odometerLabel = formattedOdo,
            dueHeadline = dueLine,
            isUrgent = urgent,
        )
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(AxleLogGlanceWidget::class.java)
                val widget = AxleLogGlanceWidget()
                ids.forEach { glanceId -> widget.update(context, glanceId) }
            }
        }
    }
}

@Composable
private fun AxleLogWidgetContent(context: Context, summary: WidgetClusterSummary) {
    val bg = ColorProvider(Color(0xFF111317))
    val card = ColorProvider(Color(0xFF1B1F27))
    val silver = ColorProvider(Color(0xFFF1F3F5))
    val muted = ColorProvider(Color(0xFF9CA5B4))
    val amber = ColorProvider(Color(0xFFF59E0B))
    val red = ColorProvider(Color(0xFFEF4444))
    val cobalt = ColorProvider(Color(0xFF2563EB))

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(bg)
            .padding(14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = summary.vehicleName,
                style = TextStyle(color = amber, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text =
                if (summary.isUrgent) {
                    context.getString(R.string.widget_status_due)
                } else {
                    context.getString(R.string.widget_status_ok)
                },
                style =
                TextStyle(
                    color = if (summary.isUrgent) red else muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Column(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(card)
                .cornerRadius(10.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = summary.odometerLabel,
                style = TextStyle(color = silver, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = summary.dueHeadline,
                style =
                TextStyle(
                    color = if (summary.isUrgent) amber else muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
        Spacer(modifier = GlanceModifier.height(10.dp))
        WidgetButtonsRow(context = context, amber = amber, cobalt = cobalt, silver = silver)
    }
}

@Composable
private fun WidgetButtonsRow(context: Context, amber: ColorProvider, cobalt: ColorProvider, silver: ColorProvider) {
    val amberInk = ColorProvider(Color(0xFF1D1200))
    val fuelIntent =
        Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_LOG_FUEL
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    val serviceIntent =
        Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_LOG_SERVICE
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Column(
            modifier =
            GlanceModifier
                .defaultWeight()
                .height(48.dp)
                .background(amber)
                .cornerRadius(8.dp)
                .padding(horizontal = 10.dp)
                .clickable(actionStartActivity(fuelIntent)),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            Text(
                text = context.getString(R.string.widget_btn_fuel),
                style = TextStyle(color = amberInk, fontSize = 13.sp, fontWeight = FontWeight.Bold),
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(
            modifier =
            GlanceModifier
                .defaultWeight()
                .height(48.dp)
                .background(cobalt)
                .cornerRadius(8.dp)
                .padding(horizontal = 10.dp)
                .clickable(actionStartActivity(serviceIntent)),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            Text(
                text = context.getString(R.string.widget_btn_service),
                style = TextStyle(color = silver, fontSize = 13.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}
