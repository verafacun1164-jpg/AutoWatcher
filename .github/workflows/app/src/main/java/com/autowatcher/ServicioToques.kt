package com.autowatcher

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.Toast
import kotlin.math.abs

class ServicioToques : AccessibilityService() {
    private var boton: Button? = null
    private var activo = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        Estado.toques = this
        Estado.alCambiarTexto = { t ->
            boton?.post {
                boton?.text = t
                if (t == "▶") activo = false
            }
        }
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val b = Button(this)
        b.text = "▶"
        b.textSize = 14f
        b.setPadding(0, 0, 0, 0)
        val params = WindowManager.LayoutParams(
            170, 170,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 20
        params.y = 300

        var inicioX = 0
        var inicioY = 0
        var toqueX = 0f
        var toqueY = 0f
        var movido = false

        b.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    inicioX = params.x
                    inicioY = params.y
                    toqueX = e.rawX
                    toqueY = e.rawY
                    movido = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - toqueX).toInt()
                    val dy = (e.rawY - toqueY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) movido = true
                    params.x = inicioX + dx
                    params.y = inicioY + dy
                    wm.updateViewLayout(v, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!movido) alternar()
                    true
                }
                else -> false
            }
        }
        wm.addView(b, params)
        boton = b
        Toast.makeText(this, "AutoWatcher listo", Toast.LENGTH_SHORT).show()
    }

    private fun alternar() {
        if (!activo && !Estado.capturando) {
            Toast.makeText(this, "Primero inicia la captura en la app", Toast.LENGTH_SHORT).show()
            return
        }
        activo = !activo
        Estado.activo = activo
        boton?.text = if (activo) "⏸" else "▶"
        Toast.makeText(this, if (activo) "Activo" else "Pausado", Toast.LENGTH_SHORT).show()
    }

    fun tocar(x: Float, y: Float) {
        val ruta = Path()
        ruta.moveTo(x, y)
        val gesto = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(ruta, 0, 50))
            .build()
        dispatchGesture(gesto, null, null)
    }

    fun arrastrar(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long = 300) {
        val ruta = Path()
        ruta.moveTo(x1, y1)
        ruta.lineTo(x2, y2)
        val gesto = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(ruta, 0, ms))
            .build()
        dispatchGesture(gesto, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        Estado.toques = null
        Estado.alCambiarTexto = null
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        boton?.let { wm.removeView(it) }
    }
}
