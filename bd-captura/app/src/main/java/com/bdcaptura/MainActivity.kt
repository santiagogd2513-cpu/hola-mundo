package com.bdcaptura

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private lateinit var motor: Motor
    private var pidio = false

    private val pide = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { motor.busca() }

    private fun permisos() {
        val f = motor.faltan()
        if (f.isEmpty()) return motor.busca()
        // si ya dijo que no dos veces, Android no vuelve a preguntar: toca por los ajustes
        if (pidio && f.none { shouldShowRequestPermissionRationale(it) }) startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        else { pidio = true; pide.launch(f) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        motor = Motor(applicationContext)
        setContent { Pantalla(motor, ::permisos) { motor.guardaInforme(this) } }
    }

    override fun onStart() { super.onStart(); motor.empieza() }
    override fun onStop() { motor.para(); super.onStop() }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); motor.busca() }

    override fun onWindowFocusChanged(con: Boolean) {
        super.onWindowFocusChanged(con)
        if (con) WindowInsetsControllerCompat(window, window.decorView).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
