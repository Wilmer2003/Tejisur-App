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
import com.app_moviles.tejisurapp.logistica.ui.LogisticaViewModel
import com.app_moviles.tejisurapp.visibilidad.model.ConsultaFinanzas
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class FinanzasFragment : Fragment() {
    private val logistica: LogisticaViewModel by activityViewModels()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ScrollView(requireContext()).apply { addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val margen = (20 * resources.displayMetrics.density).toInt()
            setPadding(margen, margen, margen, margen)
        }) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val contenido = (view as ScrollView).getChildAt(0) as LinearLayout
        logistica.estado.observe(viewLifecycleOwner) { estado ->
            contenido.removeAllViews()
            fun texto(valor: String, titulo: Boolean = false) {
                contenido.addView(TextView(requireContext()).apply {
                    text = valor; textSize = if (titulo) 20f else 16f
                    setTextColor(ContextCompat.getColor(context, R.color.tejisur_primary))
                    if (titulo) setTypeface(null, android.graphics.Typeface.BOLD)
                    val espacio = (10 * resources.displayMetrics.density).toInt()
                    setPadding(0, espacio, 0, espacio)
                    estilizarGestion(titulo)
                })
            }
            texto(getString(R.string.finanzas_titulo), true)
            texto(getString(R.string.finanzas_ayuda))
            if (estado == null) texto(getString(R.string.operativo_error_logistica))
            else {
                val aptos = ConsultaFinanzas.aptos(estado.despachos)
                texto(getString(R.string.finanzas_total, aptos.size))
                if (aptos.isEmpty()) texto(getString(R.string.finanzas_vacio))
                aptos.forEach { despacho -> texto(getString(R.string.finanzas_fila, despacho.id, despacho.ordenCompra, despacho.ordenTrabajo,
                    despacho.fechaConformidad.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)))) }
            }
        }
    }
}
