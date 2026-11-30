package io.github.batutamonio.ginversiones.activities

import android.content.Intent
import android.os.Bundle
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.Fila
import io.github.batutamonio.ginversiones.databinding.ActivityInversionBinding
import io.github.batutamonio.ginversiones.dialogs.pedirNumeros
import io.github.batutamonio.ginversiones.extensions.anadirCifra
import io.github.batutamonio.ginversiones.extensions.anadirDato
import io.github.batutamonio.ginversiones.extensions.anadirFila
import io.github.batutamonio.ginversiones.extensions.anadirSeccion
import io.github.batutamonio.ginversiones.extensions.anadirTexto
import io.github.batutamonio.ginversiones.extensions.detalleOperacion
import io.github.batutamonio.ginversiones.extensions.fechaNumerica
import io.github.batutamonio.ginversiones.extensions.haceCuanto
import io.github.batutamonio.ginversiones.extensions.importeEuros
import io.github.batutamonio.ginversiones.extensions.letraOperacion
import io.github.batutamonio.ginversiones.extensions.lineaGanancia
import io.github.batutamonio.ginversiones.extensions.nombreOperacion
import io.github.batutamonio.ginversiones.extensions.nombreTipo
import io.github.batutamonio.ginversiones.extensions.ROJO_ERROR
import io.github.batutamonio.ginversiones.extensions.textoCantidad
import io.github.batutamonio.ginversiones.extensions.unidades
import io.github.batutamonio.ginversiones.helpers.EXTRA_INVERSION
import io.github.batutamonio.ginversiones.helpers.EXTRA_OPERACION
import io.github.batutamonio.ginversiones.helpers.Repositorio
import io.github.batutamonio.ginversiones.helpers.cantidad
import io.github.batutamonio.ginversiones.helpers.dinero
import io.github.batutamonio.ginversiones.helpers.euros
import io.github.batutamonio.ginversiones.helpers.guardar
import io.github.batutamonio.ginversiones.helpers.paraCampo
import io.github.batutamonio.ginversiones.helpers.precio
import io.github.batutamonio.ginversiones.models.Datos
import io.github.batutamonio.ginversiones.models.Inversion
import io.github.batutamonio.ginversiones.models.OP_DIVIDENDO
import io.github.batutamonio.ginversiones.models.OP_INTERES
import io.github.batutamonio.ginversiones.models.OP_TRASPASO
import io.github.batutamonio.ginversiones.models.ahora
import io.github.batutamonio.ginversiones.models.porUnidades
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

