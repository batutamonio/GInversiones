package io.github.batutamonio.ginversiones.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.Fila
import org.fossify.commons.extensions.beGone

/** Pestaña Renta: ganancias y pérdidas, rendimientos y planes por ejercicio. Se completa en la siguiente versión. */
class RentaFragment(context: Context, attributeSet: AttributeSet) : ListaFragment(context, attributeSet) {

    override fun pintar() {
        lista.listaFab.beGone()
        filtros(emptyList(), 0) {}
        pie("")
        vacia(context.getString(R.string.renta_proximamente), "") {}
    }

    override fun abrir(fila: Fila) {}
}
