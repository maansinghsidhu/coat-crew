package com.northfield.coatcrew.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.northfield.coatcrew.MainActivity
import com.northfield.coatcrew.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

data class WidgetBidSnapshot(
    val projectName: String,
    val primerGal: Int,
    val finishGal: Int,
    val crewHours: Double,
    val clientBidTotal: Double,
)

object WidgetSnapshotStore {
    private const val PREFS = "coatcrew_widget_snapshot"

    fun save(context: Context, snapshot: WidgetBidSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("project_name", snapshot.projectName)
            .putInt("primer_gal", snapshot.primerGal)
            .putInt("finish_gal", snapshot.finishGal)
            .putFloat("crew_hours", snapshot.crewHours.toFloat())
            .putFloat("bid_total", snapshot.clientBidTotal.toFloat())
            .apply()

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(CoatCrewBidWidget::class.java)
                ids.forEach { id ->
                    CoatCrewBidWidget().update(context, id)
                }
            }
        }
    }

    fun read(context: Context): WidgetBidSnapshot {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WidgetBidSnapshot(
            projectName = sp.getString("project_name", "Oakridge Living & Trim") ?: "Oakridge Living & Trim",
            primerGal = sp.getInt("primer_gal", 2),
            finishGal = sp.getInt("finish_gal", 5),
            crewHours = sp.getFloat("crew_hours", 11.4f).toDouble(),
            clientBidTotal = sp.getFloat("bid_total", 1420.0f).toDouble(),
        )
    }
}

class CoatCrewBidWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetSnapshotStore.read(context)
        val launchIntent = Intent(context, MainActivity::class.java)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(Color(0xFF15171C)))
                        .padding(14.dp)
                        .clickable(actionStartActivity(launchIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = context.getString(R.string.app_name),
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF64B5F6)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = snapshot.projectName,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFF1F3F6)),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        Text(
                            text = "P: ${snapshot.primerGal}g  F: ${snapshot.finishGal}g",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFF4B400)),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.1f hr  •  $%.0f",
                            snapshot.crewHours,
                            snapshot.clientBidTotal,
                        ),
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFD6EAFF)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

class CoatCrewBidWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CoatCrewBidWidget()
}
