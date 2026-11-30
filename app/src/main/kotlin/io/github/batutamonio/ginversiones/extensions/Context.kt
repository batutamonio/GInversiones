package io.github.batutamonio.ginversiones.extensions

import android.content.Context
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.helpers.Config
import io.github.batutamonio.ginversiones.helpers.GRUPO_ENTIDAD
import io.github.batutamonio.ginversiones.helpers.GRUPO_MONEDA
import io.github.batutamonio.ginversiones.models.Datos
import io.github.batutamonio.ginversiones.models.Inversion
import io.github.batutamonio.ginversiones.models.TIPOS_INVERSION
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

val Context.config: Config get() = Config.newInstance(applicationContext)

/** Color de los errores y las pérdidas. */
const val ROJO_ERROR = 0xFFFF6B6B.toInt()

/** Color principal aclarado un 35 % hacia blanco: texto verde legible sobre fondo oscuro. */
fun aclarar(color: Int, cuanto: Float = 0.35f): Int {
    fun canal(c: Int) = (c + (255 - c) * cuanto).toInt().coerceIn(0, 255)
    val r = canal((color shr 16) and 0xFF)
    val g = canal((color shr 8) and 0xFF)
    val b = canal(color and 0xFF)
    return (color and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
}

fun Context.nombreTipo(tipo: Int): String = resources.getStringArray(R.array.tipos_inversion).getOrElse(tipo) { "" }

fun Context.nombreOperacion(tipo: Int): String = resources.getStringArray(R.array.tipos_operacion).getOrElse(tipo) { "" }

/** Dos letras para la miniatura redonda de una fila: «VG» de «Vanguard Global». */
fun iniciales(nombre: String): String {
    val palabras = nombre.trim().split(Regex("\\s+")).filter { it.isNotEmpty() && it.first().isLetterOrDigit() }
    return when {
        palabras.isEmpty() -> "?"
        palabras.size == 1 -> palabras[0].take(2).uppercase()
        else -> (palabras[0].take(1) + palabras[1].take(1)).uppercase()
    }
}

/** Clave y título del grupo al que pertenece una inversión. */
fun Context.grupoDe(inv: Inversion, datos: Datos, grupo: Int): Pair<String, String> = when (grupo) {
    GRUPO_ENTIDAD -> {
        val nombre = datos.nombreEntidad(inv.entidadUuid)
        (nombre.ifEmpty { "~" }.lowercase()) to nombre.ifEmpty { getString(R.string.sin_entidad) }
    }
    GRUPO_MONEDA -> inv.moneda to inv.moneda
    else -> TIPOS_INVERSION.indexOf(inv.tipo).toString().padStart(2, '0') to nombreTipo(inv.tipo)
}

/** «14/03/2024» a partir de «2024-03-14». */
fun fechaNumerica(fecha: String): String = try {
    fechaNumerica(LocalDate.parse(fecha))
} catch (e: Exception) {
    fecha
}

fun fechaNumerica(fecha: LocalDate) =
    "${fecha.dayOfMonth.toString().padStart(2, '0')}/${fecha.monthValue.toString().padStart(2, '0')}/${fecha.year}"

/** «Noviembre 2026» a partir de «2026-11-28». */
fun Context.mesYAno(fecha: String): String = try {
    val f = LocalDate.parse(fecha)
    "${resources.getStringArray(R.array.meses_largos)[f.monthValue - 1]} ${f.year}"
} catch (e: Exception) {
    fecha
}

/** «hoy», «hace 3 días», o la fecha, para un momento en milisegundos. */
fun Context.haceCuanto(milis: Long): String {
    val dia = Instant.ofEpochMilli(milis).atZone(ZoneId.systemDefault()).toLocalDate()
    val dias = LocalDate.now().toEpochDay() - dia.toEpochDay()
    return when {
        dias <= 0L -> getString(R.string.hoy)
        dias == 1L -> getString(R.string.ayer)
        dias < 60L -> getString(R.string.hace_dias, dias)
        else -> fechaNumerica(dia)
    }
}

/** Días desde un momento en milisegundos. */
fun diasDesde(milis: Long): Long {
    val dia = Instant.ofEpochMilli(milis).atZone(ZoneId.systemDefault()).toLocalDate()
    return LocalDate.now().toEpochDay() - dia.toEpochDay()
}
