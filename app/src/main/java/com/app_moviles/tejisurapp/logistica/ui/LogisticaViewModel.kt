package com.app_moviles.tejisurapp.logistica.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.app_moviles.tejisurapp.logistica.data.AlmacenLogistica
import com.app_moviles.tejisurapp.logistica.model.CambioLogistica
import com.app_moviles.tejisurapp.logistica.model.ErrorLogistica
import com.app_moviles.tejisurapp.logistica.model.EstadoLogistica
import com.app_moviles.tejisurapp.logistica.model.GestionPaquetes
import com.app_moviles.tejisurapp.logistica.model.GestionValidacion
import com.app_moviles.tejisurapp.logistica.model.GestionConformidad
import com.app_moviles.tejisurapp.logistica.model.PerfilLogistica
import com.google.firebase.auth.FirebaseAuth
import java.time.LocalDateTime

enum class PantallaLogistica { PAQUETES, PEDIDO, VALIDACION, CONFORMIDAD, DEVOLUCION }

class LogisticaViewModel(application: Application) : AndroidViewModel(application) {
    private val usuario = FirebaseAuth.getInstance().currentUser
    private val almacen = AlmacenLogistica(application, usuario?.uid ?: "local")
    private val carga = runCatching { almacen.cargar() }
    private val _estado = MutableLiveData(carga.getOrNull())
    val estado: LiveData<EstadoLogistica?> = _estado
    val errorCarga: Boolean get() = carga.isFailure
    val perfil: PerfilLogistica
        get() {
            val datos = getApplication<Application>().getSharedPreferences("perfil_${usuario?.uid}", 0)
            return PerfilLogistica(datos.getString("nombre", null)?.takeIf { it.isNotBlank() }
                ?: usuario?.email ?: "Usuario local", datos.getString("rol", "Usuario") ?: "Usuario")
        }

    var pantalla = PantallaLogistica.PAQUETES
        private set
    var ordenCompra: String? = null
        private set
    var ordenTrabajo: String? = null
        private set
    var seleccion: Set<String> = emptySet()
        private set

    fun navegar(destino: PantallaLogistica) {
        pantalla = destino
        notificar()
    }

    fun abrirDevolucion(despachoId: String) {
        val despacho = _estado.value?.despachos?.find { it.id == despachoId } ?: return
        ordenCompra = despacho.ordenCompra
        navegar(PantallaLogistica.DEVOLUCION)
    }

    fun verPaquetesDevolucion() {
        val despacho = _estado.value?.despachos?.find { it.ordenCompra == ordenCompra } ?: return
        ordenTrabajo = despacho.ordenTrabajo
        seleccion = emptySet()
        navegar(PantallaLogistica.PAQUETES)
    }

    fun seleccionarOrden(orden: String?) {
        if (pantalla == PantallaLogistica.PAQUETES) {
            if (ordenTrabajo == orden) return
            ordenTrabajo = orden
            seleccion = emptySet()
        } else {
            if (ordenCompra == orden) return
            ordenCompra = orden
        }
        notificar()
    }

    fun seleccionarPaquete(id: String, seleccionado: Boolean) {
        val paquete = _estado.value?.paquetes?.find { it.id == id } ?: return
        if (paquete.ordenTrabajo != ordenTrabajo || !paquete.terminado || paquete.listo) return
        seleccion = if (seleccionado) seleccion + id else seleccion - id
        notificar()
    }

    fun confirmarPaquetes(): CambioLogistica {
        val actual = _estado.value ?: return CambioLogistica(error = ErrorLogistica.GUARDADO_FALLIDO)
        val cambio = GestionPaquetes.confirmar(actual, ordenTrabajo.orEmpty(), seleccion, perfil, LocalDateTime.now())
        val resultado = guardar(cambio)
        if (resultado.error == null) {
            seleccion = emptySet()
            notificar()
        }
        return resultado
    }

    private fun guardar(cambio: CambioLogistica): CambioLogistica {
        val nuevo = cambio.estado ?: return cambio
        if (runCatching { almacen.guardar(nuevo) }.isFailure) {
            return CambioLogistica(error = ErrorLogistica.GUARDADO_FALLIDO)
        }
        _estado.value = nuevo
        return cambio
    }

    fun validarDespacho(): CambioLogistica {
        val actual = _estado.value ?: return CambioLogistica(error = ErrorLogistica.GUARDADO_FALLIDO)
        val despacho = actual.despachos.find { it.ordenCompra == ordenCompra }
            ?: return CambioLogistica(error = ErrorLogistica.NO_ENCONTRADO)
        return guardar(GestionValidacion.validar(actual, despacho.id, perfil, LocalDateTime.now()))
    }

    fun emitirConformidad(despachoId: String): CambioLogistica {
        val actual = _estado.value ?: return CambioLogistica(error = ErrorLogistica.GUARDADO_FALLIDO)
        return guardar(GestionConformidad.emitir(actual, despachoId, perfil, LocalDateTime.now()))
    }

    private fun notificar() {
        _estado.value = _estado.value
    }
}
