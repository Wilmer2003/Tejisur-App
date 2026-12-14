package com.app_moviles.tejisurapp.visibilidad.model

import com.app_moviles.tejisurapp.calidad.model.InspeccionCalidad
import com.app_moviles.tejisurapp.logistica.model.Despacho
import com.app_moviles.tejisurapp.logistica.model.EstadoDespacho
import com.app_moviles.tejisurapp.produccion.model.ConsumoMateriaPrima
import com.app_moviles.tejisurapp.produccion.model.MermaProduccion
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.LocalDateTime

data class IndicadorMerma(val clave: ClaveMerma, val consumo: BigDecimal, val merma: BigDecimal) {
    val porcentaje: BigDecimal? get() = if (consumo.signum() > 0)
        merma.multiply(BigDecimal(100)).divide(consumo, 4, RoundingMode.HALF_UP) else null
}

data class FechasHabilitacion(val despachoId: String, val ordenCompra: String, val validacion: LocalDateTime?, val conformidad: LocalDateTime?) {
    // Es únicamente el tramo disponible, nunca el tiempo completo hasta emitir factura.
    val minutosValidacionConformidad: Long? get() = if (validacion != null && conformidad != null && !conformidad.isBefore(validacion))
        Duration.between(validacion, conformidad).toMinutes() else null
}

data class IndicadoresGestion(val mermas: List<IndicadorMerma>, val calidad: TotalesCalidad, val inspecciones: Int,
    val despachosPorEstado: Map<EstadoDespacho, Int>, val fechas: List<FechasHabilitacion>)

object ConsultaIndicadores {
    fun consultar(consumos: List<ConsumoMateriaPrima>, mermas: List<MermaProduccion>, inspecciones: List<InspeccionCalidad>, despachos: List<Despacho>): IndicadoresGestion {
        val consumoPorLote = consumos.groupBy { ClaveMerma(it.ordenTrabajo, it.lote, it.unidad) }
        val mermaPorLote = mermas.groupBy { ClaveMerma(it.ordenTrabajo, it.lote, it.unidad) }
        val indicadores = (consumoPorLote.keys + mermaPorLote.keys).map { clave ->
            IndicadorMerma(clave,
                consumoPorLote[clave].orEmpty().fold(BigDecimal.ZERO) { total, fila -> total + BigDecimal.valueOf(fila.cantidad) },
                mermaPorLote[clave].orEmpty().fold(BigDecimal.ZERO) { total, fila -> total + BigDecimal.valueOf(fila.cantidad) })
        }.sortedWith(compareBy({ it.clave.ordenTrabajo }, { it.clave.lote }, { it.clave.unidad.name }))
        val resumen = ConsultaOperativa.consultar(mermas, inspecciones, despachos, emptyMap())
        return IndicadoresGestion(indicadores, resumen.calidad, resumen.inspecciones,
            EstadoDespacho.entries.associateWith { estado -> despachos.count { it.estado == estado } },
            despachos.sortedBy { it.id }.map { FechasHabilitacion(it.id, it.ordenCompra, it.validacion?.fechaHora, it.conformidad?.fechaHora) })
    }
}
