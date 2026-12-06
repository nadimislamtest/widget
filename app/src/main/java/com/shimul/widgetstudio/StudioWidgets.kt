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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.res.ColorStateList

abstract class BaseStudioWidget : AppWidgetProvider() {
    abstract fun content(context: Context): Triple<String, String, String>
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val (label, defaultTitle, subtitle) = content(context)
        renderStudioCard(context, manager, ids, label, defaultTitle, subtitle)
    }
}

internal fun renderStudioCard(context: Context, manager: AppWidgetManager, ids: IntArray, label: String, title: String, subtitle: String, clickIntent: Intent? = null) {
 val prefs=context.getSharedPreferences("studio_settings",Context.MODE_PRIVATE)
 ids.forEach{id->
  val style=prefs.getString("widget_"+id+"_style",null)?: (prefs.getString("style","Liquid Glass")?:"Liquid Glass")
  val custom=prefs.getString("widget_"+id+"_title",null)?:prefs.getString("title","").orEmpty()
  val shown=if(custom.isBlank())title else custom
  val picked=prefs.getInt("widget_"+id+"_color",prefs.getInt("color",0xFF7654D8.toInt()))
  val alpha=prefs.getInt("widget_"+id+"_alpha",prefs.getInt("bgAlpha",150)).coerceIn(0,255)
  val accentColor=Color.argb(alpha,Color.red(picked),Color.green(picked),Color.blue(picked))
  val bgRes=when(style){"AMOLED"->R.drawable.widget_card_amoled_bg;"Nothing OS"->R.drawable.widget_card_nothing_bg;"Neon"->R.drawable.widget_card_neon_bg;"Minimal"->R.drawable.widget_card_minimal_bg;"One UI"->R.drawable.widget_card_oneui_bg;"OxygenOS"->R.drawable.widget_card_oxygen_bg;"Pixel / Material You"->R.drawable.widget_card_pixel_bg;"Gradient"->R.drawable.widget_card_gradient_bg;"Retro"->R.drawable.widget_card_retro_bg;else->R.drawable.widget_card_bg}
  val accent=when(style){"Neon"->0xFF66F2FF.toInt();"Retro"->0xFFFFD18A.toInt();"Nothing OS","AMOLED"->Color.WHITE;"Pixel / Material You"->0xFFD0BCFF.toInt();"One UI"->0xFFB8C7FF.toInt();"OxygenOS"->0xFFFF8A65.toInt();else->0xFFC4B5FD.toInt()}
  val size=prefs.getInt("widget_"+id+"_size",prefs.getInt("textSize",30)).coerceIn(16,46).toFloat()
  val v=RemoteViews(context.packageName,R.layout.widget_card)
  v.setTextViewText(R.id.widget_label,style.uppercase(Locale.getDefault())+" / "+label);v.setTextViewText(R.id.widget_title,shown);v.setTextViewText(R.id.widget_subtitle,subtitle)
  v.setTextColor(R.id.widget_label,accent);v.setTextColor(R.id.widget_title,Color.WHITE);v.setTextColor(R.id.widget_subtitle,0xFFD6D3E5.toInt())
  v.setTextViewTextSize(R.id.widget_title,android.util.TypedValue.COMPLEX_UNIT_SP,size)
  v.setInt(R.id.widget_root,"setBackgroundResource",bgRes)
  if(Build.VERSION.SDK_INT>=31)v.setColorStateList(R.id.widget_accent,"setBackgroundTintList",ColorStateList.valueOf(accentColor)) else v.setInt(R.id.widget_accent,"setBackgroundColor",accentColor)
  val action=clickIntent?:Intent(context,MainActivity::class.java).putExtra("widget_id",id);action.putExtra("widget_id",id)
  v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(context,id,action,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE));manager.updateAppWidget(id,v)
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
 override fun content(c:Context):Triple<String,String,String>{
  val cal=java.util.Calendar.getInstance();val month=SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(cal.time)
  val first=cal.clone() as java.util.Calendar;first.set(java.util.Calendar.DAY_OF_MONTH,1)
  val offset=(first.get(java.util.Calendar.DAY_OF_WEEK)+5)%7;val days=cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
  val lines=StringBuilder("Mo Tu We Th Fr Sa Su\n")
  for(row in 0..5){for(col in 0..6){val day=row*7+col-offset+1;lines.append(if(day in 1..days)String.format(Locale.US,"%2d",day) else "  ");if(col<6)lines.append(" ")};if(row<5)lines.append("\n")}
  return Triple("FULL MONTH CALENDAR",month,lines.toString())
 }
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
            val color = prefs.getInt("color", 0xFF29233B.toInt())
            val alpha = prefs.getInt("bgAlpha", 150).coerceIn(0,255)
            val bg = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            if (Build.VERSION.SDK_INT >= 31) views.setColorStateList(R.id.widget_photo_root, "setBackgroundTintList", ColorStateList.valueOf(bg)) else views.setInt(R.id.widget_photo_root, "setBackgroundColor", bg)
            val open = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_photo_root, open)
            manager.updateAppWidget(id, views)
        }
    }
}

class FourAppFolderProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = c.getSharedPreferences("folder_apps", Context.MODE_PRIVATE)
        val settings = c.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)
        ids.forEach { id ->
            val views = RemoteViews(c.packageName, R.layout.widget_folder)
            repeat(4) { index ->
                val packageName = prefs.getString("app$index", null)
                val info = try { if (packageName != null) c.packageManager.getApplicationInfo(packageName, 0) else null } catch (_: Exception) { null }
                val label = if (info != null) c.packageManager.getApplicationLabel(info).toString() else "Choose app"
                val textId = listOf(R.id.folder_app1, R.id.folder_app2, R.id.folder_app3, R.id.folder_app4)[index]
                val iconId = listOf(R.id.folder_icon1, R.id.folder_icon2, R.id.folder_icon3, R.id.folder_icon4)[index]
                views.setTextViewText(textId, label)
                if (packageName != null) {
                    try {
                        val drawable = c.packageManager.getApplicationIcon(packageName)
                        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        drawable.setBounds(0, 0, canvas.width, canvas.height)
                        drawable.draw(canvas)
                        views.setImageViewBitmap(iconId, bitmap)
                    } catch (_: Exception) {}
                    val launch = c.packageManager.getLaunchIntentForPackage(packageName)
                    if (launch != null) {
                        views.setOnClickPendingIntent(textId, PendingIntent.getActivity(c, id * 10 + index, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                        views.setOnClickPendingIntent(iconId, PendingIntent.getActivity(c, id * 10 + index + 100, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                    }
                }
            }
            val color = settings.getInt("color", 0xFF7654D8.toInt())
            val alpha = settings.getInt("bgAlpha", 150).coerceIn(0,255)
            val folderBg = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            if (Build.VERSION.SDK_INT >= 31) views.setColorStateList(R.id.folder_root, "setBackgroundTintList", ColorStateList.valueOf(folderBg)) else views.setInt(R.id.folder_root, "setBackgroundColor", folderBg)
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
        val city = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE).getString("weather_city", "Narayanganj") ?: "Narayanganj"
        val prefs = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)
        renderStudioCard(context, manager, ids, "WEATHER · ${city.uppercase(Locale.getDefault())}",
            prefs.getString("weather_cache_temp", "Loading…") ?: "Loading…",
            prefs.getString("weather_cache_desc", "Current conditions · Open-Meteo") ?: "Current conditions")
        refreshWeather(context, manager, ids, city)
    }

    private fun refreshWeather(context: Context, manager: AppWidgetManager, ids: IntArray, city: String) {
        if (ids.isEmpty()) return
        val prefs = context.getSharedPreferences("studio_settings", Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - prefs.getLong("weather_cache_time", 0L) < 20 * 60 * 1000L) return
        Thread {
            try {
                fun fetch(url: String): JSONObject {
                    val connection = URL(url).openConnection() as HttpURLConnection
                    connection.connectTimeout = 6000
                    connection.readTimeout = 6000
                    connection.setRequestProperty("User-Agent", "WidgetStudio/1.0")
                    return try { JSONObject(connection.inputStream.bufferedReader().use { it.readText() }) } finally { connection.disconnect() }
                }
                val geo = fetch("https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(city, "UTF-8")}&count=1&language=en&format=json")
                val first = geo.optJSONArray("results")?.optJSONObject(0) ?: throw Exception("City not found")
                val weather = fetch("https://api.open-meteo.com/v1/forecast?latitude=${first.getDouble("latitude")}&longitude=${first.getDouble("longitude")}&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code&timezone=auto")
                val current = weather.getJSONObject("current")
                val temp = current.optDouble("temperature_2m", Double.NaN)
                val feels = current.optDouble("apparent_temperature", temp)
                val code = current.optInt("weather_code", 0)
                val condition = when(code) { 0 -> "Clear"; 1,2 -> "Mostly clear"; 3 -> "Cloudy"; 45,48 -> "Fog"; 51,53,55,61,63,65,80,81,82 -> "Rain"; 71,73,75,77,85,86 -> "Snow"; 95,96,99 -> "Thunderstorm"; else -> "Current conditions" }
                val temperature = if(temp.isNaN()) "Weather unavailable" else "${temp.toInt()}°C"
                val detail = "$condition · Feels ${if(feels.isNaN()) "—" else "${feels.toInt()}°C"} · Humidity ${current.optInt("relative_humidity_2m")}%"
                prefs.edit().putString("weather_cache_temp", temperature).putString("weather_cache_desc", detail).putLong("weather_cache_time", System.currentTimeMillis()).apply()
                Handler(Looper.getMainLooper()).post {
                    renderStudioCard(context, manager, ids, "WEATHER · ${city.uppercase(Locale.getDefault())}", temperature, detail)
                }
            } catch (_: Exception) {
                // Preserve the last successful reading when offline.
            }
        }.start()
    }
}

class StepCounterWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        if (Build.VERSION.SDK_INT >= 29 && c.checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            renderStudioCard(c, manager, ids, "STEP COUNTER", "Permission needed", "Open Widget Studio to allow activity access")
            return
        }
        val sm = c.getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager
        val sensor = sm.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER)
        if (sensor == null) {
            renderStudioCard(c, manager, ids, "STEP COUNTER", "Not supported", "This device has no step counter sensor")
            return
        }
        val listener = object : android.hardware.SensorEventListener {
            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
            override fun onSensorChanged(event: android.hardware.SensorEvent) {
                val steps = event.values.firstOrNull()?.toLong() ?: 0L
                renderStudioCard(c, manager, ids, "STEP COUNTER", steps.toString(), "Steps recorded since device reboot")
                sm.unregisterListener(this)
            }
        }
        sm.registerListener(listener, sensor, android.hardware.SensorManager.SENSOR_DELAY_NORMAL)
    }
}

class CompassWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val sm = c.getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager
        val sensor = sm.getDefaultSensor(android.hardware.Sensor.TYPE_ORIENTATION)
        if (sensor == null) {
            renderStudioCard(c, manager, ids, "COMPASS", "Unavailable", "Compass sensor not found")
            return
        }
        val listener = object : android.hardware.SensorEventListener {
            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
            override fun onSensorChanged(event: android.hardware.SensorEvent) {
                val degree = ((event.values[0].toInt() % 360) + 360) % 360
                val direction = when ((degree + 22) / 45 % 8) {
                    0 -> "N"; 1 -> "NE"; 2 -> "E"; 3 -> "SE"; 4 -> "S"; 5 -> "SW"; 6 -> "W"; else -> "NW"
                }
                renderStudioCard(c, manager, ids, "COMPASS", "$degree° $direction", "Tap to refresh heading")
                sm.unregisterListener(this)
            }
        }
        sm.registerListener(listener, sensor, android.hardware.SensorManager.SENSOR_DELAY_NORMAL)
    }
}

class ScreenTimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = try { ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.packageName) } catch (_: Exception) { android.app.AppOpsManager.MODE_DEFAULT }
        if (mode != android.app.AppOpsManager.MODE_ALLOWED) {
            val settings = Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
            renderStudioCard(c, manager, ids, "SCREEN TIME", "Grant usage access", "Tap to open Usage Access settings", settings)
            return
        }
        try {
            val now = System.currentTimeMillis()
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.HOUR_OF_DAY,0); set(java.util.Calendar.MINUTE,0); set(java.util.Calendar.SECOND,0); set(java.util.Calendar.MILLISECOND,0) }
            val stats = (c.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager)
                .queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, now)
            val total = stats?.filter { it.packageName != c.packageName }?.sumOf { it.totalTimeInForeground } ?: 0L
            val mins = total / 60000L
            val text = if (mins >= 60) "${mins/60}h ${mins%60}m" else "${mins}m"
            renderStudioCard(c, manager, ids, "SCREEN TIME · TODAY", text, "Total app usage today", Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS))
        } catch (_: Exception) {
            renderStudioCard(c, manager, ids, "SCREEN TIME", "Unavailable", "Check Usage Access permission")
        }
    }
}

class SearchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        renderStudioCard(c, manager, ids, "SEARCH", "Search the web", "Tap to open Android web search", Intent(Intent.ACTION_WEB_SEARCH))
    }
}

class QuickSettingsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val intent = if (Build.VERSION.SDK_INT >= 29) Intent(android.provider.Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)
        renderStudioCard(c, manager, ids, "QUICK SETTINGS", "Internet controls", "Tap to open Wi-Fi and connectivity panel", intent)
    }
}

class MusicWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
        renderStudioCard(c, manager, ids, "MUSIC", "Open music player", "Tap to launch your installed music app", intent)
    }
}

class WallpaperWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        renderStudioCard(c, manager, ids, "WALLPAPER", "Change wallpaper", "Tap to open wallpaper picker", Intent(Intent.ACTION_SET_WALLPAPER))
    }
}

class ContactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val raw = c.getSharedPreferences("studio_settings", Context.MODE_PRIVATE).getString("contact_uri", null)
        if (raw.isNullOrBlank()) {
            renderStudioCard(c, manager, ids, "CONTACT", "Choose a contact", "Open Widget Studio to select a contact")
            return
        }
        try {
            val uri = Uri.parse(raw)
            val cursor = c.contentResolver.query(uri, arrayOf(android.provider.ContactsContract.Contacts.DISPLAY_NAME), null, null, null)
            val name = cursor?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Selected contact"
            renderStudioCard(c, manager, ids, "CONTACT", name, "Tap to open contact", Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            renderStudioCard(c, manager, ids, "CONTACT", "Contact unavailable", "Select the contact again in Widget Studio")
        }
    }
}

class AppShortcutWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        val pkg = c.getSharedPreferences("studio_settings", Context.MODE_PRIVATE).getString("shortcut_package", null)
        val launch = pkg?.let { c.packageManager.getLaunchIntentForPackage(it) }
        val label = try { if (pkg != null) c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg,0)).toString() else "Choose an app" } catch (_: Exception) { "Choose an app" }
        renderStudioCard(c, manager, ids, "APP SHORTCUT", label, "Tap to launch app", launch ?: Intent(c, MainActivity::class.java))
    }
}
