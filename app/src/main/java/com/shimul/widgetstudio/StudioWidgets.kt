package com.shimul.widgetstudio

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

abstract class BaseStudioWidget : AppWidgetProvider() {
    abstract fun content(context: Context): Triple<String, String, String>
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val (label, title, subtitle) = content(context)
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_card)
            views.setTextViewText(R.id.widget_label, label)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            manager.updateAppWidget(id, views)
        }
    }
}
class ClockWidgetProvider : BaseStudioWidget() {
    override fun content(context: Context) = Triple("WIDGET STUDIO  /  CLOCK", SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()), SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()))
}
class CalendarWidgetProvider : BaseStudioWidget() {
    override fun content(context: Context) = Triple("YOUR CALENDAR", SimpleDateFormat("EEEE", Locale.getDefault()).format(Date()), SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date()))
}
class BatteryWidgetProvider : BaseStudioWidget() {
    override fun content(context: Context): Triple<String, String, String> {
        val battery = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0) level * 100 / scale.coerceAtLeast(1) else 0
        return Triple("DEVICE BATTERY", "$percent%", if (battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_CHARGING) "Charging now" else "Battery level")
    }
}
class QuoteWidgetProvider : BaseStudioWidget() {
    override fun content(context: Context) = Triple("DAILY THOUGHT", "Make today count.", "Small steps create big change.")
}
class PhotoWidgetProvider : BaseStudioWidget() {
    override fun content(context: Context) = Triple("YOUR MOMENT", "A little joy,", "one day at a time  ✦  Add photos in the app")
}
