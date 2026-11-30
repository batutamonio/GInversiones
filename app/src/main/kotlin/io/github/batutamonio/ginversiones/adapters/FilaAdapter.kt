package io.github.batutamonio.ginversiones.adapters

import android.graphics.Paint
import android.view.Menu
import android.view.ViewGroup
import android.widget.TextView
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.databinding.ItemFilaBinding
import io.github.batutamonio.ginversiones.extensions.ROJO_ERROR
import io.github.batutamonio.ginversiones.extensions.aclarar
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.adapters.MyRecyclerViewAdapter
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.highlightTextPart
import org.fossify.commons.extensions.setupViewBackground
import org.fossify.commons.views.MyRecyclerView

/**
 * Fila genérica de lista: miniatura redonda de 40 dp, título de 16 sp, información
 * secundaria de 12 sp y un dato a la derecha.
 */
data class Fila(
    val id: String,
    val titulo: String,
    val subtitulo: String = "",
    val derecha: CharSequence = "",
    val avatarTexto: String = "",
    val avatarIcono: Int = 0,
    /** Color de fondo de la miniatura. 0 = color del texto muy atenuado. */
    val avatarColor: Int = 0,
    val destacada: Boolean = false,
    val atenuada: Boolean = false,
    /** Dato de la derecha en rojo (pérdidas, errores). */
    val derechaMal: Boolean = false,
    /** Dato de la derecha en el color principal. */
    val derechaPrimaria: Boolean = false,
    /** Título tachado. */
    val tachada: Boolean = false,
    /** Título de sección: no es pulsable. */
    val seccion: Boolean = false,
    /** Dato de la derecha en verde claro (ganancias). */
    val derechaVerde: Boolean = false
)

private const val TIPO_FILA = 0
private const val TIPO_SECCION = 1


class FilaAdapter(
    activity: BaseSimpleActivity,
    recyclerView: MyRecyclerView,
    var items: List<Fila>,
    private val seleccionable: Boolean,
    itemClick: (Any) -> Unit,
    private val borrar: (ids: List<String>) -> Unit = {}
) : MyRecyclerViewAdapter(activity, recyclerView, itemClick) {

    var textoResaltado = ""

    init {
        setupDragListener(seleccionable)
    }

    override fun getActionMenuId() = R.menu.cab_borrar

    override fun prepareActionMode(menu: Menu) {}

    override fun actionItemPressed(id: Int) {
        when (id) {
            R.id.cab_borrar -> borrar(items.filter { selectedKeys.contains(it.id.hashCode()) }.map { it.id })
            R.id.cab_seleccionar_todo -> selectAll()
        }
    }

    override fun getSelectableItemCount() = if (seleccionable) items.count { !it.seccion } else 0

    override fun getIsItemSelectable(position: Int) = seleccionable && items.getOrNull(position)?.seccion == false

    override fun getItemSelectionKey(position: Int) = items.getOrNull(position)?.id?.hashCode()

    override fun getItemKeyPosition(key: Int) = items.indexOfFirst { it.id.hashCode() == key }

    override fun onActionModeCreated() {}

    override fun onActionModeDestroyed() {}

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = if (items.getOrNull(position)?.seccion == true) TIPO_SECCION else TIPO_FILA

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return if (viewType == TIPO_SECCION) {
            createViewHolder(layoutInflater.inflate(R.layout.item_seccion, parent, false))
        } else {
            createViewHolder(ItemFilaBinding.inflate(layoutInflater, parent, false).root)
        }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val fila = items.getOrNull(position) ?: return
        if (fila.seccion) {
            (holder.itemView as TextView).apply {
                text = fila.titulo
                setTextColor(properPrimaryColor)
            }
            return
        }
        holder.bindView(fila, allowSingleClick = true, allowLongClick = seleccionable) { itemView, _ ->
            ItemFilaBinding.bind(itemView).apply {
                root.setupViewBackground(activity)
                filaFrame.isSelected = selectedKeys.contains(fila.id.hashCode())
                root.alpha = if (fila.atenuada) 0.45f else 1f

                filaTitulo.text = if (textoResaltado.isEmpty()) {
                    fila.titulo
                } else {
                    fila.titulo.highlightTextPart(textoResaltado, properPrimaryColor)
                }
                filaTitulo.setTextColor(if (fila.destacada) properPrimaryColor else textColor)
                filaTitulo.paintFlags = if (fila.tachada) filaTitulo.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG else filaTitulo.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                filaSubtitulo.text = fila.subtitulo
                filaSubtitulo.setTextColor(textColor)
                filaSubtitulo.beVisibleIf(fila.subtitulo.isNotEmpty())
                filaDerecha.text = fila.derecha
                filaDerecha.setTextColor(
                    when {
                        fila.derechaMal -> ROJO_ERROR
                        fila.derechaVerde -> aclarar(properPrimaryColor)
                        fila.derechaPrimaria -> properPrimaryColor
                        else -> textColor
                    }
                )
                filaDerecha.alpha = if (fila.derechaMal || fila.derechaPrimaria || fila.derechaVerde) 1f else 0.8f

                val fondo = when {
                    fila.avatarColor != 0 -> fila.avatarColor
                    fila.destacada -> properPrimaryColor
                    else -> textColor.adjustAlpha(0.15f)
                }
                val tinta = if (fila.avatarColor != 0 || fila.destacada) fondo.getContrastColor() else textColor
                filaAvatarFondo.applyColorFilter(fondo)
                filaAvatarTexto.text = fila.avatarTexto
                filaAvatarTexto.setTextColor(tinta)
                filaAvatarTexto.beVisibleIf(fila.avatarIcono == 0)
                filaAvatarIcono.beVisibleIf(fila.avatarIcono != 0)
                if (fila.avatarIcono != 0) {
                    filaAvatarIcono.setImageResource(fila.avatarIcono)
                    filaAvatarIcono.applyColorFilter(tinta)
                }
            }
        }
        bindViewHolder(holder)
    }

    fun actualizar(nuevos: List<Fila>, resaltado: String = "") {
        items = nuevos
        textoResaltado = resaltado
        finishActMode()
        notifyDataSetChanged()
    }

    fun actualizarColores(nuevoTexto: Int) {
        updateTextColor(nuevoTexto)
        updatePrimaryColor()
    }
}
