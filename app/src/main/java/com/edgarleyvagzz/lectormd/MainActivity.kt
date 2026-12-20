package com.edgarleyvagzz.lectormd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

// =====================================================================
// === MÓDULO: ACTIVIDAD PRINCIPAL =====================================
// Solo arranca la pantalla. Todo lo demás vive en PantallaLector.kt.
// =====================================================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PantallaLector() }
    }
}
