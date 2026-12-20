package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes

// =====================================================================
// === MÓDULO: LIMPIEZA DE TEXTO PARA VOZ ==============================
// La voz nunca debe pronunciar símbolos de formato, emojis, direcciones
// web ni ráfagas largas sin espacios (por ejemplo, base64).
// =====================================================================
object Voz {

    private val EMOJIS = Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}\\x{200D}]")
    private val SIMBOLOS = Regex("[*_#|~^\\\\<>`\\[\\]{}]")
    private val ESPACIOS = Regex("\\s+")
    private val SOLO_GUIONES = Regex("^[-–—]+$")
    private val GUION_INICIAL = Regex("^-(?=\\p{L})")

    fun limpiar(entrada: String): String {
        if (entrada.isBlank()) return ""
        val fichas = ESPACIOS.split(entrada.trim())
            .filter { it.isNotEmpty() && !esIlegible(it) && !SOLO_GUIONES.matches(it) }
            .map { GUION_INICIAL.replace(it, "") }
        var t = fichas.joinToString(" ")
        t = EMOJIS.replace(t, " ")
        t = SIMBOLOS.replace(t, " ")
        return ESPACIOS.replace(t, " ").trim()
    }

    private fun esIlegible(ficha: String): Boolean =
        ficha.length > Ajustes.LARGO_MAX_PALABRA_VOZ ||
            ficha.contains("://") ||
            ficha.startsWith("www.")
}
