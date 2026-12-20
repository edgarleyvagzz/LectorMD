package com.edgarleyvagzz.lectormd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels

// =====================================================================
// === MÓDULO: ACTIVIDAD PRINCIPAL =====================================
// Arranca la pantalla y avisa al ViewModel cuando la app pasa a segundo
// plano, para guardar la posición de lectura.
// =====================================================================
class MainActivity : ComponentActivity() {

    private val vm: LectorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PantallaLector(vm) }
    }

    override fun onPause() {
        super.onPause()
        vm.alPausar()
    }
}
