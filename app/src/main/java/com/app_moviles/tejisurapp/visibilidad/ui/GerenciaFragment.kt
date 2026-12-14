package com.app_moviles.tejisurapp.visibilidad.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.calidad.ui.CalidadViewModel
import com.app_moviles.tejisurapp.logistica.model.EstadoDespacho
import com.app_moviles.tejisurapp.logistica.ui.LogisticaViewModel
import com.app_moviles.tejisurapp.produccion.ui.ProduccionViewModel
import com.app_moviles.tejisurapp.visibilidad.model.ConsultaIndicadores
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class GerenciaFragment : Fragment() {
    private val produccion: ProduccionViewModel by activityViewModels()
    private val calidad: CalidadViewModel by activityViewModels()
    private val logistica: LogisticaViewModel by activityViewModels()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ScrollView(requireContext()).apply { addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val margen = (20 * resources.displayMetrics.density).toInt()
            setPadding(margen, margen, margen, margen)
        }) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val contenido = (view as ScrollView).getChildAt(0) as LinearLayout
        fun pintar() {
            val posicion = view.scrollY
            contenido.removeAllViews()
            fun texto(valor: String, titulo: Boolean = false) {
                contenido.addView(TextView(requireContext()).apply {
                    text = valor; textSize = if (titulo) 20f else 15f
                    setTextColor(ContextCompat.getColor(context, R.color.tejisur_primary))
                    if (titulo) setTypeface(null, android.graphics.Typeface.BOLD)
                    val espacio = (8 * resources.displayMetrics.density).toInt()
                    setPadding(0, espacio, 0, espacio)
                    estilizarGestion(titulo)
                })
            }
            val indicadores = ConsultaIndicadores.consultar(produccion.consumos.value.orEmpty(), produccion.mermas.value.orEmpty(),
                calidad.inspecciones.value.orEmpty(), logistica.estado.value?.despachos.orEmpty())
            val formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-PE")).apply { maximumFractionDigits = 4 }
            texto(getString(R.string.gerencia_titulo), true)
            texto(getString(R.string.gerencia_origen))
            texto(getString(R.string.gerencia_merma), true)
            texto(getString(R.string.gerencia_formula))
            if (indicadores.mermas.isEmpty()) texto(getString(R.string.gerencia_sin_datos))
            indicadores.mermas.forEach { indicador ->
                texto(getString(R.string.gerencia_fila_merma, indicador.clave.ordenTrabajo, indicador.clave.lote,
                    formato.format(indicador.merma), formato.format(indicador.consumo), indicador.clave.unidad.simbolo,
                    indicador.porcentaje?.let { formato.format(it) + " %" } ?: getString(R.string.gerencia_sin_consumo)))
            }
            texto(getString(R.string.gerencia_meta_merma))
            texto(getString(R.string.operativo_calidad), true)
            if (indicadores.inspecciones == 0) texto(getString(R.string.operativo_sin_calidad))
            else texto(getString(R.string.operativo_totales_calidad, indicadores.calidad.aprobadas, indicadores.calidad.rechazadas,
                indicadores.calidad.reproceso, indicadores.calidad.inspeccionadas))
            texto(getString(R.string.gerencia_meta_calidad))
            texto(getString(R.string.operativo_despachos), true)
            if (logistica.estado.value == null) texto(getString(R.string.operativo_error_logistica))
            else {
                texto(getString(R.string.gerencia_estados, indicadores.despachosPorEstado.getValue(EstadoDespacho.PENDIENTE_VALIDACION),
                    indicadores.despachosPorEstado.getValue(EstadoDespacho.VALIDADO), indicadores.despachosPorEstado.getValue(EstadoDespacho.CON_DISCREPANCIAS),
                    indicadores.despachosPorEstado.getValue(EstadoDespacho.CONFORME)))
                texto(getString(R.string.gerencia_fechas), true)
                indicadores.fechas.forEach { fechas -> texto(getString(R.string.gerencia_fila_fechas, fechas.despachoId, fechas.ordenCompra,
                    fecha(fechas.validacion), fecha(fechas.conformidad),
                    fechas.minutosValidacionConformidad?.toString() ?: getString(R.string.gerencia_sin_datos))) }
            }
            texto(getString(R.string.gerencia_meta_facturacion))
            texto(getString(R.string.gerencia_meta_penalidades))
            texto(getString(R.string.gerencia_plazo))
            view.post { view.scrollTo(0, posicion) }
        }
        produccion.consumos.observe(viewLifecycleOwner) { pintar() }
        produccion.mermas.observe(viewLifecycleOwner) { pintar() }
        calidad.inspecciones.observe(viewLifecycleOwner) { pintar() }
        logistica.estado.observe(viewLifecycleOwner) { pintar() }
    }
    private fun fecha(valor: LocalDateTime?): String = valor?.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
        ?: getString(R.string.gerencia_fecha_ausente)
}
