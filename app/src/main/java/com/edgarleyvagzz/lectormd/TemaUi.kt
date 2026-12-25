package com.edgarleyvagzz.lectormd

import androidx.compose.ui.graphics.Color
import com.edgarleyvagzz.lectormd.nucleo.Preferencias
import com.edgarleyvagzz.lectormd.nucleo.Tema

// =====================================================================
// === MÓDULO: COLORES DE LA INTERFAZ (versión Compose de Tema) ========
// =====================================================================
class ColoresUi(
    val oscuro: Boolean,
    val barra: Color,
    val textoMenu: Color,
    val fondo: Color,
    val texto: Color,
    val barraArgb: Int,
    val fondoArgb: Int
)

val Naranja = Color(Tema.ACENTO_NARANJA)
val Azul = Color(Tema.ACENTO_AZUL)

fun coloresUi(p: Preferencias, sistemaOscuro: Boolean): ColoresUi {
    val oscuro = p.esOscuro(sistemaOscuro)
    val interfaz = Tema.interfaz(oscuro)
    val lectura = Tema.lectura(p, sistemaOscuro)
    return ColoresUi(
        oscuro = oscuro,
        barra = Color(interfaz.barra),
        textoMenu = Color(interfaz.textoMenu),
        fondo = Color(lectura.fondo),
        texto = Color(lectura.texto),
        barraArgb = interfaz.barra,
        fondoArgb = lectura.fondo
    )
}
