package com.app_moviles.tejisurapp.logistica.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.app_moviles.tejisurapp.logistica.model.DatosDemoLogistica
import com.app_moviles.tejisurapp.logistica.model.EstadoLogistica

class LogisticaViewModel : ViewModel() {
    private val _estado = MutableLiveData(DatosDemoLogistica.inicial())
    val estado: LiveData<EstadoLogistica> = _estado

    var ordenCompra: String? = null
        private set

    fun seleccionarOrden(orden: String?) {
        if (ordenCompra == orden) return
        ordenCompra = orden
        _estado.value = _estado.value
    }
}
