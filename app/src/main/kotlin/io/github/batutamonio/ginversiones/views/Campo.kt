package io.github.batutamonio.ginversiones.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

/**
 * Campo de texto como en el mockup: etiqueta pequeña y gris fija encima, el texto sin fondo
 * y una sola línea fina debajo, que toma el color principal mientras se escribe.
 * En el XML lleva dentro su EditText y la etiqueta en android:hint.
 * Sustituye a TextInputLayout, que con Material You se pintaba como un bloque de color.
 */
class Campo(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    private val etiqueta = TextView(context)
    private val lapiz = Paint(Paint.ANTI_ALIAS_FLAG)
    private val densidad = resources.displayMetrics.density
    private var colorTexto = 0
    private var colorPrincipal = 0

    /** El campo de texto de dentro. */
    val editText: EditText? get() = (0 until childCount).map { getChildAt(it) }.firstOrNull { it is EditText } as? EditText

    /** Texto de la etiqueta. */
    var hint: CharSequence?
        get() = etiqueta.text
        set(valor) {
            etiqueta.text = valor
        }

    /** Ejemplo en gris dentro del campo vacío. */
    var placeholderText: CharSequence?
        get() = editText?.hint
        set(valor) {
            editText?.hint = valor
        }

    init {
        orientation = VERTICAL
        setWillNotDraw(false)
        val a = context.obtainStyledAttributes(attrs, intArrayOf(android.R.attr.hint))
        etiqueta.text = a.getText(0)
        a.recycle()
        etiqueta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        addView(etiqueta, 0, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        editText?.apply {
            background = null
            setPadding(0, (6 * densidad).toInt(), 0, (8 * densidad).toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        }
        pintarColores()
    }

    // La línea cambia con el foco. Se escucha el foco de toda la ventana para dejar libre
    // setOnFocusChangeListener del campo (lo usan las sugerencias).
    private val alCambiarFoco = android.view.ViewTreeObserver.OnGlobalFocusChangeListener { _, _ -> invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalFocusChangeListener(alCambiarFoco)
        pintarColores()
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalFocusChangeListener(alCambiarFoco)
        super.onDetachedFromWindow()
    }

    /** Colores de Personalizar colores: texto, etiqueta en gris y línea. */
    fun pintarColores() {
        if (isInEditMode) return
        colorTexto = context.getProperTextColor()
        colorPrincipal = context.getProperPrimaryColor()
        etiqueta.setTextColor(colorTexto.adjustAlpha(0.62f))
        editText?.apply {
            setTextColor(colorTexto)
            setHintTextColor(colorTexto.adjustAlpha(0.4f))
            highlightColor = colorPrincipal.adjustAlpha(0.4f)
        }
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val campo = editText ?: return
        val activo = campo.hasFocus()
        val grosor = (if (activo) 2 else 1) * densidad
        lapiz.color = if (activo) colorPrincipal else colorTexto.adjustAlpha(0.35f)
        canvas.drawRect(campo.left.toFloat(), campo.bottom - grosor, campo.right.toFloat(), campo.bottom.toFloat(), lapiz)
    }
}
