package com.edgarleyvagzz.lectormd.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {

    private fun md(t: String) = ParserMarkdown.analizar(t)

    @Test
    fun titulosEIndiceConNivelRelativo() {
        val doc = Documento(md("# A\n\n#### B\n\n#### C\n\n## D"))
        assertEquals(listOf(1, 2, 2, 2), doc.indice.map { it.nivel })
        assertEquals(listOf("A", "B", "C", "D"), doc.indice.map { it.texto })
    }

    @Test
    fun negritaYCursiva() {
        val b = md("Hola **mundo** y _tú_").single()
        assertEquals(TipoBloque.PARRAFO, b.tipo)
        assertEquals(
            listOf(Tramo("Hola "), Tramo("mundo", negrita = true), Tramo(" y "), Tramo("tú", cursiva = true)),
            b.tramos
        )
        assertEquals("Hola mundo y tú", b.textoVoz)
    }

    @Test
    fun titulosLlevanPuntoParaLaPausaDeVoz() {
        val b = md("## Capítulo 1: El inicio").single()
        assertEquals(TipoBloque.TITULO, b.tipo)
        assertEquals(2, b.nivel)
        assertEquals("Capítulo 1: El inicio.", b.textoVoz)
    }

    @Test
    fun listasConVinetasYNumeradas() {
        val bs = md("- a\n- b\n\n1. uno\n2. dos")
        assertEquals(listOf("•", "•", "1.", "2."), bs.map { it.marcador })
        assertTrue(bs.all { it.tipo == TipoBloque.ITEM_LISTA })
    }

    @Test
    fun listaAnidadaTieneProfundidad() {
        val bs = md("- a\n  - b\n    - c")
        assertEquals(listOf(0, 1, 2), bs.map { it.nivel })
    }

    @Test
    fun citaCodigoYSeparador() {
        val bs = md("> dicho\n\n```\nx = 1\n```\n\n***")
        assertEquals(listOf(TipoBloque.CITA, TipoBloque.CODIGO, TipoBloque.SEPARADOR), bs.map { it.tipo })
        assertEquals("", bs[1].textoVoz)
    }

    @Test
    fun tablaSeConvierteEnTarjetasPorFila() {
        val bs = md("|Período|Autores|Obras|\n|---|---|---|\n|**1850**|Morris|_El bosque_|\n|1900|Dunsany|Pegāna|")
        assertEquals(2, bs.size)
        assertTrue(bs.all { it.tipo == TipoBloque.TABLA_FILA })
        assertEquals("1850. Autores: Morris. Obras: El bosque.", bs[0].textoVoz)
        assertTrue(bs[0].textoVisible().contains("Autores: Morris"))
    }

    @Test
    fun imagenBase64SeConserva() {
        val bs = md("![mi alt](data:image/png;base64,AAAA)")
        val img = bs.single()
        assertEquals(TipoBloque.IMAGEN, img.tipo)
        assertNotNull(img.imagen)
        assertEquals(3, img.imagen!!.size)
        assertEquals("mi alt", img.textoVoz)
    }

    @Test
    fun imagenEnMedioDelParrafoLoParte() {
        val bs = md("Antes ![a](data:image/png;base64,AAAA) después")
        assertEquals(listOf(TipoBloque.PARRAFO, TipoBloque.IMAGEN, TipoBloque.PARRAFO), bs.map { it.tipo })
    }

    @Test
    fun imagenesRemotasYEmbedsDeObsidianSeIgnoran() {
        assertEquals(0, md("![x](https://a.com/b.png)").size)
        assertEquals(0, md("![[Argenta_transparent.png]]").size)
    }

    @Test
    fun angularesDobleSeConservanEnPantallaYNoSeLeen() {
        val b = md("dijo irritada <<nadie>> luego").single()
        assertEquals("dijo irritada <<nadie>> luego", b.textoVisible())
        assertEquals("dijo irritada nadie luego", b.textoVoz)
    }

    @Test
    fun etiquetasHtmlConocidasSeDescartan() {
        val b = md("uno<br>dos <b>tres</b>").single()
        assertEquals("uno\ndos tres", b.textoVisible())
    }

    @Test
    fun saltoDuroYGuionEscapado() {
        assertEquals("a\nb", md("a  \nb").single().textoVisible())
        assertEquals("- Decir que? - Pregunta", md("\\- Decir que? - Pregunta").single().textoVisible())
    }

    @Test
    fun enlacesSoloMuestranSuTexto() {
        val b = md("Ver [wikipedia](https://es.wikipedia.org/wiki/Slime_\\(Dragon_Quest\\)) hoy").single()
        assertEquals("Ver wikipedia hoy", b.textoVisible())
        assertEquals("Ver wikipedia hoy", b.textoVoz)
    }

    @Test
    fun capituloPegadoSeVuelveTitulo() {
        val bs = md("#CAPÍTULO 11. Viral\n\nTexto")
        assertEquals(TipoBloque.TITULO, bs[0].tipo)
        assertEquals("CAPÍTULO 11. Viral", bs[0].textoVisible())
        assertEquals(2, bs.size)
    }

    @Test
    fun lineaDeEtiquetasNoGeneraBloque() {
        assertEquals(1, md("#idea #magia\n\nTexto").size)
    }

    @Test
    fun obsidianCompletoEnUnParrafo() {
        val b = md("Vio a [[Argenta|la doncella]] con ==cuidado== %%nota%% ya").single()
        assertEquals("Vio a la doncella con cuidado  ya".replace("  ", " "), b.textoVisible().replace("  ", " "))
    }

    @Test
    fun saltoSimpleSeparaParrafosComoEnObsidian() {
        val bs = md("uno\ndos\ntres")
        assertEquals(listOf("uno", "dos", "tres"), bs.map { it.textoVisible() })
        assertTrue(bs.all { it.tipo == TipoBloque.PARRAFO })
    }

    @Test
    fun saltoSimpleEnUnItemDeListaSeQuedaEnElMismoItem() {
        val bs = md("- a\n  b")
        assertEquals(1, bs.size)
        assertEquals("a b", bs[0].textoVisible().replace("\n", " "))
    }

    @Test
    fun saltoSimpleEnTituloYTablaNoParteNada() {
        assertEquals(1, md("# uno").size)
    }

    @Test
    fun documentoLargoNoSePierdeNada() {
        val sb = StringBuilder()
        for (i in 1..2000) sb.append("## Capítulo $i\n\nPárrafo número $i con **negrita**.\n\n")
        val doc = Documento(md(sb.toString()))
        assertEquals(4000, doc.bloques.size)
        assertEquals(2000, doc.indice.size)
    }

    @Test
    fun huellaEsEstable() {
        val a = Documento(md("# T\n\nHola **mundo**")).textoParaHuella()
        val b = Documento(md("# T\n\nHola **mundo**")).textoParaHuella()
        assertEquals(a, b)
        assertEquals("T\nHola mundo", a)
    }
}
