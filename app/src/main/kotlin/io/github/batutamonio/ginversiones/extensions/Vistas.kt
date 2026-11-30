package io.github.batutamonio.ginversiones.extensions

import android.app.Activity
import android.graphics.Paint
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.Fila
import io.github.batutamonio.ginversiones.databinding.ItemDatoBinding
import io.github.batutamonio.ginversiones.databinding.ItemFilaBinding
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

/**
 * Fila de botones tipo «pastilla» (Día, Semana, Mes...). El elegido va con el color principal,
 * así siguen a Personalizar colores. Los no [habilitados] se ven atenuados y no responden.
 */
fun Activity.pildoras(
    contenedor: LinearLayout,
    textos: List<String>,
    elegido: Int,
    habilitados: List<Boolean> = textos.map { true },
    alPulsar: (Int) -> Unit
) = pildorasMarcadas(contenedor, textos, setOf(elegido), habilitados, alPulsar)

/** Como [pildoras], pero con varias elegidas a la vez (por ejemplo, los días de la semana). */
fun Activity.pildorasMarcadas(
    contenedor: LinearLayout,
    textos: List<String>,
    elegidos: Set<Int>,
    habilitados: List<Boolean> = textos.map { true },
    alPulsar: (Int) -> Unit
) {
    contenedor.removeAllViews()
    val primario = getProperPrimaryColor()
    val texto = getProperTextColor()
    val dp = resources.displayMetrics.density
    textos.forEachIndexed { i, t ->
        val vista = TextView(this).apply {
            text = t
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(org.fossify.commons.R.dimen.normal_text_size))
            setPadding((14 * dp).toInt(), (6 * dp).toInt(), (14 * dp).toInt(), (6 * dp).toInt())
            setBackgroundResource(R.drawable.pildora)
            val activo = i in elegidos
            background.mutate().applyColorFilter(if (activo) primario else texto.adjustAlpha(0.12f))
            setTextColor(if (activo) primario.getContrastColor() else texto)
            alpha = if (habilitados.getOrElse(i) { true }) 1f else 0.35f
            isEnabled = habilitados.getOrElse(i) { true }
            setOnClickListener { alPulsar(i) }
            contentDescription = t
        }
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.marginEnd = (8 * dp).toInt()
        params.topMargin = (4 * dp).toInt()
        params.bottomMargin = (4 * dp).toInt()
        contenedor.addView(vista, params)
    }
}

/**
 * Pinta una fila de lista (miniatura, título, subtítulo y dato a la derecha) en [b].
 * Se usa en las pantallas con pocas filas, que no necesitan RecyclerView.
 */
fun Activity.pintarFila(b: ItemFilaBinding, fila: Fila) {
    val texto = getProperTextColor()
    val primario = getProperPrimaryColor()
    b.filaTitulo.text = fila.titulo
    b.filaTitulo.setTextColor(if (fila.destacada) primario else texto)
    b.filaTitulo.paintFlags = if (fila.tachada) b.filaTitulo.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG else b.filaTitulo.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
    b.filaSubtitulo.text = fila.subtitulo
    b.filaSubtitulo.setTextColor(texto)
    b.filaSubtitulo.visibility = if (fila.subtitulo.isEmpty()) View.GONE else View.VISIBLE
    b.filaDerecha.text = fila.derecha
    b.filaDerecha.setTextColor(
        when {
            fila.derechaMal -> ROJO_ERROR
            fila.derechaVerde -> aclarar(primario)
            fila.destacada || fila.derechaPrimaria -> primario
            else -> texto
        }
    )
    b.root.alpha = if (fila.atenuada) 0.5f else 1f
    val fondo = if (fila.destacada) primario else texto.adjustAlpha(0.15f)
    val tinta = if (fila.destacada) primario.getContrastColor() else texto
    b.filaAvatarFondo.applyColorFilter(fondo)
    b.filaAvatarTexto.text = fila.avatarTexto
    b.filaAvatarTexto.setTextColor(tinta)
    b.filaAvatarTexto.visibility = if (fila.avatarIcono == 0) View.VISIBLE else View.GONE
    b.filaAvatarIcono.visibility = if (fila.avatarIcono != 0) View.VISIBLE else View.GONE
    if (fila.avatarIcono != 0) {
        b.filaAvatarIcono.setImageResource(fila.avatarIcono)
        b.filaAvatarIcono.applyColorFilter(tinta)
    }
}

/** Añade al [contenedor] una fila pulsable. */
fun Activity.anadirFila(contenedor: LinearLayout, fila: Fila, alPulsar: () -> Unit): ItemFilaBinding {
    val b = ItemFilaBinding.inflate(layoutInflater, contenedor, false)
    pintarFila(b, fila)
    b.root.setBackgroundResource(org.fossify.commons.R.drawable.ripple_background)
    b.root.setOnClickListener { alPulsar() }
    contenedor.addView(b.root)
    return b
}

