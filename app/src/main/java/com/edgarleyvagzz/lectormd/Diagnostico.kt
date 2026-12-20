package com.edgarleyvagzz.lectormd

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

// =====================================================================
// === MÓDULO: DIAGNÓSTICO =============================================
// Muestra la huella (SHA-256) de la firma con la que se instaló la app.
// Si dos compilaciones muestran huellas distintas, no comparten llave y
// Android no las deja actualizarse una sobre otra.
// =====================================================================
@Suppress("DEPRECATION")
fun huellaDeFirma(contexto: Context): String {
    return try {
        val gestor = contexto.packageManager
        val firmas = if (Build.VERSION.SDK_INT >= 28) {
            val info = gestor.getPackageInfo(contexto.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners
        } else {
            gestor.getPackageInfo(contexto.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val primera = firmas?.firstOrNull() ?: return "No disponible"
        val resumen = MessageDigest.getInstance("SHA-256").digest(primera.toByteArray())
        resumen.joinToString(":") { "%02X".format(it) }
    } catch (e: Exception) {
        "No disponible"
    }
}

@Suppress("DEPRECATION")
fun versionInstalada(contexto: Context): String {
    return try {
        contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }
}
