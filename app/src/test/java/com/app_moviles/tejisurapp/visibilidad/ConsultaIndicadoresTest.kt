package com.app_moviles.tejisurapp.visibilidad

import com.app_moviles.tejisurapp.calidad.model.DatosDemoCalidad
import com.app_moviles.tejisurapp.logistica.model.*
import com.app_moviles.tejisurapp.produccion.model.*
import com.app_moviles.tejisurapp.visibilidad.model.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class ConsultaIndicadoresTest {
    private val fecha = LocalDateTime.of(2026, 12, 14, 9, 0)
    @Test fun reconciliaPorcentajesCalidadYEstadosConLosRegistros() {
        val datos = ConsultaIndicadores.consultar(DatosDemoProduccion.consumos(fecha), DatosDemoProduccion.mermas(fecha),
            DatosDemoCalidad.inspecciones(fecha), DatosDemoLogistica.inicial().despachos)
        val lote = datos.mermas.first { it.clave.lote == "L-0102" }
        assertEquals(BigDecimal("7.0000"), lote.porcentaje)
        assertEquals(BigDecimal("6.0000"), datos.mermas.first { it.clave.lote == "L-0301" }.porcentaje)
        assertEquals(BigDecimal("0.0000"), datos.mermas.first { it.clave.lote == "L-0302" }.porcentaje)
        assertEquals(150L, datos.calidad.inspeccionadas)
        assertEquals(3, datos.despachosPorEstado.getValue(EstadoDespacho.PENDIENTE_VALIDACION))
        assertEquals(0, datos.despachosPorEstado.getValue(EstadoDespacho.CONFORME))
    }

    @Test fun mermaSinConsumoOMedidaDistintaNoInventaPorcentajeCero() {
        val consumo = DatosDemoProduccion.consumos(fecha).first()
        val merma = DatosDemoProduccion.mermas(fecha).first().copy(unidad = UnidadMedida.METROS)
        val datos = ConsultaIndicadores.consultar(listOf(consumo), listOf(merma), emptyList(), emptyList())
        assertNull(datos.mermas.first { it.clave.unidad == UnidadMedida.METROS }.porcentaje)
        assertNull(IndicadorMerma(ClaveMerma("OT", "L", UnidadMedida.KG), BigDecimal.ZERO, BigDecimal.ONE).porcentaje)
    }

    @Test fun tramoTemporalSoloExisteConAmbasFechasYOrdenCronologico() {
        assertEquals(90L, FechasHabilitacion("D", "OC", fecha, fecha.plusMinutes(90)).minutosValidacionConformidad)
        assertNull(FechasHabilitacion("D", "OC", null, fecha).minutosValidacionConformidad)
        assertNull(FechasHabilitacion("D", "OC", fecha, fecha.minusMinutes(1)).minutosValidacionConformidad)
    }

    @Test fun conteosIncluyenDiscrepanciasYConformidadesSinConfundirValidado() {
        val perfil = PerfilLogistica("Jefa", "LOGISTICA")
        val inicial = DatosDemoLogistica.inicial()
        val confirmado = GestionPaquetes.confirmar(inicial, "OT-2026-001", setOf("PAQ-001", "PAQ-002"), perfil, fecha).estado!!
        val validado = GestionValidacion.validar(confirmado, "DES-001", perfil, fecha).estado!!
        val discrepante = GestionValidacion.validar(validado, "DES-002", perfil, fecha).estado!!
        val conforme = GestionConformidad.emitir(discrepante, "DES-001", perfil, fecha.plusMinutes(15)).estado!!
        val datos = ConsultaIndicadores.consultar(emptyList(), emptyList(), emptyList(), conforme.despachos)
        assertEquals(1, datos.despachosPorEstado.getValue(EstadoDespacho.CONFORME))
        assertEquals(1, datos.despachosPorEstado.getValue(EstadoDespacho.CON_DISCREPANCIAS))
        assertEquals(1, datos.despachosPorEstado.getValue(EstadoDespacho.PENDIENTE_VALIDACION))
        assertEquals(15L, datos.fechas.first { it.despachoId == "DES-001" }.minutosValidacionConformidad)
    }
}