/** Añade al [contenedor] un dato de dos líneas: etiqueta pequeña y valor. */
fun Activity.anadirDato(contenedor: LinearLayout, etiqueta: String, valor: String) {
    val b = ItemDatoBinding.inflate(layoutInflater, contenedor, false)
    b.datoEtiqueta.text = etiqueta
    b.datoValor.text = valor
    b.datoEtiqueta.setTextColor(getProperTextColor())
    b.datoValor.setTextColor(getProperTextColor())
    contenedor.addView(b.root)
}

/** Título de sección en el color principal. */
fun Activity.anadirSeccion(contenedor: LinearLayout, texto: String) {
    val v = layoutInflater.inflate(R.layout.item_seccion, contenedor, false) as TextView
    v.text = texto
    v.setTextColor(getProperPrimaryColor())
    contenedor.addView(v)
}

/** Botón en pastilla con el color principal de fondo, como en el mockup. */
fun Activity.anadirBoton(contenedor: LinearLayout, texto: String, alPulsar: () -> Unit) {
    val v = layoutInflater.inflate(R.layout.item_boton, contenedor, false) as TextView
    val primario = getProperPrimaryColor()
    v.text = texto
    v.background.mutate().applyColorFilter(primario)
    v.setTextColor(primario.getContrastColor())
    v.foreground = ContextCompat.getDrawable(this, org.fossify.commons.R.drawable.ripple_all_corners)
    v.setOnClickListener { alPulsar() }
    // En los formularios el contenedor ya tiene margen: no sumar otro
    if (contenedor.paddingStart > 0 || ((contenedor.parent as? View)?.paddingStart ?: 0) > 0) {
        (v.layoutParams as? LinearLayout.LayoutParams)?.marginStart = 0
    }
    contenedor.addView(v)
}

/** Párrafo de texto. [color] 0 = color normal del texto. */
fun Activity.anadirTexto(contenedor: LinearLayout, texto: String, color: Int = 0) {
    val v = layoutInflater.inflate(R.layout.item_info, contenedor, false) as TextView
    v.text = texto
    v.setTextColor(if (color != 0) color else getProperTextColor())
    contenedor.addView(v)
}

/**
 * Cifra grande de cabecera: etiqueta pequeña, importe grande y una línea debajo
 * (la ganancia, en verde o en rojo según [positiva]).
 */
fun Activity.anadirCifra(contenedor: LinearLayout, etiqueta: String, cifra: String, linea: String, positiva: Boolean?) {
    val v = layoutInflater.inflate(R.layout.item_cifra, contenedor, false)
    val texto = getProperTextColor()
    v.findViewById<TextView>(R.id.cifra_etiqueta).apply {
        text = etiqueta
        setTextColor(texto)
    }
    v.findViewById<TextView>(R.id.cifra_valor).apply {
        text = cifra
        setTextColor(texto)
    }
    v.findViewById<TextView>(R.id.cifra_linea).apply {
        text = linea
        visibility = if (linea.isEmpty()) View.GONE else View.VISIBLE
        setTextColor(
            when (positiva) {
                true -> aclarar(getProperPrimaryColor())
                false -> ROJO_ERROR
                null -> texto
            }
        )
    }
    contenedor.addView(v)
}

/** Dato de dos líneas con una barra del [peso] (0 a 1) debajo, para el reparto. */
fun Activity.anadirBarra(contenedor: LinearLayout, titulo: String, derecha: String, detalle: String, peso: Float) {
    val v = layoutInflater.inflate(R.layout.item_barra, contenedor, false)
    val texto = getProperTextColor()
    v.findViewById<TextView>(R.id.barra_titulo).apply {
        text = titulo
        setTextColor(texto)
    }
    v.findViewById<TextView>(R.id.barra_derecha).apply {
        text = derecha
        setTextColor(texto)
    }
    v.findViewById<TextView>(R.id.barra_detalle).apply {
        text = detalle
        setTextColor(texto)
    }
    v.findViewById<View>(R.id.barra_fondo).background.mutate().applyColorFilter(texto.adjustAlpha(0.08f))
    val relleno = v.findViewById<View>(R.id.barra_relleno)
    relleno.background.mutate().applyColorFilter(aclarar(getProperPrimaryColor()))
    (relleno.layoutParams as LinearLayout.LayoutParams).weight = peso.coerceIn(0f, 1f)
    v.findViewById<View>(R.id.barra_resto).layoutParams =
        (v.findViewById<View>(R.id.barra_resto).layoutParams as LinearLayout.LayoutParams).apply { weight = 1f - peso.coerceIn(0f, 1f) }
    contenedor.addView(v)
}
