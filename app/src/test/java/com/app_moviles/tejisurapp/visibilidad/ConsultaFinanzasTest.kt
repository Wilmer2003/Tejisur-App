package com.app_moviles.tejisurapp.visibilidad

import com.app_moviles.tejisurapp.logistica.model.*
import com.app_moviles.tejisurapp.visibilidad.model.ConsultaFinanzas
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class ConsultaFinanzasTest {
    private val fecha = LocalDateTime.of(2026, 12, 14, 10, 30)
    private val perfil = PerfilLogistica("Jefa", "LOGISTICA")

    @Test fun soloIncluyeConformidadesConOrdenYFechaOriginales() {
        val base = DatosDemoLogistica.inicial()
        val paquetes = GestionPaquetes.confirmar(base, "OT-2026-001", setOf("PAQ-001", "PAQ-002"), perfil, fecha).estado!!
        val validado = GestionValidacion.validar(paquetes, "DES-001", perfil, fecha).estado!!
        assertTrue(ConsultaFinanzas.aptos(validado.despachos).isEmpty())
        val discrepante = GestionValidacion.validar(validado, "DES-002", perfil, fecha).estado!!
        val conforme = GestionConformidad.emitir(discrepante, "DES-001", perfil, fecha.plusMinutes(15)).estado!!
        val apto = ConsultaFinanzas.aptos(conforme.despachos).single()
        assertEquals("DES-001", apto.id)
        assertEquals("OC-2026-001", apto.ordenCompra)
        assertEquals(fecha.plusMinutes(15), apto.fechaConformidad)
    }

    @Test fun avisoSinConformidadNoHabilitaFacturacion() {
        assertTrue(ConsultaFinanzas.aptos(DatosDemoLogistica.inicial().despachos).isEmpty())
        assertTrue(ConsultaFinanzas.aptos(emptyList()).isEmpty())
    }
}
