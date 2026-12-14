package com.app_moviles.tejisurapp.visibilidad

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.app_moviles.tejisurapp.MainActivity
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.logistica.data.AlmacenLogistica
import com.app_moviles.tejisurapp.logistica.model.*
import com.google.firebase.auth.FirebaseAuth
import org.hamcrest.Matchers.containsString
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class VisibilidadInstrumentedTest {
    @Test fun finanzasMuestraSoloLaConformidadRegistradaEnLogisticaYGerenciaLaCuenta() {
        ActivityScenario.launch(MainActivity::class.java).use { escenario ->
            escenario.onActivity { actividad ->
                check(FirebaseAuth.getInstance().currentUser == null) { "Usar emulador sin cuenta real" }
                val perfil = PerfilLogistica("Jefa de prueba", "LOGISTICA")
                val fecha = LocalDateTime.of(2026, 12, 14, 9, 0)
                val inicial = DatosDemoLogistica.inicial()
                val paquetes = GestionPaquetes.confirmar(inicial, "OT-2026-001", setOf("PAQ-001", "PAQ-002"), perfil, fecha).estado!!
                val validado = GestionValidacion.validar(paquetes, "DES-001", perfil, fecha).estado!!
                val discrepante = GestionValidacion.validar(validado, "DES-002", perfil, fecha).estado!!
                val conforme = GestionConformidad.emitir(discrepante, "DES-001", perfil, fecha.plusMinutes(15)).estado!!
                AlmacenLogistica(actividad, AlmacenLogistica.DESPACHOS_DEL_DISPOSITIVO).guardar(conforme)
                actividad.iniciarSesion(PerfilLogistica("Finanzas de prueba", "FINANZAS"))
                actividad.mostrarSeccion(MainActivity.Seccion.LOGISTICA)
            }
            onView(withText(containsString("Orden de compra: OC-2026-001"))).check(matches(isDisplayed()))
            onView(withText(containsString("Fecha de conformidad:"))).check(matches(isDisplayed()))
            onView(withText(containsString("OC-2026-002"))).check(doesNotExist())
            onView(withText(containsString("OC-2026-003"))).check(doesNotExist())
            evidencia("hu11-finanzas")
            onView(withId(R.id.navLogistica)).check(matches(withEffectiveVisibility(Visibility.GONE)))
            escenario.onActivity { actividad ->
                actividad.iniciarSesion(PerfilLogistica("Gerencia de prueba", "GERENCIA"))
            }
            onView(withText(R.string.gerencia_titulo)).check(matches(isDisplayed()))
            evidencia("hu12-gerencia")
            onView(withText(containsString("Merma registrada: 7 %"))).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText(containsString("Conformes: 1"))).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText(containsString("Con discrepancias: 1"))).check(matches(isDisplayed()))
            onView(withText(containsString("Minutos entre validación y conformidad: 15"))).perform(scrollTo()).check(matches(isDisplayed()))
            escenario.recreate()
            onView(withText(containsString("Minutos entre validación y conformidad: 15"))).perform(scrollTo()).check(matches(isDisplayed()))
        }
    }

    @Test fun finanzasSinConformidadesMuestraEstadoVacio() {
        ActivityScenario.launch(MainActivity::class.java).use { escenario ->
            escenario.onActivity { actividad ->
                check(FirebaseAuth.getInstance().currentUser == null)
                AlmacenLogistica(actividad, AlmacenLogistica.DESPACHOS_DEL_DISPOSITIVO).guardar(DatosDemoLogistica.inicial())
                actividad.iniciarSesion(PerfilLogistica("Finanzas de prueba", "FINANZAS"))
                actividad.mostrarSeccion(MainActivity.Seccion.LOGISTICA)
            }
            onView(withText(R.string.finanzas_vacio)).check(matches(isDisplayed()))
        }
    }

    private fun evidencia(nombre: String) {
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        val carpeta = File(instrumentacion.targetContext.getExternalFilesDir(null), "sprint4").apply { mkdirs() }
        instrumentacion.uiAutomation.takeScreenshot()?.let { imagen ->
            File(carpeta, "$nombre.png").outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
            imagen.recycle()
        }
    }
}
