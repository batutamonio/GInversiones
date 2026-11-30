package io.github.batutamonio.ginversiones.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.Fila
import io.github.batutamonio.ginversiones.adapters.FilaAdapter
import io.github.batutamonio.ginversiones.databinding.FragmentListaBinding
import io.github.batutamonio.ginversiones.extensions.pildoras
import io.github.batutamonio.ginversiones.models.Datos
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf

/** Pestaña con pastillas de filtro arriba y una lista de filas agrupadas en secciones. */
abstract class ListaFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment(context, attributeSet) {
    protected val lista by lazy { FragmentListaBinding.bind(findViewById(R.id.contenido)) }
    protected var datos = Datos()
    protected var busqueda = ""

    /** Se pueden seleccionar filas con una pulsación larga para borrarlas. */
    protected open val seleccionable = false

    override fun mostrar(datos: Datos) {
        this.datos = datos
        pintar()
    }

    override fun buscar(texto: String) {
        busqueda = texto
        pintar()
    }

    protected abstract fun pintar()

    protected abstract fun abrir(fila: Fila)

    protected open fun borrar(ids: List<String>) {}

    /** Coincide con la búsqueda (sin distinguir mayúsculas). */
    protected fun coincide(vararg textos: String) = busqueda.isEmpty() || textos.any { it.contains(busqueda, ignoreCase = true) }

    /** Pastillas de filtro arriba. Sin [textos], se ocultan. */
    protected fun filtros(textos: List<String>, elegido: Int, alPulsar: (Int) -> Unit) {
        lista.listaFiltrosScroll.beVisibleIf(textos.isNotEmpty())
        if (textos.isNotEmpty()) actividad.pildoras(lista.listaFiltros, textos, elegido, alPulsar = alPulsar)
    }

    /** Botón + abajo a la derecha. */
    protected fun boton(descripcion: Int, accion: () -> Unit) {
        lista.listaFab.beVisible()
        lista.listaFab.contentDescription = context.getString(descripcion)
        lista.listaFab.setOnClickListener { accion() }
    }

    /** Una línea pequeña sobre la lista (totales, avisos). Vacía = oculta. */
    protected fun pie(texto: String) {
        lista.listaPie.text = texto
        lista.listaPie.beVisibleIf(texto.isNotEmpty())
    }

    /** Pinta las filas, o el mensaje [vacio] con su acción si no hay ninguna. */
    protected fun mostrarFilas(filas: List<Fila>, vacio: String, boton: String = "", accion: () -> Unit = {}) {
        if (filas.none { !it.seccion }) {
            if (busqueda.isNotEmpty()) {
                vacia(context.getString(org.fossify.commons.R.string.no_items_found), "") {}
            } else {
                vacia(vacio, boton, accion)
            }
            return
        }
        lista.listaVacia.beGone()
        lista.listaVacia2.beGone()
        lista.listaFastscroller.beVisible()
        val adapter = lista.listaLista.adapter as? FilaAdapter
        if (adapter == null) {
            lista.listaLista.adapter = FilaAdapter(actividad, lista.listaLista, filas, seleccionable, { abrir(it as Fila) }) { borrar(it) }
            (lista.listaLista.adapter as FilaAdapter).textoResaltado = busqueda
        } else {
            adapter.actualizar(filas, busqueda)
        }
    }

    /** Mensaje de lista vacía con un enlace de acción (sin enlace si [boton] está vacío). */
    protected fun vacia(mensaje: String, boton: String, accion: () -> Unit) {
        lista.listaFastscroller.beGone()
        lista.listaVacia.text = mensaje
        lista.listaVacia.beVisible()
        lista.listaVacia2.text = boton
        lista.listaVacia2.beVisibleIf(boton.isNotEmpty())
        lista.listaVacia2.setOnClickListener { accion() }
    }

    /** Fila de título de sección. */
    protected fun seccion(texto: String) = Fila(id = "seccion_$texto", titulo = texto, seccion = true)

    override fun setupColors(textColor: Int, primaryColor: Int) {
        lista.listaVacia.setTextColor(textColor)
        lista.listaVacia2.setTextColor(primaryColor)
        lista.listaPie.setTextColor(textColor)
        lista.listaFastscroller.updateColors(primaryColor)
        (lista.listaLista.adapter as? FilaAdapter)?.actualizarColores(textColor)
        if (datos.inversiones.isNotEmpty() || datos.operaciones.isNotEmpty()) pintar()
    }

    override fun finishActMode() {
        (lista.listaLista.adapter as? FilaAdapter)?.finishActMode()
    }
}
