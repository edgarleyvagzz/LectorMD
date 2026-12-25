package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes

// =====================================================================
// === MÓDULO: PREFERENCIAS Y TEMAS (lógica pura, sin Android) =========
// Tamaño, tipografía y colores son GLOBALES: no cambian por documento.
// Los colores son enteros ARGB (0xAARRGGBB).
// =====================================================================

enum class Fuente(val etiqueta: String) {
    MODERNA("Moderna"),
    ELEGANTE("Elegante"),
    CONSOLA("Consola")
}

/** Paleta de 12 colores. Fila superior: oscuros. Fila inferior: claros. */
object Paleta {
    val OSCUROS: List<Int> =
        listOf(0xFF2B2B2B, 0xFF452E1C, 0xFF223F3D, 0xFF605463, 0xFF5A2E3A, 0xFF3B6489).map { it.toInt() }
    val CLAROS: List<Int> =
        listOf(0xFFA0A0A0, 0xFF8E7867, 0xFF7D9492, 0xFFBCAFC1, 0xFFE2D1C2, 0xFFF9F9F9).map { it.toInt() }
}

data class Preferencias(
    val tamano: Int = Ajustes.TAMANO_INICIAL_SP,
    val fuente: Fuente = Fuente.MODERNA,
    /** null = seguir el tema del sistema (así empieza la app). */
    val modoOscuro: Boolean? = null,
    /** null = color predeterminado del modo. */
    val colorTexto: Int? = null,
    val colorFondo: Int? = null
) {
    fun esOscuro(sistemaOscuro: Boolean): Boolean = modoOscuro ?: sistemaOscuro

    fun conTamano(valor: Int): Preferencias =
        copy(tamano = valor.coerceIn(Ajustes.TAMANO_MIN_SP, Ajustes.TAMANO_MAX_SP))

    fun conFuente(valor: Fuente): Preferencias = copy(fuente = valor)

    /** "Modo oscuro" / "Modo claro": fija el tema y borra los colores elegidos. */
    fun conModo(oscuro: Boolean): Preferencias = copy(modoOscuro = oscuro, colorTexto = null, colorFondo = null)

    fun conColorTexto(color: Int): Preferencias = copy(colorTexto = color)

    fun conColorFondo(color: Int): Preferencias = copy(colorFondo = color)
}

class ColoresInterfaz(val barra: Int, val textoMenu: Int)

class ColoresLectura(val fondo: Int, val texto: Int)

object Tema {
    val ACENTO_NARANJA: Int = 0xFFF08030.toInt()
    val ACENTO_AZUL: Int = 0xFF4A90D9.toInt()

    private val INTERFAZ_CLARA = ColoresInterfaz(barra = 0xFFD1D1D1.toInt(), textoMenu = 0xFF555555.toInt())
    private val INTERFAZ_OSCURA = ColoresInterfaz(barra = 0xFF1A1A1A.toInt(), textoMenu = 0xFF9A9A9A.toInt())

    fun interfaz(oscuro: Boolean): ColoresInterfaz = if (oscuro) INTERFAZ_OSCURA else INTERFAZ_CLARA

    fun lectura(p: Preferencias, sistemaOscuro: Boolean): ColoresLectura {
        val oscuro = p.esOscuro(sistemaOscuro)
        val fondo = p.colorFondo ?: if (oscuro) 0xFF2B2B2B.toInt() else 0xFFF9F9F9.toInt()
        val texto = p.colorTexto ?: if (oscuro) 0xFFA0A0A0.toInt() else 0xFF2B2B2B.toInt()
        return ColoresLectura(fondo, texto)
    }

    /** Aproximación de claridad percibida; sirve para elegir el color de los íconos del sistema. */
    fun esClaro(argb: Int): Boolean {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0 > 0.5
    }
}
