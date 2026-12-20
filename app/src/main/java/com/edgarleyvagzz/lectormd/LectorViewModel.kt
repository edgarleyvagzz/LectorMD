package com.edgarleyvagzz.lectormd

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgarleyvagzz.lectormd.nucleo.Documento
import com.edgarleyvagzz.lectormd.nucleo.ErrorLector
import com.edgarleyvagzz.lectormd.nucleo.Lector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// =====================================================================
// === MÓDULO: VIEWMODEL (ESTADO DEL LECTOR) ===========================
// Guarda el documento abierto y sobrevive a la rotación de pantalla.
// Lee los archivos en segundo plano para no congelar la pantalla.
// =====================================================================
sealed interface EstadoLector {
    data object Cargando : EstadoLector
    data class Listo(val nombre: String, val documento: Documento) : EstadoLector
}

class LectorViewModel(aplicacion: Application) : AndroidViewModel(aplicacion) {

    var estado by mutableStateOf<EstadoLector>(EstadoLector.Cargando)
        private set

    /** Mensaje de error para mostrar al usuario (null = ninguno). */
    var mensaje by mutableStateOf<String?>(null)
        private set

    init {
        cargarPorDefecto()
    }

    fun descartarMensaje() {
        mensaje = null
    }

    private fun cargarPorDefecto() {
        val contexto: Context = getApplication<Application>()
        viewModelScope.launch {
            try {
                val doc = withContext(Dispatchers.Default) {
                    val bytes = contexto.assets.open(ARCHIVO_POR_DEFECTO).use { it.readBytes() }
                    Lector.abrir(ARCHIVO_POR_DEFECTO, bytes)
                }
                estado = EstadoLector.Listo("Documento por defecto", doc)
            } catch (e: Exception) {
                mensaje = "No se pudo cargar el documento por defecto."
            }
        }
    }

    fun abrir(uri: Uri) {
        val contexto: Context = getApplication<Application>()
        viewModelScope.launch {
            mensaje = null
            try {
                val resultado = withContext(Dispatchers.IO) { leerArchivo(contexto, uri) }
                estado = EstadoLector.Listo(resultado.first, resultado.second)
            } catch (e: ErrorLector) {
                mensaje = e.message
            } catch (e: OutOfMemoryError) {
                mensaje = "El archivo es demasiado grande para abrirse en este dispositivo."
            } catch (e: Exception) {
                mensaje = "No se pudo abrir el archivo."
            }
        }
    }

    private companion object {
        const val ARCHIVO_POR_DEFECTO = "documento_por_defecto.md"
    }
}

/** Lee el archivo elegido (respetando el límite de tamaño) y lo convierte en documento. */
private fun leerArchivo(contexto: Context, uri: Uri): Pair<String, Documento> {
    val resolver = contexto.contentResolver
    var nombre = "documento"
    var tamano = -1L
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val iNombre = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val iTamano = c.getColumnIndex(OpenableColumns.SIZE)
            if (iNombre >= 0 && !c.isNull(iNombre)) nombre = c.getString(iNombre)
            if (iTamano >= 0 && !c.isNull(iTamano)) tamano = c.getLong(iTamano)
        }
    }
    if (tamano > Ajustes.LIMITE_BYTES_ARCHIVO) throw ErrorLector(Lector.mensajeLimite())
    val bytes = resolver.openInputStream(uri)?.use { Lector.leerConLimite(it) }
        ?: throw ErrorLector("No se pudo leer el archivo.")
    return Pair(nombre, Lector.abrir(nombre, bytes))
}
