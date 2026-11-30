package io.github.batutamonio.ginversiones.activities

import android.os.Bundle
import io.github.batutamonio.ginversiones.BuildConfig
import io.github.batutamonio.ginversiones.databinding.ActivityAcercaDeBinding
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

/** Pantalla «Acerca de» propia, como en GSalud: versión, paquete y licencia. */
class AcercaDeActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityAcercaDeBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.acercaScroll))
        setupMaterialScrollListener(binding.acercaScroll, binding.acercaAppbar)
        binding.acercaVersionLabel.text = getString(org.fossify.commons.R.string.version_placeholder, BuildConfig.VERSION_NAME)
        binding.acercaVersionPaquete.text = packageName
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.acercaAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.acercaScroll)
        binding.acercaSeccionOtros.setTextColor(getProperPrimaryColor())
    }
}
