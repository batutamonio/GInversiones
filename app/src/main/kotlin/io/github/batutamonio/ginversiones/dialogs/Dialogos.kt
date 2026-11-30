package io.github.batutamonio.ginversiones.dialogs

import android.text.InputType
import androidx.appcompat.app.AlertDialog
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.activities.SimpleActivity
import io.github.batutamonio.ginversiones.adapters.Fila
import io.github.batutamonio.ginversiones.databinding.DialogCamposBinding
import io.github.batutamonio.ginversiones.databinding.DialogElegirBinding
import io.github.batutamonio.ginversiones.extensions.anadirFila
import io.github.batutamonio.ginversiones.extensions.iniciales
import io.github.batutamonio.ginversiones.helpers.aDecimal
import io.github.batutamonio.ginversiones.helpers.positivo
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.value
import java.math.BigDecimal

/** Una opción de [elegir]: texto, subtítulo opcional y su valor. */
data class Opcion(val texto: String, val valor: String, val subtitulo: String = "")

/**
 * Diálogo de selección sin círculos de radio: una fila por opción, con sus iniciales,
 * y ✓ en la elegida. Con [textoNuevo], una última fila «+» para crear una opción nueva.
 */
fun SimpleActivity.elegir(
    titulo: String,
    opciones: List<Opcion>,
    elegida: String?,
    textoNuevo: String = "",
    alNuevo: () -> Unit = {},
    callback: (Opcion) -> Unit
) {
    val binding = DialogElegirBinding.inflate(layoutInflater)
    var dialogo: AlertDialog? = null
    opciones.forEach { o ->
        anadirFila(
            binding.elegirLista,
            Fila(id = o.valor, titulo = o.texto, subtitulo = o.subtitulo, avatarTexto = iniciales(o.texto), derecha = if (o.valor == elegida) "✓" else "",
                derechaPrimaria = o.valor == elegida)
        ) {
            dialogo?.dismiss()
            callback(o)
        }
    }
    if (textoNuevo.isNotEmpty()) {
        anadirFila(binding.elegirLista, Fila(id = "nuevo", titulo = textoNuevo, avatarTexto = "+", destacada = true)) {
            dialogo?.dismiss()
            alNuevo()
        }
    }
    getAlertDialogBuilder()
        .setNegativeButton(org.fossify.commons.R.string.cancel, null)
        .apply { setupDialogStuff(binding.root, this, titleText = titulo) { dialogo = it } }
}

/** Pide un texto (el nombre de una entidad nueva...). No acepta vacío. */
fun SimpleActivity.pedirTexto(titulo: String, etiqueta: String, inicial: String = "", callback: (String) -> Unit) {
    val b = DialogCamposBinding.inflate(layoutInflater)
    b.camposUnoHint.hint = etiqueta
    b.camposUno.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    b.camposUno.setText(inicial)
    getAlertDialogBuilder()
        .setPositiveButton(org.fossify.commons.R.string.ok, null)
        .setNegativeButton(org.fossify.commons.R.string.cancel, null)
        .apply {
            setupDialogStuff(b.root, this, titleText = titulo) { d ->
                d.showKeyboard(b.camposUno)
                d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val texto = b.camposUno.value.trim()
                    if (texto.isEmpty()) {
                        b.camposError.text = getString(R.string.error_nombre_vacio)
                        b.camposError.beVisible()
                    } else {
                        d.dismiss()
                        callback(texto)
                    }
                }
            }
        }
}

/**
 * Pide uno o dos números positivos (el precio y, si hace falta, el cambio a euros).
 * Sin [etiquetaDos], solo el primero. Devuelve null en el segundo si no se pidió.
 */
fun SimpleActivity.pedirNumeros(
    titulo: String,
    etiquetaUno: String,
    inicialUno: String,
    etiquetaDos: String?,
    inicialDos: String,
    callback: (BigDecimal, BigDecimal?) -> Unit
) {
    val b = DialogCamposBinding.inflate(layoutInflater)
    b.camposUnoHint.hint = etiquetaUno
    b.camposUno.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    b.camposUno.keyListener = android.text.method.DigitsKeyListener.getInstance("0123456789,.")
    b.camposUno.setText(inicialUno)
    if (etiquetaDos != null) {
        b.camposDosHint.hint = etiquetaDos
        b.camposDosHint.beVisible()
        b.camposDos.setText(inicialDos)
    }
    getAlertDialogBuilder()
        .setPositiveButton(org.fossify.commons.R.string.ok, null)
        .setNegativeButton(org.fossify.commons.R.string.cancel, null)
        .apply {
            setupDialogStuff(b.root, this, titleText = titulo) { d ->
                d.showKeyboard(b.camposUno)
                d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val uno = b.camposUno.value.aDecimal()
                    val dos = if (etiquetaDos != null) b.camposDos.value.aDecimal() else null
                    val error = when {
                        uno == null || !uno.positivo() -> getString(R.string.error_numero_positivo, etiquetaUno)
                        etiquetaDos != null && (dos == null || !dos.positivo()) -> getString(R.string.error_numero_positivo, etiquetaDos)
                        else -> ""
                    }
                    if (error.isNotEmpty()) {
                        b.camposError.text = error
                        b.camposError.beVisible()
                    } else {
                        d.dismiss()
                        callback(uno!!, dos)
                    }
                }
            }
        }
}
