package com.edgarleyvagzz.lectormd.nucleo

// =====================================================================
// === MÓDULO: MODELO DE BLOQUES =======================================
// Todo documento (md, txt, epub) se convierte a una lista de bloques.
// Cada bloque guarda su texto visible y, por separado, su texto para voz.
// Este módulo NO depende de Android.
// =====================================================================

/** Fragmento de texto con estilo. */
data class Tramo(
    val texto: String,
    val negrita: Boolean = false,
    val cursiva: Boolean = false,
    val codigo: Boolean = false
)

enum class TipoBloque { TITULO, PARRAFO, ITEM_LISTA, CITA, CODIGO, IMAGEN, TABLA_FILA, SEPARADOR }

class Bloque(
    val tipo: TipoBloque,
    /** Texto visible, con estilos. */
    val tramos: List<Tramo> = emptyList(),
    /** Texto limpio para la voz. Vacío = no se lee. */
    val textoVoz: String = "",
    /** Título: nivel 1 a 6. Lista: profundidad (0 = primer nivel). */
    val nivel: Int = 0,
    /** Lista: "•" o "1.", "2."... (vacío en párrafos de continuación). */
    val marcador: String = "",
    val imagen: ByteArray? = null,
    val alt: String = ""
) {
    fun textoVisible(): String = tramos.joinToString("") { it.texto }
}

/** Entrada del índice. [nivel] es relativo (1 = primer nivel), aunque el documento salte de # a ####. */
class EntradaIndice(val bloque: Int, val nivel: Int, val texto: String)

class Documento(val bloques: List<Bloque>) {

    val indice: List<EntradaIndice> = construirIndice(bloques)

    /** Texto limpio de todo el documento; la Etapa 1B lo usa para calcular la huella. */
    fun textoParaHuella(): String =
        bloques.joinToString("\n") { b ->
            if (b.tipo == TipoBloque.IMAGEN) "[imagen:" + (b.imagen?.size ?: 0) + "]" else b.textoVisible()
        }

    private companion object {
        fun construirIndice(bloques: List<Bloque>): List<EntradaIndice> {
            val pila = ArrayList<Int>()
            val resultado = ArrayList<EntradaIndice>()
            for ((i, b) in bloques.withIndex()) {
                if (b.tipo != TipoBloque.TITULO) continue
                while (pila.isNotEmpty() && pila[pila.size - 1] >= b.nivel) pila.removeAt(pila.size - 1)
                pila.add(b.nivel)
                resultado.add(EntradaIndice(i, pila.size, b.textoVisible()))
            }
            return resultado
        }
    }
}

class ErrorLector(mensaje: String) : Exception(mensaje)
