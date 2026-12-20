package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes

// =====================================================================
// === MÓDULO: PREPARACIÓN DE SINTAXIS DE OBSIDIAN =====================
// Se ejecuta ANTES de interpretar el markdown. Transforma o elimina lo
// que markdown estándar no conoce. No toca los bloques de código.
//   metadatos YAML ........ se eliminan
//   %%comentario%% ........ se elimina
//   ![[archivo.png]] ...... se elimina (la imagen no está disponible)
//   [[nota|alias]] ........ queda "alias" (o el nombre de la nota)
//   ==resaltado== ......... queda el texto
//   > [!tipo] Título ...... queda el título (sin la etiqueta)
//   - [ ] tarea ........... queda "tarea" (sin la casilla)
//   #etiqueta (sola) ...... se elimina la línea
//   #TÍTULO texto ......... (sin espacio tras #) se trata como título
// =====================================================================
object Obsidian {

    private val COMENTARIO = Regex("%%.*?%%", RegexOption.DOT_MATCHES_ALL)
    private val EMBED = Regex("!\\[\\[[^\\]\\n]*\\]\\]")
    private val WIKI = Regex("\\[\\[([^\\]\\n|]*)(?:\\|([^\\]\\n]*))?\\]\\]")
    private val RESALTADO = Regex("==([^=\\n]+)==")
    private val CALLOUT = Regex("^([ \\t]*(?:>[ \\t]*)+)\\[![^\\]\\n]+\\][+-]?[ \\t]?", RegexOption.MULTILINE)
    private val CASILLA = Regex("^([ \\t]*(?:[-*+]|\\d+[.)])[ \\t]+)\\[[ xX]\\][ \\t]+", RegexOption.MULTILINE)
    private val NUMERAL_PEGADO = Regex("^(#{1,6})(?=[^\\s#])")
    private val ETIQUETA = Regex("^#[\\p{L}\\p{N}_/-]+$")
    private val ESPACIOS = Regex("\\s+")
    private val CLAVE_YAML = Regex("^[\\p{L}\\w-]+:.*")

    fun preparar(entrada: String): String {
        val lineas = quitarMetadatos(entrada).split('\n')
        val salida = StringBuilder()
        val normal = StringBuilder()
        var enCerca = false
        var marca = ""

        fun vaciarNormal() {
            if (normal.isNotEmpty()) {
                salida.append(procesarNormal(normal.toString()))
                normal.setLength(0)
            }
        }

        for (linea in lineas) {
            val s = linea.trimStart()
            val abreCerca = s.startsWith("```") || s.startsWith("~~~")
            if (!enCerca && abreCerca) {
                vaciarNormal()
                enCerca = true
                marca = s.substring(0, 3)
                salida.append(linea).append('\n')
                continue
            }
            if (enCerca) {
                salida.append(linea).append('\n')
                if (s.startsWith(marca)) enCerca = false
                continue
            }
            normal.append(linea).append('\n')
        }
        vaciarNormal()
        return salida.toString()
    }

    private fun quitarMetadatos(t: String): String {
        if (!t.startsWith("---\n")) return t
        val lineas = t.split('\n')
        var fin = -1
        for (i in 1 until minOf(lineas.size, 200)) {
            val s = lineas[i].trimEnd()
            if (s == "---" || s == "...") { fin = i; break }
        }
        if (fin < 0) return t
        val primera = lineas.subList(1, fin).firstOrNull { it.isNotBlank() } ?: return t
        if (!CLAVE_YAML.matches(primera)) return t
        return lineas.drop(fin + 1).joinToString("\n")
    }

    private fun procesarNormal(entrada: String): String {
        var t = COMENTARIO.replace(entrada, "")
        t = EMBED.replace(t, "")
        t = WIKI.replace(t) { m -> textoWiki(m.groupValues[1], m.groups[2]?.value) }
        t = RESALTADO.replace(t) { m -> m.groupValues[1] }
        t = CALLOUT.replace(t) { m -> m.groupValues[1] }
        t = CASILLA.replace(t) { m -> m.groupValues[1] }
        return t.split('\n').joinToString("\n") { transformarLinea(it) }
    }

    private fun textoWiki(destino: String, alias: String?): String {
        if (!alias.isNullOrBlank()) return alias.trim()
        val d = destino.trim()
        if (d.startsWith("#")) return d.removePrefix("#").removePrefix("^").trim()
        return d.substringBefore('#').substringBefore('^').substringAfterLast('/').trim()
    }

    private fun transformarLinea(linea: String): String {
        if (!NUMERAL_PEGADO.containsMatchIn(linea)) return linea
        val fichas = ESPACIOS.split(linea.trim())
        if (fichas.all { ETIQUETA.matches(it) }) return ""
        if (Ajustes.LINEA_CON_NUMERAL_PEGADO_ES_TITULO) {
            return NUMERAL_PEGADO.replace(linea) { m -> m.groupValues[1] + " " }
        }
        return linea
    }
}
