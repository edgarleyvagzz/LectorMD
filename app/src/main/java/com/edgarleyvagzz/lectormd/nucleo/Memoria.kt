package com.edgarleyvagzz.lectormd.nucleo

import com.edgarleyvagzz.lectormd.Ajustes
import java.security.MessageDigest

// =====================================================================
// === MÓDULO: MEMORIA (POSICIÓN, ÚLTIMO DOCUMENTO Y RECIENTES) ========
// Lógica pura, sin Android. El almacenamiento real (SQLite) está en
// AlmacenSqlite.kt; en las pruebas se usa uno en memoria.
// =====================================================================

/** Posición de lectura: número de bloque y fracción (0 a 1) de su altura ya recorrida. */
data class Posicion(val bloque: Int = 0, val fraccion: Float = 0f)

data class RegistroDocumento(
    val huella: String,
    val nombre: String,
    /** Dirección del archivo; null para el documento por defecto. */
    val uri: String?,
    val ultimoAcceso: Long,
    val enRecientes: Boolean,
    val bloque: Int,
    val fraccion: Float
)

interface Almacen {
    fun obtener(huella: String): RegistroDocumento?
    fun guardar(registro: RegistroDocumento)
    fun todos(): List<RegistroDocumento>
    fun metaObtener(clave: String): String?
    fun metaPoner(clave: String, valor: String?)
}

/** Identidad de un documento: SHA-256 de su texto limpio (no de los bytes del archivo). */
object Huella {
    fun de(documento: Documento): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(documento.textoParaHuella().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

class Memoria(
    private val almacen: Almacen,
    private val reloj: () -> Long = { System.currentTimeMillis() }
) {

    /** Registra que se abrió un documento y devuelve dónde se quedó la última vez. */
    fun abrir(huella: String, nombre: String, uri: String?): Posicion {
        val previo = almacen.obtener(huella)
        val registro = RegistroDocumento(
            huella = huella,
            nombre = nombre,
            uri = uri,
            ultimoAcceso = reloj(),
            enRecientes = uri != null,
            bloque = previo?.bloque ?: 0,
            fraccion = previo?.fraccion ?: 0f
        )
        almacen.guardar(registro)
        if (uri != null) {
            almacen.metaPoner(ULTIMO, huella)
            recortarRecientes()
        } else {
            almacen.metaPoner(ULTIMO, null)
        }
        return Posicion(registro.bloque, registro.fraccion)
    }

    fun guardarPosicion(huella: String, bloque: Int, fraccion: Float) {
        val registro = almacen.obtener(huella) ?: return
        almacen.guardar(registro.copy(bloque = bloque, fraccion = fraccion))
    }

    /** El documento que estaba abierto al cerrar la app (null si era el de por defecto o ninguno). */
    fun ultimo(): RegistroDocumento? {
        val huella = almacen.metaObtener(ULTIMO) ?: return null
        return almacen.obtener(huella)
    }

    fun olvidarUltimo() {
        almacen.metaPoner(ULTIMO, null)
    }

    fun recientes(): List<RegistroDocumento> =
        almacen.todos()
            .filter { it.enRecientes }
            .sortedByDescending { it.ultimoAcceso }
            .take(Ajustes.MAX_RECIENTES)

    /** Quita de la lista de recientes, pero conserva su posición para cuando vuelva a abrirse. */
    fun quitarDeRecientes(huella: String) {
        val registro = almacen.obtener(huella) ?: return
        almacen.guardar(registro.copy(enRecientes = false))
        if (almacen.metaObtener(ULTIMO) == huella) almacen.metaPoner(ULTIMO, null)
    }

    private fun recortarRecientes() {
        val activos = almacen.todos().filter { it.enRecientes }.sortedByDescending { it.ultimoAcceso }
        for (sobrante in activos.drop(Ajustes.MAX_RECIENTES)) {
            almacen.guardar(sobrante.copy(enRecientes = false))
        }
    }

    private companion object {
        const val ULTIMO = "ultimo_documento"
    }
}
