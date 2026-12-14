package com.app_moviles.tejisurapp.visibilidad.ui

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.calidad.ui.CalidadViewModel
import com.app_moviles.tejisurapp.logistica.ui.LogisticaViewModel
import com.app_moviles.tejisurapp.produccion.ui.ProduccionViewModel
import com.app_moviles.tejisurapp.visibilidad.data.AlmacenCostos
import com.app_moviles.tejisurapp.visibilidad.model.ConsultaOperativa
import com.app_moviles.tejisurapp.visibilidad.model.MermaValorizada
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** Una sola interfaz para HU10; observa las mismas fuentes que los módulos originales. */
class ResumenOperativoFragment : Fragment() {
    private val produccion: ProduccionViewModel by activityViewModels()
    private val calidad: CalidadViewModel by activityViewModels()
    private val logistica: LogisticaViewModel by activityViewModels()
    private var orden: String? = null
    private var lote: String? = null

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        orden = state?.getString("orden")
        lote = state?.getString("lote")
        return ScrollView(requireContext()).apply {
            id = R.id.scrollResumenOperativo
            addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(espacio(20), espacio(16), espacio(20), espacio(24)) })
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val contenido = (view as ScrollView).getChildAt(0) as LinearLayout
        val almacen = AlmacenCostos(requireContext(), FirebaseAuth.getInstance().currentUser?.uid ?: "local")
        val carga = runCatching { almacen.cargar() }
        val costos = carga.getOrDefault(emptyMap()).toMutableMap()
        fun pintar() {
            val posicion = view.scrollY
            contenido.removeAllViews()
            fun texto(valor: String, titulo: Boolean = false) {
                contenido.addView(TextView(requireContext()).apply {
                    text = valor; textSize = if (titulo) 20f else 15f
                    setTextColor(ContextCompat.getColor(context, R.color.tejisur_primary))
                    if (titulo) setTypeface(null, android.graphics.Typeface.BOLD)
                    setPadding(0, espacio(8), 0, espacio(8))
                    estilizarGestion(titulo)
                })
            }
            fun selector(etiqueta: String, opciones: List<String>, actual: String?, cambiar: (String?) -> Unit) {
                texto(etiqueta)
                contenido.addView(Spinner(requireContext()).apply {
                    id = if (etiqueta == getString(R.string.operativo_orden)) R.id.selectorOrdenOperativa else R.id.selectorLoteOperativo
                    minimumHeight = espacio(48)
                    adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listOf(getString(R.string.operativo_todos)) + opciones)
                    setSelection(opciones.indexOf(actual) + 1)
                    onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                        override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                        override fun onItemSelected(parent: android.widget.AdapterView<*>?, child: View?, index: Int, id: Long) {
                            val nuevo = opciones.getOrNull(index - 1)
                            if (nuevo != actual) cambiar(nuevo)
                        }
                    }
                })
            }
            texto(getString(R.string.operativo_titulo), true)
            texto(getString(R.string.operativo_origen))
            if (carga.isFailure) texto(getString(R.string.operativo_error_costos))
            val mermas = produccion.mermas.value.orEmpty()
            val inspecciones = calidad.inspecciones.value.orEmpty()
            val despachos = logistica.estado.value?.despachos.orEmpty()
            val ordenes = (produccion.ordenesTrabajo + inspecciones.map { it.ordenTrabajo } + despachos.map { it.ordenTrabajo }).distinct().sorted()
            selector(getString(R.string.operativo_orden), ordenes, orden) { orden = it; lote = null; pintar() }
            val lotes = (produccion.consumos.value.orEmpty().map { it.ordenTrabajo to it.lote } + mermas.map { it.ordenTrabajo to it.lote } + inspecciones.map { it.ordenTrabajo to it.lote })
                .filter { orden == null || it.first == orden }.map { it.second }.distinct().sorted()
            selector(getString(R.string.operativo_lote), lotes, lote) { lote = it; pintar() }
            val resumen = ConsultaOperativa.consultar(mermas, inspecciones, despachos, costos, orden, lote)
            texto(getString(R.string.operativo_mermas), true)
            if (resumen.mermas.isEmpty()) texto(getString(R.string.operativo_sin_mermas))
            resumen.mermas.forEach { fila ->
                texto(getString(R.string.operativo_fila_merma, fila.clave.ordenTrabajo, fila.clave.lote,
                    numero(fila.cantidad), fila.clave.unidad.simbolo,
                    fila.costoUnitario?.let(::dinero) ?: getString(R.string.operativo_sin_costo),
                    fila.costo?.let(::dinero) ?: getString(R.string.operativo_sin_costo)))
                contenido.addView(MaterialButton(requireContext()).apply {
                    text = getString(R.string.operativo_registrar_costo)
                    isEnabled = carga.isSuccess
                    setOnClickListener { editarCosto(fila) { costo ->
                        val nuevo = costos + (fila.clave to costo)
                        if (runCatching { almacen.guardar(nuevo) }.isSuccess) { costos[fila.clave] = costo; pintar() }
                        else AlertDialog.Builder(requireContext()).setMessage(R.string.operativo_guardado_error).setPositiveButton(android.R.string.ok, null).show()
                    } }
                })
            }
            texto(getString(R.string.operativo_total_costo, dinero(resumen.costoConocido), resumen.sinCosto))
            texto(getString(R.string.operativo_calidad), true)
            if (resumen.inspecciones == 0) texto(getString(R.string.operativo_sin_calidad))
            else texto(getString(R.string.operativo_totales_calidad, resumen.calidad.aprobadas, resumen.calidad.rechazadas, resumen.calidad.reproceso, resumen.calidad.inspeccionadas))
            texto(getString(R.string.operativo_despachos), true)
            texto(getString(R.string.operativo_alcance_despachos))
            if (logistica.estado.value == null) texto(getString(R.string.operativo_error_logistica))
            else {
                texto(getString(R.string.operativo_totales_despachos, resumen.pendientes, resumen.conformes))
                resumen.despachos.forEach { despacho -> texto(getString(R.string.operativo_fila_despacho, despacho.id, despacho.ordenCompra,
                    getString(when (despacho.estado) {
                        com.app_moviles.tejisurapp.logistica.model.EstadoDespacho.CONFORME -> R.string.operativo_conforme
                        com.app_moviles.tejisurapp.logistica.model.EstadoDespacho.CON_DISCREPANCIAS -> R.string.operativo_discrepancias
                        com.app_moviles.tejisurapp.logistica.model.EstadoDespacho.VALIDADO -> R.string.operativo_validado
                        else -> R.string.operativo_pendiente
                    }))) }
            }
            view.post { view.scrollTo(0, posicion) }
        }
        produccion.consumos.observe(viewLifecycleOwner) { pintar() }
        produccion.mermas.observe(viewLifecycleOwner) { pintar() }
        calidad.inspecciones.observe(viewLifecycleOwner) { pintar() }
        logistica.estado.observe(viewLifecycleOwner) { pintar() }
    }

    private fun editarCosto(fila: MermaValorizada, guardar: (BigDecimal) -> Unit) {
        val entrada = EditText(requireContext()).apply {
            id = R.id.entradaCostoOperativo
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(fila.costoUnitario?.toPlainString().orEmpty())
            hint = getString(R.string.operativo_costo_hint, fila.clave.unidad.simbolo)
        }
        val dialogo = AlertDialog.Builder(requireContext()).setTitle(R.string.operativo_registrar_costo)
            .setMessage(getString(R.string.operativo_costo_ayuda, fila.clave.ordenTrabajo, fila.clave.lote, fila.clave.unidad.simbolo))
            .setView(entrada).setNegativeButton(android.R.string.cancel, null).setPositiveButton(R.string.operativo_guardar, null).create()
        dialogo.setOnShowListener { dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val costo = ConsultaOperativa.costoValido(entrada.text.toString())
            if (costo == null) entrada.error = getString(R.string.operativo_costo_error)
            else { guardar(costo); dialogo.dismiss() }
        } }
        dialogo.show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("orden", orden); outState.putString("lote", lote)
    }
    private fun espacio(dp: Int) = (dp * resources.displayMetrics.density).toInt()
    private fun numero(valor: BigDecimal): String = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-PE")).apply { maximumFractionDigits = 4 }.format(valor)
    private fun dinero(valor: BigDecimal) = "S/ " + NumberFormat.getNumberInstance(Locale.forLanguageTag("es-PE")).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }.format(valor)
}
