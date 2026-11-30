package io.github.batutamonio.ginversiones.fragments

import android.content.Context
import android.util.AttributeSet
import android.widget.RelativeLayout
import io.github.batutamonio.ginversiones.activities.MainActivity
import io.github.batutamonio.ginversiones.models.Datos

/** Pestaña de la pantalla principal. */
abstract class MyViewPagerFragment(context: Context, attributeSet: AttributeSet) : RelativeLayout(context, attributeSet) {
    val actividad get() = context as MainActivity

    abstract fun mostrar(datos: Datos)

    abstract fun setupColors(textColor: Int, primaryColor: Int)

    open fun buscar(texto: String) {}

    open fun finishActMode() {}
}
