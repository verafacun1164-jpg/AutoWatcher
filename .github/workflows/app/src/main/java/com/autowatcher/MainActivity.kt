package com.autowatcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val capa = LinearLayout(this)
        capa.orientation = LinearLayout.VERTICAL
        capa.setPadding(48, 96, 48, 48)

        val texto = TextView(this)
        texto.textSize = 16f
        texto.text = "1. Toca el botón de abajo.\n" +
            "2. Busca AutoWatcher (en Apps instaladas o Servicios descargados).\n" +
            "3. Actívalo y acepta.\n\n" +
            "Aparecerá un botón flotante ▶ que puedes arrastrar."

        val boton = Button(this)
        boton.text = "Abrir ajustes de accesibilidad"
        boton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        capa.addView(texto)
        capa.addView(boton)
        setContentView(capa)
    }
}
