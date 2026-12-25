package com.edgarleyvagzz.lectormd

import android.content.Context
import com.edgarleyvagzz.lectormd.nucleo.Fuente
import com.edgarleyvagzz.lectormd.nucleo.Preferencias

// =====================================================================
// === MÓDULO: ALMACÉN DE PREFERENCIAS =================================
// Guarda tamaño, tipografía, modo y colores en un almacén clave-valor
// (SharedPreferences). Son preferencias globales.
// =====================================================================
class PreferenciasAlmacen(contexto: Context) {

    private val datos = contexto.getSharedPreferences("preferencias", Context.MODE_PRIVATE)

    fun leer(): Preferencias {
        val modo = datos.getInt(MODO, 0)
        return Preferencias(
            tamano = datos.getInt(TAMANO, Ajustes.TAMANO_INICIAL_SP).coerceIn(Ajustes.TAMANO_MIN_SP, Ajustes.TAMANO_MAX_SP),
            fuente = Fuente.values().getOrNull(datos.getInt(FUENTE, 0)) ?: Fuente.MODERNA,
            modoOscuro = when (modo) {
                1 -> true
                2 -> false
                else -> null
            },
            colorTexto = if (datos.contains(COLOR_TEXTO)) datos.getInt(COLOR_TEXTO, 0) else null,
            colorFondo = if (datos.contains(COLOR_FONDO)) datos.getInt(COLOR_FONDO, 0) else null
        )
    }

    fun guardar(p: Preferencias) {
        val editor = datos.edit()
        editor.putInt(TAMANO, p.tamano)
        editor.putInt(FUENTE, p.fuente.ordinal)
        editor.putInt(
            MODO,
            when (p.modoOscuro) {
                true -> 1
                false -> 2
                null -> 0
            }
        )
        val texto = p.colorTexto
        if (texto != null) editor.putInt(COLOR_TEXTO, texto) else editor.remove(COLOR_TEXTO)
        val fondo = p.colorFondo
        if (fondo != null) editor.putInt(COLOR_FONDO, fondo) else editor.remove(COLOR_FONDO)
        editor.apply()
    }

    private companion object {
        const val TAMANO = "tamano"
        const val FUENTE = "fuente"
        const val MODO = "modo"
        const val COLOR_TEXTO = "color_texto"
        const val COLOR_FONDO = "color_fondo"
    }
}
