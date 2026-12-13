package com.autowatcher

import android.os.Handler
import android.os.Looper

object Despliegue {
    private var ultimo = 0L
    private var turno = 0
    private val principal = Handler(Looper.getMainLooper())

    fun intentar(ancho: Int, alto: Int) {
        val zonas = Estado.zonas
        val servicio = Estado.toques
        if (zonas.isEmpty() || servicio == null) return
        val ahora = System.currentTimeMillis()
        if (ahora - ultimo < 2500) return
        ultimo = ahora
        val zona = zonas[turno % zonas.size]
        turno++
        val x1 = ancho * 0.93f
        val y1 = alto * 0.92f
        principal.post {
            servicio.arrastrar(x1, y1, zona.x.toFloat(), zona.y.toFloat(), 400)
        }
    }
}
