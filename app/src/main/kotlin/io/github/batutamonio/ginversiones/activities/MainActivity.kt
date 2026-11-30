package io.github.batutamonio.ginversiones.activities

import android.content.Intent
import android.os.Bundle
import androidx.viewpager.widget.ViewPager
import io.github.batutamonio.ginversiones.BuildConfig
import io.github.batutamonio.ginversiones.R
import io.github.batutamonio.ginversiones.adapters.ViewPagerAdapter
import io.github.batutamonio.ginversiones.databinding.ActivityMainBinding
import io.github.batutamonio.ginversiones.dialogs.Opcion
import io.github.batutamonio.ginversiones.dialogs.elegir
import io.github.batutamonio.ginversiones.extensions.config
import io.github.batutamonio.ginversiones.extensions.nombreTipo
import io.github.batutamonio.ginversiones.helpers.Cartera
import io.github.batutamonio.ginversiones.helpers.EXTRA_INVERSION
import io.github.batutamonio.ginversiones.helpers.EXTRA_OPERACION
import io.github.batutamonio.ginversiones.helpers.NUM_PESTANAS
import io.github.batutamonio.ginversiones.helpers.Repositorio
import io.github.batutamonio.ginversiones.models.Datos
import io.github.batutamonio.ginversiones.models.ahora
import org.fossify.commons.databinding.BottomTablayoutItemBinding
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.onTabSelectionChanged
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateBottomTabItemColors
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding

class MainActivity : SimpleActivity() {
    override var isSearchBarEnabled = true

