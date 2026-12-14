package com.app_moviles.tejisurapp

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import com.app_moviles.tejisurapp.calidad.model.AlertaReincidencia
import com.app_moviles.tejisurapp.calidad.ui.CalidadViewModel
import com.app_moviles.tejisurapp.calidad.ui.ConsultaDefectosFragment
import com.app_moviles.tejisurapp.calidad.ui.RegistroInspeccionFragment
import com.app_moviles.tejisurapp.databinding.ActivityMainBinding
import com.app_moviles.tejisurapp.logistica.ui.LogisticaFragment
import com.app_moviles.tejisurapp.visibilidad.ui.ResumenOperativoFragment
import com.app_moviles.tejisurapp.visibilidad.ui.FinanzasFragment
import com.app_moviles.tejisurapp.visibilidad.ui.GerenciaFragment
import com.app_moviles.tejisurapp.produccion.model.AlertaMerma
import com.app_moviles.tejisurapp.produccion.ui.ConsultaMermasFragment
import com.app_moviles.tejisurapp.produccion.ui.LoginFragment
import com.app_moviles.tejisurapp.produccion.ui.ProduccionViewModel
import com.app_moviles.tejisurapp.produccion.ui.RegistroConsumo
import com.app_moviles.tejisurapp.produccion.ui.RegistroMermaFragment

