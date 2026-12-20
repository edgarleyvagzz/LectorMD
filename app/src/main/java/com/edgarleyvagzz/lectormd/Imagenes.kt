package com.edgarleyvagzz.lectormd

import android.graphics.Bitmap
import android.graphics.BitmapFactory

// =====================================================================
// === MÓDULO: DECODIFICACIÓN DE IMÁGENES ==============================
// Reduce las imágenes grandes al decodificarlas para cuidar la memoria.
// =====================================================================
fun decodificarReducida(bytes: ByteArray, anchoMax: Int): Bitmap? {
    return try {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, limites)
        if (limites.outWidth <= 0) return null
        var muestra = 1
        while (limites.outWidth / (muestra * 2) >= anchoMax) muestra *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones)
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }
}
