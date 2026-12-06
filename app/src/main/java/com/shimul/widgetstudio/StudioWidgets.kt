package com.shimul.widgetstudio
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ContentUris
import android.provider.CalendarContract
import android.net.Uri
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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

class DateWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context) = Triple(
        "DATE & TIME",
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
        SimpleDateFormat("h:mm a · yyyy", Locale.getDefault()).format(Date())
    )
}

class AgendaWidgetProvider : BaseStudioWidget() {
    override fun content(c: Context): Triple<String, String, String> {
        if (Build.VERSION.SDK_INT >= 23 && c.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            return Triple("UPCOMING AGENDA", "Permission needed", "Open Widget Studio to grant calendar access")
        return try {
            val now = System.currentTimeMillis()
            val cursor = c.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART),
                "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DELETED}=0",
                arrayOf(now.toString()),
                CalendarContract.Events.DTSTART + " ASC"
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    val title = it.getString(0) ?: "Untitled event"
                    val time = SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(Date(it.getLong(1)))
                    Triple("UPCOMING AGENDA", title.take(48), time)
                } else Triple("UPCOMING AGENDA", "Nothing scheduled", "Your calendar is clear")
            } ?: Triple("UPCOMING AGENDA", "No calendar found", "Add an event to your calendar")
        } catch (_: Exception) {
            Triple("UPCOMING AGENDA", "Calendar unavailable", "Check calendar permission")
        }
    }
}

class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)
        val city = prefs.getString("weather_city", "Narayanganj") ?: "Narayanganj"
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            views.setTextViewText(R.id.widget_label, "WEATHER · ${city.uppercase(Locale.getDefault())}")
            views.setTextViewText(R.id.widget_title, prefs.getString("weather_cache_temp", "Tap to refresh") ?: "Tap to refresh")
            views.setTextViewText(R.id.widget_subtitle, prefs.getString("weather_cache_desc", "Current weather · Open-Meteo") ?: "Current weather")
            views.setInt(R.id.widget_root, "setBackgroundColor", Color.argb(
                prefs.getInt("bgAlpha", 150).coerceIn(0,255),
                Color.red(prefs.getInt("color",0xFF7654D8.toInt())),
                Color.green(prefs.getInt("color",0xFF7654D8.toInt())),
                Color.blue(prefs.getInt("color",0xFF7654D8.toInt()))
            ))
            val refresh = Intent(context, WeatherWidgetProvider::class.java).setAction("com.shimul.widgetstudio.REFRESH_WEATHER")
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getBroadcast(context,id,refresh,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            manager.updateAppWidget(id, views)
        }
        refreshWeather(context, manager, ids, city)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.shimul.widgetstudio.REFRESH_WEATHER") {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
            val city = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE).getString("weather_city","Narayanganj") ?: "Narayanganj"
            refreshWeather(context, manager, ids, city)
        }
    }

    private fun refreshWeather(context: Context, manager: AppWidgetManager, ids: IntArray, city: String) {
        if (ids.isEmpty()) return
        Thread {
            try {
                fun get(url: String): JSONObject {
                    val connection = URL(url).openConnection() as HttpURLConnection
                    connection.connectTimeout = 6000
                    connection.readTimeout = 6000
                    connection.setRequestProperty("User-Agent", "WidgetStudio/1.0")
                    return try { JSONObject(connection.inputStream.bufferedReader().use { it.readText() }) } finally { connection.disconnect() }
                }
                val encoded = URLEncoder.encode(city, "UTF-8")
                val geo = get("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                val first = geo.optJSONArray("results")?.optJSONObject(0) ?: throw Exception("City not found")
                val lat = first.getDouble("latitude")
                val lon = first.getDouble("longitude")
                val weather = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto")
                val current = weather.getJSONObject("current")
                val temp = current.optDouble("temperature_2m", Double.NaN)
                val feels = current.optDouble("apparent_temperature", temp)
                val code = current.optInt("weather_code", 0)
                val condition = when(code){0->"Clear";1,2->"Mostly clear";3->"Cloudy";45,48->"Fog";51,53,55,61,63,65,80,81,82->"Rain";71,73,75,77,85,86->"Snow";95,96,99->"Thunderstorm";else->"Current conditions"}
                val tempText = if(temp.isNaN()) "Weather unavailable" else "${temp.toInt()}°C"
                val detail = "$condition · Feels ${if(feels.isNaN()) "—" else "${feels.toInt()}°C"} · Humidity ${current.optInt("relative_humidity_2m")}%"
                val p = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE).edit()
                    .putString("weather_cache_temp",tempText).putString("weather_cache_desc",detail).putLong("weather_cache_time",System.currentTimeMillis()).apply()
                Handler(Looper.getMainLooper()).post { ids.forEach { id ->
                    val views=RemoteViews(context.packageName,R.layout.widget_card)
                    views.setTextViewText(R.id.widget_label,"WEATHER · ${city.uppercase(Locale.getDefault())}")
                    views.setTextViewText(R.id.widget_title,tempText)
                    views.setTextViewText(R.id.widget_subtitle,detail)
                    val color=context.getSharedPreferences("studio_settings",Context.MODE_PRIVATE).getInt("color",0xFF7654D8.toInt())
                    val alpha=context.getSharedPreferences("studio_settings",Context.MODE_PRIVATE).getInt("bgAlpha",150).coerceIn(0,255)
                    views.setInt(R.id.widget_root,"setBackgroundColor",Color.argb(alpha,Color.red(color),Color.green(color),Color.blue(color)))
                    val refresh=Intent(context,WeatherWidgetProvider::class.java).setAction("com.shimul.widgetstudio.REFRESH_WEATHER")
                    views.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getBroadcast(context,id,refresh,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                    manager.updateAppWidget(id,views)
                }}
            } catch (_: Exception) {
                // Keep the last successful reading visible when offline.
            }
        }.start()
    }
}
