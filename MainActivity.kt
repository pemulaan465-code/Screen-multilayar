package com.example.split4

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val Bg = Color(0xFF1C1B1F)
private val SlotBg = Color(0xFF4A4458)
private val Panel = Color(0xFF2B2930)
private val Lilac = Color(0xFFD0BCFF)
private val LilacLight = Color(0xFFE8DEF8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { App() } }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var combo by remember { mutableStateOf(Store.loadCurrent(ctx)) }
    var presets by remember { mutableStateOf(Store.presets(ctx)) }
    var name by remember { mutableStateOf("Split 4") }
    var picking by remember { mutableIntStateOf(-1) }

    LaunchedEffect(combo) { Store.saveCurrent(ctx, combo) }

    fun toast(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show()
    fun go(c: Combo) {
        Launcher.launch(ctx, c)?.let { toast(it) }
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.Menu, null) }, label = { Text("Layar terbagi") }
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.Star, null) }, label = { Text("Peluncur") }
                )
            }
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tab == 0) {
                SplitTab(
                    combo = combo,
                    onCombo = { combo = it },
                    name = name,
                    onName = { name = it },
                    onPick = { picking = it },
                    onLaunch = { go(combo) },
                    onShortcut = {
                        val c = combo.copy(name = name.ifBlank { "Split 4" })
                        if (c.pkgs.all { it.isEmpty() }) {
                            toast("Pilih minimal satu aplikasi.")
                        } else {
                            presets = presets + c
                            Store.savePresets(ctx, presets)
                            if (!pinShortcut(ctx, c)) toast("Launcher tidak mendukung shortcut. Kombinasi tetap disimpan di Peluncur.")
                        }
                    }
                )
            } else {
                LauncherTab(
                    presets = presets,
                    onLaunch = { go(it) },
                    onLoad = { combo = it; name = it.name; tab = 0 },
                    onDelete = { idx ->
                        presets = presets.filterIndexed { i, _ -> i != idx }
                        Store.savePresets(ctx, presets)
                    }
                )
            }
        }
    }

    if (picking >= 0) {
        val idx = picking
        AppPicker(
            onDismiss = { picking = -1 },
            onPick = { pkg ->
                combo = combo.copy(pkgs = combo.pkgs.toMutableList().also { it[idx] = pkg })
                picking = -1
            }
        )
    }
}

@Composable
fun SplitTab(
    combo: Combo,
    onCombo: (Combo) -> Unit,
    name: String,
    onName: (String) -> Unit,
    onPick: (Int) -> Unit,
    onLaunch: () -> Unit,
    onShortcut: () -> Unit
) {
    val ctx = LocalContext.current
    val (sw, sh) = remember { Launcher.screenSize(ctx) }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.height(200.dp).aspectRatio(sw.toFloat() / sh.toFloat())) {
            drawRect(Panel)
            val colors = listOf(Lilac, Color(0xFF80CBC4), Color(0xFFFFB74D), Color(0xFFEF9A9A))
            combo.effectiveRects.forEachIndexed { i, r ->
                val tl = Offset(r.x * size.width, r.y * size.height)
                val sz = Size(r.w * size.width, r.h * size.height)
                val active = combo.pkgs[i].isNotEmpty()
                drawRect(colors[i], tl, sz, alpha = if (active) 0.55f else 0.12f)
                drawRect(colors[i], tl, sz, style = Stroke(2f))
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Ukuran jendela:", color = LilacLight)
        FilterChip(selected = !combo.manual, onClick = { onCombo(combo.copy(manual = false)) }, label = { Text("Otomatis") })
        FilterChip(selected = combo.manual, onClick = { onCombo(combo.copy(manual = true)) }, label = { Text("Manual") })
    }

    combo.pkgs.forEachIndexed { i, pkg ->
        SlotRow(
            i, pkg,
            onPick = { onPick(i) },
            onClear = { onCombo(combo.copy(pkgs = combo.pkgs.toMutableList().also { it[i] = "" })) }
        )
        if (combo.manual && pkg.isNotEmpty()) {
            RectEditor(combo.rects[i]) { nr ->
                onCombo(combo.copy(rects = combo.rects.toMutableList().also { it[i] = nr }))
            }
        }
    }

    OutlinedTextField(
        value = name, onValueChange = onName, singleLine = true,
        label = { Text("Nama kombinasi") }, modifier = Modifier.fillMaxWidth()
    )
    OutlinedButton(onClick = onShortcut, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Home, null)
        Text("  Tambahkan ke layar utama")
    }
    Button(onClick = onLaunch, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.PlayArrow, null)
        Text("  Luncurkan")
    }

    Column(Modifier.fillMaxWidth().background(Panel).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Syarat agar 4 jendela tampil", fontWeight = FontWeight.Bold, color = LilacLight)
        Text(
            "Aktifkan \"Enable freeform windows\" dan \"Force activities to be resizable\" " +
                "di Opsi Pengembang, lalu restart ponsel.",
            fontSize = 13.sp, color = Color(0xFFCAC4D0)
        )
        TextButton(onClick = {
            try {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            } catch (_: Exception) {
            }
        }) { Text("Buka Opsi Pengembang") }
    }
}