/** Detalle de una inversión: valor, aportado, precio, operaciones y lotes vivos en orden FIFO. */
class InversionActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityInversionBinding::inflate)
    private var datos = Datos()
    private var uuid = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        uuid = intent.getStringExtra(EXTRA_INVERSION) ?: ""
        setupEdgeToEdge(padBottomSystem = listOf(binding.inversionScroll))
        setupMaterialScrollListener(binding.inversionScroll, binding.inversionAppbar)
        binding.inversionToolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.poner_precio -> ponerPrecio()
                R.id.editar -> startActivity(Intent(this, InversionEditActivity::class.java).putExtra(EXTRA_INVERSION, uuid))
                R.id.borrar -> borrar()
            }
            true
        }
        binding.inversionFab.setOnClickListener {
            startActivity(Intent(this, OperacionEditActivity::class.java).putExtra(EXTRA_INVERSION, uuid))
        }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.inversionAppbar, NavigationIcon.Arrow)
        Repositorio.cargar(this) { pintar(it) }
    }

    private fun pintar(nuevos: Datos) {
        datos = nuevos
        val inv = datos.inversion(uuid) ?: run {
            finish()
            return
        }
        val pos = datos.cartera.posicion(uuid) ?: return
        binding.inversionToolbar.title = inv.nombre
        val h = binding.inversionHolder
        h.removeAllViews()

        val linea = if (pos.cerrada) getString(R.string.inversion_cerrada) else lineaGanancia(pos.ganancia, pos.rentabilidad)
        anadirCifra(h, getString(R.string.valor_actual), pos.valor.euros(), linea, if (pos.cerrada) null else pos.ganancia.signum() >= 0)
        anadirDato(h, getString(R.string.aportado), pos.coste.euros())
        anadirDato(h, getString(if (porUnidades(inv.tipo)) R.string.cantidad else R.string.importe_invertido), textoCantidad(inv, pos.cantidad))
        anadirDato(h, getString(R.string.precio_etiqueta), textoPrecio(inv))
        val datosInv = listOf(nombreTipo(inv.tipo), datos.nombreEntidad(inv.entidadUuid), inv.moneda, inv.isin, inv.ticker).filter { it.isNotEmpty() }
        anadirDato(h, getString(R.string.datos), datosInv.joinToString(" · "))
        if (inv.notas.isNotBlank()) anadirDato(h, getString(R.string.notas), inv.notas)

        val problemas = datos.cartera.problemas.filter { it.operacion.inversionUuid == uuid }
        problemas.forEach { p ->
            anadirTexto(h, getString(R.string.problema_detalle, fechaNumerica(p.operacion.fecha), p.faltan.cantidad()), ROJO_ERROR)
        }

        // Operaciones
        val ops = datos.operacionesDe(uuid)
        anadirSeccion(h, getString(R.string.operaciones))
        if (ops.isEmpty()) {
            anadirTexto(h, getString(R.string.sin_operaciones))
        }
        val conProblema = problemas.map { it.operacion.uuid }.toSet()
        ops.forEach { op ->
            val importe = importeEuros(op)
            val cobro = op.tipo == OP_DIVIDENDO || op.tipo == OP_INTERES
            anadirFila(
                h, Fila(
                    id = op.uuid,
                    titulo = nombreOperacion(op.tipo) + if (op.inversionUuid != uuid) " · " + getString(R.string.entrante) else "",
                    subtitulo = detalleOperacion(op, datos, uuid),
                    derecha = importe?.let { (if (cobro) "+" else "") + it.euros() } ?: "",
                    avatarTexto = letraOperacion(op.tipo),
                    derechaVerde = cobro,
                    derechaMal = op.uuid in conProblema
                )
            ) {
                startActivity(Intent(this, OperacionEditActivity::class.java).putExtra(EXTRA_OPERACION, op.uuid))
            }
        }

        // Lotes vivos
        if (pos.lotes.isNotEmpty()) {
            anadirSeccion(h, getString(R.string.lotes_fifo))
            pos.lotes.forEachIndexed { i, l ->
                val sub = textoCantidad(inv, l.cantidad) + if (l.deTraspaso) " · " + getString(R.string.de_traspaso) else ""
                anadirFila(h, Fila(id = "lote$i", titulo = fechaNumerica(l.fecha), subtitulo = sub, derecha = l.coste.euros(), avatarTexto = "${i + 1}")) {}
            }
        }
        updateTextColors(h)
    }

    /** «40,9616 € · hoy», «del 14/03/2026 (última compra)» o «sin precio». */
    private fun textoPrecio(inv: Inversion): String {
        val pos = datos.cartera.posicion(inv.uuid) ?: return ""
        val p = pos.precio ?: return getString(R.string.sin_precio)
        val valor = if (porUnidades(inv.tipo)) p.precio(inv.moneda) else p.dinero(inv.moneda)
        val cuando = when {
            pos.precioFecha > 0L -> haceCuanto(pos.precioFecha)
            pos.precioDeOperacion.isNotEmpty() -> getString(R.string.de_la_operacion, fechaNumerica(pos.precioDeOperacion))
            else -> ""
        }
        val cambio = if (inv.moneda != "EUR" && inv.cambio.isNotEmpty()) " · " + getString(R.string.cambio_x, inv.cambio.paraCampo()) else ""
        return listOf(valor, cuando).filter { it.isNotEmpty() }.joinToString(" · ") + cambio
    }

    /** Precio manual (por unidad, o valor total en las de importe) y, en otra moneda, el cambio. */
    private fun ponerPrecio() {
        val inv = datos.inversion(uuid) ?: return
        val pos = datos.cartera.posicion(uuid)
        val etiqueta = if (porUnidades(inv.tipo)) getString(R.string.precio_por, unidades(inv.tipo), inv.moneda) else getString(R.string.valor_actual_en, inv.moneda)
        val inicial = (inv.precio.ifEmpty { pos?.precio?.guardar() ?: "" }).paraCampo()
        val etiquetaCambio = if (inv.moneda != "EUR") getString(R.string.cambio_a_euros, inv.moneda) else null
        pedirNumeros(getString(R.string.poner_precio), etiqueta, inicial, etiquetaCambio, inv.cambio.paraCampo()) { precio, cambio ->
            val nueva = inv.copy(
                precio = precio.guardar(),
                precioFecha = ahora(),
                cambio = cambio?.guardar() ?: inv.cambio,
                modificado = ahora()
            )
            Repositorio.cambiar(this, { dao -> dao.actualizarInversion(nueva) }) {
                toast(R.string.precio_guardado)
                pintar(it)
            }
        }
    }

    private fun borrar() {
        val inv = datos.inversion(uuid) ?: return
        val traspasos = datos.operaciones.count { it.tipo == OP_TRASPASO && (it.destinoUuid == uuid || it.inversionUuid == uuid) }
        val mensaje = getString(R.string.borrar_inversion_mensaje, inv.nombre) +
            if (traspasos > 0) "\n\n" + getString(R.string.borrar_inversion_traspasos) else ""
        ConfirmationDialog(this, mensaje, positive = org.fossify.commons.R.string.yes, negative = org.fossify.commons.R.string.no) {
            val momento = ahora()
            Repositorio.cambiar(this, { dao ->
                dao.borrarOperacionesDe(uuid, momento)
                dao.borrarInversion(uuid, momento)
            }) {
                toast(R.string.inversion_borrada)
                finish()
            }
        }
    }
}
