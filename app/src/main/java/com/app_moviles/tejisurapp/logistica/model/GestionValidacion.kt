package com.app_moviles.tejisurapp.logistica.model

import java.time.LocalDateTime
import java.util.UUID

object GestionValidacion {
    fun validar(estado: EstadoLogistica, despachoId: String, perfil: PerfilLogistica, fecha: LocalDateTime): CambioLogistica {
        val despacho = estado.despachos.find { it.id == despachoId }
            ?: return CambioLogistica(error = ErrorLogistica.NO_ENCONTRADO)
        if (despacho.conformidad != null) return CambioLogistica(error = ErrorLogistica.YA_CONFORME)
        if (despacho.esperadas.isEmpty() || despacho.paquetes.isEmpty()) {
            return CambioLogistica(error = ErrorLogistica.PEDIDO_VACIO)
        }
        val pendientes = AnalisisDespacho.paquetesPendientes(estado, despacho)
        if (pendientes.isNotEmpty()) {
            return CambioLogistica(error = ErrorLogistica.PAQUETES_PENDIENTES, detalle = pendientes)
        }
        val validacion = ValidacionDespacho(
            "VAL-${UUID.randomUUID()}", fecha, perfil,
            AnalisisDespacho.huella(estado, despacho), AnalisisDespacho.comparar(despacho)
        )
        return CambioLogistica(estado.copy(despachos = estado.despachos.map {
            if (it.id == despacho.id) it.copy(validacion = validacion) else it
        }))
    }
}
