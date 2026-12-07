from pathlib import Path

root = Path("source/GlassWidgetMaker/app/src/main/kotlin/com/glasswidgets/maker")

# Auto Fit is the only folder layout. The launcher controls widget size.
p = root / "Model.kt"
s = p.read_text()
s = s.replace(
    'val layout: FolderLayout = FolderLayout.L2x2, val folderStyle:',
    'val layout: FolderLayout = FolderLayout.AUTO, val iconPackPackage: String = "", val folderStyle:'
)
s = s.replace(
    'val layout: FolderLayout = FolderLayout.AUTO, val folderStyle:',
    'val layout: FolderLayout = FolderLayout.AUTO, val iconPackPackage: String = "", val folderStyle:'
)
s = s.replace(
    'fun load(c: Context, id: Int): WidgetConfig? = p(c).getString("w$id", null)?.let { runCatching { gson.fromJson(it, WidgetConfig::class.java) }.getOrNull() }',
    'fun load(c: Context, id: Int): WidgetConfig? = p(c).getString("w$id", null)?.let { runCatching { gson.fromJson(it, WidgetConfig::class.java)?.copy(layout = FolderLayout.AUTO, iconPackPackage = gson.fromJson(it, WidgetConfig::class.java)?.iconPackPackage.orEmpty()) }.getOrNull() }'
)
s = s.replace(
    'val r = p(c).getString("pending_$t", null)?.let { runCatching { gson.fromJson(it, WidgetConfig::class.java) }.getOrNull() }',
    'val r = p(c).getString("pending_$t", null)?.let { runCatching { gson.fromJson(it, WidgetConfig::class.java)?.copy(layout = FolderLayout.AUTO, iconPackPackage = gson.fromJson(it, WidgetConfig::class.java)?.iconPackPackage.orEmpty()) }.getOrNull() }'
)
p.write_text(s)

# Icon pack lookup using the common appfilter.xml format.
p = root / "Util.kt"
s = p.read_text()
if "import org.xmlpull.v1.XmlPullParser" not in s:
    s = s.replace("import kotlin.math.*", "import kotlin.math.*\nimport org.xmlpull.v1.XmlPullParser")
start = s.find("data class IconPackInfo(")
if start >= 0:
    s = s[:start]
s += '''
data class IconPackInfo(val pkg: String, val label: String)

object IconPacks {
    fun installed(ctx: Context): List<IconPackInfo> = Apps.installed(ctx).mapNotNull { app ->
        runCatching {
            val res = ctx.packageManager.getResourcesForApplication(app.pkg)
            if (res.getIdentifier("appfilter", "xml", app.pkg) != 0) IconPackInfo(app.pkg, app.label) else null
        }.getOrNull()
    }

    /** Parse appfilter.xml once per widget render, then resolve all requested app icons. */
    fun icons(ctx: Context, appPkgs: List<String>, packPkg: String): Map<String, Drawable> {
        if (packPkg.isBlank() || appPkgs.isEmpty()) return emptyMap()
        return runCatching {
            val res = ctx.packageManager.getResourcesForApplication(packPkg)
            val xmlId = res.getIdentifier("appfilter", "xml", packPkg)
            if (xmlId == 0) return@runCatching emptyMap()
            val wanted = appPkgs.toSet()
            val names = mutableMapOf<String, String>()
            val parser = res.getXml(xmlId)
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component") ?: ""
                    val pkg = wanted.firstOrNull { component.contains("ComponentInfo{$it/") }
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (pkg != null && !drawable.isNullOrBlank()) names[pkg] = drawable
                }
                parser.next()
            }
            parser.close()
            names.mapNotNull { (pkg, name) ->
                val id = res.getIdentifier(name, "drawable", packPkg).takeIf { it != 0 }
                    ?: res.getIdentifier(name, "mipmap", packPkg)
                if (id == 0) null else runCatching { pkg to res.getDrawable(id, ctx.theme) }.getOrNull()
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
'''
p.write_text(s)

# Use cached icon-pack mapping and force auto grid; discard legacy fixed/compact layout behavior.
p = root / "Widgets.kt"
s = p.read_text()
if "import android.graphics.drawable.Drawable" not in s:
    s = s.replace("import android.graphics.*", "import android.graphics.*\nimport android.graphics.drawable.Drawable")
