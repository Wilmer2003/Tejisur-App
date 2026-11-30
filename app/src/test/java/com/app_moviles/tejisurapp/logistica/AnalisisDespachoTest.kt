package com.app_moviles.tejisurapp.logistica

import com.app_moviles.tejisurapp.logistica.model.AnalisisDespacho
import com.app_moviles.tejisurapp.logistica.model.DatosDemoLogistica
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalisisDespachoTest {
    @Test
    fun pedidoCoincidenteNoTieneDiferencias() {
        val despacho = DatosDemoLogistica.inicial().despachos.first()
        assertTrue(AnalisisDespacho.comparar(despacho).all { it.diferencia == 0L })
    }

    @Test
    fun mismoTotalConProductoEquivocadoDetectaFaltanteYNoSolicitado() {
        val despacho = DatosDemoLogistica.inicial().despachos[1]
        assertEquals(despacho.esperadas.sumOf { it.cantidad }, despacho.preparadas.sumOf { it.cantidad })
        val detalle = AnalisisDespacho.comparar(despacho).associateBy { it.sku }
        assertEquals(-2L, detalle.getValue("CH-AL-M").diferencia)
        assertEquals(0L, detalle.getValue("CH-AL-L").diferencia)
        assertEquals(0L, detalle.getValue("CH-PI-S").esperadas)
        assertEquals(2L, detalle.getValue("CH-PI-S").preparadas)
    }

    @Test
    fun filasRepetidasDelMismoProductoSeSumanAntesDeComparar() {
        val despacho = DatosDemoLogistica.inicial().despachos.first()
        val m = despacho.preparadas.first()
        val dividido = despacho.copy(preparadas = listOf(m.copy(cantidad = 20), m.copy(cantidad = 40), despacho.preparadas.last()))
        assertTrue(AnalisisDespacho.comparar(dividido).all { it.diferencia == 0L })
    }
}
