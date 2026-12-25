package com.edgarleyvagzz.lectormd.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferenciasTest {

    @Test
    fun valoresIniciales() {
        val p = Preferencias()
        assertEquals(18, p.tamano)
        assertEquals(Fuente.MODERNA, p.fuente)
        assertNull(p.modoOscuro)
        assertNull(p.colorTexto)
        assertNull(p.colorFondo)
    }

    @Test
    fun elTamanoSeLimitaEntre12Y32() {
        assertEquals(12, Preferencias().conTamano(3).tamano)
        assertEquals(32, Preferencias().conTamano(99).tamano)
        assertEquals(20, Preferencias().conTamano(20).tamano)
    }

    @Test
    fun siguiendoAlSistemaElModoDependeDelSistema() {
        assertTrue(Preferencias().esOscuro(true))
        assertFalse(Preferencias().esOscuro(false))
    }

    @Test
    fun unModoExplicitoGanaSobreElSistema() {
        assertFalse(Preferencias().conModo(false).esOscuro(true))
        assertTrue(Preferencias().conModo(true).esOscuro(false))
    }

    @Test
    fun cambiarDeModoBorraLosColoresElegidos() {
        val p = Preferencias().conColorTexto(Paleta.CLAROS[0]).conColorFondo(Paleta.OSCUROS[2]).conModo(true)
        assertNull(p.colorTexto)
        assertNull(p.colorFondo)
        assertEquals(true, p.modoOscuro)
    }

    @Test
    fun coloresPredeterminadosDelModoClaro() {
        val c = Tema.lectura(Preferencias().conModo(false), true)
        assertEquals(0xFFF9F9F9.toInt(), c.fondo)
        assertEquals(0xFF2B2B2B.toInt(), c.texto)
    }

    @Test
    fun coloresPredeterminadosDelModoOscuro() {
        val c = Tema.lectura(Preferencias().conModo(true), false)
        assertEquals(0xFF2B2B2B.toInt(), c.fondo)
        assertEquals(0xFFA0A0A0.toInt(), c.texto)
    }

    @Test
    fun losColoresElegidosGananSobreLosPredeterminados() {
        val p = Preferencias().conModo(true).conColorFondo(Paleta.CLAROS[5]).conColorTexto(Paleta.OSCUROS[0])
        val c = Tema.lectura(p, true)
        assertEquals(Paleta.CLAROS[5], c.fondo)
        assertEquals(Paleta.OSCUROS[0], c.texto)
    }

    @Test
    fun laInterfazTieneSuPropioColorPorModo() {
        assertEquals(0xFFD1D1D1.toInt(), Tema.interfaz(false).barra)
        assertEquals(0xFF555555.toInt(), Tema.interfaz(false).textoMenu)
        assertEquals(0xFF1A1A1A.toInt(), Tema.interfaz(true).barra)
        assertEquals(0xFF9A9A9A.toInt(), Tema.interfaz(true).textoMenu)
    }

    @Test
    fun laPaletaTieneDoceColoresOpacosYDistintos() {
        val todos = Paleta.OSCUROS + Paleta.CLAROS
        assertEquals(12, todos.size)
        assertEquals(12, todos.toSet().size)
        assertTrue(todos.all { (it ushr 24) == 0xFF })
        assertTrue(Paleta.OSCUROS.none { Tema.esClaro(it) && it != Paleta.OSCUROS[5] })
    }

    @Test
    fun clasificaColoresClarosYOscuros() {
        assertTrue(Tema.esClaro(0xFFF9F9F9.toInt()))
        assertFalse(Tema.esClaro(0xFF2B2B2B.toInt()))
        assertTrue(Tema.esClaro(0xFFE2D1C2.toInt()))
        assertFalse(Tema.esClaro(0xFF1A1A1A.toInt()))
    }

    @Test
    fun lasTresFuentesTienenSuEtiqueta() {
        assertEquals(listOf("Moderna", "Elegante", "Consola"), Fuente.values().map { it.etiqueta })
    }
}
