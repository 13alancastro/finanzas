package com.example.util

import com.example.data.model.ClientRecord

/** Lógica de clientes y seguridad, aislada para pruebas unitarias. */
object ClientUtils {

    /** Clientes únicos (nombre + teléfono), con el registro más reciente de cada uno. */
    fun uniqueClients(clients: List<ClientRecord>, query: String): List<ClientRecord> {
        val q = query.trim()
        return clients
            .filter { c ->
                q.isBlank() || c.name.contains(q, ignoreCase = true) ||
                    c.phone.contains(q, ignoreCase = true) ||
                    c.address.contains(q, ignoreCase = true)
            }
            .groupBy { key ->
                "${key.name.trim().lowercase()}|${key.phone.trim()}"
            }
            .values
            .mapNotNull { group -> group.maxByOrNull { it.timestamp } }
            .sortedByDescending { it.timestamp }
    }

    /** PIN válido: vacío (sin clave) o exactamente 4 dígitos. */
    fun validPin(pin: String): Boolean =
        pin.isEmpty() || (pin.length == 4 && pin.all { it.isDigit() })
}
