package com.app_moviles.tejisurapp.logistica.ui

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.databinding.FragmentLogisticaBinding
import com.app_moviles.tejisurapp.databinding.ItemProductoDespachoBinding
import com.app_moviles.tejisurapp.logistica.model.AnalisisDespacho

class LogisticaFragment : Fragment(R.layout.fragment_logistica) {
    private val viewModel: LogisticaViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentLogisticaBinding.bind(view)
        val ordenes = viewModel.estado.value.orEmptyDespachos()
        binding.spinnerOrdenLogistica.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item,
            listOf(getString(R.string.logistica_seleccionar_oc)) + ordenes
        )
        binding.spinnerOrdenLogistica.setSelection(ordenes.indexOf(viewModel.ordenCompra) + 1)
        binding.spinnerOrdenLogistica.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, item: View?, position: Int, id: Long) {
                viewModel.seleccionarOrden(ordenes.getOrNull(position - 1))
            }
        }
        binding.navPaquetes.isVisible = false
        binding.navConformidad.isVisible = false
        binding.btnAccionLogistica.isVisible = false
        binding.btnVolverLogistica.isVisible = false
        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            binding.listaDetalleLogistica.removeAllViews()
            val despacho = estado.despachos.find { it.ordenCompra == viewModel.ordenCompra }
            binding.tvContextoLogistica.text = despacho?.let {
                getString(R.string.logistica_contexto, it.id, it.ordenCompra, it.ordenTrabajo)
            }.orEmpty()
            binding.tvEstadoLogistica.text = getString(R.string.logistica_seleccionar_oc)
            binding.tvAyudaLogistica.text = ""
            if (despacho != null) {
                val comparacion = AnalisisDespacho.comparar(despacho)
                binding.tvEstadoLogistica.setText(
                    if (comparacion.all { it.diferencia == 0L }) R.string.logistica_sin_diferencias
                    else R.string.logistica_con_diferencias
                )
                binding.tvAyudaLogistica.setText(R.string.logistica_pedido_ayuda)
                comparacion.forEach { diferencia ->
                    val fila = ItemProductoDespachoBinding.inflate(layoutInflater, binding.listaDetalleLogistica, false)
                    fila.tvProductoDespacho.text = getString(R.string.logistica_producto, diferencia.sku, diferencia.producto)
                    fila.tvCantidadesDespacho.text = getString(R.string.logistica_cantidades, diferencia.esperadas, diferencia.preparadas)
                    val mensaje = when {
                        diferencia.esperadas == 0L && diferencia.preparadas > 0L -> getString(R.string.logistica_no_solicitado, diferencia.preparadas)
                        diferencia.diferencia < 0 -> getString(R.string.logistica_faltante, -diferencia.diferencia)
                        diferencia.diferencia > 0 -> getString(R.string.logistica_sobrante, diferencia.diferencia)
                        else -> getString(R.string.logistica_coincide)
                    }
                    fila.tvDiferenciaDespacho.text = mensaje
                    fila.tvDiferenciaDespacho.setTextColor(ContextCompat.getColor(requireContext(),
                        if (diferencia.diferencia == 0L) R.color.merma_normal else R.color.tejisur_error))
                    binding.listaDetalleLogistica.addView(fila.root)
                }
            }
        }
    }
}

private fun com.app_moviles.tejisurapp.logistica.model.EstadoLogistica?.orEmptyDespachos() =
    this?.despachos.orEmpty().map { it.ordenCompra }
