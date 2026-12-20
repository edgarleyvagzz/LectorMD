package com.edgarleyvagzz.lectormd.nucleo

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

// =====================================================================
// === MÓDULO: DECODIFICADOR DE TEXTO ==================================
// Convierte bytes en texto: UTF-8 (con o sin BOM), UTF-16 con BOM, o
// Windows-1252 ("ANSI" del Bloc de notas) si no es UTF-8 válido.
// Siempre devuelve saltos de línea normalizados a "\n".
// =====================================================================
object Decodificador {

    private val WINDOWS_1252: Charset = Charset.forName("windows-1252")

    fun decodificar(bytes: ByteArray): String {
        val texto = decodificarSinNormalizar(bytes)
        return texto.replace("\r\n", "\n").replace('\r', '\n').removePrefix("\uFEFF")
    }

    private fun decodificarSinNormalizar(bytes: ByteArray): String {
        val n = bytes.size
        if (n >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, n - 3, Charsets.UTF_8)
        }
        if (n >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, n - 2, Charsets.UTF_16LE)
        }
        if (n >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, n - 2, Charsets.UTF_16BE)
        }
        return try {
            val decodificador = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decodificador.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: CharacterCodingException) {
            String(bytes, WINDOWS_1252)
        }
    }
}
