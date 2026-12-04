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
        val despacho = estado.despachos[1]
        val devolucion = requireNotNull(despacho.devolucionPendiente)
        assertEquals(EstadoDespacho.CON_DISCREPANCIAS, despacho.estado)
        assertEquals(fecha, devolucion.fechaHora)
        assertEquals(perfil, devolucion.responsable)
        assertEquals(validacion.id, devolucion.validacionId)
        assertEquals(validacion.diferencias.filter { it.diferencia != 0L }, devolucion.diferencias)
        assertTrue(estado.avisos.isEmpty())
    }

    @Test
    fun revalidarLaMismaPreparacionNoDuplicaLaDevolucionNiCambiaSuAuditoria() {
        val devuelto = requireNotNull(GestionValidacion.validar(DatosDemoLogistica.inicial(), "DES-002", perfil, fecha).estado)
        val repetido = GestionValidacion.validar(devuelto, "DES-002", PerfilLogistica("Otra persona", "LOGISTICA"), fecha.plusHours(1))
        assertEquals(devuelto, repetido.estado)
        assertEquals(1, checkNotNull(repetido.estado).despachos[1].devoluciones.size)
    }

    @Test
    fun devolucionNoAlteraLosOtrosDespachosNiSusPaquetes() {
        val inicial = DatosDemoLogistica.inicial()
        val devuelto = requireNotNull(GestionValidacion.validar(inicial, "DES-002", perfil, fecha).estado)
        assertEquals(inicial.paquetes, devuelto.paquetes)
        assertEquals(inicial.despachos.filter { it.id != "DES-002" }, devuelto.despachos.filter { it.id != "DES-002" })
        assertEquals(ErrorLogistica.CON_DISCREPANCIAS, GestionConformidad.emitir(devuelto, "DES-002", perfil, fecha).error)
        assertTrue(devuelto.avisos.isEmpty())
    }

    @Test
    fun unaPreparacionCorregidaRequiereValidacionNuevaYConservaLaDevolucionResuelta() {
        val devuelto = requireNotNull(GestionValidacion.validar(DatosDemoLogistica.inicial(), "DES-002", perfil, fecha).estado)
        // Simula que Preparación entrega los productos corregidos y sus paquetes asociados.
        val corregido = devuelto.copy(
            despachos = devuelto.despachos.map {
                if (it.id == "DES-002") it.copy(preparadas = it.esperadas, paquetes = listOf("PAQ-003", "PAQ-004")) else it
            },
            paquetes = devuelto.paquetes.map { if (it.id == "PAQ-003") it.copy(terminadas = 60) else it }
        )
        assertEquals(ErrorLogistica.VALIDACION_DESACTUALIZADA, GestionConformidad.emitir(corregido, "DES-002", perfil, fecha).error)
        val revalidado = requireNotNull(GestionValidacion.validar(corregido, "DES-002", perfil, fecha.plusHours(1)).estado)
        val despacho = revalidado.despachos[1]
        assertEquals(EstadoDespacho.VALIDADO, despacho.estado)
        assertNull(despacho.devolucionPendiente)
        assertTrue(despacho.devoluciones.single().resuelta)
        assertEquals(fecha, despacho.devoluciones.single().fechaHora)
        assertNull(GestionConformidad.emitir(revalidado, "DES-002", perfil, fecha.plusHours(1)).error)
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
