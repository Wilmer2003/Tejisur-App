package com.app_moviles.tejisurapp.visibilidad.data

import android.content.Context
import com.app_moviles.tejisurapp.produccion.model.UnidadMedida
import com.app_moviles.tejisurapp.visibilidad.model.ClaveMerma
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Costos de referencia ingresados por el usuario; no simula una integración ERP. */
class AlmacenCostos(context: Context, usuario: String) {
    private val preferencias = context.getSharedPreferences("costos_operativos_$usuario", Context.MODE_PRIVATE)

    fun cargar(): Map<ClaveMerma, BigDecimal> {
        val filas = JSONArray(preferencias.getString("costos", "[]"))
        return (0 until filas.length()).associate { index ->
            val fila = filas.getJSONObject(index)
            ClaveMerma(fila.getString("orden"), fila.getString("lote"), UnidadMedida.valueOf(fila.getString("unidad"))) to
                BigDecimal(fila.getString("costo"))
        }
    }

    fun guardar(costos: Map<ClaveMerma, BigDecimal>) {
        val filas = JSONArray()
        costos.forEach { (clave, costo) ->
            filas.put(JSONObject().put("orden", clave.ordenTrabajo).put("lote", clave.lote)
                .put("unidad", clave.unidad.name).put("costo", costo.toPlainString()))
        }
        check(preferencias.edit().putString("costos", filas.toString()).commit())
    }
}
