package com.autowatcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.ArrayDeque

class ServicioCaptura : Service() {
    private var proyeccion: MediaProjection? = null
    private var pantalla: VirtualDisplay? = null
    private var lector: ImageReader? = null
    private var hilo: HandlerThread? = null
    private var manejador: Handler? = null
    private var ancho = 0
    private var alto = 0
    private var factor = 1f
    private var corriendo = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        crearNotificacion()
        val datos = Estado.datosPermiso
        if (datos == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val gestor = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        proyeccion = gestor.getMediaProjection(Estado.codigoPermiso, datos)
        val h = HandlerThread("captura")
        h.start()
        hilo = h
        val m = Handler(h.looper)
        manejador = m
        proyeccion?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                detener()
            }
        }, m)
        corriendo = true
        Estado.capturando = true
        m.post { bucle() }
        return START_NOT_STICKY
    }

    private fun crearNotificacion() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("captura", "Captura", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, "captura")
            .setContentTitle("AutoWatcher")
            .setContentText("Viendo la pantalla")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(1, n)
        }
    }

    private fun bucle() {
        if (!corriendo) return
        try {
            if (Estado.activo) {
                prepararPantalla()
                analizarFrame()
            } else {
                pantalla?.surface = null
                Estado.zonas = emptyList()
            }
        } catch (e: Exception) {
        }
        manejador?.postDelayed({ bucle() }, 500)
    }

    @Suppress("DEPRECATION")
    private fun prepararPantalla() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val m = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(m)
        val f = 800f / maxOf(m.widthPixels, m.heightPixels)
        val w = (m.widthPixels * f).toInt()
        val h = (m.heightPixels * f).toInt()
        if (pantalla != null && w == ancho && h == alto) {
            if (pantalla?.surface == null) pantalla?.surface = lector?.surface
            return
        }
        factor = f
        ancho = w
        alto = h
        val nuevo = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        if (pantalla == null) {
            pantalla = proyeccion?.createVirtualDisplay(
                "AutoWatcher", w, h, m.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                nuevo.surface, null, null
            )
        } else {
            pantalla?.resize(w, h, m.densityDpi)
            pantalla?.surface = nuevo.surface
        }
        lector?.close()
        lector = nuevo
    }

    private fun analizarFrame() {
        val imagen = lector?.acquireLatestImage() ?: return
        try {
            val w = imagen.width
            val h = imagen.height
            val plano = imagen.planes[0]
            val pixelStride = plano.pixelStride
            val rowStride = plano.rowStride
            val relleno = (rowStride - pixelStride * w) / pixelStride
            val anchoBmp = w + relleno
            val bmp = Bitmap.createBitmap(anchoBmp, h, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(plano.buffer)
            val px = IntArray(anchoBmp * h)
            bmp.getPixels(px, 0, anchoBmp, 0, 0, anchoBmp, h)
            bmp.recycle()
            Estado.zonas = buscarZonas(px, anchoBmp, w, h)
        } finally {
            imagen.close()
        }
        Estado.alCambiarTexto?.invoke("⏸ " + Estado.zonas.size)
        Despliegue.intentar((ancho / factor).toInt(), (alto / factor).toInt())
    }
    private fun buscarZonas(px: IntArray, stride: Int, w: Int, h: Int): List<Zona> {
        val celda = 8
        val cw = w / celda
        val ch = h / celda
        val verde = BooleanArray(cw * ch)
        for (cy in 0 until ch) {
            for (cx in 0 until cw) {
                var cuenta = 0
                for (y in cy * celda until cy * celda + celda) {
                    for (x in cx * celda until cx * celda + celda) {
                        val p = px[y * stride + x]
                        val r = (p shr 16) and 0xFF
                        val g = (p shr 8) and 0xFF
                        val b = p and 0xFF
                        if (g - r > 28 && g - b > 35 && g > 125) cuenta++
                    }
                }
                verde[cy * cw + cx] = cuenta > celda * celda * 35 / 100
            }
        }
        val visto = BooleanArray(cw * ch)
        val zonas = ArrayList<Zona>()
        for (i in 0 until cw * ch) {
            if (!verde[i] || visto[i]) continue
            val cola = ArrayDeque<Int>()
            cola.add(i)
            visto[i] = true
            var n = 0
            var sx = 0L
            var sy = 0L
            while (cola.isNotEmpty()) {
                val a = cola.poll()
                if (a == null) break
                n++
                val ax = a % cw
                val ay = a / cw
                sx += ax
                sy += ay
                if (ax > 0 && verde[a - 1] && !visto[a - 1]) { visto[a - 1] = true; cola.add(a - 1) }
                if (ax < cw - 1 && verde[a + 1] && !visto[a + 1]) { visto[a + 1] = true; cola.add(a + 1) }
                if (ay > 0 && verde[a - cw] && !visto[a - cw]) { visto[a - cw] = true; cola.add(a - cw) }
                if (ay < ch - 1 && verde[a + cw] && !visto[a + cw]) { visto[a + cw] = true; cola.add(a + cw) }
            }
            if (n >= 50) {
                val cxm = (sx.toFloat() / n) * celda + celda / 2
                val cym = (sy.toFloat() / n) * celda + celda / 2
                zonas.add(Zona((cxm / factor).toInt(), (cym / factor).toInt(), n))
            }
        }
        return zonas
    }

    private fun detener() {
        if (!corriendo) return
        corriendo = false
        Estado.capturando = false
        Estado.activo = false
        Estado.zonas = emptyList()
        Estado.alCambiarTexto?.invoke("▶")
        manejador?.removeCallbacksAndMessages(null)
        pantalla?.release()
        pantalla = null
        lector?.close()
        lector = null
        val p = proyeccion
        proyeccion = null
        p?.stop()
        hilo?.quitSafely()
        hilo = null
        stopSelf()
    }

    override fun onDestroy() {
        detener()
        super.onDestroy()
    }
}
