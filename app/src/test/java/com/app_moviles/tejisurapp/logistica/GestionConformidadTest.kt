package com.app_moviles.tejisurapp.logistica

import com.app_moviles.tejisurapp.logistica.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class GestionConformidadTest {
    private val perfil = PerfilLogistica("Lucía", "LOGISTICA")
    private val fecha = LocalDateTime.of(2026, 11, 29, 12, 0)

    private fun estadoValidado(): EstadoLogistica {
        val listo = requireNotNull(GestionPaquetes.confirmar(DatosDemoLogistica.inicial(), "OT-2026-001",
            setOf("PAQ-001", "PAQ-002"), perfil, fecha).estado)
        return requireNotNull(GestionValidacion.validar(listo, "DES-001", perfil, fecha).estado)
    }

    @Test
    fun conformidadYUnSoloAvisoSeRegistranJuntosConAuditoria() {
        val estado = requireNotNull(GestionConformidad.emitir(estadoValidado(), "DES-001", perfil, fecha).estado)
        val despacho = estado.despachos.first()
        val conformidad = requireNotNull(despacho.conformidad)
        assertEquals(perfil, conformidad.responsable)
        assertEquals(fecha, conformidad.fechaHora)
        assertEquals(checkNotNull(despacho.validacion).id, conformidad.validacionId)
        assertEquals(conformidad.id, estado.avisos.single().conformidadId)
        assertEquals("DES-001", estado.avisos.single().despachoId)
    }

    @Test
    fun sinValidacionNoSeGuardaConformidadNiAviso() {
        val inicial = DatosDemoLogistica.inicial()
        val cambio = GestionConformidad.emitir(inicial, "DES-001", perfil, fecha)
        assertNull(cambio.estado)
        assertEquals(ErrorLogistica.SIN_VALIDACION, cambio.error)
        assertTrue(inicial.avisos.isEmpty())
        assertNull(inicial.despachos.first().conformidad)
    }

    @Test
    fun validacionConDiscrepanciasNoPermiteConformidad() {
        val validado = requireNotNull(GestionValidacion.validar(DatosDemoLogistica.inicial(), "DES-002", perfil, fecha).estado)
        val cambio = GestionConformidad.emitir(validado, "DES-002", perfil, fecha)
        assertNull(cambio.estado)
        assertEquals(ErrorLogistica.CON_DISCREPANCIAS, cambio.error)
    }

    @Test
    fun cambiarPreparacionDespuesDeValidarObligaARevalidar() {
        val validado = estadoValidado()
        val cambiado = validado.copy(despachos = validado.despachos.map { despacho ->
            if (despacho.id == "DES-001") despacho.copy(preparadas = despacho.preparadas.map { it.copy(cantidad = 1) }) else despacho
        })
        assertEquals(ErrorLogistica.VALIDACION_DESACTUALIZADA,
            GestionConformidad.emitir(cambiado, "DES-001", perfil, fecha).error)
    }

    @Test
    fun paqueteQueVuelveAReprocesoBloqueaConformidad() {
        val validado = estadoValidado()
        val cambiado = validado.copy(paquetes = validado.paquetes.map {
            if (it.id == "PAQ-001") it.copy(terminadas = 59, reproceso = 1) else it
        })
        assertEquals(ErrorLogistica.PAQUETES_PENDIENTES,
            GestionConformidad.emitir(cambiado, "DES-001", perfil, fecha).error)
    }

    @Test
    fun repetirEmisionNoDuplicaAvisosNiCambiaFecha() {
        val conforme = requireNotNull(GestionConformidad.emitir(estadoValidado(), "DES-001", perfil, fecha).estado)
        val repetido = GestionConformidad.emitir(conforme, "DES-001", perfil, fecha.plusHours(2))
        assertEquals(conforme, repetido.estado)
        assertEquals(1, checkNotNull(repetido.estado).avisos.size)
    }
}
