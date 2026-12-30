package com.josesito.mapx

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var botonM: TextView? = null
    private var menu: LinearLayout? = null
    private var barraEditar: LinearLayout? = null
    private var panelSensi: LinearLayout? = null
    private val botones = mutableListOf<TextView>()
    private var contador = 0
    private var tamano = 140

    private fun params(w: Int, h: Int, x: Int, y: Int) =
        WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x; this.y = y
        }

    private fun circulo(fondo: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fondo)
            setStroke(3, Color.WHITE)
        }

    private fun hacerMovible(v: View, p: WindowManager.LayoutParams, alTocar: (() -> Unit)? = null) {
        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f; var movio = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    ix = p.x; iy = p.y; tx = e.rawX; ty = e.rawY; movio = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (abs(dx) > 12 || abs(dy) > 12) movio = true
                    p.x = ix + dx; p.y = iy + dy
                    wm.updateViewLayout(v, p); true
                }
                MotionEvent.ACTION_UP -> {
                    if (!movio) alTocar?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (botonM != null) return

        val p = params(130, 130, 40, 200)
        botonM = TextView(this).apply {
            text = "M"; textSize = 26f
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = circulo(Color.BLACK)
        }
        hacerMovible(botonM!!, p) { alternarMenu() }
        wm.addView(botonM, p)
    }

    private fun botonMenu(texto: String, accion: () -> Unit): Button =
        Button(this).apply {
            text = texto; textSize = 16f
            setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(30, 30, 30))
            setOnClickListener { accion() }
        }

    private fun alternarMenu() {
        if (menu != null) { cerrarMenu(); return }
        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK); setPadding(16, 16, 16, 16)
            addView(botonMenu("Editar keymap") { cerrarMenu(); abrirEditar() })
            addView(botonMenu("Sensibilidad") { cerrarMenu(); abrirSensi() })
            addView(botonMenu("Ocultar botones") {
                botones.forEach { it.visibility = if (it.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
                cerrarMenu()
            })
            addView(botonMenu("Cerrar MapX") { stopSelf() })
        }
        wm.addView(menu, params(520, WindowManager.LayoutParams.WRAP_CONTENT, 190, 200))
    }

    private fun cerrarMenu() {
        menu?.let { wm.removeView(it) }; menu = null
    }

    private fun abrirEditar() {
        if (barraEditar != null) return
        barraEditar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.BLACK); setPadding(12, 12, 12, 12)
            addView(botonMenu("+ Botón") { agregarBoton() })
            addView(botonMenu("A-") { cambiarTamano(-20) })
            addView(botonMenu("A+") { cambiarTamano(20) })
            addView(botonMenu("Guardar") { cerrarEditar() })
        }
        wm.addView(barraEditar, params(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, 40, 40))
        botones.forEach { it.visibility = View.VISIBLE }
    }

    private fun cerrarEditar() {
        barraEditar?.let { wm.removeView(it) }; barraEditar = null
    }

    private fun agregarBoton() {
        contador++
        val p = params(tamano, tamano, 300 + contador * 40, 400)
        val b = TextView(this).apply {
            text = "B$contador"; textSize = 18f
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = circulo(Color.argb(160, 0, 0, 0))
        }
        hacerMovible(b, p)
        botones.add(b)
        wm.addView(b, p)
    }

    private fun cambiarTamano(delta: Int) {
        tamano = (tamano + delta).coerceIn(60, 320)
        botones.forEach { b ->
            val p = b.layoutParams as WindowManager.LayoutParams
            p.width = tamano; p.height = tamano
            wm.updateViewLayout(b, p)
        }
    }

    private fun filaSensi(titulo: String, clave: String): LinearLayout {
        val prefs = getSharedPreferences("mapx", MODE_PRIVATE)
        var valor = prefs.getFloat(clave, 1.00f)
        val fila = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 16, 0, 0) }
        val etiqueta = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 17f
            text = "$titulo: ${"%.2f".format(valor)}"
        }
        fila.addView(etiqueta)
        val controles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val barra = SeekBar(this).apply {
            max = 1000; progress = (valor * 100).toInt()
            layoutParams = LinearLayout.LayoutParams(0, WindowManager.LayoutParams.WRAP_CONTENT, 1f)
        }
        fun guardar(v: Float) {
            valor = v.coerceIn(0f, 10f)
            prefs.edit().putFloat(clave, valor).apply()
            etiqueta.text = "$titulo: ${"%.2f".format(valor)}"
            barra.progress = (valor * 100).toInt()
        }
        barra.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                if (fromUser) guardar(prog / 100f)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        controles.addView(botonMenu("-") { guardar(valor - 0.01f) })
        controles.addView(barra)
        controles.addView(botonMenu("+") { guardar(valor + 0.01f) })
        fila.addView(controles)
        return fila
    }

    private fun abrirSensi() {
        if (panelSensi != null) return
        panelSensi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK); setPadding(32, 24, 32, 24)
            addView(TextView(this@OverlayService).apply {
                text = "Sensibilidad"; textSize = 22f; setTextColor(Color.WHITE)
            })
            addView(filaSensi("Vista horizontal", "sensi_x"))
            addView(filaSensi("Vista vertical", "sensi_y"))
            addView(filaSensi("Puntero", "sensi_puntero"))
            addView(botonMenu("Cerrar") {
                panelSensi?.let { wm.removeView(it) }; panelSensi = null
            })
        }
        wm.addView(panelSensi, params(900, WindowManager.LayoutParams.WRAP_CONTENT, 200, 120))
    }

    override fun onDestroy() {
        cerrarMenu(); cerrarEditar()
        panelSensi?.let { wm.removeView(it) }
        botones.forEach { wm.removeView(it) }; botones.clear()
        botonM?.let { wm.removeView(it) }; botonM = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
