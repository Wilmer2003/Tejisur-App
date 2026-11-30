package com.app_moviles.tejisurapp.logistica

import com.app_moviles.tejisurapp.logistica.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class GestionPaquetesTest {
    private val perfil = PerfilLogistica("Ana", "OPERARIA_LIDER")
    private val fecha = LocalDateTime.of(2026, 11, 29, 10, 0)

    @Test
    fun confirmaSoloElSeleccionadoAunqueOtroPaqueteSigaEnReproceso() {
        val inicial = DatosDemoLogistica.inicial()
        val final = requireNotNull(GestionPaquetes.confirmar(inicial, "OT-2026-003", setOf("PAQ-006"), perfil, fecha).estado)
        assertTrue(final.paquetes.single { it.id == "PAQ-006" }.listo)
        assertFalse(final.paquetes.single { it.id == "PAQ-007" }.listo)
        assertEquals(ConfirmacionEmpaque(fecha, perfil), final.paquetes.single { it.id == "PAQ-006" }.confirmacion)
    }

    @Test
    fun unSeleccionadoIncompletoBloqueaTodaLaOperacionSinConfirmarElOtro() {
        val inicial = DatosDemoLogistica.inicial()
        val cambio = GestionPaquetes.confirmar(inicial, "OT-2026-003", setOf("PAQ-006", "PAQ-007"), perfil, fecha)
        assertNull(cambio.estado)
        assertEquals(ErrorLogistica.PAQUETES_PENDIENTES, cambio.error)
        assertEquals(listOf("PAQ-007"), cambio.detalle)
        assertFalse(inicial.paquetes.single { it.id == "PAQ-006" }.listo)
    }

    @Test
    fun noPermiteConfirmarPaqueteDeOtraOrden() {
        assertEquals(ErrorLogistica.NO_ENCONTRADO,
            GestionPaquetes.confirmar(DatosDemoLogistica.inicial(), "OT-2026-001", setOf("PAQ-006"), perfil, fecha).error)
    }

    @Test
    fun repetirConfirmacionConservaAuditoriaOriginal() {
        val inicial = DatosDemoLogistica.inicial()
        val confirmado = requireNotNull(GestionPaquetes.confirmar(inicial, "OT-2026-001", setOf("PAQ-001"), perfil, fecha).estado)
        assertEquals(confirmado, GestionPaquetes.confirmar(confirmado, "OT-2026-001", setOf("PAQ-001"), perfil, fecha.plusDays(1)).estado)
    }
}
