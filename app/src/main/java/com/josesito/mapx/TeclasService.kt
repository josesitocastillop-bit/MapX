package com.josesito.mapx

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class TeclasService : AccessibilityService() {

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val prefs = getSharedPreferences("mapx", MODE_PRIVATE)

        if (prefs.getBoolean("esperando_tecla", false)) {
            if (event.action != KeyEvent.ACTION_DOWN) return true
            val nombre = nombreTecla(event.keyCode)
            prefs.edit()
                .putString("ultima_tecla", nombre)
                .putInt("ultimo_codigo", event.keyCode)
                .putBoolean("esperando_tecla", false)
                .apply()
            Toast.makeText(this, "Tecla capturada: $nombre", Toast.LENGTH_SHORT).show()
            return true
        }

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val nombre = nombreTecla(event.keyCode)
            val keymap = prefs.getString("keymap", "") ?: ""
            for (parte in keymap.split(";")) {
                val c = parte.split("|")
                if (c.size == 5 && c[0] == "tocar" && c[1].trim() == nombre) {
                    val x = c[2].toInt() + c[4].toInt() / 2
                    val y = c[3].to
