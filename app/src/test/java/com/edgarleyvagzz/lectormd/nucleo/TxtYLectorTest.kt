package com.edgarleyvagzz.lectormd.nucleo

import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TxtTest {

    @Test
    fun lineasContiguasSeUnenYLaLineaEnBlancoSepara() {
        val bs = ParserTxt.analizar("linea uno\nlinea dos\n\notro párrafo")
        assertEquals(listOf("linea uno linea dos", "otro párrafo"), bs.map { it.textoVisible() })
    }

    @Test
    fun modoUnaFrasePorLineaFusionaHastaElFinDeOracion() {
        val sb = StringBuilder()
        for (i in 1..15) sb.append("Había una vez\n\nuna princesa.\n\n")
        val bs = ParserTxt.analizar(sb.toString())
        assertEquals(15, bs.size)
        assertEquals("Había una vez una princesa.", bs[0].textoVisible())
    }

    @Test
    fun parrafosLargosDeUnaLineaNoSeFusionan() {
        val larga = "palabra ".repeat(20).trim()
        val sb = StringBuilder()
        for (i in 1..25) sb.append(larga).append("\n\n")
        assertEquals(25, ParserTxt.analizar(sb.toString()).size)
    }

    @Test
    fun conPocosParrafosNoActivaElModoFrases() {
        val bs = ParserTxt.analizar("Hola\n\namigo\n\nmío")
        assertEquals(3, bs.size)
    }

    @Test
    fun rafagaLargaNoSeLeeEnVoz() {
        val bs = ParserTxt.analizar("antes " + "Q".repeat(500) + " después")
        assertEquals("antes después", bs.single().textoVoz)
    }

    @Test
    fun textoVacioNoDaBloques() {
        assertEquals(0, ParserTxt.analizar("  \n\n \n").size)
    }
}

class LectorTest {

    @Test
    fun formatoPorExtension() {
        assertEquals(Formato.MARKDOWN, Lector.formatoDe("Nota.MD"))
        assertEquals(Formato.TXT, Lector.formatoDe("a.txt"))
        assertEquals(Formato.EPUB, Lector.formatoDe("libro.epub"))
        assertEquals(null, Lector.formatoDe("foto.png"))
        assertEquals(null, Lector.formatoDe("sinextension"))
    }

    @Test
    fun txtAnsiRealisticoConCrlf() {
        val original = "Había una vez\r\n\r\nuna princesa hermosa.\r\n\r\n¿Qué pasó, niño?\r\n"
        val doc = Lector.abrir("cuento.txt", original.toByteArray(charset("windows-1252")))
        assertTrue(doc.bloques.joinToString(" ") { it.textoVisible() }.contains("¿Qué pasó, niño?"))
    }

    @Test
    fun epubTodaviaNoSoportado() {
        try {
            Lector.abrir("libro.epub", ByteArray(10))
            fail("debía fallar")
        } catch (e: ErrorLector) {
            assertTrue(e.message!!.contains("EPUB"))
        }
    }

    @Test
    fun formatoDesconocidoDaError() {
        try {
            Lector.abrir("foto.png", ByteArray(10))
            fail("debía fallar")
        } catch (e: ErrorLector) {
            assertTrue(e.message!!.contains("no soportado"))
        }
    }

    @Test
    fun documentoSinTextoDaError() {
        try {
            Lector.abrir("vacio.md", "   \n\n".toByteArray())
            fail("debía fallar")
        } catch (e: ErrorLector) {
            assertTrue(e.message!!.contains("no tiene texto"))
        }
    }

    @Test
    fun limiteDeTamanoSeAplicaLeyendoElFlujo() {
        val sobra = com.edgarleyvagzz.lectormd.Ajustes.LIMITE_BYTES_ARCHIVO + 1
        val flujo = object : InputStream() {
            var restantes = sobra
            override fun read(): Int = if (restantes-- > 0) 0 else -1
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (restantes <= 0) return -1
                val n = minOf(len.toLong(), restantes).toInt()
                restantes -= n
                return n
            }
        }
        try {
            Lector.leerConLimite(flujo)
            fail("debía fallar")
        } catch (e: ErrorLector) {
            assertTrue(e.message!!.contains("30 MB"))
        }
    }

    @Test
    fun flujoPequenoSeLeeCompleto() {
        val bytes = "hola".toByteArray()
        assertEquals(4, Lector.leerConLimite(bytes.inputStream()).size)
    }
}
