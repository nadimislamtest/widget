package com.shimul.widgetstudio
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Color
abstract class BaseStudioWidget:AppWidgetProvider(){
 abstract fun content(context:Context):Triple<String,String,String>
 override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){
 val (label,defaultTitle,subtitle)=content(context);val p=context.getSharedPreferences("studio_settings",Context.MODE_PRIVATE)
 val title=p.getString("title",defaultTitle).takeUnless{it.isNullOrBlank()}?:defaultTitle;val color=p.getInt("color",0xFF7654D8.toInt());val alpha=p.getInt("alpha",150).coerceIn(0,255)
 ids.forEach{id->val v=RemoteViews(context.packageName,R.layout.widget_card);v.setTextViewText(R.id.widget_label,p.getString("style","WIDGET STUDIO")!!.uppercase(Locale.getDefault())+" / "+label);v.setTextViewText(R.id.widget_title,title);v.setTextViewText(R.id.widget_subtitle,subtitle)
 v.setInt(R.id.widget_root,"setBackgroundColor",Color.argb(alpha,Color.red(color),Color.green(color),Color.blue(color)))
 v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(context,id,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE));manager.updateAppWidget(id,v)}
 }}
class ClockWidgetProvider:BaseStudioWidget(){override fun content(c:Context)=Triple("CLOCK",SimpleDateFormat("h:mm",Locale.getDefault()).format(Date()),SimpleDateFormat("EEEE, d MMMM",Locale.getDefault()).format(Date()))}
class CalendarWidgetProvider:BaseStudioWidget(){override fun content(c:Context)=Triple("CALENDAR",SimpleDateFormat("EEEE",Locale.getDefault()).format(Date()),SimpleDateFormat("d MMMM yyyy",Locale.getDefault()).format(Date()))}
class BatteryWidgetProvider:BaseStudioWidget(){override fun content(c:Context):Triple<String,String,String>{val b=c.registerReceiver(null,android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));val l=b?.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)?:-1;val s=b?.getIntExtra(BatteryManager.EXTRA_SCALE,100)?:100;val n=if(l>=0)l*100/s.coerceAtLeast(1) else 0;return Triple("BATTERY","$n%",if(b?.getIntExtra(BatteryManager.EXTRA_STATUS,-1)==BatteryManager.BATTERY_STATUS_CHARGING)"Charging now" else "Battery level")}}
class QuoteWidgetProvider:BaseStudioWidget(){override fun content(c:Context)=Triple("DAILY THOUGHT","Make today count.","Small steps create big change.")}
class PhotoWidgetProvider:BaseStudioWidget(){override fun content(c:Context)=Triple("PHOTO MEMORY","Your moment","Open Widget Studio to personalize")}
class FourAppFolderProvider:AppWidgetProvider(){
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){val p=c.getSharedPreferences("folder_apps",Context.MODE_PRIVATE);ids.forEach{id->val v=RemoteViews(c.packageName,R.layout.widget_folder);repeat(4){i->val pkg=p.getString("app$i",null);val info=try{if(pkg!=null)c.packageManager.getApplicationInfo(pkg,0)else null}catch(e:Exception){null};val label=if(info!=null)c.packageManager.getApplicationLabel(info).toString()else "Choose app";val view=listOf(R.id.folder_app1,R.id.folder_app2,R.id.folder_app3,R.id.folder_app4)[i];v.setTextViewText(view,label);val launch=if(pkg!=null)c.packageManager.getLaunchIntentForPackage(pkg)else null;if(launch!=null)v.setOnClickPendingIntent(view,PendingIntent.getActivity(c,id*10+i,launch,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))};m.updateAppWidget(id,v)}}
}