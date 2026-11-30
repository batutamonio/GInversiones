package io.github.batutamonio.ginversiones.helpers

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
import io.github.batutamonio.ginversiones.models.porUnidades
import java.math.BigDecimal

/**
 * Lote vivo de una inversión: lo que queda de una compra o aportación, con su fecha y su
 * coste en euros. Los que llegan por un traspaso conservan la fecha y el coste del fondo de origen.
 */
data class Lote(
    val fecha: String,
    val cantidad: BigDecimal,
    val coste: BigDecimal,
    val deTraspaso: Boolean = false
)

/** Una venta, con su ganancia o pérdida calculada por FIFO (todo en euros). */
data class Venta(
    val operacion: Operacion,
    val transmision: BigDecimal,
    val adquisicion: BigDecimal
) {
    val resultado: BigDecimal get() = transmision.subtract(adquisicion)
}

/** Un dividendo o un interés cobrado, en euros. */
data class Cobro(
    val operacion: Operacion,
    val bruto: BigDecimal,
    val retOrigen: BigDecimal,
    val retEspana: BigDecimal
) {
    val neto: BigDecimal get() = bruto.subtract(retOrigen).subtract(retEspana)
}

/** Una operación que vende, reembolsa o traspasa más de lo que había ese día. */
data class Problema(val operacion: Operacion, val faltan: BigDecimal)

/** Situación actual de una inversión. Importes en euros salvo [precio], en su moneda. */
data class Posicion(
    val inversion: Inversion,
    val lotes: List<Lote>,
    /** Unidades (o importe en su moneda, en las de importe). */
    val cantidad: BigDecimal,
    /** Lo aportado que sigue invertido (coste fiscal de los lotes vivos). */
    val coste: BigDecimal,
    val valor: BigDecimal,
    /** Precio usado para valorarla; null si no hay ninguno (se valora a coste). */
    val precio: BigDecimal?,
    /** Cuándo es ese precio: milisegundos, o la fecha de la operación de la que sale. */
    val precioFecha: Long,
    val precioDeOperacion: String
) {
    val ganancia: BigDecimal get() = valor.subtract(coste)

    /** Rentabilidad como fracción (0,248 = 24,8 %); null si no hay nada aportado. */
    val rentabilidad: BigDecimal? get() = if (coste.positivo()) ganancia.entre(coste) else null

    /** Ya no queda nada: vendida o reembolsada del todo. */
    val cerrada: Boolean get() = !cantidad.positivo()
}

/**
 * Cálculo de la cartera a partir de todas las operaciones, en orden de fecha (y, en el
 * mismo día, en el orden en que se apuntaron). Cada inversión lleva sus lotes en orden FIFO:
 * las ventas, reembolsos y traspasos consumen primero los más antiguos.
 */
