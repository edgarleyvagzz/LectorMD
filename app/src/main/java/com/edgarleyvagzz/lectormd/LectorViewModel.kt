package com.edgarleyvagzz.lectormd

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.edgarleyvagzz.lectormd.nucleo.Documento
import com.edgarleyvagzz.lectormd.nucleo.ErrorLector
import com.edgarleyvagzz.lectormd.nucleo.Fuente
import com.edgarleyvagzz.lectormd.nucleo.Huella
import com.edgarleyvagzz.lectormd.nucleo.Lector
import com.edgarleyvagzz.lectormd.nucleo.Memoria
import com.edgarleyvagzz.lectormd.nucleo.Posicion
import com.edgarleyvagzz.lectormd.nucleo.Preferencias
import com.edgarleyvagzz.lectormd.nucleo.RegistroDocumento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// =====================================================================
// === MÓDULO: VIEWMODEL (ESTADO DEL LECTOR Y MEMORIA) =================
// - Abre archivos en segundo plano y recuerda el último documento.
// - Guarda la posición de lectura cada pocos segundos y al salir.
// - Sobrevive a la rotación de pantalla.
// =====================================================================
sealed interface EstadoLector {
    data object Cargando : EstadoLector
    data class Listo(val nombre: String, val documento: Documento, val posicion: Posicion) : EstadoLector
}

class LectorViewModel(aplicacion: Application) : AndroidViewModel(aplicacion) {

    private val contexto: Context = aplicacion
    private val memoria = Memoria(AlmacenSqlite(aplicacion))
    private val almacenPreferencias = PreferenciasAlmacen(aplicacion)

    /** Preferencias globales (tamaño, tipografía, modo y colores). Se leen al arrancar. */
    var preferencias by mutableStateOf(almacenPreferencias.leer())
        private set

    var estado by mutableStateOf<EstadoLector>(EstadoLector.Cargando)
        private set

    /** Mensaje para mostrar al usuario (null = ninguno). */
    var mensaje by mutableStateOf<String?>(null)
        private set

    var recientes by mutableStateOf<List<RegistroDocumento>>(emptyList())
        private set

    // Posición que reporta la pantalla y la última que ya se escribió en la base de datos.
    private var huellaActual: String? = null
    private var posicionReportada: Posicion? = null
    private var posicionGuardada: Posicion? = null

    init {
        viewModelScope.launch { arrancar() }
        viewModelScope.launch {
            while (true) {
                delay(Ajustes.GUARDADO_CADA_MS)
                guardarAhora()
            }
        }
    }

    // ---- Acciones que llama la pantalla ------------------------------------------------

    fun cambiarTamano(valor: Int) = actualizarPreferencias(preferencias.conTamano(valor))

    fun cambiarFuente(valor: Fuente) = actualizarPreferencias(preferencias.conFuente(valor))

    fun aplicarColorTexto(argb: Int) = actualizarPreferencias(preferencias.conColorTexto(argb))

    fun aplicarColorFondo(argb: Int) = actualizarPreferencias(preferencias.conColorFondo(argb))

    fun modoOscuro() = actualizarPreferencias(preferencias.conModo(true))

    fun modoClaro() = actualizarPreferencias(preferencias.conModo(false))

    private fun actualizarPreferencias(nuevas: Preferencias) {
        if (nuevas == preferencias) return
        preferencias = nuevas
        almacenPreferencias.guardar(nuevas)
    }

    fun descartarMensaje() {
        mensaje = null
    }

    /** Última posición conocida (sirve para no perder el lugar al rotar la pantalla). */
    fun posicionActual(): Posicion = posicionReportada ?: Posicion()

    fun actualizarPosicion(bloque: Int, fraccion: Float) {
        posicionReportada = Posicion(bloque, fraccion)
    }

    /** La actividad lo llama al pasar a segundo plano. */
    fun alPausar() {
        guardarAhora()
    }

