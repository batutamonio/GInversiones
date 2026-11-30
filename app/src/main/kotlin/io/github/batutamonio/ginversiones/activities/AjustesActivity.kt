package io.github.batutamonio.ginversiones.activities

import android.os.Bundle
import io.github.batutamonio.ginversiones.databinding.ActivityAjustesBinding
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

/** Ajustes. De momento, Personalizar colores; precios, copias y sincronización llegan después. */
class AjustesActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityAjustesBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.ajustesScroll))
        setupMaterialScrollListener(binding.ajustesScroll, binding.ajustesAppbar)
        binding.ajustesColoresHolder.setOnClickListener { abrirPersonalizarColores() }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.ajustesAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.ajustesHolder)
        binding.ajustesSeccionColores.setTextColor(getProperPrimaryColor())
    }
}
