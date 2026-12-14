package com.app_moviles.tejisurapp.logistica.data

import android.content.Context
import com.app_moviles.tejisurapp.logistica.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDateTime

/** Guarda estados, auditoría y avisos de forma conjunta. La app usa un almacén compartido en el dispositivo. */
class AlmacenLogistica(contexto: Context, usuarioId: String) {
    companion object {
        const val DESPACHOS_DEL_DISPOSITIVO = "equipo"
    }

    private val preferencias = contexto.getSharedPreferences("logistica_$usuarioId", Context.MODE_PRIVATE)

    fun cargar(): EstadoLogistica {
        val texto = preferencias.getString("estado", null) ?: return DatosDemoLogistica.inicial()
        val json = JSONObject(texto)
        val version = json.getInt("version")
        require(version in 1..2) { "Versión de logística no reconocida" }
        val paquetes = json.getJSONArray("paquetes").objetos().map { p ->
            Paquete(p.getString("id"), p.getString("ot"), p.getString("sku"), p.getString("producto"),
                p.getInt("terminadas"), p.getInt("pendientes"), p.getInt("reproceso"),
                p.optJSONObject("confirmacion")?.let { ConfirmacionEmpaque(it.fecha(), it.getJSONObject("perfil").perfil()) })
        }
        val despachos = json.getJSONArray("despachos").objetos().map { d ->
            val validacion = d.optJSONObject("validacion")?.let { v ->
                ValidacionDespacho(v.getString("id"), v.fecha(), v.getJSONObject("perfil").perfil(), v.getString("huella"),
                    v.getJSONArray("diferencias").objetos().map {
                        DiferenciaProducto(it.getString("sku"), it.getString("producto"), it.getLong("esperadas"), it.getLong("preparadas"))
                    })
            }
            val conformidad = d.optJSONObject("conformidad")?.let {
                ConformidadDespacho(it.getString("id"), it.fecha(), it.getJSONObject("perfil").perfil(), it.getString("validacionId"))
            }
            val devoluciones = d.optJSONArray("devoluciones")?.objetos()?.map { devolucion ->
                DevolucionPreparacion(devolucion.fecha(), devolucion.getJSONObject("perfil").perfil(),
                    devolucion.getString("validacionId"), devolucion.getJSONArray("diferencias").diferencias(),
                    devolucion.getBoolean("resuelta"))
            } ?: if (validacion != null && !validacion.correcta && conformidad == null) {
                // Los datos del Sprint anterior se conservan y adquieren su devolución pendiente.
                listOf(DevolucionPreparacion(validacion.fechaHora, validacion.responsable, validacion.id,
                    validacion.diferencias.filter { it.diferencia != 0L }))
            } else emptyList()
            Despacho(d.getString("id"), d.getString("oc"), d.getString("ot"),
                d.getJSONArray("esperadas").lineas(), d.getJSONArray("preparadas").lineas(),
                d.getJSONArray("paquetes").let { ids -> List(ids.length()) { ids.getString(it) } }, validacion, conformidad, devoluciones)
        }
        val avisos = json.getJSONArray("avisos").objetos().map {
            AvisoFinanzas(it.getString("id"), it.getString("despachoId"), it.getString("oc"), it.getString("conformidadId"), it.fecha())
        }
        return EstadoLogistica(paquetes, despachos, avisos)
    }

    fun guardar(estado: EstadoLogistica) {
        val paquetes = estado.paquetes.map { p ->
            JSONObject().put("id", p.id).put("ot", p.ordenTrabajo).put("sku", p.sku).put("producto", p.producto)
                .put("terminadas", p.terminadas).put("pendientes", p.pendientes).put("reproceso", p.reproceso)
                .put("confirmacion", p.confirmacion?.let { auditoria(it.fechaHora, it.responsable) })
        }
        val despachos = estado.despachos.map { d ->
            JSONObject().put("id", d.id).put("oc", d.ordenCompra).put("ot", d.ordenTrabajo)
                .put("esperadas", JSONArray(d.esperadas.map(::lineaJson)))
                .put("preparadas", JSONArray(d.preparadas.map(::lineaJson))).put("paquetes", JSONArray(d.paquetes))
                .put("validacion", d.validacion?.let { v ->
                    auditoria(v.fechaHora, v.responsable).put("id", v.id).put("huella", v.huella)
                        .put("diferencias", JSONArray(v.diferencias.map {
                            JSONObject().put("sku", it.sku).put("producto", it.producto)
                                .put("esperadas", it.esperadas).put("preparadas", it.preparadas)
                        }))
                }).put("conformidad", d.conformidad?.let {
                    auditoria(it.fechaHora, it.responsable).put("id", it.id).put("validacionId", it.validacionId)
                }).put("devoluciones", JSONArray(d.devoluciones.map { devolucion ->
                    auditoria(devolucion.fechaHora, devolucion.responsable)
                        .put("validacionId", devolucion.validacionId).put("resuelta", devolucion.resuelta)
                        .put("diferencias", JSONArray(devolucion.diferencias.map(::diferenciaJson)))
                }))
        }
        val avisos = estado.avisos.map {
            JSONObject().put("id", it.id).put("despachoId", it.despachoId).put("oc", it.ordenCompra)
                .put("conformidadId", it.conformidadId).put("fechaHora", it.fechaHora.toString())
        }
        val documento = JSONObject().put("version", 2).put("paquetes", JSONArray(paquetes))
            .put("despachos", JSONArray(despachos)).put("avisos", JSONArray(avisos))
        if (!preferencias.edit().putString("estado", documento.toString()).commit()) {
            throw IOException("No se pudo guardar el estado de logística")
        }
    }

    private fun JSONArray.objetos() = List(length()) { getJSONObject(it) }
    private fun JSONObject.fecha() = LocalDateTime.parse(getString("fechaHora"))
    private fun JSONObject.perfil() = PerfilLogistica(getString("nombre"), getString("rol"))
    private fun JSONArray.lineas() = objetos().map { LineaPedido(it.getString("sku"), it.getString("producto"), it.getInt("cantidad")) }
    private fun JSONArray.diferencias() = objetos().map {
        DiferenciaProducto(it.getString("sku"), it.getString("producto"), it.getLong("esperadas"), it.getLong("preparadas"))
    }
    private fun diferenciaJson(diferencia: DiferenciaProducto) = JSONObject()
        .put("sku", diferencia.sku).put("producto", diferencia.producto)
        .put("esperadas", diferencia.esperadas).put("preparadas", diferencia.preparadas)
    private fun lineaJson(linea: LineaPedido) = JSONObject().put("sku", linea.sku).put("producto", linea.producto).put("cantidad", linea.cantidad)
    private fun auditoria(fecha: LocalDateTime, perfil: PerfilLogistica) = JSONObject()
        .put("fechaHora", fecha.toString())
        .put("perfil", JSONObject().put("nombre", perfil.nombre).put("rol", perfil.rol))
}
