package com.app_moviles.tejisurapp.logistica.model

import java.time.LocalDateTime

/** Ejemplos del prototipo. Su origen se identifica en la pantalla. */
object DatosDemoLogistica {
    fun inicial(): EstadoLogistica {
        val m = LineaPedido("CH-AL-M", "Chompa de alpaca talla M", 60)
        val l = LineaPedido("CH-AL-L", "Chompa de alpaca talla L", 40)
        val perfil = PerfilLogistica("Operaria líder de ejemplo", "OPERARIA_LIDER")
        val confirmacion = ConfirmacionEmpaque(LocalDateTime.of(2026, 11, 22, 9, 45), perfil)
        return EstadoLogistica(
            paquetes = listOf(
                Paquete("PAQ-001", "OT-2026-001", m.sku, m.producto, 60),
                Paquete("PAQ-002", "OT-2026-001", l.sku, l.producto, 40),
                Paquete("PAQ-003", "OT-2026-002", m.sku, m.producto, 58, confirmacion = confirmacion),
                Paquete("PAQ-004", "OT-2026-002", l.sku, l.producto, 40, confirmacion = confirmacion),
                Paquete("PAQ-005", "OT-2026-002", "CH-PI-S", "Chompa de pima talla S", 2, confirmacion = confirmacion),
                Paquete("PAQ-006", "OT-2026-003", m.sku, m.producto, 60),
                Paquete("PAQ-007", "OT-2026-003", l.sku, l.producto, 38, reproceso = 2)
            ),
            despachos = listOf(
                Despacho("DES-001", "OC-2026-001", "OT-2026-001", listOf(m, l), listOf(m, l), listOf("PAQ-001", "PAQ-002")),
                Despacho("DES-002", "OC-2026-002", "OT-2026-002", listOf(m, l),
                    listOf(m.copy(cantidad = 58), l, LineaPedido("CH-PI-S", "Chompa de pima talla S", 2)),
                    listOf("PAQ-003", "PAQ-004", "PAQ-005")),
                Despacho("DES-003", "OC-2026-003", "OT-2026-003", listOf(m, l),
                    listOf(m, l.copy(cantidad = 38)), listOf("PAQ-006", "PAQ-007"))
            )
        )
    }
}
