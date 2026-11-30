package io.github.batutamonio.ginversiones.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.Fila
import io.github.batutamonio.ginversiones.extensions.detalleOperacion
import io.github.batutamonio.ginversiones.extensions.importeEuros
import io.github.batutamonio.ginversiones.extensions.letraOperacion
import io.github.batutamonio.ginversiones.extensions.mesYAno
import io.github.batutamonio.ginversiones.extensions.nombreOperacion
import io.github.batutamonio.ginversiones.helpers.euros
import io.github.batutamonio.ginversiones.models.OP_APORTACION
import io.github.batutamonio.ginversiones.models.OP_COMPRA
import io.github.batutamonio.ginversiones.models.OP_DIVIDENDO
import io.github.batutamonio.ginversiones.models.OP_INTERES
import io.github.batutamonio.ginversiones.models.OP_REEMBOLSO
import io.github.batutamonio.ginversiones.models.OP_TRASPASO
import io.github.batutamonio.ginversiones.models.OP_VENTA
import io.github.batutamonio.ginversiones.models.Operacion

/** Pestaña Movimientos: todas las operaciones, por meses, con filtro por tipo. */
class MovimientosFragment(context: Context, attributeSet: AttributeSet) : ListaFragment(context, attributeSet) {
    override val seleccionable = true
    private var filtro = 0

    override fun pintar() {
        boton(R.string.nueva_operacion) { actividad.nuevaOperacion() }
        pie("")
        if (datos.operaciones.isEmpty()) {
            filtros(emptyList(), 0) {}
            if (datos.inversiones.isEmpty()) {
                mostrarFilas(emptyList(), context.getString(R.string.sin_movimientos_ni_inversiones), context.getString(R.string.anadir_inversion)) {
                    actividad.nuevaInversion()
                }
            } else {
                mostrarFilas(emptyList(), context.getString(R.string.sin_movimientos), context.getString(R.string.anadir_operacion)) {
                    actividad.nuevaOperacion()
                }
            }
            return
        }
        filtros(context.resources.getStringArray(R.array.filtros_movimientos).toList(), filtro) {
            filtro = it
            pintar()
        }
        val problemas = datos.cartera.problemas.map { it.operacion.uuid }.toSet()
        val lista = datos.operaciones
            .filter { pasaFiltro(it) }
            .filter { op ->
                val inv = datos.inversion(op.inversionUuid)
                coincide(inv?.nombre ?: "", context.nombreOperacion(op.tipo), op.notas, datos.inversion(op.destinoUuid)?.nombre ?: "")
            }
            .sortedWith(compareByDescending<Operacion> { it.fecha }.thenByDescending { it.orden })
        val filas = ArrayList<Fila>()
        var mes = ""
        lista.forEach { op ->
            val esteMes = op.fecha.take(7)
            if (esteMes != mes) {
                mes = esteMes
                filas.add(seccion(context.mesYAno(op.fecha)))
            }
            val inv = datos.inversion(op.inversionUuid)
            val importe = importeEuros(op)
            val cobro = op.tipo == OP_DIVIDENDO || op.tipo == OP_INTERES
            val mal = op.uuid in problemas
            filas.add(
                Fila(
                    id = op.uuid,
                    titulo = "${context.nombreOperacion(op.tipo)} · ${inv?.nombre ?: ""}",
                    subtitulo = if (mal) context.getString(R.string.vende_de_mas) + " · " + context.detalleOperacion(op, datos)
                    else context.detalleOperacion(op, datos),
                    derecha = importe?.let { (if (cobro) "+" else "") + it.euros() } ?: "",
                    avatarTexto = context.letraOperacion(op.tipo),
                    derechaVerde = cobro && !mal,
                    derechaMal = mal
                )
            )
        }
        mostrarFilas(filas, context.getString(R.string.sin_movimientos_filtro))
    }

    private fun pasaFiltro(op: Operacion) = when (filtro) {
        1 -> op.tipo == OP_COMPRA || op.tipo == OP_APORTACION
        2 -> op.tipo == OP_VENTA || op.tipo == OP_REEMBOLSO
        3 -> op.tipo == OP_DIVIDENDO || op.tipo == OP_INTERES
        4 -> op.tipo == OP_TRASPASO
        else -> true
    }

    override fun abrir(fila: Fila) = actividad.editarOperacion(fila.id)

    override fun borrar(ids: List<String>) = actividad.borrarOperaciones(ids)
}
