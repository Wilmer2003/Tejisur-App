package com.app_moviles.tejisurapp.visibilidad.model

import com.app_moviles.tejisurapp.calidad.model.InspeccionCalidad
import com.app_moviles.tejisurapp.logistica.model.Despacho
import com.app_moviles.tejisurapp.logistica.model.EstadoDespacho
import com.app_moviles.tejisurapp.produccion.model.ConsumoMateriaPrima
import com.app_moviles.tejisurapp.produccion.model.MermaProduccion
import com.app_moviles.tejisurapp.produccion.model.UnidadMedida
import java.math.BigDecimal
import java.math.RoundingMode

data class ClaveMerma(val ordenTrabajo: String, val lote: String, val unidad: UnidadMedida)

data class MermaValorizada(val clave: ClaveMerma, val cantidad: BigDecimal, val costoUnitario: BigDecimal?) {
    val costo: BigDecimal? get() = costoUnitario?.multiply(cantidad)?.setScale(2, RoundingMode.HALF_UP)
}

data class TotalesCalidad(val aprobadas: Long, val rechazadas: Long, val reproceso: Long) {
    val inspeccionadas: Long get() = aprobadas + rechazadas + reproceso
}

data class ResumenOperativo(
    val mermas: List<MermaValorizada>,
    val calidad: TotalesCalidad,
    val inspecciones: Int,
    val despachos: List<Despacho>
) {
    val costoConocido: BigDecimal get() = mermas.mapNotNull { it.costo }.fold(BigDecimal.ZERO, BigDecimal::add)
    val sinCosto: Int get() = mermas.count { it.costo == null }
    val conformes: Int get() = despachos.count { it.estado == EstadoDespacho.CONFORME }
    val pendientes: Int get() = despachos.size - conformes
}

object ConsultaOperativa {
    fun consultar(
        mermas: List<MermaProduccion>, inspecciones: List<InspeccionCalidad>, despachos: List<Despacho>,
        costos: Map<ClaveMerma, BigDecimal>, orden: String? = null, lote: String? = null
    ): ResumenOperativo {
        // Un despacho no tiene lote: se filtra por OT y se presenta como alcance de orden.
        val mermaFiltrada = mermas.filter { (orden == null || it.ordenTrabajo == orden) && (lote == null || it.lote == lote) }
        val calidadFiltrada = inspecciones.filter { (orden == null || it.ordenTrabajo == orden) && (lote == null || it.lote == lote) }
        val detalle = mermaFiltrada.groupBy { ClaveMerma(it.ordenTrabajo, it.lote, it.unidad) }.map { (clave, filas) ->
            MermaValorizada(clave, filas.fold(BigDecimal.ZERO) { total, fila -> total + BigDecimal.valueOf(fila.cantidad) }, costos[clave])
        }.sortedWith(compareBy({ it.clave.ordenTrabajo }, { it.clave.lote }, { it.clave.unidad.name }))
        return ResumenOperativo(detalle, TotalesCalidad(
            calidadFiltrada.sumOf { it.aprobadas.toLong() }, calidadFiltrada.sumOf { it.rechazadas.toLong() },
            calidadFiltrada.sumOf { it.enReproceso.toLong() }
        ), calidadFiltrada.size, despachos.filter { orden == null || it.ordenTrabajo == orden })
    }

    fun costoValido(valor: String): BigDecimal? = valor.trim().replace(',', '.').toBigDecimalOrNull()
        ?.takeIf { it.signum() >= 0 && it.scale() <= 4 && it <= BigDecimal("999999999") }
}
