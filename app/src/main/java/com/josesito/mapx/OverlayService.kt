package com.josesito.mapx

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout
    private var contador = 0
    private val botones = mutableListOf<TextView>()
    private var seleccionado: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        crearPanel()
    }

    private fun params(w: Int, h: Int, x: Int, y: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
    }

    private fun crearPanel() {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(200, 20, 20, 20))
            setPadding(8, 8, 8, 8)
        }
        fun botonPanel(texto: String, accion: () -> Unit): Button {
            return Button(this).apply {
                text = texto
                textSize = 16f
                setOnClickListener { accion() }
            }
        }
        panel.addView(botonPanel("+") { contador++; agregarBoton(contador) })
        panel.addView(botonPanel("A-") { cambiarTamano(-20) })
        panel.addView(botonPanel("A+") { cambiarTamano(20) })
        panel.addView(botonPanel("X") { stopSelf() })

        val p = params(-2, -2, 40, 40)
        var dx = 0f
        var dy = 0f
        panel.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX - p.x; dy = e.rawY - p.y }
                MotionEvent.ACTION_MOVE -> {
                    p.x = (e.rawX - dx).toInt()
                    p.y = (e.rawY - dy).toInt()
                    wm.updateViewLayout(panel, p)
                }
            }
            false
        }
        wm.addView(panel, p)
    }

    private fun agregarBoton(numero: Int) {
        val fondo = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(160, 0, 180, 255))
            setStroke(4, Color.WHITE)
        }
        val boton = TextView(this).apply {
            text = "B$numero"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = fondo
        }
        val p = params(140, 140, 300 + numero * 30, 300)
        var dx = 0f
        var dy = 0f
        boton.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    seleccionado = boton
                    dx = e.rawX - p.x
                    dy = e.rawY - p.y
                }
                MotionEvent.ACTION_MOVE -> {
                    p.x = (e.rawX - dx).toInt()
                    p.y = (e.rawY - dy).toInt()
                    wm.updateViewLayout(boton, p)
                }
            }
            true
        }
        botones.add(boton)
        seleccionado = boton
        wm.addView(boton, p)
    }

    private fun cambiarTamano(delta: Int) {
        val boton = seleccionado ?: return
        val p = boton.layoutParams as WindowManager.LayoutParams
        val nuevo = (p.width + delta).coerceIn(60, 320)
        p.x -= (nuevo - p.width) / 2
        p.y -= (nuevo - p.height) / 2
        p.width = nuevo
        p.height = nuevo
        wm.updateViewLayout(boton, p)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { wm.removeView(panel) } catch (e: Exception) {}
        for (b in botones) {
            try { wm.removeView(b) } catch (e: Exception) {}
        }
    }
}
