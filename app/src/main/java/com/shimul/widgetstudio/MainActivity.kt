package com.shimul.widgetstudio
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.*
import android.text.*
import java.text.SimpleDateFormat
import java.util.Locale
class MainActivity : Activity() {
 private val bg=0xFF0B0B12.toInt(); private val panel=0xFF1C192B.toInt(); private val purple=0xFFA78BFA.toInt()
 private val prefs by lazy{getSharedPreferences("studio_settings",MODE_PRIVATE)}
 private val styles=listOf("Liquid Glass","Minimal","One UI","OxygenOS","Pixel / Material You","Nothing OS","AMOLED","Neon","Gradient","Retro")
 private val cats=listOf("All","Clock","Calendar","Agenda","Weather","Battery","Photo","Quotes","Countdown","Notes","Device","Shortcuts","Folder")
 private var style="Liquid Glass"; private var color=0xFF7654D8.toInt(); private var bgAlpha=150; private var category="All"; private var searchQuery=""
 private lateinit var catalog:LinearLayout; private lateinit var count:TextView
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=bg;window.navigationBarColor=bg
 if(Build.VERSION.SDK_INT>=28)window.attributes=window.attributes.apply{layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER}
 style=prefs.getString("style",style)?:style;color=prefs.getInt("color",color);bgAlpha=prefs.getInt("bgAlpha",bgAlpha);build();val wid=intent.getIntExtra("widget_id",AppWidgetManager.INVALID_APPWIDGET_ID);if(wid!=AppWidgetManager.INVALID_APPWIDGET_ID)showWidgetEditor(wid)}
 private fun build(){
 val scroll=ScrollView(this).apply{setBackgroundColor(bg);isFillViewport=true}
 val root=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(22),dp(20),dp(30))}
 scroll.addView(root);scroll.setOnApplyWindowInsetsListener{_,i->val t=if(Build.VERSION.SDK_INT>=30)i.getInsets(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.displayCutout()).top else i.systemWindowInsetTop
 val b=if(Build.VERSION.SDK_INT>=30)i.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom else i.systemWindowInsetBottom;root.setPadding(dp(20),dp(22)+t,dp(20),dp(30)+b);i};setContentView(scroll)
 root.addView(txt("WIDGET STUDIO  ✦",12,purple,true));root.addView(txt("Make it yours.",34,Color.WHITE,true).apply{setPadding(0,dp(8),0,dp(4))})
 root.addView(txt("20+ functional widgets • 10 visual styles • battery-conscious updates",13,0xFFB9B5C9.toInt(),false))
 val preview=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(16),dp(18),dp(16));background=shape(color,22,bgAlpha)}
 preview.addView(txt("LIVE PREVIEW  /  $style",10,Color.WHITE,true))
 preview.addView(txt(prefs.getString("title","10:24")?:"10:24",34,Color.WHITE,true).apply{setPadding(0,dp(8),0,0)})
 preview.addView(txt("MONDAY  •  YOUR HOME SCREEN",10,0xFFE5DDFB.toInt(),true));root.addView(preview,margin(22,20))
 heading(root,"CUSTOMIZE")
 root.addView(txt("Design style",12,Color.WHITE,true))
 val ss=Spinner(this).apply{adapter=adapter(styles);setSelection(styles.indexOf(style).coerceAtLeast(0));onItemSelectedListener=listener{style=it;save()}}
 root.addView(ss,margin(8,8))
 root.addView(txt("Widget title / text",12,Color.WHITE,true))
 val edit=EditText(this).apply{setText(prefs.getString("title","10:24"));setTextColor(Color.WHITE);setHintTextColor(0xFF888398.toInt());hint="Enter widget text";setSingleLine();background=shape(panel,14);setPadding(dp(12),0,dp(12),0)}
 edit.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){prefs.edit().putString("title",s.toString()).apply()};override fun afterTextChanged(e:Editable?) {}})
 root.addView(edit,LinearLayout.LayoutParams(-1,dp(50)).apply{topMargin=dp(6);bottomMargin=dp(12)})
 root.addView(txt("Background color",12,Color.WHITE,true))
 val cr=LinearLayout(this).apply{orientation=0}
 listOf(0xFF7654D8.toInt(),0xFF1C2438.toInt(),0xFF101010.toInt(),0xFF167C70.toInt(),0xFFB34B79.toInt(),0xFF315E9E.toInt(),0xFF8A6B35.toInt(),Color.TRANSPARENT).forEach{c->cr.addView(TextView(this).apply{text=if(c==Color.TRANSPARENT)"◌" else " ";gravity=Gravity.CENTER;background=shape(if(c==Color.TRANSPARENT)0xFF383445.toInt() else c,30,255);setOnClickListener{color=c;save();preview.background=shape(color,22,bgAlpha)}},LinearLayout.LayoutParams(dp(38),dp(38)).apply{setMargins(dp(3),dp(8),dp(3),dp(8))})}
 root.addView(cr);val alabel=txt("Background transparency",12,Color.WHITE,true);root.addView(alabel)
 val seek=SeekBar(this).apply{max=255;progress=bgAlpha;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){bgAlpha=p;alabel.text="Background transparency  •  "+(p*100/255)+"%";prefs.edit().putInt("bgAlpha",p).apply();preview.background=shape(color,22,p)};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})}
 root.addView(seek)
 root.addView(txt("Widget text size",12,Color.WHITE,true))
 val sizeSeek=SeekBar(this).apply{max=24;progress=(prefs.getInt("textSize",30)-18).coerceIn(0,24);setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){prefs.edit().putInt("textSize",p+18).apply()};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})}
 root.addView(sizeSeek)
 root.addView(btn("CHOOSE PHOTO FOR PHOTO WIDGET"){choosePhoto()},margin(8,6));root.addView(CheckBox(this).apply{text="Fully transparent background";setTextColor(Color.WHITE);isChecked=bgAlpha==0;setOnCheckedChangeListener{_,v->bgAlpha=if(v)0 else 150;seek.progress=bgAlpha}})
 root.addView(btn("SAVE CUSTOMIZATION"){save();toast("Saved. Add a widget below.")},margin(10,10))
 heading(root,"WIDGET LIBRARY");count=txt("14 functional widget types × 10 styles",12,purple,true);root.addView(count)
 root.addView(Spinner(this).apply{adapter=adapter(cats);onItemSelectedListener=listener{category=it;render() }},margin(8,8))
 val search=EditText(this).apply{hint="Search widgets…";setSingleLine();setTextColor(Color.WHITE);setHintTextColor(0xFF888398.toInt());background=shape(panel,14);setPadding(dp(12),0,dp(12),0);addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){searchQuery=s?.toString().orEmpty();render()};override fun afterTextChanged(e:Editable?){} })}
 root.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(8)})
 catalog=LinearLayout(this).apply{orientation=1};root.addView(catalog);render()
 heading(root,"4-APP FOLDER");root.addView(txt("Choose four installed apps and add a compact folder widget to your home screen.",13,0xFFB9B5C9.toInt(),false))
 root.addView(btn("SET UP 4-APP FOLDER"){chooseApps()},margin(10,20))
 heading(root,"ADD TO HOME SCREEN");root.addView(txt("Tap ADD beside a design, then confirm Android's pin prompt. Or long-press your home screen → Widgets → Widget Studio.",13,0xFFB9B5C9.toInt(),false))
 heading(root,"LOCK SCREEN COMPATIBILITY");root.addView(txt("Lock-screen app widgets are controlled by Android and the device maker. Standard Android 5+ app widgets are home-screen widgets; lock-screen placement is not universally available to third-party apps.",12,0xFFAAA4BC.toInt(),false))
 }
 private fun render(){
  if(!::catalog.isInitialized)return
  catalog.removeAllViews()
  val items=listOf(
   Triple("Digital Clock","Clock","clock"),Triple("World Clock — Dhaka","Clock","world"),
   Triple("Date & Time","Clock","date"),Triple("Calendar","Calendar","calendar"),
   Triple("Upcoming Agenda","Agenda","agenda"),Triple("Weather","Weather","weather"),
   Triple("Battery Status","Battery","battery"),Triple("Device Information","Device","device"),
   Triple("Photo Frame","Photo","photo"),Triple("Daily Quote","Quotes","quote"),
   Triple("Quick Note","Notes","note"),Triple("Countdown","Countdown","countdown"),
   Triple("Four-App Folder","Folder","folder"),Triple("Full Month Calendar","Calendar","month"),
   Triple("Step Counter","Device","steps"),Triple("Compass","Device","compass"),Triple("Screen Time","Device","screen_time"),
   Triple("Web Search","Shortcuts","search"),Triple("Internet Controls","Shortcuts","quick_settings"),
   Triple("App Shortcut","Shortcuts","app_shortcut"),Triple("Wallpaper Picker","Shortcuts","wallpaper")
  ).filter{(category=="All"||it.second==category)&&(searchQuery.isBlank()||it.first.contains(searchQuery,true)||it.second.contains(searchQuery,true))}
  count.text=items.size.toString()+" functional widget designs • 10 visual styles"
  items.forEach{item->
   val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(10),dp(8),dp(10));background=shape(panel,14)}
   val col=LinearLayout(this).apply{orientation=1}
   col.addView(txt(item.first,14,Color.WHITE,true))
   col.addView(txt(item.second+" • "+style+" style",10,0xFFAAA4BC.toInt(),false))
   row.addView(col,LinearLayout.LayoutParams(0,-2,1f))
   row.addView(btn("ADD"){addWidget(item.first,item.second)},LinearLayout.LayoutParams(dp(72),dp(38)))
   catalog.addView(row,margin(0,0).apply{bottomMargin=dp(7)})
  }
 }
 
 private fun showWidgetEditor(widgetId:Int){
  val box=LinearLayout(this).apply{orientation=1;setPadding(dp(18),0,dp(18),0)}
  val stylePick=Spinner(this).apply{adapter=adapter(styles)}
  val oldStyle=prefs.getString("widget_"+widgetId+"_style",style)?:style
  stylePick.setSelection(styles.indexOf(oldStyle).coerceAtLeast(0))
  val title=EditText(this).apply{hint="Widget title (blank = default)";setText(prefs.getString("widget_"+widgetId+"_title","")?:"")}
  val palette=listOf("Purple","Blue","Teal","Rose","Amber","White","Black")
  val paletteColors=listOf(0xFF7654D8.toInt(),0xFF315E9E.toInt(),0xFF167C70.toInt(),0xFFB34B79.toInt(),0xFF8A6B35.toInt(),0xFFFFFFFF.toInt(),0xFF101010.toInt())
  val colorPick=Spinner(this).apply{adapter=adapter(palette);setSelection(paletteColors.indexOf(prefs.getInt("widget_"+widgetId+"_color",prefs.getInt("color",0xFF7654D8.toInt()))).coerceAtLeast(0))}
  val alpha=SeekBar(this).apply{max=255;progress=prefs.getInt("widget_"+widgetId+"_alpha",bgAlpha)}
  val size=SeekBar(this).apply{max=30;progress=(prefs.getInt("widget_"+widgetId+"_size",30)-16).coerceIn(0,30)}
  box.addView(txt("Style",12,Color.WHITE,true));box.addView(stylePick);box.addView(txt("Custom title",12,Color.WHITE,true));box.addView(title);box.addView(txt("Background color",12,Color.WHITE,true));box.addView(colorPick);box.addView(txt("Background opacity",12,Color.WHITE,true));box.addView(alpha);box.addView(txt("Text size",12,Color.WHITE,true));box.addView(size)
  android.app.AlertDialog.Builder(this).setTitle("Customize this widget").setView(box).setNegativeButton("Cancel",null).setNeutralButton("Reset"){_,_->prefs.edit().remove("widget_"+widgetId+"_style").remove("widget_"+widgetId+"_title").remove("widget_"+widgetId+"_alpha").remove("widget_"+widgetId+"_size").remove("widget_"+widgetId+"_color").apply();refreshWidget(widgetId)}.setPositiveButton("Save"){_,_->prefs.edit().putString("widget_"+widgetId+"_style",stylePick.selectedItem.toString()).putString("widget_"+widgetId+"_title",title.text.toString()).putInt("widget_"+widgetId+"_alpha",alpha.progress).putInt("widget_"+widgetId+"_size",size.progress+16).putInt("widget_"+widgetId+"_color",paletteColors[colorPick.selectedItemPosition]).apply();refreshWidget(widgetId)}.show()
 }
 private fun refreshWidget(id:Int){val info=AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?:return;sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(info.provider).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))}

 private fun choosePhoto(){
  val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{
   addCategory(Intent.CATEGORY_OPENABLE);type="image/*"
   addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
  }
  startActivityForResult(intent,731)
 }
 @Deprecated("Use Activity Result API")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(resultCode!=RESULT_OK)return
  val uri=data?.data ?: return
  if(requestCode==731){
   try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){}
   prefs.edit().putString("photo_uri",uri.toString()).apply()
   val manager=AppWidgetManager.getInstance(this)
   val ids=manager.getAppWidgetIds(ComponentName(this,PhotoWidgetProvider::class.java))
   if(ids.isNotEmpty())PhotoWidgetProvider().onUpdate(this,manager,ids)
   pin(PhotoWidgetProvider::class.java)
   toast("Photo saved for your photo widget")
  }else if(requestCode==732){
   try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){}
   prefs.edit().putString("contact_uri",uri.toString()).apply()
   pin(ContactWidgetProvider::class.java)
  }
 }

 private fun addWidget(name:String, category:String){
  save()
  when(category){
   "Clock" -> pin(when(name){"World Clock — Dhaka"->WorldClockWidgetProvider::class.java;"Date & Time"->DateWidgetProvider::class.java;else->ClockWidgetProvider::class.java})
   "Calendar" -> pin(CalendarWidgetProvider::class.java)
   "Agenda" -> {
    if(Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED){
     requestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR),742)
    }else pin(AgendaWidgetProvider::class.java)
   }
   "Weather" -> {
    val field=EditText(this).apply{hint="City (e.g. Narayanganj)";setText(prefs.getString("weather_city","Narayanganj"))}
    android.app.AlertDialog.Builder(this).setTitle("Weather location").setMessage("Uses Open-Meteo. No location permission needed.").setView(field)
     .setNegativeButton("Cancel",null).setPositiveButton("Save & add"){_,_->val city=field.text.toString().trim().ifBlank{"Narayanganj"};prefs.edit().putString("weather_city",city).apply();pin(WeatherWidgetProvider::class.java)}.show()
   }
   "Battery" -> pin(BatteryWidgetProvider::class.java)
   "Device" -> pin(DeviceInfoWidgetProvider::class.java)
   "Photo" -> { if(prefs.getString("photo_uri",null)==null) choosePhoto(); pin(PhotoWidgetProvider::class.java) }
   "Quotes" -> pin(QuoteWidgetProvider::class.java)
   "Notes" -> {
    val field=EditText(this).apply{hint="Write a short note";setTextColor(Color.WHITE)}
    android.app.AlertDialog.Builder(this).setTitle("Quick note").setView(field)
     .setNegativeButton("Cancel",null).setPositiveButton("Save & add"){_,_->getSharedPreferences("studio_notes",MODE_PRIVATE).edit().putString("note",field.text.toString()).apply();pin(QuickNoteWidgetProvider::class.java)}.show()
   }
   "Countdown" -> {
    val box=LinearLayout(this).apply{orientation=1;setPadding(dp(18),0,dp(18),0)}
    val title=EditText(this).apply{hint="Event name";setText("My event")}
    val date=EditText(this).apply{hint="Target date (YYYY-MM-DD)";setText("2027-01-01")}
    box.addView(title);box.addView(date)
    android.app.AlertDialog.Builder(this).setTitle("Set countdown").setView(box)
     .setNegativeButton("Cancel",null).setPositiveButton("Save & add"){_,_->
      try{val parsed=SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(date.text.toString())!!;getSharedPreferences("studio_countdown",MODE_PRIVATE).edit().putString("title",title.text.toString()).putLong("target",parsed.time).apply();pin(CountdownWidgetProvider::class.java)}catch(_:Exception){toast("Use date format YYYY-MM-DD")}
     }.show()
   }
   "Folder" -> chooseApps()
   "Shortcuts" -> when(name){
    "Web Search" -> pin(SearchWidgetProvider::class.java)
    "Internet Controls" -> pin(QuickSettingsWidgetProvider::class.java)
    "App Shortcut" -> chooseSingleApp()
    "Wallpaper Picker" -> pin(WallpaperWidgetProvider::class.java)
   }
   "Device" -> when(name){
    "Step Counter" -> if(Build.VERSION.SDK_INT>=29 && checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(android.Manifest.permission.ACTIVITY_RECOGNITION),743) else pin(StepCounterWidgetProvider::class.java)
    "Compass" -> pin(CompassWidgetProvider::class.java)
    "Screen Time" -> pin(ScreenTimeWidgetProvider::class.java)
    else -> pin(DeviceInfoWidgetProvider::class.java)
   }
  }
 }
 override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults)
  if(requestCode==742){if(grantResults.isNotEmpty()&&grantResults[0]==PackageManager.PERMISSION_GRANTED)pin(AgendaWidgetProvider::class.java)else toast("Calendar permission is needed to show upcoming events")}
  if(requestCode==743){if(grantResults.isNotEmpty()&&grantResults[0]==PackageManager.PERMISSION_GRANTED)pin(StepCounterWidgetProvider::class.java)else toast("Activity permission is needed for step counting")}
 }

 private fun chooseSingleApp(){
  val pm=packageManager
  val apps=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),PackageManager.MATCH_ALL)
   .mapNotNull{val pkg=it.activityInfo?.packageName?:return@mapNotNull null;if(pkg==packageName)null else it.loadLabel(pm).toString() to pkg}
   .distinctBy{it.second}.sortedBy{it.first.lowercase()}
  if(apps.isEmpty()){toast("No apps found");return}
  android.app.AlertDialog.Builder(this).setTitle("Choose an app shortcut")
   .setItems(apps.map{it.first}.toTypedArray()){_,which->
    prefs.edit().putString("shortcut_package",apps[which].second).apply()
    pin(AppShortcutWidgetProvider::class.java)
   }.setNegativeButton("Cancel",null).show()
 }

 private fun chooseApps(){val pm=packageManager;val apps=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),PackageManager.MATCH_ALL).mapNotNull{val pkg=it.activityInfo?.packageName?:return@mapNotNull null;if(pkg==packageName)null else it.loadLabel(pm).toString() to pkg}.distinctBy{it.second}.sortedBy{it.first.lowercase()}
 if(apps.isEmpty()){toast("No apps found");return};val box=LinearLayout(this).apply{orientation=1;setPadding(dp(16),0,dp(16),0)};val spinners=ArrayList<Spinner>()
 repeat(4){i->box.addView(txt("App "+(i+1),12,Color.WHITE,true));spinners.add(Spinner(this).apply{adapter=adapter(apps.map{it.first});setSelection(i.coerceAtMost(apps.lastIndex))}.also{box.addView(it)})}
 android.app.AlertDialog.Builder(this).setTitle("Choose four apps").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Add folder"){_,_->val p=getSharedPreferences("folder_apps",MODE_PRIVATE).edit();spinners.forEachIndexed{i,s->p.putString("app$i",apps[s.selectedItemPosition].second)};p.apply();pin(FourAppFolderProvider::class.java)}.show()
 }
 private fun save(){
  prefs.edit().putString("style",style).putInt("color",color).putInt("bgAlpha",bgAlpha).apply()
  // Refresh only placed widgets. No service, polling loop, or always-on process.
  val manager=AppWidgetManager.getInstance(this)
  val providers=listOf(
   ClockWidgetProvider::class.java,CalendarWidgetProvider::class.java,BatteryWidgetProvider::class.java,
   QuoteWidgetProvider::class.java,PhotoWidgetProvider::class.java,WorldClockWidgetProvider::class.java,FourAppFolderProvider::class.java,
   DeviceInfoWidgetProvider::class.java,QuickNoteWidgetProvider::class.java,CountdownWidgetProvider::class.java,
   DateWidgetProvider::class.java,AgendaWidgetProvider::class.java,WeatherWidgetProvider::class.java,StepCounterWidgetProvider::class.java,CompassWidgetProvider::class.java,ScreenTimeWidgetProvider::class.java,SearchWidgetProvider::class.java,QuickSettingsWidgetProvider::class.java,MusicWidgetProvider::class.java,ContactWidgetProvider::class.java,AppShortcutWidgetProvider::class.java,WallpaperWidgetProvider::class.java
  )
  providers.forEach{provider->
   val ids=manager.getAppWidgetIds(ComponentName(this,provider))
   if(ids.isNotEmpty())try{provider.getDeclaredConstructor().newInstance().onUpdate(this,manager,ids)}catch(_:Exception){}
  }
 }
 private fun pin(c:Class<*>){if(Build.VERSION.SDK_INT>=26){val m=getSystemService(AppWidgetManager::class.java);if(m.isRequestPinAppWidgetSupported)m.requestPinAppWidget(ComponentName(this,c),null,null)else toast("Open Home screen → Widgets → Widget Studio")}else toast("Long-press home screen and choose Widgets")}
 private fun heading(r:LinearLayout,s:String){r.addView(txt(s,11,purple,true).apply{setPadding(0,dp(14),0,dp(8))})}
 private fun adapter(a:List<String>)=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,a)
 private fun listener(f:(String)->Unit)=object:AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:AdapterView<*>?){};override fun onItemSelected(p:AdapterView<*>?,v:android.view.View?,i:Int,id:Long){if(i>=0)f(p?.getItemAtPosition(i).toString())}}
 private fun btn(s:String,f:()->Unit)=Button(this).apply{text=s;textSize=11f;isAllCaps=false;setTextColor(Color.WHITE);background=shape(0xFF7654D8.toInt(),13);setOnClickListener{f()}}
 private fun txt(s:String,z:Int,c:Int,b:Boolean)=TextView(this).apply{text=s;textSize=z.toFloat();setTextColor(c);if(b)setTypeface(typeface,Typeface.BOLD)}
 private fun shape(c:Int,r:Int,a:Int=255)=GradientDrawable().apply{setColor(Color.argb(a,Color.red(c),Color.green(c),Color.blue(c)));cornerRadius=dp(r).toFloat();setStroke(dp(1),0x22FFFFFF)}
 private fun margin(t:Int=0,b:Int=0)=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(t);bottomMargin=dp(b)}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
}