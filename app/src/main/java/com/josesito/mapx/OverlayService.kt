package com.josesito.mapx

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var botonM: TextView? = null
    private var paramsM: WindowManager.LayoutParams? = null
    private var menu: LinearLayout? = null
    private var barraEditar: LinearLayout? = null
    private var panelAgregar: LinearLayout? = null
    private var panelConfig: ScrollView? = null
    private var barraSeleccion: LinearLayout? = null
    private var textoXY: TextView? = null
    private var editando = false
    private val handler = Handler(Looper.getMainLooper())

    data class Componente(val tipo: String, val vista: TextView, var tamano: Int)
    private val componentes = mutableListOf<Componente>()
    private var seleccionado: Componente? = null

    private fun params(w: Int, h: Int, x: Int, y: Int, tocable: Boolean = true) =
        WindowManager.LayoutParams(w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            if (tocable) WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x; this.y = y
        }

    private fun circulo(fondo: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL; setColor(fondo); setStroke(3, Color.WHITE)
    }

    private fun hacerMovible(v: View, p: WindowManager.LayoutParams, alTocar: (() -> Unit)? = null) {
        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f; var movio = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { ix = p.x; iy = p.y; tx = e.rawX; ty = e.rawY; movio = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (abs(dx) > 12 || abs(dy) > 12) movio = true
                    p.x = ix + dx; p.y = iy + dy
                    wm.updateViewLayout(v, p)
                    if (seleccionado?.vista == v) textoXY?.text = "X ${p.x}   Y ${p.y}"
                    true
                }
                MotionEvent.ACTION_UP -> { if (!movio) alTocar?.invoke(); true }
                else -> false
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (botonM != null) return
        val p = params(130, 130, 40, 200); paramsM = p
        botonM = TextView(this).apply {
            text = "M"; textSize = 26f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; background = circulo(Color.BLACK)
        }
        hacerMovible(botonM!!, p) { alternarMenu() }
        wm.addView(botonM, p)
        cargarKeymap()
    }

    private fun guardarKeymap() {
        val datos = componentes.joinToString(";") { comp ->
            val p = comp.vista.layoutParams as WindowManager.LayoutParams
            "${comp.tipo}|${comp.vista.text}|${p.x}|${p.y}|${comp.tamano}"
        }
        getSharedPreferences("mapx", MODE_PRIVATE).edit()
            .putString("keymap", datos).apply()
    }

    private fun cargarKeymap() {
        val datos = getSharedPreferences("mapx", MODE_PRIVATE)
            .getString("keymap", "") ?: ""
        if (datos.isEmpty()) return
        datos.split(";").forEach { parte ->
            val c = parte.split("|")
            if (c.size == 5) {
                agregar(c[0], c[1], c[4].toInt(), c[2].toInt(), c[3].toInt(), seleccionarAlCrear = false)
            }
        }
    }

    private fun bloquearComponentes(bloquear: Boolean) {
        componentes.forEach { comp ->
            val p = comp.vista.layoutParams as WindowManager.LayoutParams
            p.flags = if (bloquear)
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            wm.updateViewLayout(comp.vista, p)
        }
    }

    private fun boton(texto: String, accion: () -> Unit) = Button(this).apply {
        text = texto; textSize = 16f
        minHeight = 80; setPadding(20, 8, 20, 8)
        setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(30, 30, 30))
        setOnClickListener { accion() }
    }

    private fun alternarMenu() {
        if (menu != null) { cerrarMenu(); return }
        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK); setPadding(16, 16, 16, 16)
            addView(boton("Editar keymap") { cerrarMenu(); abrirEditar() })
            addView(boton("Activar teclado") {
                cerrarMenu()
                val i = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
            })
            addView(boton("Cerrar MapX") { stopSelf() })
        }
        val mx = (paramsM?.x ?: 40) + 140; val my = paramsM?.y ?: 200
        wm.addView(menu, params(520, WindowManager.LayoutParams.WRAP_CONTENT, mx, my))
    }

    private fun cerrarMenu() { menu?.let { wm.removeView(it) }; menu = null }

    private fun abrirEditar() {
        if (barraEditar != null) return
        editando = true
        bloquearComponentes(false)
        barraEditar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.BLACK); setPadding(12, 12, 12, 12)
            addView(boton("Salir") { cerrarEditar() })
            addView(boton("Agregar componente") { abrirAgregar() })
            addView(boton("Guardar") {
                guardarKeymap()
                Toast.makeText(this@OverlayService, "Keymap guardado", Toast.LENGTH_SHORT).show()
                cerrarEditar()
            })
        }
        wm.addView(barraEditar, params(1350, 130, 550, 40))
        componentes.forEach { it.vista.visibility = View.VISIBLE }
    }

    private fun cerrarEditar() {
        editando = false
        bloquearComponentes(true)
        barraEditar?.let { wm.removeView(it) }; barraEditar = null
        cerrarAgregar(); cerrarSeleccion(); cerrarConfig()
    }

    private fun abrirAgregar() {
        if (panelAgregar != null) { cerrarAgregar(); return }
        panelAgregar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK); setPadding(24, 24, 24, 24)
            addView(TextView(this@OverlayService).apply {
                text = "Agregar componente"; textSize = 22f; setTextColor(Color.WHITE)
            })
            addView(boton("Tocar") { agregar("tocar", "Vacío", 140); cerrarAgregar() })
            addView(boton("Joystick") { agregar("joystick", "WASD", 300); cerrarAgregar() })
            addView(boton("Vista FPS") {
                if (componentes.any { it.tipo == "vista" }) {
                    Toast.makeText(this@OverlayService, "Solo puedes agregar una Vista FPS", Toast.LENGTH_SHORT).show()
                } else { agregar("vista", "Vista", 160); cerrarAgregar() }
            })
            addView(boton("Vista libre") { agregar("vista_libre", "Vista libre", 160); cerrarAgregar() })
            addView(boton("Desplazamiento del ratón") { agregar("desplazar", "Desplazar", 140); cerrarAgregar() })
            addView(boton("Cerrar") { cerrarAgregar() })
        }
        wm.addView(panelAgregar, params(800, WindowManager.LayoutParams.WRAP_CONTENT, 800, 60))
    }

    private fun cerrarAgregar() { panelAgregar?.let { wm.removeView(it) }; panelAgregar = null }

    private fun agregar(
        tipo: String, etiqueta: String, tamano: Int,
        x: Int = 850 + (componentes.size % 5) * 190,
        y: Int = 430,
        seleccionarAlCrear: Boolean = true
    ) {
        val p = params(tamano, tamano, x, y, tocable = editando)
        val v = TextView(this).apply {
            text = etiqueta; textSize = 15f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; background = circulo(Color.argb(160, 0, 0, 0))
            maxLines = 1
        }
        val comp = Componente(tipo, v, tamano)
        hacerMovible(v, p) { if (editando) seleccionar(comp) }
        componentes.add(comp)
        wm.addView(v, p)
        if (seleccionarAlCrear) seleccionar(comp)
    }

    private fun seleccionar(comp: Componente) {
        seleccionado = comp
        cerrarSeleccion()
        val p = comp.vista.layoutParams as WindowManager.LayoutParams
        textoXY = TextView(this).apply {
            text = "X ${p.x}   Y ${p.y}"; textSize = 18f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(24, 0, 24, 0)
        }
        barraSeleccion = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.BLACK); setPadding(12, 8, 12, 8)
            addView(boton("✕ Borrar") {
                wm.removeView(comp.vista); componentes.remove(comp)
                seleccionado = null; cerrarSeleccion(); cerrarConfig()
            })
            addView(textoXY)
            addView(boton("⚙") { abrirConfig(comp) })
        }
        wm.addView(barraSeleccion, params(850, 130, 780, 190))
    }

    private fun cerrarSeleccion() { barraSeleccion?.let { wm.removeView(it) }; barraSeleccion = null }

    private fun capturarTecla(comp: Componente, btn: Button) {
        val prefs = getSharedPreferences("mapx", MODE_PRIVATE)
        prefs.edit().remove("ultima_tecla")
            .putBoolean("esperando_tecla", true).apply()
        btn.text = "Presiona una tecla..."
        var intentos = 0
        fun revisar() {
            val tecla = prefs.getString("ultima_tecla", null)
            if (tecla != null) {
                comp.vista.text = tecla
                btn.text = "Tecla: $tecla"
                prefs.edit().remove("ultima_tecla").apply()
            } else if (intentos++ < 100) {
                handler.postDelayed({ revisar() }, 300)
            } else {
                prefs.edit().putBoolean("esperando_tecla", false).apply()
                btn.text = "Tecla: ${comp.vista.text}"
                Toast.makeText(this, "No se capturó. ¿Activaste MapX Teclas?", Toast.LENGTH_LONG).show()
            }
        }
        handler.postDelayed({ revisar() }, 300)
    }

    private fun filaSensi(titulo: String, clave: String): LinearLayout {
        val prefs = getSharedPreferences("mapx", MODE_PRIVATE)
        var valor = prefs.getFloat(clave, 1.00f)
        val fila = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 14, 0, 0) }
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
        controles.addView(boton("-") { guardar(valor - 0.01f) })
        controles.addView(barra)
        controles.addView(boton("+") { guardar(valor + 0.01f) })
        fila.addView(controles)
        return fila
    }

    private fun abrirConfig(comp: Componente) {
        cerrarConfig()
        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK); setPadding(32, 24, 32, 24)
            addView(TextView(this@OverlayService).apply {
                text = when (comp.tipo) {
                    "vista" -> "Vista FPS"
                    "vista_libre" -> "Vista libre"
                    "joystick" -> "Joystick"
                    "desplazar" -> "Desplazamiento"
                    else -> "Tecla"
                }
                textSize = 22f; setTextColor(Color.WHITE)
            })
            when (comp.tipo) {
                "vista", "vista_libre" -> {
                    addView(filaSensi("Sensibilidad horizontal", "sensi_x"))
                    addView(filaSensi("Sensibilidad vertical", "sensi_y"))
                }
                "joystick" -> {
                    addView(TextView(this@OverlayService).apply {
                        text = "Teclas: W / A / S / D"; textSize = 17f; setTextColor(Color.WHITE)
                    })
                }
                else -> {
                    lateinit var btnTecla: Button
                    btnTecla = boton("Tecla: ${comp.vista.text}") { capturarTecla(comp, btnTecla) }
                    addView(btnTecla)
                    var modo = 0
                    val modos = listOf("Presionar", "Toque", "Mantener")
                    lateinit var btnModo: Button
                    btnModo = boton("Tipo: Presionar") {
                        modo = (modo + 1) % modos.size
                        btnModo.text = "Tipo: ${modos[modo]}"
                    }
                    addView(btnModo)
                }
            }
            val filaTamano = LinearLayout(this@OverlayService).apply { orientation = LinearLayout.HORIZONTAL }
            filaTamano.addView(boton("Tamaño -") { cambiarTamano(comp, -20) })
            filaTamano.addView(boton("Tamaño +") { cambiarTamano(comp, 20) })
            addView(filaTamano)
            addView(boton("Cerrar") { cerrarConfig() })
        }
        panelConfig = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(contenido)
        }
        wm.addView(panelConfig, params(880, 950, 1480, 60))
    }

    private fun cerrarConfig() { panelConfig?.let { wm.removeView(it) }; panelConfig = null }

    private fun cambiarTamano(comp: Componente, delta: Int) {
        comp.tamano = (comp.tamano + delta).coerceIn(60, 500)
        val p = comp.vista.layoutParams as WindowManager.LayoutParams
        p.width = comp.tamano; p.height = comp.tamano
        wm.updateViewLayout(comp.vista, p)
    }

    override fun onDestroy() {
        cerrarMenu()
        if (barraEditar != null) cerrarEditar()
        componentes.forEach { wm.removeView(it.vista) }; componentes.clear()
        botonM?.let { wm.removeView(it) }; botonM = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
