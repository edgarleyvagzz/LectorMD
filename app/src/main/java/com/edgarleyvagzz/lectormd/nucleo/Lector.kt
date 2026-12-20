package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes
import java.io.ByteArrayOutputStream
import java.io.InputStream

// =====================================================================
// === MÓDULO: PUNTO DE ENTRADA PARA ABRIR DOCUMENTOS ==================
// Decide el formato por la extensión, decodifica y convierte a bloques.
// =====================================================================
enum class Formato { MARKDOWN, TXT, EPUB }

object Lector {

    fun formatoDe(nombre: String): Formato? =
        when (nombre.substringAfterLast('.', "").lowercase()) {
            "md", "markdown", "mdown" -> Formato.MARKDOWN
            "txt" -> Formato.TXT
            "epub" -> Formato.EPUB
            else -> null
        }

    fun abrir(nombre: String, bytes: ByteArray): Documento {
        val formato = formatoDe(nombre) ?: throw ErrorLector("Formato no soportado. Usa archivos .md, .txt o .epub.")
        if (formato == Formato.EPUB) throw ErrorLector("El soporte de EPUB llegará en una etapa posterior.")
        val texto = Decodificador.decodificar(bytes)
        val bloques = if (formato == Formato.MARKDOWN) ParserMarkdown.analizar(texto) else ParserTxt.analizar(texto)
        if (bloques.isEmpty()) throw ErrorLector("El documento no tiene texto que mostrar.")
        return Documento(bloques)
    }

    /** Lee un flujo completo, pero se detiene con un error si pasa del límite de tamaño. */
    fun leerConLimite(entrada: InputStream): ByteArray {
        val salida = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = entrada.read(buffer)
            if (n < 0) break
            total += n
            if (total > Ajustes.LIMITE_BYTES_ARCHIVO) throw ErrorLector(mensajeLimite())
            salida.write(buffer, 0, n)
        }
        return salida.toByteArray()
    }

    fun mensajeLimite(): String =
        "El archivo supera el límite de " + (Ajustes.LIMITE_BYTES_ARCHIVO / (1024 * 1024)) + " MB."
}
