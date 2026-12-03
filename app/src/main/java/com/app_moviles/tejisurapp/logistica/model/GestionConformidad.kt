package com.app_moviles.tejisurapp.logistica.model

import java.time.LocalDateTime
import java.util.UUID

object GestionConformidad {
    fun bloqueo(estado: EstadoLogistica, despacho: Despacho): ErrorLogistica? {
        val validacion = despacho.validacion ?: return ErrorLogistica.SIN_VALIDACION
        if (despacho.esperadas.isEmpty() || despacho.paquetes.isEmpty()) return ErrorLogistica.PEDIDO_VACIO
        if (AnalisisDespacho.paquetesPendientes(estado, despacho).isNotEmpty()) return ErrorLogistica.PAQUETES_PENDIENTES
        if (validacion.huella != AnalisisDespacho.huella(estado, despacho)) return ErrorLogistica.VALIDACION_DESACTUALIZADA
        if (despacho.devolucionPendiente != null || !validacion.correcta || AnalisisDespacho.comparar(despacho).any { it.diferencia != 0L }) {
            return ErrorLogistica.CON_DISCREPANCIAS
        }
        return null
    }

    fun emitir(estado: EstadoLogistica, despachoId: String, perfil: PerfilLogistica, fecha: LocalDateTime): CambioLogistica {
        val despacho = estado.despachos.find { it.id == despachoId }
            ?: return CambioLogistica(error = ErrorLogistica.NO_ENCONTRADO)
        // Una repetición de la solicitud conserva el registro y su aviso original.
        if (despacho.conformidad != null) return CambioLogistica(estado)
        bloqueo(estado, despacho)?.let { return CambioLogistica(error = it) }
        val conformidad = ConformidadDespacho("CONF-${UUID.randomUUID()}", fecha, perfil, checkNotNull(despacho.validacion).id)
        val aviso = AvisoFinanzas("AVISO-${conformidad.id}", despacho.id, despacho.ordenCompra, conformidad.id, fecha)
        return CambioLogistica(estado.copy(
            despachos = estado.despachos.map { if (it.id == despacho.id) it.copy(conformidad = conformidad) else it },
            avisos = listOf(aviso) + estado.avisos
        ))
    }
}
