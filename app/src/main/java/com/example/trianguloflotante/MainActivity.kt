package com.example.trianguloflotante

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 128, 64, 64)
        }

        val infoText = TextView(this).apply {
            text = "1. Concede el permiso de superposición.\n2. Presiona 'Iniciar Overlay'.\n3. Mueve y ajusta el cuadro sobre cualquier app."
            textSize = 16f
            setPadding(0, 0, 0, 48)
        }

        val btnStart = Button(this).apply {
            text = "Iniciar Overlay"
            setOnClickListener { checkPermissionAndStart() }
        }

        val btnStop = Button(this).apply {
            text = "Detener Overlay"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
                Toast.makeText(this@MainActivity, "Overlay detenido", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(infoText)
        layout.addView(btnStart)
        layout.addView(btnStop)
        setContentView(layout)
    }

    private fun checkPermissionAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Activa 'Mostrar sobre otras apps'", Toast.LENGTH_LONG).show()
        } else {
            val serviceIntent = Intent(this, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            moveTaskToBack(true)
        }
    }
}
