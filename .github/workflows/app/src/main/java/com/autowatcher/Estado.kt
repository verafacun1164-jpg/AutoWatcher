package com.autowatcher

import android.content.Intent

data class Zona(val x: Int, val y: Int, val celdas: Int)

object Estado {
    @Volatile var activo = false
    @Volatile var capturando = false
    @Volatile var zonas: List<Zona> = emptyList()
    @Volatile var toques: ServicioToques? = null
    @Volatile var alCambiarTexto: ((String) -> Unit)? = null
    @Volatile var codigoPermiso = 0
    @Volatile var datosPermiso: Intent? = null
}
