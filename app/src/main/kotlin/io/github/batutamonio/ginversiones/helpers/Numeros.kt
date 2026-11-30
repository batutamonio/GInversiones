package io.github.batutamonio.ginversiones.helpers

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/*
 * Números exactos (BigDecimal) para importes, cantidades y precios. Se calcula sin redondear
 * y solo se redondea al mostrar.
 */

val CONTEXTO: MathContext = MathContext.DECIMAL128

private val SIMBOLOS = DecimalFormatSymbols(Locale.forLanguageTag("es-ES"))

private fun formato(minimo: Int, maximo: Int) = DecimalFormat("#,##0", SIMBOLOS).apply {
    minimumFractionDigits = minimo
    maximumFractionDigits = maximo
    roundingMode = RoundingMode.HALF_EVEN
    isGroupingUsed = true
}

private val F_DINERO = formato(2, 2)
private val F_CANTIDAD = formato(0, 8)
private val F_PRECIO = formato(2, 6)
private val F_PORCENTAJE = formato(1, 1)

/**
 * Lee un número escrito con coma o punto decimal y, si acaso, puntos de miles: «1.234,56»,
 * «1234.56», «0,00312». Null si está vacío o no es un número.
 */
fun String.aDecimal(): BigDecimal? {
    var t = trim().replace(" ", "").replace(" ", "")
    if (t.isEmpty()) return null
    val coma = t.lastIndexOf(',')
    val punto = t.lastIndexOf('.')
    t = when {
        coma >= 0 && punto >= 0 && coma > punto -> t.replace(".", "").replace(',', '.')
        coma >= 0 && punto >= 0 -> t.replace(",", "")
        coma >= 0 -> t.replace(',', '.')
        else -> t
    }
    return try {
        BigDecimal(t)
    } catch (e: NumberFormatException) {
        null
    }
}

/** El texto guardado en la base de datos, o cero si está vacío. */
fun String.dec(): BigDecimal = aDecimal() ?: BigDecimal.ZERO

/** Para guardar: sin exponente ni ceros de más. */
fun BigDecimal.guardar(): String = stripTrailingZeros().toPlainString()

fun BigDecimal.entre(otro: BigDecimal): BigDecimal = divide(otro, CONTEXTO)

fun BigDecimal.esCero() = signum() == 0

fun BigDecimal.positivo() = signum() > 0

/** Símbolo de una moneda: €, $, £; el código para las demás. */
fun simbolo(moneda: String) = when (moneda.uppercase()) {
    "EUR" -> "€"
    "USD" -> "$"
    "GBP" -> "£"
    "JPY" -> "¥"
    "CHF" -> "CHF"
    else -> moneda.uppercase()
}

/** «1.234,56 €» */
fun BigDecimal.euros(): String = dinero("EUR")

/** «1.234,56 $» */
fun BigDecimal.dinero(moneda: String): String = synchronized(F_DINERO) { F_DINERO.format(this) } + " " + simbolo(moneda)

/** «+128,40 €» o «−312,50 €», con el signo siempre. */
fun BigDecimal.eurosConSigno(): String = (if (signum() >= 0) "+" else "−") + abs().euros()

/** «152,34102»: hasta 8 decimales, sin ceros de más. */
fun BigDecimal.cantidad(): String = synchronized(F_CANTIDAD) { F_CANTIDAD.format(this) }

/** «40,9616 €»: entre 2 y 6 decimales. */
fun BigDecimal.precio(moneda: String): String = synchronized(F_PRECIO) { F_PRECIO.format(this) } + " " + simbolo(moneda)

/** «0,9512»: el cambio de una moneda, con hasta 6 decimales. */
fun BigDecimal.cambio(): String = synchronized(F_PRECIO) { F_PRECIO.format(this) }

/** «+24,8 %» a partir de una fracción (0,248). */
fun BigDecimal.porcentaje(): String {
    val p = multiply(BigDecimal(100))
    return (if (p.signum() >= 0) "+" else "−") + synchronized(F_PORCENTAJE) { F_PORCENTAJE.format(p.abs()) } + " %"
}

/** «38 %» sin signo, para el peso de un grupo. */
fun BigDecimal.peso(): String = multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toPlainString() + " %"

/** Para escribir en un campo: «1234,56» (coma decimal, sin miles). */
fun BigDecimal.paraCampo(): String = guardar().replace('.', ',')

fun String.paraCampo(): String = aDecimal()?.paraCampo() ?: ""
