package io.github.batutamonio.ginversiones.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.batutamonio.ginversiones.helpers.Cartera
import java.util.UUID

/*
 * Todas las tablas usan un UUID como clave, guardan la fecha de la última modificación
 * y no borran de verdad: marcan [borrado]. Así se podrán fusionar los datos de varios
 * móviles (sincronización) sin perder qué se cambió ni qué se borró.
 *
 * Los importes, cantidades y precios se guardan como texto con el número exacto
 * (BigDecimal.toPlainString, con punto decimal), nunca como Double, para no perder decimales.
 * Texto vacío = sin indicar.
 */

fun nuevoUuid() = UUID.randomUUID().toString()

fun ahora() = System.currentTimeMillis()

// Tipos de inversión
const val TIPO_ACCIONES = 0
const val TIPO_ETF = 1
const val TIPO_FONDOS = 2
const val TIPO_CRIPTO = 3
const val TIPO_DEPOSITOS = 4
const val TIPO_PLANES = 5
const val TIPO_OTROS = 6

/** Orden en que se muestran los tipos. */
val TIPOS_INVERSION = listOf(TIPO_FONDOS, TIPO_ETF, TIPO_ACCIONES, TIPO_CRIPTO, TIPO_DEPOSITOS, TIPO_PLANES, TIPO_OTROS)

/** Tipos que se llevan por participaciones o títulos y precio. El resto, por importe y valor. */
fun porUnidades(tipo: Int) = tipo == TIPO_ACCIONES || tipo == TIPO_ETF || tipo == TIPO_FONDOS || tipo == TIPO_CRIPTO

// Tipos de operación
const val OP_COMPRA = 0
const val OP_VENTA = 1
const val OP_DIVIDENDO = 2
const val OP_TRASPASO = 3
const val OP_SPLIT = 4
const val OP_INTERES = 5
const val OP_APORTACION = 6
const val OP_REEMBOLSO = 7

/** Operaciones que se pueden apuntar en una inversión de este tipo. */
fun operacionesDe(tipo: Int): List<Int> = when (tipo) {
    TIPO_FONDOS -> listOf(OP_COMPRA, OP_VENTA, OP_TRASPASO, OP_DIVIDENDO)
    TIPO_ACCIONES, TIPO_ETF -> listOf(OP_COMPRA, OP_VENTA, OP_DIVIDENDO, OP_SPLIT)
    TIPO_CRIPTO -> listOf(OP_COMPRA, OP_VENTA)
    TIPO_DEPOSITOS -> listOf(OP_APORTACION, OP_REEMBOLSO, OP_INTERES)
    else -> listOf(OP_APORTACION, OP_REEMBOLSO)
}

/** Banco, bróker o gestora donde están las inversiones. */
@Entity(tableName = "entidades")
data class Entidad(
    @PrimaryKey val uuid: String = nuevoUuid(),
    val nombre: String,
    val modificado: Long = ahora(),
    val borrado: Boolean = false
)

/**
 * Una inversión (un fondo, una acción, un depósito...).
 * [precio]: en las de unidades, el último precio por unidad en su [moneda]; en las de importe,
 * el valor total actual en su moneda. Vacío = se usa el de la última operación (o lo aportado).
 * [cambio]: euros por unidad de [moneda] para valorarla hoy (vacío = el de la última operación).
 */
@Entity(tableName = "inversiones", indices = [Index("entidadUuid")])
data class Inversion(
    @PrimaryKey val uuid: String = nuevoUuid(),
    val nombre: String,
    val tipo: Int,
    val entidadUuid: String = "",
    /** Código ISO de la moneda: EUR, USD... */
    val moneda: String = "EUR",
    val isin: String = "",
    val ticker: String = "",
    /** Precio que se descarga solo (siguiente versión). De momento todos son manuales. */
    val precioAuto: Boolean = false,
    val precio: String = "",
    /** Cuándo se puso [precio] (milisegundos). 0 = nunca. */
    val precioFecha: Long = 0L,
    val cambio: String = "",
    val notas: String = "",
    val modificado: Long = ahora(),
    val borrado: Boolean = false
)

/**
 * Una operación de una inversión. Qué campos se usan depende del [tipo]:
 * - Compra y venta: [cantidad], [precio] y [comisiones] en la moneda de la inversión.
 * - Dividendo: [importe] bruto y [retOrigen] en la moneda de la inversión; [retEspana] en euros.
 * - Interés: [importe] bruto y [retEspana].
 * - Aportación y reembolso: [importe].
 * - Traspaso (solo fondos): salen [cantidad] participaciones hacia [destinoUuid], donde entran
 *   [cantidadDestino]; [importe] es el valor traspasado, solo informativo.
 * - Split: [cantidad] títulos antes y [cantidadDestino] después (1 → 4).
 * [cambio]: euros por unidad de moneda ese día ("1" en euros).
 * [orden]: momento en que se creó, para ordenar las del mismo día. No cambia al editarla.
 */
@Entity(tableName = "operaciones", indices = [Index("inversionUuid"), Index("destinoUuid")])
data class Operacion(
    @PrimaryKey val uuid: String = nuevoUuid(),
    val inversionUuid: String,
    val tipo: Int,
    /** yyyy-MM-dd */
    val fecha: String,
    val cantidad: String = "",
    val precio: String = "",
    val importe: String = "",
    val comisiones: String = "",
    val cambio: String = "1",
    val retOrigen: String = "",
    val retEspana: String = "",
    val destinoUuid: String = "",
    val cantidadDestino: String = "",
    val notas: String = "",
    val orden: Long = ahora(),
    val modificado: Long = ahora(),
    val borrado: Boolean = false
)

/** Copia en memoria de todos los datos, con la cartera ya calculada. */
data class Datos(
    val entidades: List<Entidad> = emptyList(),
    val inversiones: List<Inversion> = emptyList(),
    val operaciones: List<Operacion> = emptyList(),
    val cartera: Cartera = Cartera.calcular(emptyList(), emptyList())
) {
    fun entidad(uuid: String?) = entidades.firstOrNull { it.uuid == uuid }

    fun inversion(uuid: String?) = inversiones.firstOrNull { it.uuid == uuid }

    fun operacion(uuid: String?) = operaciones.firstOrNull { it.uuid == uuid }

    fun nombreEntidad(uuid: String) = entidad(uuid)?.nombre ?: ""

    /** Operaciones de una inversión, incluidos los traspasos que le llegan, de la más reciente a la más antigua. */
    fun operacionesDe(uuid: String) = operaciones
        .filter { it.inversionUuid == uuid || (it.tipo == OP_TRASPASO && it.destinoUuid == uuid) }
        .sortedWith(compareByDescending<Operacion> { it.fecha }.thenByDescending { it.orden })
}
