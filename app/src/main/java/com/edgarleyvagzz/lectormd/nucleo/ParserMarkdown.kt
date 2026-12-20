package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes
import java.util.Base64
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

// =====================================================================
// === MÓDULO: PARSER DE MARKDOWN ======================================
// Texto markdown -> lista de bloques. Usa la librería commonmark-java.
// Reglas propias:
//   - HTML crudo no se interpreta: se muestra como texto (así "<<nadie>>"
//     se conserva) salvo etiquetas HTML conocidas, que se descartan.
//   - Solo se muestran imágenes incrustadas en base64 (data:image/...).
//   - Tablas: cada fila es una "tarjeta" (apta para pantallas angostas).
//   - Enlaces: solo el texto visible, sin acción.
// =====================================================================
object ParserMarkdown {

    private val parser: Parser = Parser.builder()
        .extensions(listOf(TablesExtension.create()))
        .build()

    fun analizar(textoOriginal: String): List<Bloque> {
        val texto = Obsidian.preparar(textoOriginal)
        val raiz = parser.parse(texto)
        val constructor = Constructor()
        constructor.hijos(raiz, false, 0)
        return constructor.salida
    }

    private val HTML_CONOCIDO = Regex(
        "^</?(br|b|i|u|em|strong|span|div|p|a|img|sup|sub|small|mark|code|pre|kbd|center|font|hr|s|del|ins)\\b[^>]*>$",
        RegexOption.IGNORE_CASE
    )
    private val SALTO_HTML = Regex("^<br\\s*/?>$", RegexOption.IGNORE_CASE)
    private val ETIQUETA_HTML = Regex("<[^>]*>")
    private val ESPACIOS = Regex("\\s+")

    private class Constructor {
        val salida = ArrayList<Bloque>()

        fun hijos(padre: Node, enCita: Boolean, profundidad: Int) {
            var n: Node? = padre.firstChild
            while (n != null) {
                val actual: Node = n
                bloque(actual, enCita, profundidad)
                n = actual.next
            }
        }

        private fun bloque(n: Node, enCita: Boolean, profundidad: Int) {
            when (n) {
                is Heading -> titulo(n)
                is Paragraph -> textoEnBloques(n, if (enCita) TipoBloque.CITA else TipoBloque.PARRAFO, 0, "")
                is BulletList -> lista(n, false, profundidad, enCita)
                is OrderedList -> lista(n, true, profundidad, enCita)
                is BlockQuote -> hijos(n, true, profundidad)
                is FencedCodeBlock -> codigo(n.literal)
                is IndentedCodeBlock -> codigo(n.literal)
                is ThematicBreak -> salida.add(Bloque(TipoBloque.SEPARADOR))
                is HtmlBlock -> htmlBloque(n.literal)
                is TableBlock -> tabla(n)
                else -> hijos(n, enCita, profundidad)
            }
        }

        private fun titulo(h: Heading) {
            val tramos = ArrayList<Tramo>()
            recorrerInline(h, false, false, tramos, null) { }
            val lista = limpiarTramos(tramos)
            if (lista.isEmpty()) return
            var voz = Voz.limpiar(textoDe(lista))
            if (voz.isNotEmpty() && voz[voz.length - 1] !in ".!?…:;") voz += "."
            salida.add(Bloque(TipoBloque.TITULO, lista, voz, nivel = h.level))
        }

        /** Emite uno o más bloques de texto (las imágenes en medio parten el párrafo). */
        private fun textoEnBloques(padre: Node, tipo: TipoBloque, nivel: Int, marcador: String): Boolean {
            var marcadorUsado = false
            val tramos = ArrayList<Tramo>()

            fun vaciar() {
                val lista = limpiarTramos(tramos)
                tramos.clear()
                if (lista.isEmpty()) return
                val voz = Voz.limpiar(textoDe(lista))
                salida.add(Bloque(tipo, lista, voz, nivel = nivel, marcador = if (marcadorUsado) "" else marcador))
                marcadorUsado = true
            }

            val separaEnSaltoSimple = Ajustes.SALTO_SIMPLE_ES_PARRAFO && tipo != TipoBloque.ITEM_LISTA
            val alSaltoSimple: (() -> Unit)? = if (separaEnSaltoSimple) { { vaciar() } } else null
            recorrerInline(padre, false, false, tramos, alSaltoSimple) { img ->
                vaciar()
                imagen(img)
            }
            vaciar()
            return marcadorUsado
        }

