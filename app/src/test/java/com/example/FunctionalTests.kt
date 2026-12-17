package com.example

import com.example.data.model.ReturnRecord
import com.example.util.ClientUtils
import com.example.util.MonedaUtils
import org.junit.Assert.assertEquals
import org.junit.Test

/** Pruebas de funcionalidad de la lógica de moneda, totales y devoluciones. */
class FunctionalTests {

    @Test
    fun `extraer moneda fraccionaria con tres decimales`() {
        assertEquals(500L, MonedaUtils.extraerMoneda(100.500))
        assertEquals(550L, MonedaUtils.extraerMoneda(100.550))
        assertEquals(1L, MonedaUtils.extraerMoneda(0.001))
        assertEquals(0L, MonedaUtils.extraerMoneda(150.0))
    }

    @Test
    fun `formatear moneda con separador colombiano`() {
        assertEquals("500", MonedaUtils.formatear(500L))
        assertEquals("1.500", MonedaUtils.formatear(1500L))
        assertEquals("25.000", MonedaUtils.formatear(25000L))
    }

    @Test
    fun `recaudo total suma efectivo wallet moneda y ayudantes`() {
        val total = MonedaUtils.recaudoTotal(
            miEfectivo = 100.0,
            miWallet = 50.0,
            miMoneda = 500L,
            ayudantesEfectivo = 30.0,
            ayudantesWallet = 20.0,
            ayudantesMoneda = 300L
        )
        assertEquals(1000.0, total, 0.001)
    }

    @Test
    fun `quitar moneda descuenta primero la propia`() {
        val (mio, ayud) = MonedaUtils.descontarMoneda(
            miMoneda = 500L,
            ayudantesMoneda = 300L,
            cantidad = 200L,
            incluirAyudantes = false
        )
        assertEquals(300L, mio)
        assertEquals(300L, ayud)
    }

    @Test
    fun `quitar moneda con ayudantes descuenta el excedente`() {
        val (mio, ayud) = MonedaUtils.descontarMoneda(
            miMoneda = 100L,
            ayudantesMoneda = 300L,
            cantidad = 250L,
            incluirAyudantes = true
        )
        assertEquals(0L, mio)
        assertEquals(150L, ayud)
    }

    @Test
    fun `quitar mas moneda de la disponible nunca da negativo`() {
        val (mio, ayud) = MonedaUtils.descontarMoneda(
            miMoneda = 100L,
            ayudantesMoneda = 50L,
            cantidad = 999L,
            incluirAyudantes = true
        )
        assertEquals(0L, mio)
        assertEquals(0L, ayud)
    }

    @Test
    fun `devolucion por cajas y unidades muestra etiqueta correcta`() {
        val cajas = ReturnRecord(userAccountId = 1, product = "Coca-cola", quantity = 3, unit = "CAJAS")
        val unidades = ReturnRecord(userAccountId = 1, product = "Coca-cola", quantity = 12, unit = "UNIDADES")
        assertEquals("Cajas", cajas.unitLabel)
        assertEquals("Unidades", unidades.unitLabel)
        assertEquals(3, cajas.quantity)
        assertEquals(12, unidades.quantity)
    }

    @Test
    fun `pin valido solo vacio o cuatro digitos`() {
        org.junit.Assert.assertTrue(ClientUtils.validPin(""))
        org.junit.Assert.assertTrue(ClientUtils.validPin("1234"))
        org.junit.Assert.assertFalse(ClientUtils.validPin("123"))
        org.junit.Assert.assertFalse(ClientUtils.validPin("12a4"))
        org.junit.Assert.assertFalse(ClientUtils.validPin("12345"))
    }

    @Test
    fun `clientes guardados se agrupan y se pueden buscar`() {
        val older = com.example.data.model.ClientRecord(
            id = 1, cycleId = 1, userAccountId = 1, name = "Juan", phone = "3001", amountPaid = 50.0, timestamp = 1000L
        )
        val newer = older.copy(id = 2, cycleId = 2, timestamp = 2000L, amountPaid = 80.0)
        val other = older.copy(id = 3, name = "Maria", phone = "3002", timestamp = 3000L)

        val clients = ClientUtils.uniqueClients(listOf(older, newer, other), "")
        assertEquals(2, clients.size)
        assertEquals("Maria", clients.first().name)
        assertEquals(2L, clients[1].id)

        val found = ClientUtils.uniqueClients(listOf(older, newer, other), "juan")
        assertEquals(1, found.size)
        assertEquals("Juan", found.first().name)
    }
}
