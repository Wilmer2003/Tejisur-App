package com.app_moviles.tejisurapp.logistica

import com.app_moviles.tejisurapp.logistica.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class GestionValidacionTest {
    private val perfil = PerfilLogistica("Lucía", "LOGISTICA")
    private val fecha = LocalDateTime.of(2026, 11, 29, 11, 0)

    @Test
    fun coincidenciaSeRegistraConFechaYResponsableSinEmitirConformidad() {
        val listo = requireNotNull(GestionPaquetes.confirmar(DatosDemoLogistica.inicial(), "OT-2026-001",
            setOf("PAQ-001", "PAQ-002"), perfil, fecha).estado)
        val estado = requireNotNull(GestionValidacion.validar(listo, "DES-001", perfil, fecha).estado)
        val despacho = estado.despachos.first()
        assertTrue(checkNotNull(despacho.validacion).correcta)
        assertEquals(fecha, despacho.validacion.fechaHora)
        assertEquals(perfil, despacho.validacion.responsable)
        assertNull(despacho.conformidad)
        assertTrue(estado.avisos.isEmpty())
    }

    @Test
    fun discrepanciasQuedanRegistradasAunqueElTotalCoincida() {
        val estado = requireNotNull(GestionValidacion.validar(DatosDemoLogistica.inicial(), "DES-002", perfil, fecha).estado)
        val validacion = requireNotNull(estado.despachos[1].validacion)
        assertFalse(validacion.correcta)
        assertEquals(2, validacion.diferencias.count { it.diferencia != 0L })
        assertTrue(estado.avisos.isEmpty())
    }

    @Test
    fun paquetesSinConfirmarImpidenValidarAunqueLasCantidadesCoincidan() {
        val cambio = GestionValidacion.validar(DatosDemoLogistica.inicial(), "DES-001", perfil, fecha)
        assertNull(cambio.estado)
        assertEquals(ErrorLogistica.PAQUETES_PENDIENTES, cambio.error)
        assertEquals(listOf("PAQ-001", "PAQ-002"), cambio.detalle)
    }

    @Test
    fun pedidoSinProductosNiPaquetesNoSeValidaComoCorrecto() {
        val inicial = DatosDemoLogistica.inicial()
        val vacio = inicial.despachos.first().copy(esperadas = emptyList(), paquetes = emptyList())
        val cambio = GestionValidacion.validar(inicial.copy(despachos = listOf(vacio)), vacio.id, perfil, fecha)
        assertEquals(ErrorLogistica.PEDIDO_VACIO, cambio.error)
    }
}
