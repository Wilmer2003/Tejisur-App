package com.app_moviles.tejisurapp.visibilidad.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import com.app_moviles.tejisurapp.R

internal fun TextView.estilizarGestion(titulo: Boolean) {
    val densidad = resources.displayMetrics.density
    val margen = (12 * densidad).toInt()
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = (8 * densidad).toInt()
    }
    setPadding(margen, margen, margen, margen)
    setLineSpacing(3 * densidad, 1f)
    background = GradientDrawable().apply {
        cornerRadius = 12 * densidad
        setColor(if (titulo) ContextCompat.getColor(context, R.color.tejisur_primary) else Color.WHITE)
        if (!titulo) setStroke((1 * densidad).toInt().coerceAtLeast(1), ContextCompat.getColor(context, R.color.tejisur_outline))
    }
    if (titulo) setTextColor(Color.WHITE)
    ViewCompat.setAccessibilityHeading(this, titulo)
}
