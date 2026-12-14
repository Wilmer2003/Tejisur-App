package com.app_moviles.tejisurapp.visibilidad

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.app_moviles.tejisurapp.MainActivity
import com.app_moviles.tejisurapp.logistica.model.PerfilLogistica
import com.app_moviles.tejisurapp.R
import com.google.firebase.auth.FirebaseAuth
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import android.graphics.Bitmap

@RunWith(AndroidJUnit4::class)
class ResumenOperativoInstrumentedTest {
    @Test fun filtraCalculaCostoYConservaLaReferenciaTrasRecrear() {
        ActivityScenario.launch(MainActivity::class.java).use { escenario ->
            escenario.onActivity { actividad ->
                check(FirebaseAuth.getInstance().currentUser == null) { "Usar emulador sin cuenta real" }
                actividad.getSharedPreferences("costos_operativos_local", 0).edit().clear().commit()
                actividad.iniciarSesion(PerfilLogistica("Operaciones de prueba", "OPERACIONES"))
            }
            onView(withId(R.id.selectorOrdenOperativa)).perform(click())
            onData(equalTo("OT-2026-001")).perform(click())
            onView(withId(R.id.selectorLoteOperativo)).perform(click())
            onData(equalTo("L-0102")).perform(click())
            onView(withText(containsString("Merma: 5.6 kg"))).check(matches(isDisplayed()))
            onView(withText(R.string.operativo_registrar_costo)).perform(scrollTo(), click())
            onView(withId(R.id.entradaCostoOperativo)).perform(replaceText("25.50"), closeSoftKeyboard())
            onView(withId(android.R.id.button1)).perform(click())
            onView(withText(containsString("Costo de merma: S/ 142.80"))).check(matches(isDisplayed()))
            val instrumentacion = InstrumentationRegistry.getInstrumentation()
            val carpeta = File(instrumentacion.targetContext.getExternalFilesDir(null), "sprint4").apply { mkdirs() }
            instrumentacion.uiAutomation.takeScreenshot()?.let { imagen ->
                File(carpeta, "hu10-operaciones.png").outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
                imagen.recycle()
            }
            escenario.recreate()
            onView(withText(containsString("Costo de merma: S/ 142.80"))).check(matches(isDisplayed()))
            onView(withId(R.id.selectorLoteOperativo)).perform(scrollTo(), click())
            onData(equalTo("L-0101")).perform(click())
            onView(withText(containsString("Aprobadas: 143"))).perform(scrollTo()).check(matches(isDisplayed()))
            onView(withText(containsString("Rechazadas: 1"))).check(matches(isDisplayed()))
            onView(withText(containsString("En reproceso: 6"))).check(matches(isDisplayed()))
        }
    }
}
