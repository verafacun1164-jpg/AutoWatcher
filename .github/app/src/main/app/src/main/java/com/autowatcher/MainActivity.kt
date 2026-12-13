package com.autowatcher

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val boton = Button(this)
        boton.text = "Probar"
        boton.setOnClickListener {
            Toast.makeText(this, "¡Funciona!", Toast.LENGTH_SHORT).show()
        }
        setContentView(boton)
    }
}