@Composable
fun SlotRow(i: Int, pkg: String, onPick: () -> Unit, onClear: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(SlotBg)
            .clickable(onClick = onPick)
            .heightIn(min = 64.dp)
            .padding(start = 20.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (pkg.isEmpty()) "Aplikasi ${i + 1}" else appLabel(ctx, pkg),
            color = LilacLight, fontWeight = FontWeight.Bold, fontSize = 18.sp,
            maxLines = 1, modifier = Modifier.weight(1f)
        )
        IconButton(onClick = if (pkg.isEmpty()) onPick else onClear) {
            Icon(if (pkg.isEmpty()) Icons.Default.Add else Icons.Default.Close, null, tint = Lilac)
        }
    }
}

@Composable
fun RectEditor(r: R4, onChange: (R4) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 12.dp, vertical = 4.dp)) {
        LabeledSlider("X", r.x, 0f..1f) { onChange(r.copy(x = it)) }
        LabeledSlider("Y", r.y, 0f..1f) { onChange(r.copy(y = it)) }
        LabeledSlider("Lebar", r.w, 0.1f..1f) { onChange(r.copy(w = it)) }
        LabeledSlider("Tinggi", r.h, 0.1f..1f) { onChange(r.copy(h = it)) }
    }
}

@Composable
fun LabeledSlider(label: String, v: Float, range: ClosedFloatingPointRange<Float>, onV: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label ${(v * 100).roundToInt()}%", Modifier.width(96.dp), fontSize = 12.sp, color = LilacLight)
        Slider(value = v.coerceIn(range.start, range.endInclusive), onValueChange = onV, valueRange = range, modifier = Modifier.weight(1f))
    }
}

@Composable
fun LauncherTab(
    presets: List<Combo>,
    onLaunch: (Combo) -> Unit,
    onLoad: (Combo) -> Unit,
    onDelete: (Int) -> Unit
) {
    val ctx = LocalContext.current
    if (presets.isEmpty()) {
        Text(
            "Belum ada kombinasi. Pilih aplikasi di tab Layar terbagi, lalu tekan \"Tambahkan ke layar utama\" untuk menyimpannya di sini.",
            color = Color(0xFFCAC4D0)
        )
    }
    presets.forEachIndexed { idx, p ->
        Row(
            Modifier.fillMaxWidth().background(SlotBg).clickable { onLoad(p) }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(p.name, fontWeight = FontWeight.Bold, color = LilacLight, fontSize = 17.sp)
                Text(
                    p.pkgs.filter { it.isNotEmpty() }.joinToString(", ") { appLabel(ctx, it) },
                    fontSize = 12.sp, color = Color(0xFFCAC4D0), maxLines = 2
                )
            }
            IconButton(onClick = { onLaunch(p) }) { Icon(Icons.Default.PlayArrow, null, tint = Lilac) }
            IconButton(onClick = { onDelete(idx) }) { Icon(Icons.Default.Delete, null, tint = Lilac) }
        }
    }
}

@Composable
fun AppPicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    val apps = remember { installedApps(ctx) }
    var q by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
        title = { Text("Pilih aplikasi") },
        text = {
            Column {
                OutlinedTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    placeholder = { Text("Cari") }, modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(apps.filter { it.first.contains(q, ignoreCase = true) }) { app ->
                        Text(
                            app.first,
                            Modifier.fillMaxWidth().clickable { onPick(app.second) }.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    )
}
