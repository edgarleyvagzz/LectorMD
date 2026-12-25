package com.edgarleyvagzz.lectormd

// =====================================================================
// === AJUSTES: TODAS LAS CONSTANTES CONFIGURABLES EN UN SOLO LUGAR ====
// Si quieres cambiar un límite, un tamaño o un texto, se hace aquí.
// =====================================================================
object Ajustes {

    // === LÍMITES ======================================================
    /** Tamaño máximo de archivo que se abre (30 MB). */
    const val LIMITE_BYTES_ARCHIVO: Long = 30L * 1024 * 1024

    /** Cuántos documentos se recuerdan en la lista de recientes. */
    const val MAX_RECIENTES: Int = 20

    // === GUARDADO =====================================================
    /** Cada cuántos milisegundos se guarda la posición de lectura mientras haces scroll. */
    const val GUARDADO_CADA_MS: Long = 3000L

    // === TEXTO PARA VOZ ===============================================
    /** Una "palabra" más larga que esto (p. ej. base64) no se lee en voz alta. */
    const val LARGO_MAX_PALABRA_VOZ: Int = 60

    // === ARCHIVOS .TXT ================================================
    /** Modo "una frase por línea" (subtítulos, versos): se activa solo con documentos así. */
    const val TXT_MIN_PARRAFOS_PARA_DETECTAR: Int = 20
    const val TXT_PROPORCION_UNA_LINEA: Double = 0.9
    const val TXT_LARGO_MEDIANO_MAX: Int = 80
    /** En ese modo, nunca se fusionan líneas hasta pasar de este largo. */
    const val TXT_FRASES_LARGO_MAX: Int = 400

    // === OBSIDIAN =====================================================
    /** Una línea como "#CAPÍTULO 11. Viral" (sin espacio tras #) se trata como título. */
    const val LINEA_CON_NUMERAL_PEGADO_ES_TITULO: Boolean = true

    /**
     * Como en Obsidian, un salto de línea simple dentro de un párrafo separa párrafos
     * (tus archivos escriben cada párrafo en una sola línea, sin línea en blanco entre ellos).
     * Con false se usa la regla estricta de markdown: el salto simple se vuelve un espacio.
     */
    const val SALTO_SIMPLE_ES_PARRAFO: Boolean = true

    // === IMÁGENES =====================================================
    /** Las imágenes grandes se reducen a este ancho al mostrarlas (ahorra memoria). */
    const val ANCHO_MAX_IMAGEN_PX: Int = 1440

    // === LECTURA ======================================================
    const val TAMANO_MIN_SP: Int = 12
    const val TAMANO_MAX_SP: Int = 32
    const val TAMANO_INICIAL_SP: Int = 18
    /** Ancho máximo de la columna de texto (en horizontal y en tablets queda centrada). */
    const val ANCHO_MAX_COLUMNA_DP: Int = 680

    // === ACERCA DE ====================================================
    // >>> ESCRIBE AQUÍ el autor y el sitio web cuando los tengas definidos. <<<
    const val AUTOR: String = ""
    const val SITIO_WEB: String = ""
    // =================================================================
}
