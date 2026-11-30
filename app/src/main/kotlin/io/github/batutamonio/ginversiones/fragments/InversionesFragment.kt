package io.github.batutamonio.ginversiones.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.Fila
import io.github.batutamonio.ginversiones.extensions.config
import io.github.batutamonio.ginversiones.extensions.grupoDe
import io.github.batutamonio.ginversiones.extensions.iniciales
import io.github.batutamonio.ginversiones.extensions.lineaValor
import io.github.batutamonio.ginversiones.extensions.nombreTipo
import io.github.batutamonio.ginversiones.extensions.textoCantidad
import io.github.batutamonio.ginversiones.helpers.GRUPO_ENTIDAD
import io.github.batutamonio.ginversiones.helpers.euros
import java.math.BigDecimal

/** Pestaña Inversiones: todas, agrupadas por tipo, entidad o moneda, con el total de cada grupo. */
class InversionesFragment(context: Context, attributeSet: AttributeSet) : ListaFragment(context, attributeSet) {

    override fun pintar() {
        boton(R.string.nueva_inversion) { actividad.nuevaInversion() }
        pie("")
        if (datos.inversiones.isEmpty()) {
            filtros(emptyList(), 0) {}
            mostrarFilas(emptyList(), context.getString(R.string.sin_inversiones), context.getString(R.string.anadir_inversion)) {
                actividad.nuevaInversion()
            }
            return
        }
        val grupo = context.config.grupoInversiones
        filtros(context.resources.getStringArray(R.array.agrupar).toList(), grupo) {
            context.config.grupoInversiones = it
            pintar()
        }
        val cartera = datos.cartera
        val visibles = datos.inversiones.filter { inv ->
            coincide(inv.nombre, inv.isin, inv.ticker, datos.nombreEntidad(inv.entidadUuid), context.nombreTipo(inv.tipo))
        }
        val abiertas = visibles.filter { cartera.posicion(it.uuid)?.cerrada == false }
        val cerradas = visibles - abiertas.toSet()
        val problemas = cartera.problemas.map { it.operacion.inversionUuid }.toSet()
        val filas = ArrayList<Fila>()
        abiertas.groupBy { context.grupoDe(it, datos, grupo) }.toSortedMap(compareBy<Pair<String, String>> { it.first }).forEach { (clave, lista) ->
            val total = lista.fold(BigDecimal.ZERO) { a, inv -> a.add(cartera.posicion(inv.uuid)?.valor ?: BigDecimal.ZERO) }
            filas.add(seccion("${clave.second} · ${total.euros()}"))
            lista.sortedByDescending { cartera.posicion(it.uuid)?.valor ?: BigDecimal.ZERO }.forEach { inv ->
                val pos = cartera.posicion(inv.uuid) ?: return@forEach
                val donde = if (grupo == GRUPO_ENTIDAD) context.nombreTipo(inv.tipo) else datos.nombreEntidad(inv.entidadUuid)
                val partes = listOf(donde, context.textoCantidad(inv, pos.cantidad)).filter { it.isNotEmpty() }.toMutableList()
                if (inv.uuid in problemas) partes.add(0, context.getString(R.string.revisar_operaciones))
                filas.add(
                    Fila(
                        id = inv.uuid,
                        titulo = inv.nombre,
                        subtitulo = partes.joinToString(" · "),
                        derecha = context.lineaValor(pos),
                        avatarTexto = iniciales(inv.nombre),
                        derechaMal = inv.uuid in problemas
                    )
                )
            }
        }
        if (cerradas.isNotEmpty()) {
            filas.add(seccion(context.getString(R.string.cerradas)))
            cerradas.forEach { inv ->
                filas.add(
                    Fila(
                        id = inv.uuid, titulo = inv.nombre,
                        subtitulo = listOf(context.nombreTipo(inv.tipo), datos.nombreEntidad(inv.entidadUuid)).filter { it.isNotEmpty() }.joinToString(" · "),
                        avatarTexto = iniciales(inv.nombre), atenuada = true
                    )
                )
            }
        }
        mostrarFilas(filas, context.getString(R.string.sin_inversiones), context.getString(R.string.anadir_inversion)) { actividad.nuevaInversion() }
    }

    override fun abrir(fila: Fila) = actividad.abrirInversion(fila.id)
}
