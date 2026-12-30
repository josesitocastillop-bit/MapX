package com.josesito.mapx

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(18, 18, 18))
            setPadding(48, 48, 48, 48)
        }

        val titulo = TextView(this).apply {
            text = "MapX v0.4"
            textSize = 32f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        raiz.addView(titulo)

        val info = TextView(this).apply {
            text = "1. Da el permiso de flotar\n2. Inicia el panel\n3. Abre tu juego"
            textSize = 18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 48)
        }
        raiz.addView(info)

        val permiso = Button(this).apply {
            text = "1. Dar permiso para flotar"
            textSize = 18f
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Ya tienes el permiso", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                }
            }
        }
        raiz.addView(permiso)

        val iniciar = Button(this).apply {
            text = "2. Iniciar panel flotante"
            textSize = 18f
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Primero da el permiso", Toast.LENGTH_SHORT).show()
                } else {
                    startService(Intent(this@MainActivity, OverlayService::class.java))
                    Toast.makeText(this@MainActivity, "Panel iniciado, abre tu juego", Toast.LENGTH_LONG).show()
                }
            }
        }
        raiz.addView(iniciar)

        setContentView(raiz)
    }
}
