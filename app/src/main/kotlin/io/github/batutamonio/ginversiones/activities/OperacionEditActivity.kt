package io.github.batutamonio.ginversiones.activities

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.databinding.ActivityOperacionEditBinding
import io.github.batutamonio.ginversiones.dialogs.Opcion
import io.github.batutamonio.ginversiones.dialogs.elegir
import io.github.batutamonio.ginversiones.extensions.anadirDato
import io.github.batutamonio.ginversiones.extensions.fechaNumerica
import io.github.batutamonio.ginversiones.extensions.nombreOperacion
import io.github.batutamonio.ginversiones.extensions.textoCantidad
import io.github.batutamonio.ginversiones.extensions.unidades
import io.github.batutamonio.ginversiones.helpers.Cartera
import io.github.batutamonio.ginversiones.helpers.EXTRA_INVERSION
import io.github.batutamonio.ginversiones.helpers.EXTRA_OPERACION
import io.github.batutamonio.ginversiones.helpers.Repositorio
import io.github.batutamonio.ginversiones.helpers.aDecimal
import io.github.batutamonio.ginversiones.helpers.cantidad
import io.github.batutamonio.ginversiones.helpers.dinero
import io.github.batutamonio.ginversiones.helpers.euros
import io.github.batutamonio.ginversiones.helpers.eurosConSigno
import io.github.batutamonio.ginversiones.helpers.guardar
import io.github.batutamonio.ginversiones.helpers.paraCampo
import io.github.batutamonio.ginversiones.helpers.positivo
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
import io.github.batutamonio.ginversiones.models.TIPO_FONDOS
import io.github.batutamonio.ginversiones.models.ahora
import io.github.batutamonio.ginversiones.models.operacionesDe
import io.github.batutamonio.ginversiones.views.Campo
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Nueva operación de una inversión, o editar una. Los campos cambian con el tipo de operación
 * y el recuadro de abajo calcula al momento el importe, el coste o la ganancia.
 */
class OperacionEditActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityOperacionEditBinding::inflate)
    private var datos = Datos()
    private var operacion: Operacion? = null
    private var inv: Inversion? = null
    private var cargada = false
    private var tipo = OP_COMPRA
    private var fecha: LocalDate = LocalDate.now()
    private var destinoUuid = ""

    private val alEscribir = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            if (cargada) calcular()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.opScroll))
        setupMaterialScrollListener(binding.opScroll, binding.opAppbar)
        binding.opToolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.guardar -> guardar()
                R.id.borrar -> borrar()
            }
            true
        }
        binding.opTipo.setOnClickListener { elegirTipo() }
        binding.opFecha.setOnClickListener {
            elegirFecha(fecha, R.string.fecha) {
                fecha = it
                pintar()
            }
        }
        binding.opDestino.setOnClickListener { elegirDestino() }
        numericos().forEach { it.addTextChangedListener(alEscribir) }
        Repositorio.cargar(this) { preparar(it) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.opAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.opHolder)
        binding.opCalculo.background.mutate().applyColorFilter(getProperTextColor().adjustAlpha(0.08f))
    }

    private fun numericos(): List<EditText> = listOf(
        binding.opCantidad, binding.opPrecio, binding.opImporte, binding.opComisiones,
        binding.opCantidadDestino, binding.opCambio, binding.opRetOrigen, binding.opRetEspana
    )

    private fun preparar(nuevos: Datos) {
        datos = nuevos
        val uuidOp = intent.getStringExtra(EXTRA_OPERACION)
        operacion = datos.operacion(uuidOp)
        if (uuidOp != null && operacion == null) {
            finish()
            return
        }
        val i = datos.inversion(operacion?.inversionUuid ?: intent.getStringExtra(EXTRA_INVERSION)) ?: run {
            finish()
            return
        }
        inv = i
        binding.opToolbar.title = getString(if (operacion == null) R.string.nueva_operacion else R.string.editar_operacion)
        binding.opToolbar.menu.findItem(R.id.borrar)?.isVisible = operacion != null
        val op = operacion
        if (op != null) {
            tipo = op.tipo
            fecha = try {
                LocalDate.parse(op.fecha)
            } catch (e: Exception) {
                LocalDate.now()
            }
            destinoUuid = op.destinoUuid
            binding.opCantidad.setText(op.cantidad.paraCampo())
            binding.opPrecio.setText(op.precio.paraCampo())
            binding.opImporte.setText(op.importe.paraCampo())
            binding.opComisiones.setText(op.comisiones.paraCampo())
            binding.opCantidadDestino.setText(op.cantidadDestino.paraCampo())
            binding.opCambio.setText(op.cambio.paraCampo())
            binding.opRetOrigen.setText(op.retOrigen.paraCampo())
            binding.opRetEspana.setText(op.retEspana.paraCampo())
            binding.opNotas.setText(op.notas)
        } else {
            tipo = operacionesDe(i.tipo).first()
            // Cambio propuesto: el de la inversión o el de su última operación
            if (i.moneda != "EUR") {
                val ultimo = datos.operaciones.filter { it.inversionUuid == i.uuid }.maxByOrNull { it.fecha + it.orden }?.cambio ?: ""
                binding.opCambio.setText(i.cambio.ifEmpty { ultimo }.paraCampo())
            }
        }
        cargada = true
        pintar()
    }

    /** Muestra los campos del tipo de operación, con sus etiquetas. */
    private fun pintar() {
        val i = inv ?: return
        val m = i.moneda
        val extranjera = m != "EUR"
        val uds = unidades(i.tipo)
        binding.opTipo.setText(nombreOperacion(tipo))
        binding.opFecha.setText(fechaNumerica(fecha))
        val unidadesOp = tipo == OP_COMPRA || tipo == OP_VENTA
        binding.opDestinoHint.beVisibleIf(tipo == OP_TRASPASO)
        binding.opDestino.setText(datos.inversion(destinoUuid)?.nombre ?: "")
        binding.opCantidadHint.beVisibleIf(unidadesOp || tipo == OP_TRASPASO || tipo == OP_SPLIT)
        binding.opCantidadHint.hint = when (tipo) {
            OP_TRASPASO -> getString(R.string.participaciones_salen)
            OP_SPLIT -> getString(R.string.titulos_antes)
            else -> getString(R.string.cantidad_en, uds)
        }
        binding.opPrecioHint.beVisibleIf(unidadesOp)
        binding.opPrecioHint.hint = getString(R.string.precio_por, uds, m)
        binding.opComisionesHint.beVisibleIf(unidadesOp)
        binding.opComisionesHint.hint = getString(R.string.comisiones_en, m)
        binding.opImporteHint.beVisibleIf(tipo in listOf(OP_DIVIDENDO, OP_INTERES, OP_APORTACION, OP_REEMBOLSO, OP_TRASPASO))
        binding.opImporteHint.hint = when (tipo) {
            OP_DIVIDENDO, OP_INTERES -> getString(R.string.importe_bruto_en, m)
            OP_TRASPASO -> getString(R.string.importe_traspasado, m)
            else -> getString(R.string.importe_en, m)
        }
        binding.opCantidadDestinoHint.beVisibleIf(tipo == OP_TRASPASO || tipo == OP_SPLIT)
        binding.opCantidadDestinoHint.hint = getString(if (tipo == OP_SPLIT) R.string.titulos_despues else R.string.participaciones_entran)
        binding.opCambioHint.beVisibleIf(extranjera && tipo != OP_SPLIT && tipo != OP_TRASPASO)
        binding.opCambioHint.hint = getString(R.string.cambio_a_euros, m)
        binding.opRetOrigenHint.beVisibleIf(tipo == OP_DIVIDENDO)
        binding.opRetOrigenHint.hint = getString(R.string.retencion_origen_en, m)
        binding.opRetEspanaHint.beVisibleIf(tipo == OP_DIVIDENDO || tipo == OP_INTERES)
        binding.opRetEspanaHint.hint = getString(R.string.retencion_espana_en)
        binding.opError.beGone()
        updateTextColors(binding.opHolder)
        calcular()
    }

    private fun elegirTipo() {
        val i = inv ?: return
        val opciones = operacionesDe(i.tipo).map { Opcion(nombreOperacion(it), it.toString()) }
        elegir(getString(R.string.tipo_operacion), opciones, tipo.toString()) {
            tipo = it.valor.toInt()
            pintar()
        }
    }

    private fun elegirDestino() {
        val i = inv ?: return
        val fondos = datos.inversiones.filter { it.tipo == TIPO_FONDOS && it.uuid != i.uuid }
        if (fondos.isEmpty()) {
            avisar(getString(R.string.fondo_destino), getString(R.string.sin_fondos_destino))
            return
        }
        elegir(getString(R.string.fondo_destino), fondos.map { Opcion(it.nombre, it.uuid, datos.nombreEntidad(it.entidadUuid)) }, destinoUuid) {
            destinoUuid = it.valor
            pintar()
        }
    }

    private fun num(e: EditText): BigDecimal? = e.value.aDecimal()

    private fun cambio(): BigDecimal = if (inv?.moneda == "EUR") BigDecimal.ONE else num(binding.opCambio)?.takeIf { it.positivo() } ?: BigDecimal.ONE

    /** La operación tal como está en pantalla (sin validar). */
    private fun leer(): Operacion {
        val i = inv!!
        val base = operacion ?: Operacion(inversionUuid = i.uuid, tipo = tipo, fecha = fecha.toString())
        fun t(e: EditText, visible: Campo) = if (visible.visibility == View.VISIBLE) num(e)?.guardar() ?: "" else ""
        return base.copy(
            tipo = tipo,
            fecha = fecha.toString(),
            cantidad = t(binding.opCantidad, binding.opCantidadHint),
            precio = t(binding.opPrecio, binding.opPrecioHint),
            importe = t(binding.opImporte, binding.opImporteHint),
            comisiones = t(binding.opComisiones, binding.opComisionesHint),
            cambio = if (i.moneda == "EUR" || binding.opCambioHint.visibility != View.VISIBLE) "1" else cambio().guardar(),
            retOrigen = t(binding.opRetOrigen, binding.opRetOrigenHint),
            retEspana = t(binding.opRetEspana, binding.opRetEspanaHint),
            destinoUuid = if (tipo == OP_TRASPASO) destinoUuid else "",
            cantidadDestino = t(binding.opCantidadDestino, binding.opCantidadDestinoHint),
            notas = binding.opNotas.value.trim(),
            modificado = ahora()
        )
    }

    /** Lo que había de esta inversión el día de la operación, sin contar la propia operación. */
    private fun antes(op: Operacion) = Cartera.calcular(
        datos.inversiones,
        datos.operaciones.filter { it.uuid != op.uuid && (it.fecha < op.fecha || (it.fecha == op.fecha && it.orden < op.orden)) }
    ).posicion(op.inversionUuid)

    /** Rellena el recuadro con los cálculos del momento. */
    private fun calcular() {
        val i = inv ?: return
        val c = binding.opCalculo
        c.removeAllViews()
        val op = leer()
        val cambio = cambio()
        val m = i.moneda
        val previa = antes(op)
        when (tipo) {
            OP_COMPRA -> {
                val importe = (num(binding.opCantidad) ?: BigDecimal.ZERO).multiply(num(binding.opPrecio) ?: BigDecimal.ZERO)
                anadirDato(c, getString(R.string.importe), importe.dinero(m))
                val coste = importe.add(num(binding.opComisiones) ?: BigDecimal.ZERO).multiply(cambio)
                anadirDato(c, getString(R.string.coste_fiscal), coste.euros())
            }
            OP_VENTA -> {
                anadirDato(c, getString(R.string.disponibles_ese_dia), textoCantidad(i, previa?.cantidad ?: BigDecimal.ZERO))
                val simulada = Cartera.calcular(datos.inversiones, datos.operaciones.filter { it.uuid != op.uuid } + op)
                val venta = simulada.ventas.firstOrNull { it.operacion.uuid == op.uuid }
                if (venta != null && op.cantidad.aDecimal()?.positivo() == true && op.precio.aDecimal() != null) {
                    anadirDato(c, getString(R.string.valor_transmision), venta.transmision.euros())
                    anadirDato(c, getString(R.string.ganancia_fifo), venta.resultado.eurosConSigno())
                }
            }
            OP_TRASPASO -> {
                anadirDato(c, getString(R.string.disponibles_ese_dia), textoCantidad(i, previa?.cantidad ?: BigDecimal.ZERO))
                val salen = num(binding.opCantidad)
                if (previa != null && salen != null && salen.positivo()) {
                    anadirDato(c, getString(R.string.coste_pasa), costeFifo(previa.lotes.map { it.cantidad to it.coste }, salen).euros())
                }
                anadirDato(c, getString(R.string.tributa), getString(R.string.no_traspaso))
            }
            OP_SPLIT -> {
                val a = num(binding.opCantidad)
                val d = num(binding.opCantidadDestino)
                val hay = previa?.cantidad ?: BigDecimal.ZERO
                if (a != null && d != null && a.positivo() && d.positivo()) {
                    anadirDato(c, getString(R.string.titulos), "${hay.cantidad()} → ${hay.multiply(d).divide(a, java.math.MathContext.DECIMAL128).cantidad()}")
                }
                anadirDato(c, getString(R.string.coste_total), getString(R.string.sin_cambios))
            }
            OP_DIVIDENDO, OP_INTERES -> {
                val bruto = (num(binding.opImporte) ?: BigDecimal.ZERO).multiply(cambio)
                val neto = bruto.subtract((num(binding.opRetOrigen) ?: BigDecimal.ZERO).multiply(cambio))
                    .subtract(num(binding.opRetEspana) ?: BigDecimal.ZERO)
                if (m != "EUR") anadirDato(c, getString(R.string.bruto_euros), bruto.euros())
                anadirDato(c, getString(R.string.neto_cobrado), neto.euros())
            }
            OP_APORTACION, OP_REEMBOLSO -> {
                if (tipo == OP_REEMBOLSO) anadirDato(c, getString(R.string.disponibles_ese_dia), textoCantidad(i, previa?.cantidad ?: BigDecimal.ZERO))
                if (m != "EUR") anadirDato(c, getString(R.string.importe_euros), (num(binding.opImporte) ?: BigDecimal.ZERO).multiply(cambio).euros())
            }
        }
        c.beVisibleIf(c.childCount > 0)
        updateTextColors(c)
    }

    /** Coste de las primeras [cantidad] unidades de unos lotes (cantidad, coste), en orden FIFO. */
    private fun costeFifo(lotes: List<Pair<BigDecimal, BigDecimal>>, cantidad: BigDecimal): BigDecimal {
        var queda = cantidad
        var coste = BigDecimal.ZERO
        for ((q, k) in lotes) {
            if (!queda.positivo()) break
            if (q <= queda) {
                coste = coste.add(k)
                queda = queda.subtract(q)
            } else {
                coste = coste.add(k.multiply(queda).divide(q, java.math.MathContext.DECIMAL128))
                queda = BigDecimal.ZERO
            }
        }
        return coste
    }

    private fun error(texto: String) {
        binding.opError.text = texto
        binding.opError.beVisible()
        binding.opScroll.post { binding.opScroll.fullScroll(View.FOCUS_DOWN) }
    }

    /** Comprueba un campo visible: obligatorio y mayor que cero, u opcional y no negativo. */
    private fun comprobar(e: EditText, campo: Campo, obligatorio: Boolean): Boolean {
        if (campo.visibility != View.VISIBLE) return true
        val texto = e.value.trim()
        val n = texto.aDecimal()
        val bien = when {
            texto.isEmpty() -> !obligatorio
            n == null -> false
            obligatorio -> n.positivo()
            else -> n.signum() >= 0
        }
        if (!bien) error(getString(if (obligatorio) R.string.error_numero_positivo else R.string.error_numero_no_negativo, campo.hint))
        return bien
    }

    private fun guardar() {
        if (!cargada) return
        val i = inv ?: return
        binding.opError.beGone()
        val b = binding
        val bien = comprobar(b.opCantidad, b.opCantidadHint, true) &&
            comprobar(b.opPrecio, b.opPrecioHint, true) &&
            comprobar(b.opImporte, b.opImporteHint, tipo != OP_TRASPASO) &&
            comprobar(b.opComisiones, b.opComisionesHint, false) &&
            comprobar(b.opCantidadDestino, b.opCantidadDestinoHint, true) &&
            comprobar(b.opCambio, b.opCambioHint, true) &&
            comprobar(b.opRetOrigen, b.opRetOrigenHint, false) &&
            comprobar(b.opRetEspana, b.opRetEspanaHint, false)
        if (!bien) return
        if (tipo == OP_TRASPASO && (destinoUuid.isEmpty() || datos.inversion(destinoUuid) == null)) return error(getString(R.string.error_falta_destino))
        val op = leer()
        if (tipo == OP_DIVIDENDO || tipo == OP_INTERES) {
            val cambio = cambio()
            val retenciones = (num(b.opRetOrigen) ?: BigDecimal.ZERO).multiply(cambio).add(num(b.opRetEspana) ?: BigDecimal.ZERO)
            if (retenciones > (num(b.opImporte) ?: BigDecimal.ZERO).multiply(cambio)) return error(getString(R.string.error_retenciones))
        }
        if (tipo == OP_VENTA && (num(b.opComisiones) ?: BigDecimal.ZERO) > (num(b.opCantidad)!!.multiply(num(b.opPrecio)!!))) {
            return error(getString(R.string.error_comisiones_venta))
        }
        // ¿Deja alguna venta, reembolso o traspaso sin participaciones? (esta u otra posterior)
        val actuales = datos.cartera.problemas.map { it.operacion.uuid }.toSet()
        val simulada = Cartera.calcular(datos.inversiones, datos.operaciones.filter { it.uuid != op.uuid } + op)
        val nuevos = simulada.problemas.filter { it.operacion.uuid !in actuales || it.operacion.uuid == op.uuid }
        val propio = nuevos.firstOrNull { it.operacion.uuid == op.uuid }
        if (propio != null) {
            val hay = antes(op)?.cantidad ?: BigDecimal.ZERO
            return error(getString(R.string.error_no_hay, fechaNumerica(op.fecha), textoCantidad(i, hay)))
        }
        val otro = nuevos.firstOrNull()
        if (otro != null) {
            return error(getString(R.string.error_deja_otra, nombreOperacion(otro.operacion.tipo).lowercase(), fechaNumerica(otro.operacion.fecha)))
        }
        val nueva = operacion == null
        Repositorio.cambiar(this, { dao -> if (nueva) dao.insertarOperacion(op) else dao.actualizarOperacion(op) }) {
            toast(R.string.operacion_guardada)
            finish()
        }
    }

    private fun borrar() {
        val op = operacion ?: return
        val actuales = datos.cartera.problemas.map { it.operacion.uuid }.toSet()
        val sin = Cartera.calcular(datos.inversiones, datos.operaciones.filter { it.uuid != op.uuid })
        if (sin.problemas.any { it.operacion.uuid !in actuales }) {
            avisar(getString(R.string.no_se_puede_borrar), getString(R.string.borrar_deja_ventas))
            return
        }
        ConfirmationDialog(
            this, resources.getQuantityString(R.plurals.borrar_operaciones, 1, 1),
            positive = org.fossify.commons.R.string.yes, negative = org.fossify.commons.R.string.no
        ) {
            Repositorio.cambiar(this, { dao -> dao.borrarOperacion(op.uuid, ahora()) }) {
                toast(R.string.operacion_borrada)
                finish()
            }
        }
    }
}
