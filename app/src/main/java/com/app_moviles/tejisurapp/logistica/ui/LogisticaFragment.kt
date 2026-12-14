package com.app_moviles.tejisurapp.logistica.ui

import android.os.Bundle
import android.content.res.ColorStateList
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.app_moviles.tejisurapp.MainActivity
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.databinding.FragmentLogisticaBinding
import com.app_moviles.tejisurapp.databinding.ItemPaqueteLogisticaBinding
import com.app_moviles.tejisurapp.databinding.ItemProductoDespachoBinding
import com.app_moviles.tejisurapp.logistica.model.AnalisisDespacho
import com.app_moviles.tejisurapp.logistica.model.CambioLogistica
import com.app_moviles.tejisurapp.logistica.model.Despacho
import com.app_moviles.tejisurapp.logistica.model.ErrorLogistica
import com.app_moviles.tejisurapp.logistica.model.EstadoLogistica
import com.app_moviles.tejisurapp.logistica.model.GestionConformidad
import com.google.android.material.button.MaterialButton
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class LogisticaFragment : Fragment(R.layout.fragment_logistica) {
    private val viewModel: LogisticaViewModel by activityViewModels()
    private val perfil get() = (requireActivity() as MainActivity).perfilActual

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (perfil == null) return
        val binding = FragmentLogisticaBinding.bind(view)
        val puedeValidar = (requireActivity() as MainActivity).rolActual?.puedeValidar == true
        binding.navPedido.isVisible = puedeValidar
        binding.navConformidad.isVisible = puedeValidar
        binding.navPedido.setOnClickListener { viewModel.navegar(PantallaLogistica.PEDIDO) }
        binding.navPaquetes.setOnClickListener { viewModel.navegar(PantallaLogistica.PAQUETES) }
        binding.navConformidad.setOnClickListener { viewModel.navegar(PantallaLogistica.CONFORMIDAD) }
        binding.btnAvisosLogistica.setOnClickListener { mostrarAvisos() }
        binding.btnDevolucionLogistica.setOnClickListener { viewModel.navegar(PantallaLogistica.DEVOLUCION) }
        binding.btnVolverLogistica.setOnClickListener { viewModel.navegar(PantallaLogistica.PEDIDO) }
        binding.btnAccionLogistica.setOnClickListener {
            when (viewModel.pantalla) {
                PantallaLogistica.PAQUETES -> confirmarPaquetes()
                PantallaLogistica.PEDIDO -> viewModel.navegar(PantallaLogistica.VALIDACION)
                PantallaLogistica.VALIDACION -> {
                    val estado = viewModel.estado.value
                    val despacho = estado?.despachos?.find { it.ordenCompra == viewModel.ordenCompra }
                    if (estado != null && despacho != null && GestionConformidad.bloqueo(estado, despacho) == null) {
                        viewModel.navegar(PantallaLogistica.CONFORMIDAD)
                    } else {
                        val resultado = viewModel.validarDespacho(perfil)
                        if (resultado.error != null) mostrarError(resultado)
                    }
                }
                PantallaLogistica.CONFORMIDAD -> confirmarConformidad()
                PantallaLogistica.DEVOLUCION -> Unit
            }
        }
        var pantallaAnterior = if (savedInstanceState != null) viewModel.pantalla else null
        var ordenAnterior = if (savedInstanceState != null) ordenVisible() else null
        viewModel.estado.observe(viewLifecycleOwner) { estado ->
            renderizar(binding, estado)
            val ordenActual = ordenVisible()
            if (pantallaAnterior != viewModel.pantalla || ordenAnterior != ordenActual) {
                binding.scrollLogistica.post { binding.scrollLogistica.fullScroll(View.FOCUS_UP) }
            }
            pantallaAnterior = viewModel.pantalla
            ordenAnterior = ordenActual
        }
    }

    private fun ordenVisible(): String? = if (viewModel.pantalla == PantallaLogistica.PAQUETES)
        viewModel.ordenTrabajo else viewModel.ordenCompra

    private fun renderizar(binding: FragmentLogisticaBinding, estado: EstadoLogistica?) = with(binding) {
        listaDetalleLogistica.removeAllViews()
        val esPaquetes = viewModel.pantalla == PantallaLogistica.PAQUETES
        val esValidacion = viewModel.pantalla == PantallaLogistica.VALIDACION
        val esConformidad = viewModel.pantalla == PantallaLogistica.CONFORMIDAD
        val esDevolucion = viewModel.pantalla == PantallaLogistica.DEVOLUCION
        tvTituloLogistica.setText(when {
            esPaquetes -> R.string.logistica_paquetes
            esDevolucion -> R.string.logistica_devolucion_titulo
            esValidacion -> R.string.logistica_validacion
            esConformidad -> R.string.logistica_conformidad
            else -> R.string.logistica_pedido
        })
        tvEtiquetaOrden.setText(if (esPaquetes) R.string.logistica_orden_trabajo else R.string.logistica_orden_compra)
        tvOrigenLogistica.text = getString(R.string.logistica_origen_perfil, perfil?.nombre.orEmpty(), perfil?.rol.orEmpty())
        val seleccionado = if (esPaquetes) viewModel.ordenTrabajo else viewModel.ordenCompra
        val opciones = if (esPaquetes) estado?.paquetes.orEmpty().map { it.ordenTrabajo }.distinct()
            else estado?.despachos.orEmpty().map { it.ordenCompra }
        configurarSelector(binding, opciones, seleccionado, esPaquetes)
        navPedido.isSelected = !esPaquetes && !esConformidad
        navPaquetes.isSelected = esPaquetes
        navConformidad.isSelected = esConformidad
        listOf(navPedido, navPaquetes, navConformidad).forEach {
            val tinte = color(if (it.isSelected) R.color.tejisur_primary else R.color.tejisur_text_secondary)
            it.setTextColor(tinte)
            TextViewCompat.setCompoundDrawableTintList(it, ColorStateList.valueOf(tinte))
        }
        btnAccionLogistica.isVisible = seleccionado != null && !esDevolucion
        btnAccionLogistica.isEnabled = estado != null && if (esPaquetes) viewModel.seleccion.isNotEmpty() else true
        btnAccionLogistica.text = when {
            esPaquetes -> getString(R.string.logistica_confirmar_cantidad, viewModel.seleccion.size)
            esValidacion -> getString(R.string.logistica_ejecutar_validacion)
            esConformidad -> getString(R.string.logistica_emitir_conformidad)
            else -> getString(R.string.logistica_validar_despacho)
        }
        btnVolverLogistica.isVisible = esValidacion
        btnVolverLogistica.setText(R.string.logistica_volver_pedido)
        btnVolverLogistica.setOnClickListener { viewModel.navegar(PantallaLogistica.PEDIDO) }
        btnAvisosLogistica.isVisible = esConformidad
        btnDevolucionLogistica.isVisible = false
        tvContextoLogistica.text = ""
        tvAyudaLogistica.text = ""
        tvEstadoLogistica.setText(if (esPaquetes) R.string.logistica_seleccionar_ot else R.string.logistica_seleccionar_oc)
        tvEstadoLogistica.setTextColor(color(R.color.tejisur_primary))
        if (estado == null) {
            tvEstadoLogistica.setText(R.string.logistica_error_carga)
            spinnerOrdenLogistica.isEnabled = false
        } else if (seleccionado != null) {
            if (esPaquetes) mostrarPaquetes(binding, estado)
            else estado.despachos.find { it.ordenCompra == seleccionado }?.let {
                mostrarPedido(binding, estado, it)
                if (esValidacion) mostrarValidacion(binding, estado, it)
                if (esConformidad) mostrarConformidad(binding, estado, it)
                btnDevolucionLogistica.isVisible = it.devolucionPendiente != null && !esDevolucion
                if (esDevolucion) mostrarDevolucion(binding, it)
            }
        }
        btnAccionLogistica.alpha = if (btnAccionLogistica.isEnabled) 1f else 0.5f
    }

    private fun configurarSelector(
        binding: FragmentLogisticaBinding, opciones: List<String>, seleccionado: String?, esPaquetes: Boolean
    ) {
        val etiquetas = listOf(getString(if (esPaquetes) R.string.logistica_seleccionar_ot else R.string.logistica_seleccionar_oc)) + opciones
        val spinner = binding.spinnerOrdenLogistica
        val actuales = spinner.adapter?.let { adaptador -> List(adaptador.count) { adaptador.getItem(it).toString() } }
        if (actuales != etiquetas) {
            spinner.onItemSelectedListener = null
            spinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, etiquetas)
            spinner.setSelection(opciones.indexOf(seleccionado) + 1)
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                override fun onItemSelected(parent: AdapterView<*>?, item: View?, position: Int, id: Long) {
                    viewModel.seleccionarOrden(opciones.getOrNull(position - 1))
                }
            }
        } else {
            val posicion = opciones.indexOf(seleccionado) + 1
            if (spinner.selectedItemPosition != posicion) spinner.setSelection(posicion)
        }
    }

    private fun mostrarPaquetes(binding: FragmentLogisticaBinding, estado: EstadoLogistica) {
        val paquetes = estado.paquetes.filter { it.ordenTrabajo == viewModel.ordenTrabajo }
        binding.tvContextoLogistica.text = viewModel.ordenTrabajo
        binding.tvEstadoLogistica.text = getString(R.string.logistica_paquetes_resumen, paquetes.count { it.listo }, paquetes.size)
        binding.tvAyudaLogistica.setText(R.string.logistica_paquetes_ayuda)
        val devueltos = estado.despachos.filter {
            it.ordenTrabajo == viewModel.ordenTrabajo && it.devolucionPendiente != null
        }
        if (devueltos.isNotEmpty()) {
            binding.tvAyudaLogistica.setText(R.string.logistica_paquetes_devolucion_ayuda)
            devueltos.forEach { despacho ->
                val aviso = MaterialButton(requireContext()).apply {
                    text = getString(R.string.logistica_devolucion_paquetes, despacho.id)
                    setOnClickListener { viewModel.abrirDevolucion(despacho.id) }
                }
                binding.listaDetalleLogistica.addView(aviso)
            }
        }
        paquetes.forEach { paquete ->
            val fila = ItemPaqueteLogisticaBinding.inflate(layoutInflater, binding.listaDetalleLogistica, false)
            fila.checkPaquete.text = getString(R.string.logistica_producto, paquete.id, paquete.producto)
            fila.checkPaquete.isChecked = paquete.id in viewModel.seleccion || paquete.listo
            fila.checkPaquete.isEnabled = paquete.terminado && !paquete.listo
            fila.checkPaquete.setOnCheckedChangeListener { _, marcado -> viewModel.seleccionarPaquete(paquete.id, marcado) }
            fila.tvDetallePaquete.text = getString(R.string.logistica_paquete_cantidades, paquete.terminadas, paquete.pendientes, paquete.reproceso)
            fila.tvEstadoPaquete.text = when {
                paquete.listo -> getString(R.string.logistica_paquete_confirmado,
                    fecha(checkNotNull(paquete.confirmacion).fechaHora), paquete.confirmacion.responsable.nombre)
                paquete.terminado -> getString(R.string.logistica_paquete_terminado)
                else -> getString(R.string.logistica_paquete_bloqueado, paquete.id)
            }
            fila.tvEstadoPaquete.setTextColor(color(if (paquete.terminado) R.color.merma_normal else R.color.tejisur_error))
            binding.listaDetalleLogistica.addView(fila.root)
        }
    }

    private fun mostrarPedido(binding: FragmentLogisticaBinding, estado: EstadoLogistica, despacho: Despacho) {
        binding.tvContextoLogistica.text = getString(R.string.logistica_contexto, despacho.id, despacho.ordenCompra, despacho.ordenTrabajo)
        val comparacion = AnalisisDespacho.comparar(despacho)
        binding.tvEstadoLogistica.setText(if (comparacion.all { it.diferencia == 0L })
            R.string.logistica_sin_diferencias else R.string.logistica_con_diferencias)
        binding.tvAyudaLogistica.setText(R.string.logistica_pedido_ayuda)
        when {
            despacho.conformidad != null -> binding.tvEstadoLogistica.setText(R.string.logistica_despacho_conforme)
            despacho.devolucionPendiente != null -> {
                binding.tvEstadoLogistica.setText(R.string.logistica_resultado_discrepancias)
                binding.tvEstadoLogistica.setTextColor(color(R.color.tejisur_error))
                binding.tvAyudaLogistica.setText(R.string.logistica_devolucion_ayuda)
            }
            despacho.validacion?.correcta == true && despacho.validacion.huella == AnalisisDespacho.huella(estado, despacho) ->
                binding.tvEstadoLogistica.setText(R.string.logistica_validado)
        }
        comparacion.forEach { diferencia ->
            val fila = ItemProductoDespachoBinding.inflate(layoutInflater, binding.listaDetalleLogistica, false)
            fila.tvProductoDespacho.text = getString(R.string.logistica_producto, diferencia.sku, diferencia.producto)
            fila.tvCantidadesDespacho.text = getString(R.string.logistica_cantidades, diferencia.esperadas, diferencia.preparadas)
            fila.tvDiferenciaDespacho.text = when {
                diferencia.esperadas == 0L && diferencia.preparadas > 0L -> getString(R.string.logistica_no_solicitado, diferencia.preparadas)
                diferencia.diferencia < 0 -> getString(R.string.logistica_faltante, -diferencia.diferencia)
                diferencia.diferencia > 0 -> getString(R.string.logistica_sobrante, diferencia.diferencia)
                else -> getString(R.string.logistica_coincide)
            }
            fila.tvDiferenciaDespacho.setTextColor(color(if (diferencia.diferencia == 0L) R.color.merma_normal else R.color.tejisur_error))
            binding.listaDetalleLogistica.addView(fila.root)
        }
    }

    private fun confirmarPaquetes() {
        val ids = viewModel.seleccion
        val resultado = viewModel.confirmarPaquetes(perfil)
        if (resultado.error != null) {
            mostrarError(resultado)
            return
        }
        val confirmacion = resultado.estado?.paquetes?.firstOrNull { it.id in ids }?.confirmacion ?: return
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.logistica_paquetes_exito)
            .setMessage(getString(R.string.logistica_confirmacion_detalle, ids.joinToString(), fecha(confirmacion.fechaHora),
                confirmacion.responsable.nombre, confirmacion.responsable.rol))
            .setPositiveButton(R.string.logistica_volver_paquetes, null)
            .show()
    }

    private fun mostrarValidacion(binding: FragmentLogisticaBinding, estado: EstadoLogistica, despacho: Despacho) {
        val pendientes = AnalisisDespacho.paquetesPendientes(estado, despacho)
        val validacion = despacho.validacion
        binding.btnAccionLogistica.isEnabled = pendientes.isEmpty() && despacho.conformidad == null
        binding.tvEstadoLogistica.text = when {
            despacho.conformidad != null -> getString(R.string.logistica_ya_conforme)
            pendientes.isNotEmpty() -> getString(R.string.logistica_error_paquetes) + "\n" + pendientes.joinToString()
            validacion == null -> getString(R.string.logistica_pendiente_validacion)
            validacion.huella != AnalisisDespacho.huella(estado, despacho) -> getString(R.string.logistica_error_desactualizada)
            validacion.correcta -> getString(R.string.logistica_validado)
            else -> getString(R.string.logistica_resultado_discrepancias)
        }
        binding.tvAyudaLogistica.text = validacion?.let {
            getString(R.string.logistica_validacion_detalle, it.id, fecha(it.fechaHora), it.responsable.nombre)
        } ?: getString(R.string.logistica_validacion_ayuda)
        if (despacho.devolucionPendiente != null) {
            binding.tvAyudaLogistica.text = getString(R.string.logistica_ayuda_con_bloques,
                binding.tvAyudaLogistica.text, getString(R.string.logistica_devolucion_ayuda))
        }
        if (validacion != null) binding.btnAccionLogistica.setText(R.string.logistica_revalidar)
        if (despacho.conformidad == null && GestionConformidad.bloqueo(estado, despacho) == null) {
            binding.btnAccionLogistica.setText(R.string.logistica_ir_conformidad)
        }
    }

    private fun mostrarDevolucion(binding: FragmentLogisticaBinding, despacho: Despacho) {
        binding.btnVolverLogistica.isVisible = true
        val devolucion = despacho.devolucionPendiente
        if (devolucion == null) {
            binding.tvEstadoLogistica.setText(R.string.logistica_devolucion_sin_pendientes)
            return
        }
        binding.tvEstadoLogistica.setText(R.string.logistica_resultado_discrepancias)
        binding.tvEstadoLogistica.setTextColor(color(R.color.tejisur_error))
        binding.tvAyudaLogistica.text = getString(R.string.logistica_devolucion_detalle,
            despacho.ordenTrabajo, fecha(devolucion.fechaHora), devolucion.responsable.nombre,
            devolucion.responsable.rol, devolucion.validacionId)
        binding.btnVolverLogistica.setText(R.string.logistica_ir_paquetes_orden)
        binding.btnVolverLogistica.setOnClickListener { viewModel.verPaquetesDevolucion() }
    }

    private fun mostrarConformidad(binding: FragmentLogisticaBinding, estado: EstadoLogistica, despacho: Despacho) {
        val conformidad = despacho.conformidad
        val bloqueo = GestionConformidad.bloqueo(estado, despacho)
        binding.btnAccionLogistica.isEnabled = conformidad == null && bloqueo == null
        binding.btnVolverLogistica.isVisible = true
        binding.btnVolverLogistica.setText(R.string.logistica_ir_validacion)
        binding.btnVolverLogistica.setOnClickListener { viewModel.navegar(PantallaLogistica.VALIDACION) }
        if (conformidad != null) {
            binding.tvEstadoLogistica.setText(R.string.logistica_despacho_conforme)
            binding.tvEstadoLogistica.setTextColor(color(R.color.merma_normal))
            binding.tvAyudaLogistica.text = getString(R.string.logistica_conformidad_detalle,
                fecha(conformidad.fechaHora), conformidad.responsable.nombre, conformidad.responsable.rol,
                conformidad.validacionId) + "\n\n" + getString(R.string.logistica_aviso_registrado)
            binding.btnVolverLogistica.setText(R.string.logistica_volver_pedido)
            binding.btnVolverLogistica.setOnClickListener { viewModel.navegar(PantallaLogistica.PEDIDO) }
        } else if (bloqueo != null) {
            binding.tvEstadoLogistica.setText(R.string.logistica_conformidad_bloqueada)
            binding.tvEstadoLogistica.setTextColor(color(R.color.tejisur_error))
            binding.tvAyudaLogistica.text = getString(recursoError(bloqueo))
        } else {
            binding.tvEstadoLogistica.setText(R.string.logistica_apto_conformidad)
            binding.tvAyudaLogistica.setText(R.string.logistica_conformidad_ayuda)
        }
    }

    private fun confirmarConformidad() {
        val despacho = viewModel.estado.value?.despachos?.find { it.ordenCompra == viewModel.ordenCompra } ?: return
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.logistica_confirmar_conformidad)
            .setMessage(getString(R.string.logistica_confirmar_conformidad_detalle, despacho.id, despacho.ordenCompra))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.logistica_emitir_conformidad) { _, _ ->
                val resultado = viewModel.emitirConformidad(despacho.id, perfil)
                if (resultado.error != null) mostrarError(resultado)
            }.show()
    }

    private fun mostrarAvisos() {
        val avisos = viewModel.estado.value?.avisos.orEmpty()
        val mensaje = if (avisos.isEmpty()) getString(R.string.logistica_sin_avisos)
        else avisos.joinToString("\n\n") {
            getString(R.string.logistica_aviso_detalle, it.despachoId, it.ordenCompra, fecha(it.fechaHora))
        }
        AlertDialog.Builder(requireContext()).setTitle(R.string.logistica_avisos)
            .setMessage(mensaje).setPositiveButton(android.R.string.ok, null).show()
    }

    private fun mostrarError(resultado: CambioLogistica) {
        AlertDialog.Builder(requireContext()).setTitle(R.string.modulo_logistica)
            .setMessage(getString(recursoError(resultado.error)) + resultado.detalle.takeIf { it.isNotEmpty() }?.joinToString(prefix = "\n").orEmpty())
            .setPositiveButton(android.R.string.ok, null).show()
    }

    private fun recursoError(error: ErrorLogistica?): Int = when (error) {
            ErrorLogistica.SIN_PERMISO -> R.string.sesion_sin_permiso
            ErrorLogistica.SIN_SELECCION -> R.string.logistica_error_seleccion
            ErrorLogistica.NO_ENCONTRADO -> R.string.logistica_error_no_encontrado
            ErrorLogistica.PAQUETES_PENDIENTES -> R.string.logistica_error_paquetes
            ErrorLogistica.SIN_VALIDACION -> R.string.logistica_error_sin_validacion
            ErrorLogistica.CON_DISCREPANCIAS -> R.string.logistica_error_discrepancias
            ErrorLogistica.VALIDACION_DESACTUALIZADA -> R.string.logistica_error_desactualizada
            ErrorLogistica.YA_CONFORME -> R.string.logistica_ya_conforme
            ErrorLogistica.PEDIDO_VACIO -> R.string.logistica_error_pedido_vacio
            else -> R.string.logistica_error_guardado
    }

    private fun fecha(valor: LocalDateTime): String = valor.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
    private fun color(recurso: Int): Int = ContextCompat.getColor(requireContext(), recurso)
}