    private val binding by viewBinding(ActivityMainBinding::inflate)
    var datos = Datos()
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        config.aplicarTemaInicial()
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        appLaunched(BuildConfig.APPLICATION_ID)
        configurarMenu()
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.mainTabsHolder))
        configurarPestanas()
        binding.viewPager.adapter = ViewPagerAdapter(this)
        binding.viewPager.offscreenPageLimit = NUM_PESTANAS - 1
        binding.viewPager.addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
            override fun onPageSelected(position: Int) {
                binding.mainTabsHolder.getTabAt(position)?.select()
                adaptador()?.todos()?.forEach { it.finishActMode() }
                if (binding.mainMenu.isSearchOpen) binding.mainMenu.closeSearch()
                actualizarBusqueda()
            }
        })
        binding.viewPager.currentItem = config.ultimaPestana.coerceIn(0, NUM_PESTANAS - 1)
        actualizarBusqueda()
    }

    override fun onResume() {
        super.onResume()
        binding.mainMenu.updateColors()
        updateTextColors(binding.mainHolder)
        colorearPestanas()
        val texto = getProperTextColor()
        val primario = getProperPrimaryColor()
        adaptador()?.todos()?.forEach { it.setupColors(texto, primario) }
        Repositorio.cargar(this) { pintar(it) }
    }

    override fun onPause() {
        super.onPause()
        config.ultimaPestana = binding.viewPager.currentItem
    }

    override fun onBackPressedCompat(): Boolean {
        return if (binding.mainMenu.isSearchOpen) {
            binding.mainMenu.closeSearch()
            true
        } else {
            false
        }
    }

    private fun adaptador() = binding.viewPager.adapter as? ViewPagerAdapter

    fun pintar(nuevos: Datos) {
        datos = nuevos
        adaptador()?.todos()?.forEach { it.mostrar(datos) }
        val consulta = binding.mainMenu.getCurrentQuery()
        if (consulta.isNotEmpty()) adaptador()?.en(binding.viewPager.currentItem)?.buscar(consulta)
    }

    // ---------- Menú y pestañas ----------

    private fun configurarMenu() {
        val barra = binding.mainMenu.requireToolbar()
        barra.inflateMenu(R.menu.menu_main)
        binding.mainMenu.toggleHideOnScroll(false)
        binding.mainMenu.setupMenu()
        // La búsqueda filtra la pestaña que se está viendo
        binding.mainMenu.onSearchTextChangedListener = { texto ->
            adaptador()?.en(binding.viewPager.currentItem)?.buscar(texto)
        }
        binding.mainMenu.onSearchClosedListener = {
            adaptador()?.todos()?.forEach { it.buscar("") }
        }
        barra.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.ajustes -> startActivity(Intent(this, AjustesActivity::class.java))
                R.id.acerca_de -> startActivity(Intent(this, AcercaDeActivity::class.java))
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
    }

    private fun actualizarBusqueda() {
        val pestana = resources.getStringArray(R.array.pestanas)[binding.viewPager.currentItem].lowercase()
        binding.mainMenu.updateHintText(getString(R.string.buscar_en, pestana))
    }

    private fun configurarPestanas() {
        val iconos = listOf(
            R.drawable.ic_resumen_vector,
            R.drawable.ic_cartera_vector,
            R.drawable.ic_movimientos_vector,
            R.drawable.ic_renta_vector
        )
        val textos = resources.getStringArray(R.array.pestanas)
        binding.mainTabsHolder.removeAllTabs()
        iconos.forEachIndexed { i, icono ->
            binding.mainTabsHolder.newTab().setCustomView(org.fossify.commons.R.layout.bottom_tablayout_item).apply {
                val item = BottomTablayoutItemBinding.bind(customView!!)
                item.tabItemIcon.setImageDrawable(resources.getColoredDrawableWithColor(icono, getProperTextColor()))
                item.tabItemLabel.text = textos[i]
                binding.mainTabsHolder.addTab(this)
            }
        }
        binding.mainTabsHolder.onTabSelectionChanged(
            tabUnselectedAction = { updateBottomTabItemColors(it.customView, false) },
            tabSelectedAction = {
                binding.viewPager.currentItem = it.position
                updateBottomTabItemColors(it.customView, true)
            }
        )
    }

    private fun colorearPestanas() {
        for (i in 0 until binding.mainTabsHolder.tabCount) {
            updateBottomTabItemColors(binding.mainTabsHolder.getTabAt(i)?.customView, i == binding.viewPager.currentItem)
        }
        binding.mainTabsHolder.setBackgroundColor(getBottomNavigationBackgroundColor())
    }

    // ---------- Acciones ----------

    fun nuevaInversion() {
        startActivity(Intent(this, InversionEditActivity::class.java))
    }

    fun abrirInversion(uuid: String) {
        startActivity(Intent(this, InversionActivity::class.java).putExtra(EXTRA_INVERSION, uuid))
    }

    /** Nueva operación: primero se elige la inversión. */
    fun nuevaOperacion() {
        if (datos.inversiones.isEmpty()) {
            toast(R.string.primero_una_inversion)
            nuevaInversion()
            return
        }
        val opciones = datos.inversiones.map { inv ->
            Opcion(inv.nombre, inv.uuid, listOf(nombreTipo(inv.tipo), datos.nombreEntidad(inv.entidadUuid)).filter { it.isNotEmpty() }.joinToString(" · "))
        }
        elegir(getString(R.string.elegir_inversion), opciones, null) { o ->
            startActivity(Intent(this, OperacionEditActivity::class.java).putExtra(EXTRA_INVERSION, o.valor))
        }
    }

    fun editarOperacion(uuid: String) {
        startActivity(Intent(this, OperacionEditActivity::class.java).putExtra(EXTRA_OPERACION, uuid))
    }

    /** Borra operaciones tras confirmarlo, salvo que dejen ventas posteriores sin participaciones. */
    fun borrarOperaciones(ids: List<String>) {
        if (ids.isEmpty()) return
        val quedan = datos.operaciones.filter { it.uuid !in ids }
        val antes = datos.cartera.problemas.map { it.operacion.uuid }.toSet()
        val despues = Cartera.calcular(datos.inversiones, quedan).problemas.map { it.operacion.uuid }.toSet()
        if ((despues - antes).isNotEmpty()) {
            avisar(getString(R.string.no_se_puede_borrar), getString(R.string.borrar_deja_ventas))
            return
        }
        ConfirmationDialog(
            this, resources.getQuantityString(R.plurals.borrar_operaciones, ids.size, ids.size),
            positive = org.fossify.commons.R.string.yes, negative = org.fossify.commons.R.string.no
        ) {
            val momento = ahora()
            Repositorio.cambiar(this, { dao -> ids.forEach { dao.borrarOperacion(it, momento) } }) { pintar(it) }
        }
    }
}
