package com.app_moviles.tejisurapp

import androidx.lifecycle.ViewModel
import com.app_moviles.tejisurapp.MainActivity.Seccion
import com.app_moviles.tejisurapp.logistica.model.PerfilLogistica

internal enum class RolTejisur(vararg destinos: Seccion) {
    OPERARIO(Seccion.CONSUMO, Seccion.MERMA, Seccion.CONSULTA),
    SUPERVISOR(Seccion.CONSULTA, Seccion.INSPECCION, Seccion.DEFECTOS),
    EMPAQUE(Seccion.LOGISTICA),
    LOGISTICA(Seccion.LOGISTICA),
    OPERACIONES(Seccion.OPERACIONES),
    FINANZAS(Seccion.FINANZAS),
    GERENCIA(Seccion.GERENCIA),
    DIRECTORA_OPERACIONES(Seccion.OPERACIONES, Seccion.FINANZAS),
    ADMIN(
        Seccion.CONSULTA, Seccion.CONSUMO, Seccion.MERMA, Seccion.INSPECCION,
        Seccion.DEFECTOS, Seccion.LOGISTICA, Seccion.OPERACIONES, Seccion.FINANZAS, Seccion.GERENCIA
    );

    val secciones = destinos.toList()
    val puedeValidar get() = this == LOGISTICA || this == ADMIN
    val puedeConfirmarPaquetes get() = puedeValidar || this == EMPAQUE

    companion object {
        fun desde(valor: String?): RolTejisur? = when (val codigo = valor?.trim()?.uppercase()) {
            "OPERARIA_LIDER" -> EMPAQUE
            "JEFA_LOGISTICA" -> LOGISTICA
            "GERENTE_GENERAL" -> GERENCIA
            else -> entries.find { it.name == codigo }
        }
    }
}

internal class SesionTejisur : ViewModel() {
    var perfil: PerfilLogistica? = null
    val rol get() = RolTejisur.desde(perfil?.rol)
}
