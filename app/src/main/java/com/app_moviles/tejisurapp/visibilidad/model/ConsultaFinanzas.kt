package com.app_moviles.tejisurapp.visibilidad.model

import com.app_moviles.tejisurapp.logistica.model.Despacho
import java.time.LocalDateTime

data class DespachoApto(val id: String, val ordenCompra: String, val ordenTrabajo: String, val fechaConformidad: LocalDateTime)

object ConsultaFinanzas {
    /** La conformidad registrada es la fuente, no el aviso ni la validación aislada. */
    fun aptos(despachos: List<Despacho>): List<DespachoApto> = despachos.mapNotNull { despacho ->
        despacho.conformidad?.let { DespachoApto(despacho.id, despacho.ordenCompra, despacho.ordenTrabajo, it.fechaHora) }
    }.sortedWith(compareByDescending<DespachoApto> { it.fechaConformidad }.thenBy { it.id })
}
