package com.app_moviles.tejisurapp.logistica

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.app_moviles.tejisurapp.MainActivity
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.logistica.data.AlmacenLogistica
import com.app_moviles.tejisurapp.logistica.model.*
import com.google.firebase.auth.FirebaseAuth
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.startsWith
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDateTime
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class LogisticaInstrumentedTest {
    private fun abrir(): ActivityScenario<MainActivity> {
        return ActivityScenario.launch(MainActivity::class.java).apply {
            onActivity { actividad ->
                // El emulador de pruebas debe estar desconectado de cualquier cuenta real.
                check(FirebaseAuth.getInstance().currentUser == null)
                actividad.getSharedPreferences("logistica_local", 0).edit().clear().commit()
                actividad.mostrarSeccion(MainActivity.Seccion.LOGISTICA)
            }
        }
    }

    private fun seleccionarOrden(orden: String) {
        onView(withId(R.id.spinnerOrdenLogistica)).perform(click())
        onData(equalTo(orden)).perform(click())
    }

    private fun paquete(id: String) = onView(allOf(withId(R.id.checkPaquete), withText(startsWith(id))))

    @Test
    fun confirmaUnSoloPaqueteYConservaElOtroEnReproceso() {
        abrir().use { escenario ->
            seleccionarOrden("OT-2026-003")
            paquete("PAQ-007").check(matches(not(isEnabled())))
            paquete("PAQ-006").perform(scrollTo(), click())
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withText(R.string.logistica_paquetes_exito)).check(matches(isDisplayed()))
            onView(withId(android.R.id.button1)).perform(click())
            escenario.recreate()
            paquete("PAQ-006").check(matches(not(isEnabled())))
            paquete("PAQ-007").check(matches(not(isEnabled())))
            evidencia("hu15-parcial")
        }
    }

    @Test
    fun recorrePaquetesPedidoValidacionYConformidadConCancelacion() {
        abrir().use {
            seleccionarOrden("OT-2026-001")
            paquete("PAQ-001").perform(scrollTo(), click())
            paquete("PAQ-002").perform(scrollTo(), click())
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            evidencia("hu15-confirmacion")
            onView(withId(android.R.id.button1)).perform(click())
            onView(withId(R.id.navPedido)).perform(click())
            seleccionarOrden("OC-2026-001")
            evidencia("hu09-coincidente")
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.tvEstadoLogistica)).check(matches(withText(R.string.logistica_pendiente_validacion)))
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.tvEstadoLogistica)).check(matches(withText(R.string.logistica_validado)))
            evidencia("hu09-validado")
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(android.R.id.button2)).perform(click())
            onView(withId(R.id.tvEstadoLogistica)).check(matches(withText(R.string.logistica_apto_conformidad)))
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(android.R.id.button1)).perform(click())
            onView(withId(R.id.tvEstadoLogistica)).check(matches(withText(R.string.logistica_despacho_conforme)))
            onView(withId(R.id.btnAccionLogistica)).check(matches(not(isEnabled())))
            evidencia("hu09-conforme")
            onView(withId(R.id.btnAvisosLogistica)).perform(scrollTo(), click())
            onView(withText(R.string.logistica_avisos)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun diferenciasBloqueanConformidadYNoGeneranAviso() {
        abrir().use {
            onView(withId(R.id.navPedido)).perform(click())
            seleccionarOrden("OC-2026-002")
            evidencia("hu09-diferencias")
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.tvEstadoLogistica)).check(matches(withText(R.string.logistica_resultado_discrepancias)))
            onView(withId(R.id.navConformidad)).perform(click())
            onView(withId(R.id.btnAccionLogistica)).check(matches(not(isEnabled())))
            evidencia("hu09-bloqueada")
            onView(withId(R.id.btnAvisosLogistica)).perform(scrollTo(), click())
            onView(withText(R.string.logistica_sin_avisos)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun devolucionSeVeEnPreparacionYConservaLasDiscrepanciasTrasRecrearLaPantalla() {
        abrir().use { escenario ->
            onView(withId(R.id.navPedido)).perform(click())
            seleccionarOrden("OC-2026-002")
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.btnAccionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.btnDevolucionLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.tvTituloLogistica)).check(matches(withText(R.string.logistica_devolucion_titulo)))
            onView(withId(R.id.tvContextoLogistica)).check(matches(isDisplayed()))
            escenario.recreate()
            onView(withId(R.id.tvEstadoLogistica)).check(matches(withText(R.string.logistica_resultado_discrepancias)))
            evidencia("hu09-devolucion")
            onView(withId(R.id.btnVolverLogistica)).perform(scrollTo(), click())
            onView(withId(R.id.spinnerOrdenLogistica)).check(matches(withTextInSpinner("OT-2026-002")))
            onView(withText("Revisar devolución · DES-002")).perform(scrollTo(), click())
            onView(withId(R.id.tvTituloLogistica)).check(matches(withText(R.string.logistica_devolucion_titulo)))
        }
    }

    private fun withTextInSpinner(texto: String) = androidx.test.espresso.matcher.ViewMatchers.withSpinnerText(texto)

    @Test
    fun recuperaDevolucionesDelFormatoAnteriorSinPerderValidacionesNiAvisos() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val id = "prueba_${UUID.randomUUID()}"
        val perfil = PerfilLogistica("Prueba", "LOGISTICA")
        val fecha = LocalDateTime.of(2026, 12, 3, 10, 0)
        val preferencias = contexto.getSharedPreferences("logistica_$id", 0)
        try {
            val devuelto = requireNotNull(GestionValidacion.validar(DatosDemoLogistica.inicial(), "DES-002", perfil, fecha).estado)
            AlmacenLogistica(contexto, id).guardar(devuelto)
            assertEquals(devuelto, AlmacenLogistica(contexto, id).cargar())
            val documentoAnterior = JSONObject(checkNotNull(preferencias.getString("estado", null)))
            documentoAnterior.put("version", 1)
            val despachos = documentoAnterior.getJSONArray("despachos")
            repeat(despachos.length()) { despachos.getJSONObject(it).remove("devoluciones") }
            preferencias.edit().putString("estado", documentoAnterior.toString()).commit()
            val migrado = AlmacenLogistica(contexto, id).cargar()
            assertEquals(devuelto, migrado)
            assertNotNull(migrado.despachos[1].devolucionPendiente)
            assertEquals(devuelto.avisos, migrado.avisos)
        } finally {
            preferencias.edit().clear().commit()
        }
    }

    @Test
    fun almacenaYRecuperaAuditoriaConformidadYAvisoConAislamientoPorUsuario() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val id = "prueba_${UUID.randomUUID()}"
        val perfil = PerfilLogistica("Prueba", "LOGISTICA")
        val fecha = LocalDateTime.of(2026, 11, 29, 14, 0)
        try {
            val listo = requireNotNull(GestionPaquetes.confirmar(DatosDemoLogistica.inicial(), "OT-2026-001",
                setOf("PAQ-001", "PAQ-002"), perfil, fecha).estado)
            val validado = requireNotNull(GestionValidacion.validar(listo, "DES-001", perfil, fecha).estado)
            val conforme = requireNotNull(GestionConformidad.emitir(validado, "DES-001", perfil, fecha).estado)
            AlmacenLogistica(contexto, id).guardar(conforme)
            assertEquals(conforme, AlmacenLogistica(contexto, id).cargar())
            assertEquals(DatosDemoLogistica.inicial(), AlmacenLogistica(contexto, "${id}_otro").cargar())
        } finally {
            contexto.getSharedPreferences("logistica_$id", 0).edit().clear().commit()
        }
    }

    private fun evidencia(nombre: String) {
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        val carpeta = File(instrumentacion.targetContext.getExternalFilesDir(null), "evidencias-sprint3")
        carpeta.mkdirs()
        val bitmap = instrumentacion.uiAutomation.takeScreenshot() ?: return
        File(carpeta, "$nombre.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