class Cartera private constructor(
    val posiciones: Map<String, Posicion>,
    val ventas: List<Venta>,
    val cobros: List<Cobro>,
    val problemas: List<Problema>
) {
    fun posicion(uuid: String?) = posiciones[uuid]

    companion object {
        fun calcular(inversiones: List<Inversion>, operaciones: List<Operacion>): Cartera {
            val porUuid = inversiones.associateBy { it.uuid }
            val lotes = HashMap<String, ArrayDeque<Lote>>()
            inversiones.forEach { lotes[it.uuid] = ArrayDeque() }
            val ventas = ArrayList<Venta>()
            val cobros = ArrayList<Cobro>()
            val problemas = ArrayList<Problema>()

            val ordenadas = operaciones
                .filter { !it.borrado && porUuid.containsKey(it.inversionUuid) }
                .sortedWith(compareBy<Operacion> { it.fecha }.thenBy { it.orden })

            for (op in ordenadas) {
                val cola = lotes.getValue(op.inversionUuid)
                val cambio = op.cambio.aDecimal()?.takeIf { it.positivo() } ?: BigDecimal.ONE
                when (op.tipo) {
                    OP_COMPRA -> {
                        val cantidad = op.cantidad.dec()
                        if (cantidad.positivo()) {
                            val coste = cantidad.multiply(op.precio.dec()).add(op.comisiones.dec()).multiply(cambio)
                            cola.addLast(Lote(op.fecha, cantidad, coste))
                        }
                    }
                    OP_APORTACION -> {
                        val importe = op.importe.dec()
                        if (importe.positivo()) cola.addLast(Lote(op.fecha, importe, importe.multiply(cambio)))
                    }
                    OP_VENTA -> {
                        val cantidad = op.cantidad.dec()
                        val (sacados, faltan) = sacar(cola, cantidad)
                        if (faltan.positivo()) problemas.add(Problema(op, faltan))
                        val transmision = cantidad.multiply(op.precio.dec()).subtract(op.comisiones.dec()).multiply(cambio)
                        ventas.add(Venta(op, transmision, sacados.fold(BigDecimal.ZERO) { a, l -> a.add(l.coste) }))
                    }
                    OP_REEMBOLSO -> {
                        val (_, faltan) = sacar(cola, op.importe.dec())
                        if (faltan.positivo()) problemas.add(Problema(op, faltan))
                    }
                    OP_TRASPASO -> {
                        val cantidad = op.cantidad.dec()
                        val (sacados, faltan) = sacar(cola, cantidad)
                        if (faltan.positivo()) problemas.add(Problema(op, faltan))
                        val destino = lotes[op.destinoUuid]
                        val salen = sacados.fold(BigDecimal.ZERO) { a, l -> a.add(l.cantidad) }
                        val entran = op.cantidadDestino.dec()
                        if (destino != null && salen.positivo()) {
                            // Cada lote pasa con su fecha y su coste; las participaciones, en proporción
                            sacados.forEach { l ->
                                destino.addLast(Lote(l.fecha, entran.multiply(l.cantidad).entre(salen), l.coste, true))
                            }
                        }
                    }
                    OP_SPLIT -> {
                        val antes = op.cantidad.dec()
                        val despues = op.cantidadDestino.dec()
                        if (antes.positivo() && despues.positivo()) {
                            val nuevos = cola.map { it.copy(cantidad = it.cantidad.multiply(despues).entre(antes)) }
                            cola.clear()
                            cola.addAll(nuevos)
                        }
                    }
                    OP_DIVIDENDO, OP_INTERES -> {
                        val bruto = op.importe.dec().multiply(cambio)
                        val origen = op.retOrigen.dec().multiply(cambio)
                        cobros.add(Cobro(op, bruto, origen, op.retEspana.dec()))
                    }
                }
            }

            val posiciones = inversiones.associate { inv ->
                inv.uuid to valorar(inv, lotes.getValue(inv.uuid).toList(), ordenadas)
            }
            return Cartera(posiciones, ventas, cobros, problemas)
        }

        /**
         * Saca [cantidad] de la cola en orden FIFO, partiendo el último lote si hace falta.
         * Devuelve los trozos sacados y lo que faltaba si no había bastante.
         */
        private fun sacar(cola: ArrayDeque<Lote>, cantidad: BigDecimal): Pair<List<Lote>, BigDecimal> {
            var queda = cantidad
            val sacados = ArrayList<Lote>()
            while (queda.positivo() && cola.isNotEmpty()) {
                val l = cola.first()
                if (l.cantidad <= queda) {
                    sacados.add(cola.removeFirst())
                    queda = queda.subtract(l.cantidad)
                } else {
                    val parteCoste = l.coste.multiply(queda).entre(l.cantidad)
                    sacados.add(l.copy(cantidad = queda, coste = parteCoste))
                    cola[0] = l.copy(cantidad = l.cantidad.subtract(queda), coste = l.coste.subtract(parteCoste))
                    queda = BigDecimal.ZERO
                }
            }
            return sacados to queda.max(BigDecimal.ZERO)
        }

        private fun valorar(inv: Inversion, lotes: List<Lote>, ordenadas: List<Operacion>): Posicion {
            val cantidad = lotes.fold(BigDecimal.ZERO) { a, l -> a.add(l.cantidad) }
            val coste = lotes.fold(BigDecimal.ZERO) { a, l -> a.add(l.coste) }
            val propias = ordenadas.filter { it.inversionUuid == inv.uuid }
            // Cambio de hoy: el de la inversión o, si no hay, el de su última operación
            val cambio = inv.cambio.aDecimal()?.takeIf { it.positivo() }
                ?: propias.lastOrNull { it.cambio.aDecimal()?.positivo() == true }?.cambio?.aDecimal()
                ?: BigDecimal.ONE
            var precio = inv.precio.aDecimal()
            var fecha = inv.precioFecha
            var deOperacion = ""
            if (precio == null && porUnidades(inv.tipo)) {
                // Sin precio puesto: el de la última compra o venta
                val ultima = propias.lastOrNull { (it.tipo == OP_COMPRA || it.tipo == OP_VENTA) && it.precio.aDecimal() != null }
                if (ultima != null) {
                    precio = ultima.precio.aDecimal()
                    fecha = 0L
                    deOperacion = ultima.fecha
                }
            }
            val valor = when {
                cantidad.signum() <= 0 -> BigDecimal.ZERO
                precio == null -> coste
                porUnidades(inv.tipo) -> cantidad.multiply(precio).multiply(cambio)
                else -> precio.multiply(cambio)
            }
            return Posicion(inv, lotes, cantidad, coste, valor, precio, fecha, deOperacion)
        }
    }
}
