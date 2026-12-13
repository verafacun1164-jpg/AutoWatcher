package com.autowatcher

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val pedirCaptura = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        }
        val capa = LinearLayout(this)
        capa.orientation = LinearLayout.VERTICAL
        capa.setPadding(48, 96, 48, 48)

        val texto = TextView(this)
        texto.textSize = 16f
        texto.text = "1. Activa el servicio de accesibilidad (botón flotante ▶).\n" +
            "2. Inicia la captura y elige \"Toda la pantalla\".\n" +
            "3. Abre el juego y toca ▶ en la fase de despliegue.\n\n" +
            "El botón mostrará ⏸ y el número de zonas verdes detectadas."

        val b1 = Button(this)
        b1.text = "1. Ajustes de accesibilidad"
        b1.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val b2 = Button(this)
        b2.text = "2. Iniciar captura"
        b2.setOnClickListener {
            val gestor = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(gestor.createScreenCaptureIntent(), pedirCaptura)
        }

        val b3 = Button(this)
        b3.text = "Detener captura"
        b3.setOnClickListener {
            stopService(Intent(this, ServicioCaptura::class.java))
        }

        capa.addView(texto)
        capa.addView(b1)
        capa.addView(b2)
        capa.addView(b3)
        setContentView(capa)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pedirCaptura && resultCode == RESULT_OK && data != null) {
            Estado.codigoPermiso = resultCode
            Estado.datosPermiso = data
            startForegroundService(Intent(this, ServicioCaptura::class.java))
        }
    }
}
