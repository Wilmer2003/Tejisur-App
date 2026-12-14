package com.app_moviles.tejisurapp.visibilidad

import com.app_moviles.tejisurapp.calidad.model.DatosDemoCalidad
import com.app_moviles.tejisurapp.logistica.model.DatosDemoLogistica
import com.app_moviles.tejisurapp.produccion.model.DatosDemoProduccion
import com.app_moviles.tejisurapp.produccion.model.UnidadMedida
import com.app_moviles.tejisurapp.visibilidad.model.ClaveMerma
import com.app_moviles.tejisurapp.visibilidad.model.ConsultaOperativa
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class ConsultaOperativaTest {
    private val fecha = LocalDateTime.of(2026, 12, 14, 9, 0)
    private val mermas = DatosDemoProduccion.mermas(fecha)
    private val inspecciones = DatosDemoCalidad.inspecciones(fecha)
    private val despachos = DatosDemoLogistica.inicial().despachos

    @Test fun calculaCostoPorLoteYAcumulaLasEtapas() {
        val clave = ClaveMerma("OT-2026-001", "L-0102", UnidadMedida.KG)
        val resumen = ConsultaOperativa.consultar(mermas, inspecciones, despachos, mapOf(clave to BigDecimal("25.50")), clave.ordenTrabajo, clave.lote)
        assertEquals(BigDecimal("5.6"), resumen.mermas.single().cantidad)
        assertEquals(BigDecimal("142.80"), resumen.costoConocido)
        assertEquals(0, resumen.sinCosto)
    }

    @Test fun noInventaCeroCuandoFaltaUnCosto() {
        val resumen = ConsultaOperativa.consultar(mermas, inspecciones, despachos, emptyMap())
        assertEquals(4, resumen.sinCosto)
        assertTrue(resumen.mermas.all { it.costo == null })
    }

    @Test fun metrosYKilogramosDelMismoLoteNoSeMezclan() {
        val primera = mermas.first()
        val filas = listOf(primera, primera.copy(id = 20, unidad = UnidadMedida.METROS, cantidad = 2.0))
        val claveKg = ClaveMerma(primera.ordenTrabajo, primera.lote, UnidadMedida.KG)
        val resumen = ConsultaOperativa.consultar(filas, emptyList(), emptyList(), mapOf(claveKg to BigDecimal.TEN))
        assertEquals(2, resumen.mermas.size)
        assertEquals(1, resumen.sinCosto)
        assertEquals(BigDecimal("38.40"), resumen.costoConocido)
    }

    @Test fun calidadRespetaOrdenYLoteYDespachosSoloLaOrden() {
        val resumen = ConsultaOperativa.consultar(mermas, inspecciones, despachos, emptyMap(), "OT-2026-001", "L-0101")
        assertEquals(143L, resumen.calidad.aprobadas)
        assertEquals(1L, resumen.calidad.rechazadas)
        assertEquals(6L, resumen.calidad.reproceso)
        assertEquals(150L, resumen.calidad.inspeccionadas)
        assertEquals("DES-001", resumen.despachos.single().id)
        val otroLote = ConsultaOperativa.consultar(mermas, inspecciones, despachos, emptyMap(), "OT-2026-001", "L-0103")
        assertEquals(0, otroLote.inspecciones)
        assertEquals("DES-001", otroLote.despachos.single().id)
    }

    @Test fun ceroExplicitoEsValidoYElCostoFaltanteEsDistinto() {
        assertEquals(BigDecimal.ZERO, ConsultaOperativa.costoValido("0"))
        assertEquals(BigDecimal("25.50"), ConsultaOperativa.costoValido("25,50"))
        listOf("", "-1", "NaN", "1.23456", "1000000000").forEach { assertNull(ConsultaOperativa.costoValido(it)) }
    }

    @Test fun vacioNoGeneraRegistrosArtificiales() {
        val resumen = ConsultaOperativa.consultar(emptyList(), emptyList(), emptyList(), emptyMap())
        assertTrue(resumen.mermas.isEmpty())
        assertEquals(0, resumen.inspecciones)
        assertEquals(0, resumen.pendientes)
        assertEquals(0, resumen.conformes)
    }
}
