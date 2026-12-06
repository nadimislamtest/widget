package com.shimul.widgetstudio
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Color

abstract class BaseStudioWidget : AppWidgetProvider() {
    abstract fun content(context: Context): Triple<String, String, String>

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val (label, defaultTitle, subtitle) = content(context)
        val prefs = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)
        val title = prefs.getString("title", "").takeUnless { it.isNullOrBlank() } ?: defaultTitle
        val color = prefs.getInt("color", 0xFF7654D8.toInt())
        // Use the same bgAlpha key as the customization screen.
        val alpha = prefs.getInt("bgAlpha", 150).coerceIn(0, 255)

        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            views.setTextViewText(R.id.widget_label, prefs.getString("style", "WIDGET STUDIO")!!.uppercase(Locale.getDefault()) + " / " + label)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setInt(
                R.id.widget_root,
                "setBackgroundColor",
                Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            )
            val openApp = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(context, id, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            manager.updateAppWidget(id, views)
        }
    }
}

class ClockWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context) = Triple(
        "CLOCK",
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()),
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    )
}

class CalendarWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context) = Triple(
        "CALENDAR",
        SimpleDateFormat("EEEE", Locale.getDefault()).format(Date()),
        SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date())
    )
}

class BatteryWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context): Triple<String, String, String> {
        val battery = c.registerReceiver(null, IntentFilterCompat.batteryChanged())
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0) level * 100 / scale.coerceAtLeast(1) else 0
        val charging = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_CHARGING
        return Triple("BATTERY", "$percent%", if (charging) "Charging now" else "Battery level")
    }
}

private object IntentFilterCompat {
    fun batteryChanged() = android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)
}

class QuoteWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context) = Triple("DAILY THOUGHT", "Make today count.", "Small steps create big change.")
}

class PhotoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)
        val uri = prefs.getString("photo_uri", null)
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_photo)
            if (uri != null) {
                try { views.setImageViewUri(R.id.widget_photo_image, android.net.Uri.parse(uri)); views.setViewVisibility(R.id.widget_photo_hint, android.view.View.GONE) }
                catch (_: Exception) { views.setTextViewText(R.id.widget_photo_hint, "Choose a photo in Widget Studio"); views.setViewVisibility(R.id.widget_photo_hint, android.view.View.VISIBLE) }
            } else {
                views.setTextViewText(R.id.widget_photo_hint, "Choose a photo in Widget Studio")
            }
            views.setInt(R.id.widget_photo_root, "setBackgroundColor", prefs.getInt("color", 0xFF29233B.toInt()))
            val open = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_photo_root, open)
            manager.updateAppWidget(id, views)
        }
    }
}

class FourAppFolderProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = c.getSharedPreferences("folder_apps", Context.MODE_PRIVATE)
        ids.forEach { id ->
            val views = RemoteViews(c.packageName, R.layout.widget_folder)
            repeat(4) { index ->
                val packageName = prefs.getString("app$index", null)
                val info = try {
                    if (packageName != null) c.packageManager.getApplicationInfo(packageName, 0) else null
                } catch (_: Exception) { null }
                val label = if (info != null) c.packageManager.getApplicationLabel(info).toString() else "Choose app"
                val viewId = listOf(R.id.folder_app1, R.id.folder_app2, R.id.folder_app3, R.id.folder_app4)[index]
                views.setTextViewText(viewId, label)
                val launch = if (packageName != null) c.packageManager.getLaunchIntentForPackage(packageName) else null
                if (launch != null) {
                    views.setOnClickPendingIntent(
                        viewId,
                        PendingIntent.getActivity(c, id * 10 + index, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    )
                }
            }
            manager.updateAppWidget(id, views)
        }
    }
}

class WorldClockWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context) = Triple(
        "WORLD CLOCK · DHAKA",
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()),
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date())
    )
}

class DeviceInfoWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context) = Triple(
        "DEVICE INFO",
        Build.MODEL ?: "Android device",
        "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}"
    )
}

class QuickNoteWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context): Triple<String, String, String> {
        val note = c.getSharedPreferences("studio_notes", Context.MODE_PRIVATE)
            .getString("note", "Tap to add your note") ?: "Tap to add your note"
        return Triple("QUICK NOTE", note.take(70), "Tap widget to edit")
    }
}

class CountdownWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context): Triple<String, String, String> {
        val prefs = c.getSharedPreferences("studio_countdown", Context.MODE_PRIVATE)
        val title = prefs.getString("title", "New Year") ?: "New Year"
        val target = prefs.getLong("target", 1798761600000L)
        val days = ((target - System.currentTimeMillis()) / 86400000L).coerceAtLeast(0)
        return Triple("COUNTDOWN", "$days days", "Until $title")
    }
}
