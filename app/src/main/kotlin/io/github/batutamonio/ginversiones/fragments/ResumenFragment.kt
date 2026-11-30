package io.github.batutamonio.ginversiones.fragments

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.databinding.FragmentResumenBinding
import io.github.batutamonio.ginversiones.extensions.ROJO_ERROR
import io.github.batutamonio.ginversiones.extensions.anadirBarra
import io.github.batutamonio.ginversiones.extensions.anadirCifra
import io.github.batutamonio.ginversiones.extensions.anadirDato
import io.github.batutamonio.ginversiones.extensions.anadirSeccion
import io.github.batutamonio.ginversiones.extensions.anadirTexto
import io.github.batutamonio.ginversiones.extensions.config
import io.github.batutamonio.ginversiones.extensions.grupoDe
import io.github.batutamonio.ginversiones.extensions.lineaGanancia
import io.github.batutamonio.ginversiones.extensions.pildoras
import io.github.batutamonio.ginversiones.helpers.entre
import io.github.batutamonio.ginversiones.helpers.euros
import io.github.batutamonio.ginversiones.helpers.peso
import io.github.batutamonio.ginversiones.helpers.positivo
import io.github.batutamonio.ginversiones.models.Datos
import io.github.batutamonio.ginversiones.models.Inversion
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import java.math.BigDecimal

/** Pestaña Resumen: valor total, lo aportado, la ganancia y el reparto por tipo, entidad o moneda. */
class ResumenFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment(context, attributeSet) {
    private val binding by lazy { FragmentResumenBinding.bind(this) }
    private var datos = Datos()
    private var textColor = 0
    private var primaryColor = 0

    override fun mostrar(datos: Datos) {
        this.datos = datos
        pintar()
    }

    override fun setupColors(textColor: Int, primaryColor: Int) {
        this.textColor = textColor
        this.primaryColor = primaryColor
        binding.resumenVacio.setTextColor(textColor)
        binding.resumenVacio2.setTextColor(primaryColor)
        pintar()
    }

    private fun pintar() {
        val a = actividad
        val holder = binding.resumenHolder
        holder.removeAllViews()
        val cartera = datos.cartera
        val abiertas = datos.inversiones.filter { cartera.posicion(it.uuid)?.cerrada == false }
        if (abiertas.isEmpty()) {
            binding.resumenScroll.beGone()
            binding.resumenVacio.text = context.getString(if (datos.inversiones.isEmpty()) R.string.sin_inversiones else R.string.sin_inversiones_abiertas)
            binding.resumenVacio.beVisible()
            binding.resumenVacio2.text = context.getString(R.string.anadir_inversion)
            binding.resumenVacio2.beVisible()
            binding.resumenVacio2.setOnClickListener { a.nuevaInversion() }
            return
        }
        binding.resumenScroll.beVisible()
        binding.resumenVacio.beGone()
        binding.resumenVacio2.beGone()

        val posiciones = abiertas.mapNotNull { cartera.posicion(it.uuid) }
        val total = posiciones.fold(BigDecimal.ZERO) { s, p -> s.add(p.valor) }
        val aportado = posiciones.fold(BigDecimal.ZERO) { s, p -> s.add(p.coste) }
        val ganancia = total.subtract(aportado)
        val rent = if (aportado.positivo()) ganancia.entre(aportado) else null
        a.anadirCifra(holder, context.getString(R.string.valor_total), total.euros(), lineaGanancia(ganancia, rent), ganancia.signum() >= 0)
        a.anadirDato(holder, context.getString(R.string.aportado), aportado.euros())
        if (cartera.problemas.isNotEmpty()) {
            a.anadirTexto(holder, context.resources.getQuantityString(R.plurals.hay_problemas, cartera.problemas.size, cartera.problemas.size), ROJO_ERROR)
        }

        // Reparto
        a.anadirSeccion(holder, context.getString(R.string.reparto))
        val grupo = context.config.grupoResumen
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            val margen = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
            setPadding(margen, 0, margen, 0)
            clipToPadding = false
        }
        val fila = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        scroll.addView(fila)
        holder.addView(scroll)
        a.pildoras(fila, context.resources.getStringArray(R.array.repartir).toList(), grupo) {
            context.config.grupoResumen = it
            pintar()
        }
        val grupos = abiertas.groupBy { context.grupoDe(it, datos, grupo).second }
            .map { (nombre, lista) -> Triple(nombre, valor(lista), coste(lista)) }
            .sortedByDescending { it.second }
        val mayor = grupos.firstOrNull()?.second ?: BigDecimal.ONE
        grupos.forEach { (nombre, valor, coste) ->
            val peso = if (total.positivo()) valor.entre(total) else BigDecimal.ZERO
            val g = valor.subtract(coste)
            val detalle = valor.euros() + " · " + lineaGanancia(g, if (coste.positivo()) g.entre(coste) else null)
            val relativo = if (mayor.positivo()) valor.entre(mayor).toFloat() else 0f
            a.anadirBarra(holder, nombre, peso.peso(), detalle, relativo)
        }
        holder.addView(View(context), LinearLayout.LayoutParams(1, resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)))
    }

    private fun valor(lista: List<Inversion>) = lista.fold(BigDecimal.ZERO) { s, inv -> s.add(datos.cartera.posicion(inv.uuid)?.valor ?: BigDecimal.ZERO) }

    private fun coste(lista: List<Inversion>) = lista.fold(BigDecimal.ZERO) { s, inv -> s.add(datos.cartera.posicion(inv.uuid)?.coste ?: BigDecimal.ZERO) }
}
