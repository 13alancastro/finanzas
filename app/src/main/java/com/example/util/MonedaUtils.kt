package com.example.util

import java.util.Locale

/** Lógica pura de moneda y totales, aislada para poder probarla con tests unitarios. */
object MonedaUtils {

    /** Extrae la parte fraccionaria con 3 decimales: 100.500 -> 500. */
    fun extraerMoneda(amount: Double): Long {
        val fraccion = amount - kotlin.math.floor(amount)
        return kotlin.math.round(fraccion * 1000.0).toLong()
    }

    /** Formato colombiano de moneda con separador de miles por punto. */
    fun formatear(valor: Long): String =
        String.format(Locale.US, "%,d", valor).replace(',', '.')

    /** Suma todo el dinero recaudado: propio, ayudantes y monedas. */
    fun recaudoTotal(
        miEfectivo: Double,
        miWallet: Double,
        miMoneda: Long,
        ayudantesEfectivo: Double,
        ayudantesWallet: Double,
        ayudantesMoneda: Long
    ): Double = miEfectivo + miWallet + ayudantesEfectivo + ayudantesWallet +
        (miMoneda + ayudantesMoneda).toDouble()

    /** Resultado de descontar moneda entregada, primero de la propia y luego de ayudantes. */
    fun descontarMoneda(
        miMoneda: Long,
        ayudantesMoneda: Long,
        cantidad: Long,
        incluirAyudantes: Boolean
    ): Pair<Long, Long> {
        var restante = cantidad.coerceAtLeast(0L)
        val descontarMio = minOf(miMoneda, restante)
        restante -= descontarMio
        val nuevoMio = miMoneda - descontarMio
        var nuevoAyud = ayudantesMoneda
        if (restante > 0L && incluirAyudantes) {
            nuevoAyud -= minOf(nuevoAyud, restante)
        }
        return nuevoMio to nuevoAyud
    }
}
