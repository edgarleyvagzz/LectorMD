package com.edgarleyvagzz.lectormd.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianTest {

    private fun p(t: String) = Obsidian.preparar(t).trim()

    @Test
    fun comentarioEnLinea() {
        assertEquals("a  b", p("a %%oculto%% b"))
    }

    @Test
    fun comentarioMultilinea() {
        assertEquals("antes\n\ndespués", p("antes\n%%\nnota\nprivada\n%%\ndespués"))
    }

    @Test
    fun embedsSeEliminan() {
        assertFalse(p("x\n![[Argenta_transparent.png]]\ny").contains("Argenta"))
    }

    @Test
    fun enlacesInternos() {
        assertEquals("alias", p("[[Nota|alias]]"))
        assertEquals("Nota", p("[[Carpeta/Nota#Sección]]"))
        assertEquals("Nota", p("[[Nota]]"))
    }

    @Test
    fun resaltado() {
        assertEquals("esto es importante ya", p("esto es ==importante== ya"))
    }

    @Test
    fun llamadasSinEtiqueta() {
        assertEquals("> Título\n> cuerpo", p("> [!note] Título\n> cuerpo"))
    }

    @Test
    fun casillasSeQuitan() {
        assertEquals("- tarea\n- hecha", p("- [ ] tarea\n- [x] hecha"))
    }

    @Test
    fun lineaSoloDeEtiquetasSeElimina() {
        assertEquals("Texto", p("#idea #magia\nTexto"))
    }

    @Test
    fun numeralPegadoSeVuelveTitulo() {
        assertEquals("# CAPÍTULO 11. Viral", p("#CAPÍTULO 11. Viral"))
    }

    @Test
    fun encabezadoNormalNoSeToca() {
        assertEquals("#### Nombre y Oficio", p("#### Nombre y Oficio"))
    }

    @Test
    fun metadatosYamlSeEliminan() {
        assertEquals("Hola", p("---\ntitulo: X\ntags: [a]\n---\nHola"))
    }

    @Test
    fun separadorInicialSinYamlNoSeTocaSiNoParecenMetadatos() {
        val t = "---\nHola mundo\n---\nAdiós"
        assertTrue(p(t).contains("Hola mundo"))
    }

    @Test
    fun bloquesDeCodigoNoSeTocan() {
        val t = "```\n%%no%% [[x]] #CAPITULO 1\n```"
        assertEquals(t, p(t))
    }
}
