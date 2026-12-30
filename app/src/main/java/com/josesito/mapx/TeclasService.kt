package com.josesito.mapx
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
class TeclasService : AccessibilityService() {
    private var ultimoAviso = 0L
    override fun onMotionEvent(event: MotionEvent) {
        val ahora = System.currentTimeMillis()
        if (ahora - ultimoAviso > 1000) {
            ultimoAviso = ahora
            Toast.makeText(this, "Mouse ${event.action} x=${event.x.toInt()} y=${event.y.toInt()}", Toast.LENGTH_SHORT).show()
        }
        super.onMotionEvent(event)
    }
    override fun onKeyEvent(event: KeyEvent): Boolean {
        val prefs = getSharedPreferences("mapx", MODE_PRIVATE)
        if (prefs.getBoolean("esperando_tecla", false)) {
            if (event.action != KeyEvent.ACTION_DOWN) return true
            val nombre = nombreTecla(event.keyCode)
            prefs.edit().putString("ultima_tecla", nombre)
                .putInt("ultimo_codigo", event.keyCode)
                .putBoolean("esperando_tecla", false).apply()
            Toast.makeText(this, "Tecla capturada: $nombre", Toast.LENGTH_SHORT).show()
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val nombre = nombreTecla(event.keyCode)
            val keymap = prefs.getString("keymap", "") ?: ""
            for (parte in keymap.split(";")) {
                val c = parte.split("|")
                if (c.size == 5 && c[0] == "tocar" && c[1].trim() == nombre) {
                    val x = c[2].toInt() + c[4].toInt() / 2 + 120
                    val y = c[3].toInt() + c[4].toInt() / 2
                    tocar(x.toFloat(), y.toFloat())
                    return true
                }
            }
        }
        return false
    }
    private fun tocar(x: Float, y: Float) {
        val camino = Path().apply { moveTo(x, y); lineTo(x + 1, y + 1) }
        val gesto = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(camino, 0, 120))
            .build()
        dispatchGesture(gesto, null, null)
    }
    private fun nombreTecla(codigo: Int): String = when (codigo) {
        KeyEvent.KEYCODE_SPACE -> "Space"
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> "Shift"
        KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> "Ctrl"
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> "Alt"
        KeyEvent.KEYCODE_TAB -> "Tab"
        KeyEvent.KEYCODE_ESCAPE -> "Esc"
        KeyEvent.KEYCODE_ENTER -> "Enter"
        KeyEvent.KEYCODE_DEL -> "Borrar"
        KeyEvent.KEYCODE_CAPS_LOCK -> "Bloq Mayús"
        in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
            ('A' + (codigo - KeyEvent.KEYCODE_A)).toString()
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
            (codigo - KeyEvent.KEYCODE_0).toString()
        in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 ->
            "F${codigo - KeyEvent.KEYCODE_F1 + 1}"
        else -> KeyEvent.keyCodeToString(codigo).removePrefix("KEYCODE_")
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
