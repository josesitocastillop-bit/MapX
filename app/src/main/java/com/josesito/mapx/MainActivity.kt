package com.josesito.mapx

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var contador = 0
    private lateinit var zona: FrameLayout
    private lateinit var titulo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raiz = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(18, 18, 18))
        }
        zona = FrameLayout(this)
        raiz.addView(zona, FrameLayout.LayoutParams(-1, -1))
        titulo = TextView(this).apply {
            text = "MapX v0.3 - Toca para agregar, arrastra para mover"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(24, 16, 24, 16)
            setBackgroundColor(Color.argb(180, 0, 0, 0))
        }
        raiz.addView(titulo, FrameLayout.LayoutParams(-1, -2))
        val limpiar = Button(this).apply {
            text = "Limpiar"
            setOnClickListener {
                zona.removeAllViews()
                contador = 0
                titulo.text = "MapX v0.3 - Toca para agregar, arrastra para mover"
            }
        }
        val paramsLimpiar = FrameLayout.LayoutParams(-2, -2).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            setMargins(0, 0, 24, 24)
        }
        raiz.addView(limpiar, paramsLimpiar)
        zona.setOnTouchListener { _, evento ->
            if (evento.action == MotionEvent.ACTION_DOWN) {
                contador++
                agregarBoton(evento.x.toInt(), evento.y.toInt(), contador)
                titulo.text = "MapX v0.3 - Botones: $contador"
            }
            true
        }
        setContentView(raiz)
    }

    private fun agregarBoton(x: Int, y: Int, numero: Int) {
        val tamano = 140
        val fondo = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(160, 0, 180, 255))
            setStroke(4, Color.WHITE)
        }
        val boton = TextView(this).apply {
            text = "B$numero"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = fondo
        }
        val params = FrameLayout.LayoutParams(tamano, tamano).apply {
            leftMargin = x - tamano / 2
            topMargin = y - tamano / 2
        }
        var dx = 0f
        var dy = 0f
        boton.setOnTouchListener { vista, evento ->
            when (evento.action) {
                MotionEvent.ACTION_DOWN -> {
                    dx = evento.rawX - params.leftMargin
                    dy = evento.rawY - params.topMargin
                    vista.bringToFront()
                }
                MotionEvent.ACTION_MOVE -> {
                    params.leftMargin = (evento.rawX - dx).toInt()
                    params.topMargin = (evento.rawY - dy).toInt()
                    vista.layoutParams = params
                }
            }
            true
        }
        zona.addView(boton, params)
    }
}
