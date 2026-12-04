package com.app_moviles.tejisurapp.logistica.model

import java.security.MessageDigest
import java.time.LocalDateTime

data class PerfilLogistica(val nombre: String, val rol: String)

data class LineaPedido(val sku: String, val producto: String, val cantidad: Int) {
    init {
        require(sku.isNotBlank() && cantidad >= 0)
    }
}

data class ConfirmacionEmpaque(val fechaHora: LocalDateTime, val responsable: PerfilLogistica)

data class Paquete(
    val id: String,
    val ordenTrabajo: String,
    val sku: String,
    val producto: String,
    val terminadas: Int,
    val pendientes: Int = 0,
    val reproceso: Int = 0,
    val confirmacion: ConfirmacionEmpaque? = null
) {
    init {
        require(terminadas >= 0 && pendientes >= 0 && reproceso >= 0)
    }

    val terminado: Boolean get() = terminadas > 0 && pendientes == 0 && reproceso == 0
    val listo: Boolean get() = terminado && confirmacion != null
}

data class DiferenciaProducto(
    val sku: String,
    val producto: String,
    val esperadas: Long,
    val preparadas: Long
) {
    val diferencia: Long get() = preparadas - esperadas
}

data class ValidacionDespacho(
    val id: String,
    val fechaHora: LocalDateTime,
    val responsable: PerfilLogistica,
    val huella: String,
    val diferencias: List<DiferenciaProducto>
) {
    val correcta: Boolean get() = diferencias.all { it.diferencia == 0L }
}

data class ConformidadDespacho(
    val id: String,
    val fechaHora: LocalDateTime,
    val responsable: PerfilLogistica,
    val validacionId: String
)

/** La devolución conserva las discrepancias que debe corregir Preparación. */
data class DevolucionPreparacion(
    val fechaHora: LocalDateTime,
    val responsable: PerfilLogistica,
    val validacionId: String,
    val diferencias: List<DiferenciaProducto>,
    val resuelta: Boolean = false
)

enum class EstadoDespacho { PENDIENTE_VALIDACION, CON_DISCREPANCIAS, VALIDADO, CONFORME }

data class Despacho(
    val id: String,
    val ordenCompra: String,
    val ordenTrabajo: String,
    val esperadas: List<LineaPedido>,
    val preparadas: List<LineaPedido>,
    val paquetes: List<String>,
    val validacion: ValidacionDespacho? = null,
    val conformidad: ConformidadDespacho? = null,
    val devoluciones: List<DevolucionPreparacion> = emptyList()
) {
    val devolucionPendiente: DevolucionPreparacion? get() = devoluciones.lastOrNull { !it.resuelta }
    val estado: EstadoDespacho get() = when {
        conformidad != null -> EstadoDespacho.CONFORME
        devolucionPendiente != null || validacion?.correcta == false -> EstadoDespacho.CON_DISCREPANCIAS
        validacion?.correcta == true -> EstadoDespacho.VALIDADO
        else -> EstadoDespacho.PENDIENTE_VALIDACION
    }
}

data class AvisoFinanzas(
    val id: String,
    val despachoId: String,
    val ordenCompra: String,
    val conformidadId: String,
    val fechaHora: LocalDateTime
)

data class EstadoLogistica(
    val paquetes: List<Paquete>,
    val despachos: List<Despacho>,
    val avisos: List<AvisoFinanzas> = emptyList()
)

object AnalisisDespacho {
    fun comparar(despacho: Despacho): List<DiferenciaProducto> {
        val esperadas = despacho.esperadas.groupBy { it.sku }
        val preparadas = despacho.preparadas.groupBy { it.sku }
        return (esperadas.keys + preparadas.keys).map { sku ->
            DiferenciaProducto(
                sku,
                (esperadas[sku]?.firstOrNull() ?: preparadas.getValue(sku).first()).producto,
                esperadas[sku].orEmpty().sumOf { it.cantidad.toLong() },
                preparadas[sku].orEmpty().sumOf { it.cantidad.toLong() }
            )
        }
    }

    /** La validación pertenece a una preparación concreta, no solo al ID del despacho. */
    fun huella(estado: EstadoLogistica, despacho: Despacho): String {
        val contenido = buildString {
            comparar(despacho).sortedBy { it.sku }.forEach {
                append("${it.sku.length}:${it.sku}:${it.esperadas}:${it.preparadas};")
            }
            despacho.paquetes.sorted().forEach { id ->
                val paquete = estado.paquetes.find { it.id == id }
                append("${id.length}:$id:${paquete?.terminadas}:${paquete?.pendientes}:")
                append("${paquete?.reproceso}:${paquete?.confirmacion?.fechaHora};")
            }
        }
        return MessageDigest.getInstance("SHA-256").digest(contenido.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun paquetesPendientes(estado: EstadoLogistica, despacho: Despacho): List<String> =
        despacho.paquetes.filter { id ->
            estado.paquetes.none { it.id == id && it.ordenTrabajo == despacho.ordenTrabajo && it.listo }
        }
}
