package com.example.split4

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import org.json.JSONObject

/** Activity transparan untuk shortcut layar utama: meluncurkan kombinasi lalu menutup diri. */
class LaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val combo = Combo.fromJson(JSONObject(intent.getStringExtra("combo") ?: ""))
            Launcher.launch(this, combo)?.let { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        } catch (_: Exception) {
        }
        finish()
    }
}
