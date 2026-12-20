package com.edgarleyvagzz.lectormd.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlmacenMemoria : Almacen {
    private val filas = HashMap<String, RegistroDocumento>()
    private val meta = HashMap<String, String>()
    override fun obtener(huella: String): RegistroDocumento? = filas[huella]
    override fun guardar(registro: RegistroDocumento) { filas[registro.huella] = registro }
    override fun todos(): List<RegistroDocumento> = filas.values.toList()
    override fun metaObtener(clave: String): String? = meta[clave]
    override fun metaPoner(clave: String, valor: String?) {
        if (valor == null) meta.remove(clave) else meta[clave] = valor
    }
}

class MemoriaTest {

    private var t = 0L
    private fun memoria() = Memoria(AlmacenMemoria()) { ++t }

    @Test
    fun documentoNuevoEmpiezaEnElPrincipio() {
        val pos = memoria().abrir("h1", "uno.md", "content://uno")
        assertEquals(Posicion(0, 0f), pos)
    }

    @Test
    fun laPosicionGuardadaSeRecuperaAlReabrir() {
        val m = memoria()
        m.abrir("h1", "uno.md", "content://uno")
        m.guardarPosicion("h1", 120, 0.25f)
        assertEquals(Posicion(120, 0.25f), m.abrir("h1", "uno.md", "content://uno"))
    }

    @Test
    fun elUltimoDocumentoSeRecuerdaYSeOlvidaAlCerrar() {
        val m = memoria()
        m.abrir("h1", "uno.md", "content://uno")
        assertEquals("h1", m.ultimo()!!.huella)
        m.olvidarUltimo()
        assertNull(m.ultimo())
    }

    @Test
    fun elDocumentoPorDefectoNoEsUltimoNiReciente() {
        val m = memoria()
        m.abrir("h1", "uno.md", "content://uno")
        m.abrir("hdef", "Documento por defecto", null)
        assertNull(m.ultimo())
        assertEquals(listOf("h1"), m.recientes().map { it.huella })
    }

    @Test
    fun elDocumentoPorDefectoTambienGuardaPosicion() {
        val m = memoria()
        m.abrir("hdef", "Documento por defecto", null)
        m.guardarPosicion("hdef", 7, 0.5f)
        assertEquals(Posicion(7, 0.5f), m.abrir("hdef", "Documento por defecto", null))
    }

    @Test
    fun recientesVanDelMasNuevoAlMasViejo() {
        val m = memoria()
        m.abrir("a", "a.md", "content://a")
        m.abrir("b", "b.md", "content://b")
        m.abrir("c", "c.md", "content://c")
        m.abrir("a", "a.md", "content://a")
        assertEquals(listOf("a", "c", "b"), m.recientes().map { it.huella })
    }

    @Test
    fun recientesSeLimitanAVeinteYConservanLaPosicionDelRecortado() {
        val m = memoria()
        m.abrir("d0", "d0.md", "content://d0")
        m.guardarPosicion("d0", 55, 0.1f)
        for (i in 1..20) m.abrir("d$i", "d$i.md", "content://d$i")
        val recientes = m.recientes()
        assertEquals(20, recientes.size)
        assertFalse(recientes.any { it.huella == "d0" })
        assertEquals(Posicion(55, 0.1f), m.abrir("d0", "d0.md", "content://d0"))
    }

    @Test
    fun quitarDeRecientesConservaLaPosicionYVolverAAbrirLoReincorpora() {
        val m = memoria()
        m.abrir("a", "a.md", "content://a")
        m.guardarPosicion("a", 9, 0.9f)
        m.quitarDeRecientes("a")
        assertEquals(0, m.recientes().size)
        assertNull(m.ultimo())
        assertEquals(Posicion(9, 0.9f), m.abrir("a", "a.md", "content://a"))
        assertEquals(1, m.recientes().size)
    }

    @Test
    fun elMismoTextoEnOtraRutaNoDuplicaYActualizaLaDireccion() {
        val m = memoria()
        m.abrir("a", "a.md", "content://vieja")
        m.abrir("a", "a (copia).md", "content://nueva")
        val r = m.recientes()
        assertEquals(1, r.size)
        assertEquals("content://nueva", r[0].uri)
    }

    @Test
    fun guardarPosicionDeUnDocumentoDesconocidoNoHaceNada() {
        val m = memoria()
        m.guardarPosicion("fantasma", 3, 0.3f)
        assertNull(m.ultimo())
    }
}

class HuellaTest {

    private fun doc(t: String) = Documento(ParserMarkdown.analizar(t))

    @Test
    fun mismoTextoMismaHuella() {
        assertEquals(Huella.de(doc("# T\n\nHola **mundo**")), Huella.de(doc("# T\n\nHola **mundo**")))
    }

    @Test
    fun mismoTextoConOtroFormatoDeSaltosDaLaMismaHuella() {
        val a = Lector.abrir("a.md", "# T\n\nHola\n".toByteArray())
        val b = Lector.abrir("b.md", "# T\r\n\r\nHola\r\n".toByteArray())
        assertEquals(Huella.de(a), Huella.de(b))
    }

    @Test
    fun cualquierCambioDeTextoCambiaLaHuella() {
        assertTrue(Huella.de(doc("Hola mundo")) != Huella.de(doc("Hola mundo.")))
    }

    @Test
    fun laHuellaTiene64CaracteresHexadecimales() {
        val h = Huella.de(doc("x"))
        assertEquals(64, h.length)
        assertTrue(h.all { it in '0'..'9' || it in 'a'..'f' })
        assertNotNull(h)
    }
}