s = s.replace(
    'val apps = c.apps.filter { Apps.icon(ctx, it) != null }',
    'val packedIcons = IconPacks.icons(ctx, c.apps, c.iconPackPackage)\n'
    '        val iconFor: (String) -> Drawable? = { pkg -> packedIcons[pkg] ?: Apps.icon(ctx, pkg) }\n'
    '        val apps = c.apps.filter { iconFor(it) != null }'
)
s = s.replace('apps.take(n * n).mapNotNull { Apps.icon(ctx, it) }', 'apps.take(n * n).mapNotNull { iconFor(it) }')
b = s.find('        if (c.layout.compact) {', s.find('object FolderR'))
if b >= 0:
    e = s.find('        val titleH =', b)
    s = s[:b] + s[e:]
s = s.replace('GridMath.fit(c.layout, apps.size, iw, ih)', 'GridMath.fit(FolderLayout.AUTO, apps.size, iw, ih)')
s = s.replace(
    'Tiles.appIcon(Apps.icon(ctx, pkg)!!, side, c, c.folderStyle)',
    'Tiles.appIcon(iconFor(pkg)!!, side, c, c.folderStyle)'
)
p.write_text(s)

# Editor: remove layout and simulated-resize controls, add icon-pack selector and JSON backup/restore.
p = root / "Editor.kt"
s = p.read_text()
if "import com.google.gson.Gson" not in s:
    s = s.replace("import java.io.File", "import java.io.File\nimport com.google.gson.Gson\nimport android.widget.Toast")
s = s.replace(
    '    var consent by remember { mutableStateOf(false) }',
    '''    var consent by remember { mutableStateOf(false) }
    var iconPacks by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }
    var packMenu by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iconPacks = withContext(Dispatchers.IO) { IconPacks.installed(ctx) } }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            ctx.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                it.write(Gson().toJson(c.copy(layout = FolderLayout.AUTO)))
            }
        }.onSuccess { Toast.makeText(ctx, "Backup saved", Toast.LENGTH_SHORT).show() }
         .onFailure { Toast.makeText(ctx, "Backup failed", Toast.LENGTH_SHORT).show() }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                Gson().fromJson(it, WidgetConfig::class.java)
            }
        }.onSuccess { restored ->
            if (restored != null) {
                c = restored.copy(layout = FolderLayout.AUTO, iconPackPackage = restored.iconPackPackage.orEmpty())
                Toast.makeText(ctx, "Layout restored — tap Save widget", Toast.LENGTH_SHORT).show()
            }
        }.onFailure { Toast.makeText(ctx, "Could not restore this backup", Toast.LENGTH_SHORT).show() }
    }'''
)
start = s.find('            Section("Test resizing") {')
if start >= 0:
    end = s.find('            Section("Style") {', start)
    s = s[:start] + s[end:]
s = s.replace(
    'Text("Layout"); Chips(FolderLayout.values().toList(), c.layout, { it.label }) { c = c.copy(layout = it) }',
    'Text("Layout: Auto Fit — resize the widget on your Home Screen to change its shape.", style = MaterialTheme.typography.bodySmall)'
)
s = s.replace(
    'Text("Folder style"); Chips(FolderStyle.values().toList(), c.folderStyle, { it.label }) { c = c.copy(folderStyle = it) }',
    '''Text("Icon pack")
                    Box {
                        OutlinedButton(onClick = { packMenu = true }) {
                            Text(iconPacks.firstOrNull { it.pkg == c.iconPackPackage }?.label
                                ?: if (c.iconPackPackage.isBlank()) "System icons" else "Selected icon pack")
                        }
                        DropdownMenu(expanded = packMenu, onDismissRequest = { packMenu = false }) {
                            DropdownMenuItem(text = { Text("System icons") }, onClick = {
                                c = c.copy(iconPackPackage = ""); packMenu = false
                            })
                            iconPacks.forEach { pack ->
                                DropdownMenuItem(text = { Text(pack.label) }, onClick = {
                                    c = c.copy(iconPackPackage = pack.pkg); packMenu = false
                                })
                            }
                        }
                    }
                    Text("Folder style"); Chips(FolderStyle.values().toList(), c.folderStyle, { it.label }) { c = c.copy(folderStyle = it) }'''
)
s = s.replace(
    '                    Button({ pickApps = true }) { Text("Add / remove apps") }',
    '''                    Button({ pickApps = true }) { Text("Add / remove apps") }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { backupLauncher.launch("folder-layout-backup.json") }, modifier = Modifier.weight(1f)) { Text("Backup") }
                        OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.weight(1f)) { Text("Restore") }
                    }'''
)
p.write_text(s)