    fun abrir(uri: Uri) {
        viewModelScope.launch {
            mensaje = null
            try {
                cargarDesdeUri(uri, tomarPermiso = true)
            } catch (e: ErrorLector) {
                mensaje = e.message
            } catch (e: OutOfMemoryError) {
                mensaje = "El archivo es demasiado grande para abrirse en este dispositivo."
            } catch (e: Exception) {
                mensaje = "No se pudo abrir el archivo."
            }
        }
    }

    fun abrirReciente(registro: RegistroDocumento) {
        val direccion = registro.uri ?: return
        viewModelScope.launch {
            mensaje = null
            try {
                cargarDesdeUri(Uri.parse(direccion), tomarPermiso = false)
            } catch (e: ErrorLector) {
                mensaje = e.message
            } catch (e: Exception) {
                mensaje = "No se encontró el archivo «${registro.nombre}». Puedes quitarlo de la lista."
            }
        }
    }

    fun quitarReciente(registro: RegistroDocumento) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { memoria.quitarDeRecientes(registro.huella) }
            liberarPermiso(registro.uri)
            recientes = withContext(Dispatchers.IO) { memoria.recientes() }
        }
    }

    fun cerrarDocumento() {
        viewModelScope.launch {
            guardarAhora()
            withContext(Dispatchers.IO) { memoria.olvidarUltimo() }
            cargarPorDefecto()
        }
    }

    // ---- Internos ----------------------------------------------------------------------

    private suspend fun arrancar() {
        val ultimo = withContext(Dispatchers.IO) { memoria.ultimo() }
        val direccion = ultimo?.uri
        if (ultimo != null && direccion != null) {
            try {
                cargarDesdeUri(Uri.parse(direccion), tomarPermiso = false)
                return
            } catch (e: Exception) {
                mensaje = "No se encontró el archivo «${ultimo.nombre}». Se muestra el documento por defecto."
            }
        }
        cargarPorDefecto()
    }

    private suspend fun cargarPorDefecto() {
        try {
            val doc = withContext(Dispatchers.Default) {
                val bytes = contexto.assets.open(ARCHIVO_POR_DEFECTO).use { it.readBytes() }
                Lector.abrir(ARCHIVO_POR_DEFECTO, bytes)
            }
            presentar("Documento por defecto", doc, null)
        } catch (e: Exception) {
            mensaje = "No se pudo cargar el documento por defecto."
        }
    }

    private suspend fun cargarDesdeUri(uri: Uri, tomarPermiso: Boolean) {
        val resultado = withContext(Dispatchers.IO) { leerArchivo(contexto, uri) }
        if (tomarPermiso) tomarPermisoPersistente(uri)
        presentar(resultado.first, resultado.second, uri.toString())
    }

    private suspend fun presentar(nombre: String, documento: Documento, uri: String?) {
        guardarAhora()
        val huella = withContext(Dispatchers.Default) { Huella.de(documento) }
        val posicion = withContext(Dispatchers.IO) { memoria.abrir(huella, nombre, uri) }
        huellaActual = huella
        posicionReportada = posicion
        posicionGuardada = posicion
        estado = EstadoLector.Listo(nombre, documento, posicion)
        recientes = withContext(Dispatchers.IO) { memoria.recientes() }
    }

    private fun guardarAhora() {
        val huella = huellaActual ?: return
        val posicion = posicionReportada ?: return
        if (posicion == posicionGuardada) return
        posicionGuardada = posicion
        viewModelScope.launch(Dispatchers.IO) {
            memoria.guardarPosicion(huella, posicion.bloque, posicion.fraccion)
        }
    }

    private fun tomarPermisoPersistente(uri: Uri) {
        try {
            contexto.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
            // Algunos proveedores de archivos no lo permiten; el documento se abre igual.
        }
    }

    private fun liberarPermiso(direccion: String?) {
        if (direccion == null) return
        try {
            contexto.contentResolver.releasePersistableUriPermission(
                Uri.parse(direccion),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: Exception) {
            // Si ya no estaba concedido, no pasa nada.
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
