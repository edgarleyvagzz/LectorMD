package com.edgarleyvagzz.lectormd

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.edgarleyvagzz.lectormd.nucleo.Fuente

// =====================================================================
// === MÓDULO: TIPOGRAFÍAS =============================================
// Tres familias incluidas dentro de la app (licencia OFL; los textos de
// las licencias están en assets/licencias):
//   Moderna = Inter   Elegante = Merriweather   Consola = JetBrains Mono
// =====================================================================
private val MODERNA = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.inter_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.inter_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.inter_bold_italic, FontWeight.Bold, FontStyle.Italic)
)

private val ELEGANTE = FontFamily(
    Font(R.font.merriweather_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.merriweather_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.merriweather_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.merriweather_bold_italic, FontWeight.Bold, FontStyle.Italic)
)

private val CONSOLA = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.jetbrains_mono_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.jetbrains_mono_bold_italic, FontWeight.Bold, FontStyle.Italic)
)

fun familiaDe(fuente: Fuente): FontFamily = when (fuente) {
    Fuente.MODERNA -> MODERNA
    Fuente.ELEGANTE -> ELEGANTE
    Fuente.CONSOLA -> CONSOLA
}