        private fun lista(l: Node, ordenada: Boolean, profundidad: Int, enCita: Boolean) {
            var contador = 1
            var iter: Node? = l.firstChild
            while (iter != null) {
                val item: Node = iter
                if (item is ListItem) {
                    var marcadorPendiente = if (ordenada) "$contador." else "•"
                    contador++
                    var h: Node? = item.firstChild
                    while (h != null) {
                        val actual: Node = h
                        when (actual) {
                            is Paragraph -> {
                                if (textoEnBloques(actual, TipoBloque.ITEM_LISTA, profundidad, marcadorPendiente)) {
                                    marcadorPendiente = ""
                                }
                            }
                            is BulletList -> lista(actual, false, profundidad + 1, enCita)
                            is OrderedList -> lista(actual, true, profundidad + 1, enCita)
                            else -> bloque(actual, enCita, profundidad + 1)
                        }
                        h = actual.next
                    }
                }
                iter = item.next
            }
        }

        private fun codigo(literal: String) {
            val t = literal.trimEnd('\n')
            if (t.isBlank()) return
            salida.add(Bloque(TipoBloque.CODIGO, listOf(Tramo(t, codigo = true))))
        }

        private fun htmlBloque(literal: String) {
            val t = ESPACIOS.replace(ETIQUETA_HTML.replace(literal, " "), " ").trim()
            if (t.isEmpty()) return
            salida.add(Bloque(TipoBloque.PARRAFO, listOf(Tramo(t)), Voz.limpiar(t)))
        }

        private fun imagen(img: Image) {
            val destino: String = img.destination ?: return
            if (!destino.startsWith("data:image/")) return
            val corte = destino.indexOf(";base64,")
            if (corte < 0) return
            val bytes = try {
                Base64.getMimeDecoder().decode(destino.substring(corte + 8))
            } catch (e: IllegalArgumentException) {
                return
            }
            if (bytes.isEmpty()) return
            val alt = textoPlano(img).trim()
            salida.add(Bloque(TipoBloque.IMAGEN, textoVoz = Voz.limpiar(alt), imagen = bytes, alt = alt))
        }

        // ---- Tablas: cada fila se convierte en una tarjeta --------------------------------
        private fun tabla(t: TableBlock) {
            var encabezados: List<String> = emptyList()
            var n: Node? = t.firstChild
            while (n != null) {
                val actual: Node = n
                if (actual is TableHead) {
                    val fila = actual.firstChild
                    if (fila != null) encabezados = celdas(fila).map { textoDe(it).trim() }
                } else if (actual is TableBody) {
                    var f: Node? = actual.firstChild
                    while (f != null) {
                        val fila: Node = f
                        if (fila is TableRow) filaDeTabla(celdas(fila), encabezados)
                        f = fila.next
                    }
                }
                n = actual.next
            }
        }

        private fun celdas(fila: Node): List<List<Tramo>> {
            val resultado = ArrayList<List<Tramo>>()
            var c: Node? = fila.firstChild
            while (c != null) {
                val actual: Node = c
                if (actual is TableCell) {
                    val tramos = ArrayList<Tramo>()
                    recorrerInline(actual, false, false, tramos, null) { }
                    resultado.add(limpiarTramos(tramos))
                }
                c = actual.next
            }
            return resultado
        }

