package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes

// =====================================================================
// === MÓDULO: PARSER DE TEXTO PLANO (.txt) ============================
// Reglas:
//   - Una línea en blanco separa párrafos.
//   - Las líneas contiguas se unen en un solo párrafo (texto "cortado"
//     cada N columnas).
//   - Modo "una frase por línea": si casi todos los párrafos son de una
//     sola línea y cortos (subtítulos, versos), se fusionan hasta el fin
//     de oración, para que la voz no se detenga a media frase.
// =====================================================================
object ParserTxt {

    private val ESPACIOS = Regex("\\s+")
    private val FIN_DE_ORACION = Regex("[.!?…:»”\"]\\s*$")

    private class Grupo(val texto: String, val lineas: Int)

    fun analizar(texto: String): List<Bloque> {
        val grupos = ArrayList<Grupo>()
        var buffer = ArrayList<String>()

        fun cerrar() {
            if (buffer.isEmpty()) return
            grupos.add(Grupo(ESPACIOS.replace(buffer.joinToString(" "), " "), buffer.size))
            buffer = ArrayList()
        }

        for (linea in texto.split('\n')) {
            val t = linea.trim()
            if (t.isEmpty()) cerrar() else buffer.add(t)
        }
        cerrar()

        val parrafos = if (esUnaFrasePorLinea(grupos)) fusionarFrases(grupos) else grupos.map { it.texto }
        return parrafos.map { p -> Bloque(TipoBloque.PARRAFO, listOf(Tramo(p)), Voz.limpiar(p)) }
    }

    private fun esUnaFrasePorLinea(grupos: List<Grupo>): Boolean {
        val total = grupos.size
        if (total < Ajustes.TXT_MIN_PARRAFOS_PARA_DETECTAR) return false
        val unaLinea = grupos.count { it.lineas == 1 }.toDouble() / total
        if (unaLinea < Ajustes.TXT_PROPORCION_UNA_LINEA) return false
        val largos = grupos.map { it.texto.length }.sorted()
        return largos[largos.size / 2] <= Ajustes.TXT_LARGO_MEDIANO_MAX
    }

    private fun fusionarFrases(grupos: List<Grupo>): List<String> {
        val resultado = ArrayList<String>()
        var actual = ""
        for (g in grupos) {
            actual = if (actual.isEmpty()) g.texto else actual + " " + g.texto
            if (FIN_DE_ORACION.containsMatchIn(g.texto) || actual.length > Ajustes.TXT_FRASES_LARGO_MAX) {
                resultado.add(actual)
                actual = ""
            }
        }
        if (actual.isNotEmpty()) resultado.add(actual)
        return resultado
    }
}
