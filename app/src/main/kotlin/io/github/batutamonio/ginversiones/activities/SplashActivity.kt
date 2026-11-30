package io.github.batutamonio.ginversiones.activities

import android.content.Intent
import android.os.Bundle
import io.github.batutamonio.ginversiones.extensions.config
import org.fossify.commons.activities.BaseSplashActivity

class SplashActivity : BaseSplashActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Antes que nada: tema oscuro y verde del icono la primera vez (no el de Material You)
        config.aplicarTemaInicial()
        super.onCreate(savedInstanceState)
    }

    override fun initActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
