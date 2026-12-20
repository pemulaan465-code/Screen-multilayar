package com.example.split4

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import org.json.JSONArray
import org.json.JSONObject

/** Posisi jendela dalam pecahan layar (0..1). */
data class R4(val x: Float, val y: Float, val w: Float, val h: Float)

val DEFAULT_RECTS = listOf(
    R4(0f, 0f, .5f, .5f), R4(.5f, 0f, .5f, .5f),
    R4(0f, .5f, .5f, .5f), R4(.5f, .5f, .5f, .5f)
)

data class Combo(
    val name: String,
    val pkgs: List<String>,
    val manual: Boolean,
    val rects: List<R4>
) {
    val effectiveRects: List<R4> get() = if (manual) rects else DEFAULT_RECTS

    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("pkgs", JSONArray(pkgs))
        put("manual", manual)
        put("rects", JSONArray(rects.map {
            JSONArray(listOf(it.x.toDouble(), it.y.toDouble(), it.w.toDouble(), it.h.toDouble()))
        }))
    }

    companion object {
        fun empty() = Combo("Split 4", List(4) { "" }, false, DEFAULT_RECTS)

        fun fromJson(o: JSONObject): Combo {
            val p = o.getJSONArray("pkgs")
            val r = o.getJSONArray("rects")
            return Combo(
                o.optString("name", "Split 4"),
                List(4) { p.optString(it, "") },
                o.optBoolean("manual", false),
                List(4) { i ->
                    val a = r.getJSONArray(i)
                    R4(
                        a.getDouble(0).toFloat(), a.getDouble(1).toFloat(),
                        a.getDouble(2).toFloat(), a.getDouble(3).toFloat()
                    )
                }
            )
        }
    }
}

object Store {
    private fun sp(c: Context) = c.getSharedPreferences("split4", Context.MODE_PRIVATE)

    fun loadCurrent(c: Context): Combo = try {
        Combo.fromJson(JSONObject(sp(c).getString("current", "") ?: ""))
    } catch (e: Exception) {
        Combo.empty()
    }

    fun saveCurrent(c: Context, combo: Combo) {
        sp(c).edit().putString("current", combo.toJson().toString()).apply()
    }

    fun presets(c: Context): List<Combo> = try {
        val a = JSONArray(sp(c).getString("presets", "[]") ?: "[]")
        List(a.length()) { Combo.fromJson(a.getJSONObject(it)) }
    } catch (e: Exception) {
        emptyList()
    }

    fun savePresets(c: Context, list: List<Combo>) {
        sp(c).edit().putString("presets", JSONArray(list.map { it.toJson() }).toString()).apply()
    }
}

fun appLabel(c: Context, pkg: String): String = try {
    val pm = c.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
} catch (e: Exception) {
    pkg
}

fun installedApps(c: Context): List<Pair<String, String>> {
    val pm = c.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        .filter { it.second != c.packageName }
        .distinctBy { it.second }
        .sortedBy { it.first.lowercase() }
}

fun pinShortcut(c: Context, combo: Combo): Boolean {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(c)) return false
    val intent = Intent(c, LaunchActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .putExtra("combo", combo.toJson().toString())
    val info = ShortcutInfoCompat.Builder(c, "combo_" + System.currentTimeMillis())
        .setShortLabel(combo.name)
        .setIcon(IconCompat.createWithResource(c, R.mipmap.ic_launcher))
        .setIntent(intent)
        .build()
    return ShortcutManagerCompat.requestPinShortcut(c, info, null)
}

object Launcher {
    /** Ukuran layar penuh dalam piksel (otomatis mengikuti resolusi perangkat). */
    fun screenSize(c: Context): Pair<Int, Int> {
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }
    }

    /** Mengembalikan pesan error, atau null jika proses peluncuran dimulai. */
    fun launch(c: Context, combo: Combo): String? {
        val app = c.applicationContext
        val (w, h) = screenSize(c)
        val rects = combo.effectiveRects
        val slots = combo.pkgs.indices.filter { combo.pkgs[it].isNotEmpty() }
        if (slots.isEmpty()) return "Pilih minimal satu aplikasi."

        val handler = Handler(Looper.getMainLooper())
        slots.forEachIndexed { n, i ->
            handler.postDelayed({
                val intent = app.packageManager.getLaunchIntentForPackage(combo.pkgs[i])
                    ?: return@postDelayed
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val r = rects[i]
                val rect = Rect(
                    (r.x * w).toInt().coerceIn(0, w),
                    (r.y * h).toInt().coerceIn(0, h),
                    ((r.x + r.w) * w).toInt().coerceIn(0, w),
                    ((r.y + r.h) * h).toInt().coerceIn(0, h)
                )
                val opts = ActivityOptions.makeBasic()
                opts.setLaunchBounds(rect)
                try { // 5 = WINDOWING_MODE_FREEFORM (API tersembunyi, dilewati jika ditolak)
                    ActivityOptions::class.java
                        .getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                        .invoke(opts, 5)
                } catch (_: Throwable) {
                }
                try {
                    app.startActivity(intent, opts.toBundle())
                } catch (_: Exception) {
                }
            }, n * 500L)
        }
        return null
    }
}
