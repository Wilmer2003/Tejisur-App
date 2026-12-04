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
        val huella = AnalisisDespacho.huella(estado, despacho)
        val anterior = despacho.validacion
        // Reintentar sobre la misma preparación conserva el aviso de devolución original.
        if (anterior != null && anterior.huella == huella && !anterior.correcta && despacho.devolucionPendiente != null) {
            return CambioLogistica(estado)
        }
        val validacion = ValidacionDespacho(
            "VAL-${UUID.randomUUID()}", fecha, perfil, huella, AnalisisDespacho.comparar(despacho)
        )
        val devoluciones = if (validacion.correcta) {
            despacho.devoluciones.map { it.copy(resuelta = true) }
        } else {
            despacho.devoluciones + DevolucionPreparacion(
                fecha, perfil, validacion.id, validacion.diferencias.filter { it.diferencia != 0L }
            )
        }
        return CambioLogistica(estado.copy(despachos = estado.despachos.map {
            if (it.id == despacho.id) it.copy(validacion = validacion, devoluciones = devoluciones) else it
        }))
    }
}