import com.app_moviles.tejisurapp.logistica.model.PerfilLogistica
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    // PASO 01: Declaro mi variable con el tipo de control
    enum class Seccion { LOGIN, CONSUMO, MERMA, CONSULTA, INSPECCION, DEFECTOS, LOGISTICA, OPERACIONES, FINANZAS, GERENCIA }

    private lateinit var binding: ActivityMainBinding

    private val viewModel: ProduccionViewModel by viewModels()
    private val calidadViewModel: CalidadViewModel by viewModels()

    private val sesion: SesionTejisur by viewModels()
    internal val perfilActual get() = sesion.perfil
    internal val rolActual get() = sesion.rol
    private var seccionActual = Seccion.LOGIN
    private val planta = setOf(Seccion.CONSUMO, Seccion.MERMA, Seccion.CONSULTA, Seccion.INSPECCION, Seccion.DEFECTOS)
    private val gestion = setOf(Seccion.OPERACIONES, Seccion.FINANZAS, Seccion.GERENCIA)

    internal fun iniciarSesion(perfil: PerfilLogistica) {
        sesion.perfil = perfil
        rolActual?.secciones?.firstOrNull()?.let { mostrarSeccion(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        aplicarMargenesDeSistema()

        seccionActual = savedInstanceState?.getString(KEY_SECCION)
            ?.let { Seccion.valueOf(it) }
            ?: Seccion.LOGIN

        if (savedInstanceState == null || seccionActual !in rolActual?.secciones.orEmpty()) {
            seccionActual = Seccion.LOGIN
            mostrarSeccion(seccionActual, forzar = true)
        } else {
            actualizarVisibilidadNavegacion()
            marcarNavegacion() // El FragmentManager ya restauró el fragment visible
        }

        binding.navConsumo.setOnClickListener { mostrarSeccion(Seccion.CONSUMO) }
        binding.navMerma.setOnClickListener { mostrarSeccion(Seccion.MERMA) }
        binding.navConsulta.setOnClickListener { mostrarSeccion(Seccion.CONSULTA) }
        binding.navInspeccion.setOnClickListener { mostrarSeccion(Seccion.INSPECCION) }
        binding.navDefectos.setOnClickListener { mostrarSeccion(Seccion.DEFECTOS) }
        binding.btnCerrarSesion.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            sesion.perfil = null
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
        binding.navPlanta.setOnClickListener {
            rolActual?.secciones?.firstOrNull { it in planta }?.let { mostrarSeccion(it) }
        }
        binding.navLogistica.setOnClickListener { mostrarSeccion(Seccion.LOGISTICA) }
        binding.navOperaciones.setOnClickListener {
            rolActual?.secciones?.firstOrNull { it in gestion }?.let { mostrarSeccion(it) }
        }
        binding.navResumenOperativo.setOnClickListener { mostrarSeccion(Seccion.OPERACIONES) }
        binding.navFinanzas.setOnClickListener { mostrarSeccion(Seccion.FINANZAS) }
        binding.navGerencia.setOnClickListener { mostrarSeccion(Seccion.GERENCIA) }

        // HU16 - Alerta por merma excesiva
        viewModel.alertaMerma.observe(this) { evento ->
            if (Seccion.CONSULTA in rolActual?.secciones.orEmpty()) {
                evento.obtenerSiNoManejado()?.let(::mostrarAlertaMerma)
            }
        }
        calidadViewModel.nuevasAlertas.observe(this) { evento ->
            if (Seccion.DEFECTOS in rolActual?.secciones.orEmpty()) {
                evento.obtenerSiNoManejado()?.let(::mostrarNuevasAlertasCalidad)
            }
        }
    }

    fun mostrarSeccion(seccion: Seccion, forzar: Boolean = false) {
        if (seccion != Seccion.LOGIN && seccion !in rolActual?.secciones.orEmpty()) return
        if (seccion == seccionActual && !forzar) return
        seccionActual = seccion
        actualizarVisibilidadNavegacion()
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.contenedorFragment, crearFragment(seccion))
        }
        marcarNavegacion()
    }

    private fun actualizarVisibilidadNavegacion() {
        val esLogin = seccionActual == Seccion.LOGIN
        val esGestion = seccionActual in gestion
        val permitidas = rolActual?.secciones.orEmpty()
        binding.btnCerrarSesion.isVisible = !esLogin
        binding.llModulos.isVisible = !esLogin
        binding.llGestion.isVisible = esGestion
        binding.llNavegacion.isVisible = seccionActual in planta
        binding.navPlanta.isVisible = permitidas.any { it in planta }
        binding.navPlanta.setText(
            if (rolActual == RolTejisur.OPERARIO) R.string.modulo_produccion else R.string.modulo_planta
        )
        binding.navLogistica.isVisible = Seccion.LOGISTICA in permitidas
        binding.navOperaciones.isVisible = permitidas.any { it in gestion }
        binding.navResumenOperativo.isVisible = Seccion.OPERACIONES in permitidas
        binding.navFinanzas.isVisible = Seccion.FINANZAS in permitidas
        binding.navGerencia.isVisible = Seccion.GERENCIA in permitidas
        binding.navPlanta.isSelected = !esLogin && !esGestion && seccionActual != Seccion.LOGISTICA
        binding.navLogistica.isSelected = seccionActual == Seccion.LOGISTICA
        binding.navOperaciones.isSelected = esGestion
        binding.navResumenOperativo.isSelected = seccionActual == Seccion.OPERACIONES
        binding.navFinanzas.isSelected = seccionActual == Seccion.FINANZAS
        binding.navGerencia.isSelected = seccionActual == Seccion.GERENCIA
        listOf(binding.navResumenOperativo, binding.navFinanzas, binding.navGerencia).forEach { pestaña ->
            pestaña.setTypeface(null, if (pestaña.isSelected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        listOf(binding.navPlanta, binding.navLogistica, binding.navOperaciones).forEach { pestaña ->
            pestaña.setBackgroundColor(ContextCompat.getColor(this,
                if (pestaña.isSelected) R.color.tejisur_primary else R.color.tejisur_surface))
            pestaña.setTextColor(ContextCompat.getColor(this,
                if (pestaña.isSelected) R.color.white else R.color.tejisur_primary))
        }
    }

    private fun crearFragment(seccion: Seccion): Fragment = when (seccion) {
        Seccion.LOGIN -> LoginFragment()
        Seccion.CONSUMO -> RegistroConsumo()
        Seccion.MERMA -> RegistroMermaFragment()
        Seccion.CONSULTA -> ConsultaMermasFragment()
        Seccion.INSPECCION -> RegistroInspeccionFragment()
        Seccion.DEFECTOS -> ConsultaDefectosFragment()
        Seccion.LOGISTICA -> LogisticaFragment()
        Seccion.OPERACIONES -> ResumenOperativoFragment()
        Seccion.FINANZAS -> FinanzasFragment()
        Seccion.GERENCIA -> GerenciaFragment()
    }

    /** Resalta la pestaña activa con el color primario de TEJISUR. */
    private fun marcarNavegacion() {
        if (seccionActual == Seccion.LOGIN) return
        val pestanas: Map<Seccion, TextView> = mapOf(
            Seccion.CONSUMO to binding.navConsumo,
            Seccion.MERMA to binding.navMerma,
            Seccion.CONSULTA to binding.navConsulta,
            Seccion.INSPECCION to binding.navInspeccion,
            Seccion.DEFECTOS to binding.navDefectos
        )
        pestanas.forEach { (seccion, vista) ->
            vista.isVisible = seccion in rolActual?.secciones.orEmpty()
            val activa = seccion == seccionActual
            val color = ContextCompat.getColor(
                this, if (activa) R.color.tejisur_primary else R.color.tejisur_text_secondary
            )
            vista.isSelected = activa
            vista.setTextColor(color)
            TextViewCompat.setCompoundDrawableTintList(vista, ColorStateList.valueOf(color))
        }
    }

    /** HU16 - Muestra lote, OT, % de merma y umbral superado. */
    private fun mostrarAlertaMerma(alerta: AlertaMerma) {
        AlertDialog.Builder(this)
            .setTitle(R.string.alerta_titulo)
            .setMessage(
                getString(
                    R.string.alerta_mensaje,
                    alerta.lote,
                    alerta.ordenTrabajo,
                    alerta.porcentajeMerma,
                    alerta.umbral
                )
            )
            .setPositiveButton(R.string.alerta_btn_ver_consulta) { _, _ ->
                mostrarSeccion(Seccion.CONSULTA)
            }
            .setNegativeButton(R.string.alerta_btn_entendido, null)
            .show()
    }

    private fun mostrarNuevasAlertasCalidad(alertas: List<AlertaReincidencia>) {
        AlertDialog.Builder(this)
            .setTitle(R.string.reincidencia_detectada)
            .setMessage(alertas.joinToString("\n\n", transform = ::describirAlertaCalidad))
            .setPositiveButton(R.string.reincidencia_ver_alertas) { _, _ -> mostrarAlertasCalidad() }
            .setNegativeButton(android.R.string.ok, null)
            .show()
    }

    fun mostrarAlertasCalidad() {
        if (Seccion.DEFECTOS !in rolActual?.secciones.orEmpty()) return
        val alertas = calidadViewModel.alertasReincidencia.value.orEmpty()
        val regla = getString(R.string.reincidencia_regla, calidadViewModel.umbralReincidencia)
        val historial = if (alertas.isEmpty()) getString(R.string.reincidencia_sin_alertas)
        else alertas.joinToString("\n\n", transform = ::describirAlertaCalidad)
        AlertDialog.Builder(this)
            .setTitle(R.string.reincidencia_titulo)
            .setMessage("$regla\n\n$historial")
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun describirAlertaCalidad(alerta: AlertaReincidencia): String =
        getString(
            R.string.reincidencia_resumen,
            getString(alerta.tipoDefecto.etiquetaRes),
            alerta.ordenTrabajo,
            alerta.lote,
            alerta.repeticiones,
            alerta.umbral
        )

    /** targetSdk 35 dibuja de borde a borde: evita que la barra quede bajo la del sistema. */
    private fun aplicarMargenesDeSistema() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { vista, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            vista.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SECCION, seccionActual.name)
    }

    private companion object {
        const val KEY_SECCION = "seccion_actual"
    }
}
