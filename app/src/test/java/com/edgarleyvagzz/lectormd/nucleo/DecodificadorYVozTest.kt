package com.edgarleyvagzz.lectormd.nucleo

import org.junit.Assert.assertEquals
import org.junit.Test

class DecodificadorTest {

    @Test
    fun utf8ConTildes() {
        val original = "Había una vez, ¿niño? ¡Sí! Ñandú á é í ó ú"
        assertEquals(original, Decodificador.decodificar(original.toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun utf8ConBomSeQuitaElBom() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "hola".toByteArray(Charsets.UTF_8)
        assertEquals("hola", Decodificador.decodificar(bytes))
    }

    @Test
    fun ansiWindows1252SeDetectaYSeDecodifica() {
        val original = "Había una vez, ¿niño? ¡Sí! Ñandú, canción"
        val bytes = original.toByteArray(charset("windows-1252"))
        assertEquals(original, Decodificador.decodificar(bytes))
    }

    @Test
    fun saltosDeLineaSeNormalizan() {
        assertEquals("a\nb\nc", Decodificador.decodificar("a\r\nb\rc".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun utf16ConBom() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + "Sí señor".toByteArray(Charsets.UTF_16LE)
        assertEquals("Sí señor", Decodificador.decodificar(bytes))
    }
}

class VozTest {

    @Test
    fun quitaMarcasDeFormato() {
        assertEquals("hola mundo 1", Voz.limpiar("**hola** _mundo_ #1"))
    }

    @Test
    fun quitaEmojis() {
        assertEquals("¡Épico!", Voz.limpiar("¡Épico! ⚔️🐉🔮"))
    }

    @Test
    fun quitaDireccionesWeb() {
        assertEquals("mira ya", Voz.limpiar("mira https://example.com/algo_raro ya"))
    }

    @Test
    fun quitaRafagasLargasSinEspacios() {
        val base64 = "A".repeat(100)
        assertEquals("antes después", Voz.limpiar("antes $base64 después"))
    }

    @Test
    fun quitaAngulares() {
        assertEquals("dijo nadie más", Voz.limpiar("dijo <<nadie>> más"))
    }

    @Test
    fun guionesDeDialogoNoSeLeen() {
        assertEquals("Idiota, Mike dijo", Voz.limpiar("-Idiota, - Mike dijo"))
    }

    @Test
    fun textoVacioDaVacio() {
        assertEquals("", Voz.limpiar("   "))
    }
}
