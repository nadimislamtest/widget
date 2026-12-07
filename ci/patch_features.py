from pathlib import Path

root = Path("source/GlassWidgetMaker/app/src/main/kotlin/com/glasswidgets/maker")

# Folder and contact widgets use responsive auto-fit only.
p = root / "Model.kt"
s = p.read_text()
s = s.replace('val layout: FolderLayout = FolderLayout.L2x2', 'val layout: FolderLayout = FolderLayout.AUTO')
s = s.replace('ANALOG("Analog")', 'ANALOG("Analog"), BOLD("Bold Digital"), COMPACT("Compact"), VERTICAL("Vertical Stack"), DATEFOCUS("Date Focus"), RETRO("Retro Digital"), CLEAN("Clean Minimal"), BIGTIME("Big Time"), NEONEDGE("Neon Edge")')
p.write_text(s)

p = root / "Providers.kt"
s = p.read_text()
s = s.replace(
    'val cfg = Store.load(ctx, id) ?: Look.applyStyle(ctx, WidgetConfig(), Style.GLASS)',
    'val cfg = (Store.load(ctx, id) ?: Look.applyStyle(ctx, WidgetConfig(), Style.GLASS)).let { if (t == WType.FOLDER) it.copy(layout = FolderLayout.AUTO) else it }'
)
p.write_text(s)

# Editor: hide fixed folder layout and simulated resize controls.
p = root / "Editor.kt"
s = p.read_text()
s = s.replace('var c by remember { mutableStateOf(initial) }',
              'var c by remember { mutableStateOf(if (type == WType.FOLDER) initial.copy(layout = FolderLayout.AUTO) else initial) }')
a = s.find('            Section("Test resizing") {')
if a >= 0:
    b = s.find('            Section("Style") {', a)
    if b >= 0:
        s = s[:a] + s[b:]
s = s.replace('Text("Layout"); Chips(FolderLayout.values().toList(), c.layout, { it.label }) { c = c.copy(layout = it) }',
              'Text("Auto fit is enabled. Icons automatically arrange to match the widget size.", style = MaterialTheme.typography.bodySmall)')
p.write_text(s)

# Additional clock presets and Gallery backup/restore actions.
p = root / "Ui.kt"
s = p.read_text()
s = s.replace('import android.content.Context\n', 'import android.content.Context\nimport android.net.Uri\n')
s = s.replace('import androidx.compose.animation.core.*\n',
              'import androidx.compose.animation.core.*\nimport androidx.activity.compose.rememberLauncherForActivityResult\nimport androidx.activity.result.contract.ActivityResultContracts\n')
s = s.replace('''            ClockKind.ANALOG -> c.copy(clockKind = k, showDate = true)
        }''', '''            ClockKind.ANALOG -> c.copy(clockKind = k, showDate = true)
            ClockKind.BOLD -> c.copy(clockKind = k, fontIndex = 2, textScale = 100, showDate = true, showDay = false)
            ClockKind.COMPACT -> c.copy(clockKind = k, fontIndex = 3, textScale = 72, showDate = false, showDay = false, showAmPm = false)
            ClockKind.VERTICAL -> c.copy(clockKind = k, fontIndex = 1, vertical = true, align = 1, showDate = true)
            ClockKind.DATEFOCUS -> c.copy(clockKind = k, fontIndex = 0, textScale = 78, showDate = true, showDay = true, showAmPm = false)
            ClockKind.RETRO -> c.copy(clockKind = k, fontIndex = 5, showDate = true, showDay = false, use24h = true)
            ClockKind.CLEAN -> c.copy(clockKind = k, fontIndex = 0, textScale = 82, showDate = false, showDay = false, showAmPm = false)
            ClockKind.BIGTIME -> c.copy(clockKind = k, fontIndex = 2, textScale = 100, showDate = false, showDay = false, showAmPm = true)
            ClockKind.NEONEDGE -> c.copy(clockKind = k, fontIndex = 5, textScale = 100, showDate = true, showDay = false)
        }''')
