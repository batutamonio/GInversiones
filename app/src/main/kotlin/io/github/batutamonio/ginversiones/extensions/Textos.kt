package io.github.batutamonio.ginversiones.extensions

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.helpers.Posicion
import io.github.batutamonio.ginversiones.helpers.aDecimal
import io.github.batutamonio.ginversiones.helpers.cantidad
import io.github.batutamonio.ginversiones.helpers.dec
import io.github.batutamonio.ginversiones.helpers.dinero
import io.github.batutamonio.ginversiones.helpers.euros
import io.github.batutamonio.ginversiones.helpers.eurosConSigno
import io.github.batutamonio.ginversiones.helpers.porcentaje
import io.github.batutamonio.ginversiones.helpers.precio
import io.github.batutamonio.ginversiones.models.Datos
import io.github.batutamonio.ginversiones.models.Inversion
import io.github.batutamonio.ginversiones.models.OP_APORTACION
import io.github.batutamonio.ginversiones.models.OP_COMPRA
import io.github.batutamonio.ginversiones.models.OP_DIVIDENDO
import io.github.batutamonio.ginversiones.models.OP_INTERES
import io.github.batutamonio.ginversiones.models.OP_REEMBOLSO
import io.github.batutamonio.ginversiones.models.OP_SPLIT
import io.github.batutamonio.ginversiones.models.OP_TRASPASO
import io.github.batutamonio.ginversiones.models.OP_VENTA
import io.github.batutamonio.ginversiones.models.Operacion
import io.github.batutamonio.ginversiones.models.TIPO_ACCIONES
import io.github.batutamonio.ginversiones.models.TIPO_CRIPTO
import io.github.batutamonio.ginversiones.models.TIPO_ETF
import io.github.batutamonio.ginversiones.models.TIPO_FONDOS
import io.github.batutamonio.ginversiones.models.porUnidades
import org.fossify.commons.extensions.getProperPrimaryColor
import java.math.BigDecimal

/** «part.», «títulos» o «uds.», según el tipo. */
fun Context.unidades(tipo: Int): String = getString(
    when (tipo) {
        TIPO_FONDOS -> R.string.uds_participaciones
        TIPO_ACCIONES, TIPO_ETF -> R.string.uds_titulos
        TIPO_CRIPTO -> R.string.uds_cripto
        else -> R.string.uds_cripto
    }
)

/** Cantidad de una posición: «152,34102 part.» o el importe en su moneda. */
fun Context.textoCantidad(inv: Inversion, cantidad: BigDecimal): String =
    if (porUnidades(inv.tipo)) "${cantidad.cantidad()} ${unidades(inv.tipo)}" else cantidad.dinero(inv.moneda)

/** «6.240,12 €» y debajo «+24,8 %» en verde o en rojo. */
fun Context.lineaValor(pos: Posicion): CharSequence {
    val valor = pos.valor.euros()
    val rent = pos.rentabilidad ?: return valor
    val segunda = rent.porcentaje()
    val s = SpannableString("$valor\n$segunda")
    val color = if (rent.signum() >= 0) aclarar(getProperPrimaryColor()) else ROJO_ERROR
    s.setSpan(ForegroundColorSpan(color), valor.length + 1, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    return s
}

/** «+1.240,12 € · +24,8 %» */
fun lineaGanancia(ganancia: BigDecimal, rentabilidad: BigDecimal?): String =
    ganancia.eurosConSigno() + (rentabilidad?.let { " · " + it.porcentaje() } ?: "")

/** Euros que mueve una operación (lo pagado, lo cobrado...). */
fun importeEuros(op: Operacion): BigDecimal? {
    val cambio = op.cambio.aDecimal()?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
    return when (op.tipo) {
        OP_COMPRA -> op.cantidad.dec().multiply(op.precio.dec()).add(op.comisiones.dec()).multiply(cambio)
        OP_VENTA -> op.cantidad.dec().multiply(op.precio.dec()).subtract(op.comisiones.dec()).multiply(cambio)
        OP_DIVIDENDO, OP_INTERES, OP_APORTACION, OP_REEMBOLSO -> op.importe.dec().multiply(cambio)
        OP_TRASPASO -> op.importe.aDecimal()?.multiply(cambio)
        else -> null
    }
}

/**
 * Detalle de una operación en una línea: «15/11/2026 · 24,41 part. a 40,9616 €».
 * [desde]: la inversión desde la que se mira (en un traspaso cambia «a» por «desde»).
 */
fun Context.detalleOperacion(op: Operacion, datos: Datos, desde: String? = null): String {
    val inv = datos.inversion(op.inversionUuid)
    val moneda = inv?.moneda ?: "EUR"
    val tipo = inv?.tipo ?: TIPO_FONDOS
    val partes = arrayListOf(fechaNumerica(op.fecha))
    when (op.tipo) {
        OP_COMPRA, OP_VENTA ->
            partes.add(getString(R.string.cantidad_a_precio, "${op.cantidad.dec().cantidad()} ${unidades(tipo)}", op.precio.dec().precio(moneda)))
        OP_DIVIDENDO -> {
            val cambio = op.cambio.aDecimal()?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
            val neto = op.importe.dec().subtract(op.retOrigen.dec()).multiply(cambio).subtract(op.retEspana.dec())
            partes.add(getString(R.string.neto_x, neto.euros()))
        }
        OP_INTERES -> if (op.retEspana.dec().signum() > 0) partes.add(getString(R.string.retencion_x, op.retEspana.dec().euros()))
        OP_TRASPASO -> {
            val destino = datos.inversion(op.destinoUuid)?.nombre ?: getString(R.string.fondo_borrado)
            if (desde != null && desde == op.destinoUuid) {
                partes.add(getString(R.string.desde_x, inv?.nombre ?: ""))
                partes.add("${op.cantidadDestino.dec().cantidad()} ${unidades(TIPO_FONDOS)}")
            } else {
                partes.add(getString(R.string.a_x, destino))
                partes.add("${op.cantidad.dec().cantidad()} ${unidades(TIPO_FONDOS)}")
            }
        }
        OP_SPLIT -> partes.add("${op.cantidad.dec().cantidad()} → ${op.cantidadDestino.dec().cantidad()}")
    }
    return partes.joinToString(" · ")
}

/** Letra de la miniatura de una operación: C, V, D, T, S, I, A, R. */
fun Context.letraOperacion(tipo: Int): String = nombreOperacion(tipo).take(1).uppercase()
