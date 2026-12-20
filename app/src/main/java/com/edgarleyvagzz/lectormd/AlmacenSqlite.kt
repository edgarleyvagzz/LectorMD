package com.edgarleyvagzz.lectormd

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.edgarleyvagzz.lectormd.nucleo.Almacen
import com.edgarleyvagzz.lectormd.nucleo.RegistroDocumento

// =====================================================================
// === MÓDULO: ALMACÉN SQLITE ==========================================
// Una sola base de datos local. Hoy guarda documentos (posición y
// recientes) y datos sueltos; los marcadores llegarán en una etapa
// posterior con una tabla propia.
// =====================================================================
class AlmacenSqlite(contexto: Context) : SQLiteOpenHelper(contexto, "lectormd.db", null, 1), Almacen {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE documentos (" +
                "huella TEXT PRIMARY KEY, " +
                "nombre TEXT NOT NULL, " +
                "uri TEXT, " +
                "ultimo_acceso INTEGER NOT NULL, " +
                "en_recientes INTEGER NOT NULL, " +
                "bloque INTEGER NOT NULL, " +
                "fraccion REAL NOT NULL)"
        )
        db.execSQL("CREATE TABLE meta (clave TEXT PRIMARY KEY, valor TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, versionAnterior: Int, versionNueva: Int) {
        // Todavía no hay migraciones: la versión de la base de datos es la 1.
    }

    override fun obtener(huella: String): RegistroDocumento? =
        readableDatabase.query("documentos", null, "huella = ?", arrayOf(huella), null, null, null).use { c ->
            if (c.moveToFirst()) leer(c) else null
        }

    override fun guardar(registro: RegistroDocumento) {
        val valores = ContentValues()
        valores.put("huella", registro.huella)
        valores.put("nombre", registro.nombre)
        val uri = registro.uri
        if (uri != null) valores.put("uri", uri) else valores.putNull("uri")
        valores.put("ultimo_acceso", registro.ultimoAcceso)
        valores.put("en_recientes", if (registro.enRecientes) 1 else 0)
        valores.put("bloque", registro.bloque)
        valores.put("fraccion", registro.fraccion)
        writableDatabase.insertWithOnConflict("documentos", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override fun todos(): List<RegistroDocumento> =
        readableDatabase.query("documentos", null, null, null, null, null, null).use { c ->
            val lista = ArrayList<RegistroDocumento>()
            while (c.moveToNext()) lista.add(leer(c))
            lista
        }

    override fun metaObtener(clave: String): String? =
        readableDatabase.query("meta", arrayOf("valor"), "clave = ?", arrayOf(clave), null, null, null).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }

    override fun metaPoner(clave: String, valor: String?) {
        if (valor == null) {
            writableDatabase.delete("meta", "clave = ?", arrayOf(clave))
        } else {
            val valores = ContentValues()
            valores.put("clave", clave)
            valores.put("valor", valor)
            writableDatabase.insertWithOnConflict("meta", null, valores, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    private fun leer(c: Cursor): RegistroDocumento {
        val iUri = c.getColumnIndexOrThrow("uri")
        return RegistroDocumento(
            huella = c.getString(c.getColumnIndexOrThrow("huella")),
            nombre = c.getString(c.getColumnIndexOrThrow("nombre")),
            uri = if (c.isNull(iUri)) null else c.getString(iUri),
            ultimoAcceso = c.getLong(c.getColumnIndexOrThrow("ultimo_acceso")),
            enRecientes = c.getInt(c.getColumnIndexOrThrow("en_recientes")) == 1,
            bloque = c.getInt(c.getColumnIndexOrThrow("bloque")),
            fraccion = c.getFloat(c.getColumnIndexOrThrow("fraccion"))
        )
    }
}