        private fun filaDeTabla(celdas: List<List<Tramo>>, encabezados: List<String>) {
            val visibles = ArrayList<Tramo>()
            val voz = StringBuilder()
            var primero = true
            for ((i, celda) in celdas.withIndex()) {
                if (celda.isEmpty()) continue
                val etiqueta = encabezados.getOrNull(i).orEmpty()
                if (primero) {
                    for (tr in celda) visibles.add(tr.copy(negrita = true))
                    voz.append(textoDe(celda)).append(". ")
                    primero = false
                } else {
                    visibles.add(Tramo("\n"))
                    if (etiqueta.isNotEmpty()) {
                        visibles.add(Tramo("$etiqueta: ", negrita = true))
                        voz.append(etiqueta).append(": ")
                    }
                    visibles.addAll(celda)
                    voz.append(textoDe(celda)).append(". ")
                }
            }
            val lista = limpiarTramos(visibles)
            if (lista.isEmpty()) return
            salida.add(Bloque(TipoBloque.TABLA_FILA, lista, Voz.limpiar(voz.toString())))
        }

        // ---- Texto en línea ---------------------------------------------------------------
        private fun recorrerInline(
            padre: Node,
            negrita: Boolean,
            cursiva: Boolean,
            destino: MutableList<Tramo>,
            alSaltoSimple: (() -> Unit)?,
            alImagen: (Image) -> Unit
        ) {
            var n: Node? = padre.firstChild
            while (n != null) {
                val actual: Node = n
                when (actual) {
                    is Text -> destino.add(Tramo(actual.literal, negrita, cursiva))
                    is Emphasis -> recorrerInline(actual, negrita, true, destino, alSaltoSimple, alImagen)
                    is StrongEmphasis -> recorrerInline(actual, true, cursiva, destino, alSaltoSimple, alImagen)
                    is Code -> destino.add(Tramo(actual.literal, negrita, cursiva, codigo = true))
                    is SoftLineBreak -> {
                        if (alSaltoSimple != null) alSaltoSimple() else destino.add(Tramo(" ", negrita, cursiva))
                    }
                    is HardLineBreak -> destino.add(Tramo("\n", negrita, cursiva))
                    is Link -> recorrerInline(actual, negrita, cursiva, destino, alSaltoSimple, alImagen)
                    is Image -> alImagen(actual)
                    is HtmlInline -> htmlEnLinea(actual.literal, negrita, cursiva, destino)
                    else -> recorrerInline(actual, negrita, cursiva, destino, alSaltoSimple, alImagen)
                }
                n = actual.next
            }
        }

        private fun htmlEnLinea(literal: String, negrita: Boolean, cursiva: Boolean, destino: MutableList<Tramo>) {
            val t = literal.trim()
            when {
                SALTO_HTML.matches(t) -> destino.add(Tramo("\n", negrita, cursiva))
                HTML_CONOCIDO.matches(t) -> Unit
                else -> destino.add(Tramo(literal, negrita, cursiva))
            }
        }

        private fun textoPlano(padre: Node): String {
            val sb = StringBuilder()
            var n: Node? = padre.firstChild
            while (n != null) {
                val actual: Node = n
                when (actual) {
                    is Text -> sb.append(actual.literal)
                    is Code -> sb.append(actual.literal)
                    else -> sb.append(textoPlano(actual))
                }
                n = actual.next
            }
            return sb.toString()
        }

        private fun textoDe(tramos: List<Tramo>): String = tramos.joinToString("") { it.texto }

        private fun limpiarTramos(entrada: List<Tramo>): List<Tramo> {
            val fusion = ArrayList<Tramo>()
            for (t in entrada) {
                if (t.texto.isEmpty()) continue
                val ultimo = if (fusion.isEmpty()) null else fusion[fusion.size - 1]
                if (ultimo != null && ultimo.negrita == t.negrita && ultimo.cursiva == t.cursiva && ultimo.codigo == t.codigo) {
                    fusion[fusion.size - 1] = ultimo.copy(texto = ultimo.texto + t.texto)
                } else {
                    fusion.add(t)
                }
            }
            if (fusion.isEmpty()) return fusion
            fusion[0] = fusion[0].copy(texto = fusion[0].texto.trimStart())
            val i = fusion.size - 1
            fusion[i] = fusion[i].copy(texto = fusion[i].texto.trimEnd())
            return fusion.filter { it.texto.isNotEmpty() }
        }
    }
}