needle = '    val apps = remember { Apps.installed(ctx).take(12).map { it.pkg } }'
replacement = '''    val apps = remember { Apps.installed(ctx).take(12).map { it.pkg } }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) runCatching {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(Backup.export(ctx).toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot create backup file")
        }.onSuccess { Toast.makeText(ctx, "Backup saved", Toast.LENGTH_SHORT).show() }
         .onFailure { Toast.makeText(ctx, "Backup failed: ${it.message}", Toast.LENGTH_LONG).show() }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) runCatching {
            ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { Backup.restore(ctx, it.readText()) }
                ?: error("Cannot read backup file")
        }.onSuccess { Toast.makeText(ctx, "Restore complete. ${it} settings restored.", Toast.LENGTH_LONG).show() }
         .onFailure { Toast.makeText(ctx, "Restore failed: ${it.message}", Toast.LENGTH_LONG).show() }
    }'''
s = s.replace(needle, replacement)
s = s.replace('''            Spacer(Modifier.height(8.dp)); Chips(Style.values().toList(), style, { it.label }) { style = it }
        }''', '''            Spacer(Modifier.height(8.dp)); Chips(Style.values().toList(), style, { it.label }) { style = it }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { backupLauncher.launch("GlassWidgetMaker-backup.json") }, modifier = Modifier.weight(1f)) { Text("Backup") }
                Button(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }, modifier = Modifier.weight(1f)) { Text("Restore") }
            }
            Text("Backup includes folder app lists, layouts, clock/contact settings and locally stored contact photos.", style = MaterialTheme.typography.bodySmall)
        }''')
old_folder = '''        item { Header("App folders"); Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(FolderLayout.values()) { l ->
                val (w, h) = Presets.size(l); val c = Presets.folder(l, style, apps)
                PreviewCard(WType.FOLDER, c, w, h, l.label) { pin(WType.FOLDER, c.copy(apps = emptyList())) } } } }'''
new_folder = '''        item { Header("App folders · Auto fit"); Spacer(Modifier.height(8.dp))
            val (w, h) = Presets.size(FolderLayout.L2x2)
            val c = Presets.folder(FolderLayout.AUTO, style, apps)
            PreviewCard(WType.FOLDER, c, w, h, "Auto fit") { pin(WType.FOLDER, c.copy(apps = emptyList(), layout = FolderLayout.AUTO)) } }'''
s = s.replace(old_folder, new_folder)
p.write_text(s)

# Backup every widget configuration plus locally stored contact photos in one JSON file.
(root / "Backup.kt").write_text('''package com.glasswidgets.maker

import android.content.Context
import android.util.Base64
import com.google.gson.Gson
import java.io.File

object Backup {
    private val gson = Gson()

    fun export(ctx: Context): String {
        val prefs = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE).all
        val photos = linkedMapOf<String, String>()
        ctx.filesDir.listFiles()?.filter { it.isFile && it.name.startsWith("ct_") }?.forEach { f ->
            runCatching { photos[f.name] = Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) }
        }
        return gson.toJson(mapOf("format" to "glass-widget-maker-backup", "version" to 1,
            "preferences" to prefs, "contactPhotos" to photos))
    }

    fun restore(ctx: Context, json: String): Int {
        val root = gson.fromJson(json, Map::class.java) ?: error("Invalid backup")
        require(root["format"] == "glass-widget-maker-backup") { "Not a Glass Widget Maker backup" }
        val prefs = root["preferences"] as? Map<*, *> ?: error("Backup has no settings")
        val editor = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE).edit().clear()
        prefs.forEach { (key, value) ->
            val k = key as? String ?: return@forEach
            when (value) {
                is String -> editor.putString(k, value)
                is Boolean -> editor.putBoolean(k, value)
                is Number -> editor.putLong(k, value.toLong())
            }
        }
        check(editor.commit()) { "Could not save restored settings" }
        val photos = root["contactPhotos"] as? Map<*, *> ?: emptyMap<Any, Any>()
        photos.forEach { (nameValue, dataValue) ->
            val name = nameValue as? String ?: return@forEach
            val data = dataValue as? String ?: return@forEach
            if (name.startsWith("ct_") && name.endsWith(".png")) {
                runCatching { File(ctx.filesDir, name).writeBytes(Base64.decode(data, Base64.DEFAULT)) }
            }
        }
        WType.values().forEach { type -> ProviderUtil.ids(ctx, type).forEach { ProviderUtil.update(ctx, it) } }
        return prefs.size
    }
}
''')
