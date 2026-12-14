package com.app_moviles.tejisurapp.logistica.model

import java.time.LocalDateTime

enum class ErrorLogistica {
    SIN_PERMISO,
    SIN_SELECCION, NO_ENCONTRADO, PAQUETES_PENDIENTES, SIN_VALIDACION,
    CON_DISCREPANCIAS, VALIDACION_DESACTUALIZADA, YA_CONFORME, GUARDADO_FALLIDO, PEDIDO_VACIO
}

data class CambioLogistica(
    val estado: EstadoLogistica? = null,
    val error: ErrorLogistica? = null,
    val detalle: List<String> = emptyList()
)

object GestionPaquetes {
    fun confirmar(
        estado: EstadoLogistica,
        ordenTrabajo: String,
        seleccion: Set<String>,
        perfil: PerfilLogistica,
        fechaHora: LocalDateTime
    ): CambioLogistica {
        if (seleccion.isEmpty()) return CambioLogistica(error = ErrorLogistica.SIN_SELECCION)
        val paquetes = estado.paquetes.filter { it.id in seleccion && it.ordenTrabajo == ordenTrabajo }
        if (paquetes.size != seleccion.size) return CambioLogistica(error = ErrorLogistica.NO_ENCONTRADO)
        val bloqueados = paquetes.filterNot { it.terminado }.map { it.id }
        if (bloqueados.isNotEmpty()) {
            return CambioLogistica(error = ErrorLogistica.PAQUETES_PENDIENTES, detalle = bloqueados)
        }
        val confirmacion = ConfirmacionEmpaque(fechaHora, perfil)
        return CambioLogistica(estado.copy(paquetes = estado.paquetes.map {
            if (it.id in seleccion && it.confirmacion == null) it.copy(confirmacion = confirmacion) else it
        }))
    }
}
