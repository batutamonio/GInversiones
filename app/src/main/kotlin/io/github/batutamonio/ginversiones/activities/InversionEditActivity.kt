package io.github.batutamonio.ginversiones.activities

import android.os.Bundle
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.databinding.ActivityInversionEditBinding
import io.github.batutamonio.ginversiones.dialogs.Opcion
import io.github.batutamonio.ginversiones.dialogs.elegir
import io.github.batutamonio.ginversiones.dialogs.pedirTexto
import io.github.batutamonio.ginversiones.extensions.nombreTipo
import io.github.batutamonio.ginversiones.helpers.EXTRA_INVERSION
import io.github.batutamonio.ginversiones.helpers.Repositorio
import io.github.batutamonio.ginversiones.models.Datos
import io.github.batutamonio.ginversiones.models.Entidad
import io.github.batutamonio.ginversiones.models.Inversion
import io.github.batutamonio.ginversiones.models.OP_TRASPASO
import io.github.batutamonio.ginversiones.models.TIPOS_INVERSION
import io.github.batutamonio.ginversiones.models.TIPO_FONDOS
import io.github.batutamonio.ginversiones.models.ahora
import io.github.batutamonio.ginversiones.models.operacionesDe
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

/** Nueva inversión o editar una: nombre, tipo, entidad, moneda, ISIN, ticker y notas. */
class InversionEditActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityInversionEditBinding::inflate)
    private var datos = Datos()
    private var inversion: Inversion? = null
    private var cargada = false
    private var tipo = TIPO_FONDOS
    private var entidadUuid = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.inversionScroll))
        setupMaterialScrollListener(binding.inversionScroll, binding.inversionAppbar)
        binding.inversionToolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.guardar) guardar()
            true
        }
        binding.inversionTipo.setOnClickListener { elegirTipo() }
        binding.inversionEntidad.setOnClickListener { elegirEntidad() }
        Repositorio.cargar(this) { preparar(it) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.inversionAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.inversionHolder)
    }

    private fun preparar(nuevos: Datos) {
        datos = nuevos
        val uuid = intent.getStringExtra(EXTRA_INVERSION)
        inversion = datos.inversion(uuid)
        if (uuid != null && inversion == null) {
            finish()
            return
        }
        binding.inversionToolbar.title = getString(if (inversion == null) R.string.nueva_inversion else R.string.editar_inversion)
        inversion?.let { i ->
            binding.inversionNombre.setText(i.nombre)
            binding.inversionMoneda.setText(i.moneda)
            binding.inversionIsin.setText(i.isin)
            binding.inversionTicker.setText(i.ticker)
            binding.inversionNotas.setText(i.notas)
            tipo = i.tipo
            entidadUuid = i.entidadUuid
        } ?: run {
            binding.inversionMoneda.setText("EUR")
            // Una sola entidad: se propone esa
            if (datos.entidades.size == 1) entidadUuid = datos.entidades[0].uuid
        }
        cargada = true
        pintar()
    }

    private fun pintar() {
        binding.inversionTipo.setText(nombreTipo(tipo))
        binding.inversionEntidad.setText(datos.nombreEntidad(entidadUuid))
        updateTextColors(binding.inversionHolder)
    }

    private fun elegirTipo() {
        val opciones = TIPOS_INVERSION.map { Opcion(nombreTipo(it), it.toString()) }
        elegir(getString(R.string.tipo), opciones, tipo.toString()) {
            tipo = it.valor.toInt()
            pintar()
        }
    }

    private fun elegirEntidad() {
        val opciones = datos.entidades.map { Opcion(it.nombre, it.uuid) }
        elegir(getString(R.string.entidad), opciones, entidadUuid, getString(R.string.nueva_entidad), { nuevaEntidad() }) {
            entidadUuid = it.valor
            pintar()
        }
    }

    private fun nuevaEntidad() {
        pedirTexto(getString(R.string.nueva_entidad), getString(R.string.nombre)) { nombre ->
            val existente = datos.entidades.firstOrNull { it.nombre.equals(nombre, ignoreCase = true) }
            if (existente != null) {
                entidadUuid = existente.uuid
                pintar()
                return@pedirTexto
            }
            val nueva = Entidad(nombre = nombre)
            Repositorio.cambiar(this, { dao -> dao.insertarEntidad(nueva) }) {
                datos = it
                entidadUuid = nueva.uuid
                pintar()
            }
        }
    }

    private fun error(texto: String) {
        binding.inversionError.text = texto
        binding.inversionError.beVisible()
        binding.inversionScroll.post { binding.inversionScroll.fullScroll(android.view.View.FOCUS_DOWN) }
    }

    private fun guardar() {
        if (!cargada) return
        binding.inversionError.beGone()
        val nombre = binding.inversionNombre.value.trim()
        val moneda = binding.inversionMoneda.value.trim().uppercase().ifEmpty { "EUR" }
        val isin = binding.inversionIsin.value.trim().uppercase().replace(" ", "")
        val ticker = binding.inversionTicker.value.trim().uppercase()
        val anterior = inversion
        val ops = if (anterior == null) emptyList() else datos.operaciones.filter { it.inversionUuid == anterior.uuid || it.destinoUuid == anterior.uuid }
        when {
            nombre.isEmpty() -> return error(getString(R.string.error_falta_nombre))
            !Regex("[A-Z]{3}").matches(moneda) -> return error(getString(R.string.error_moneda))
            isin.isNotEmpty() && !Regex("[A-Z]{2}[A-Z0-9]{9}[0-9]").matches(isin) -> return error(getString(R.string.error_isin))
            anterior != null && ops.isNotEmpty() && moneda != anterior.moneda -> return error(getString(R.string.error_cambiar_moneda))
            anterior != null && ops.any { it.inversionUuid == anterior.uuid && it.tipo !in operacionesDe(tipo) } ->
                return error(getString(R.string.error_cambiar_tipo))
            anterior != null && tipo != TIPO_FONDOS && ops.any { it.tipo == OP_TRASPASO } -> return error(getString(R.string.error_cambiar_tipo))
        }
        val guardada = (anterior ?: Inversion(nombre = "", tipo = tipo)).copy(
            nombre = nombre,
            tipo = tipo,
            entidadUuid = entidadUuid,
            moneda = moneda,
            isin = isin,
            ticker = ticker,
            notas = binding.inversionNotas.value.trim(),
            modificado = ahora()
        )
        Repositorio.cambiar(this, { dao -> if (anterior == null) dao.insertarInversion(guardada) else dao.actualizarInversion(guardada) }) {
            toast(R.string.inversion_guardada)
            finish()
        }
    }
}
