package io.github.batutamonio.ginversiones.helpers

import android.content.Context
import org.fossify.commons.helpers.BaseConfig

class Config(context: Context) : BaseConfig(context) {
    companion object {
        fun newInstance(context: Context) = Config(context)
    }

    var ultimaPestana: Int
        get() = prefs.getInt(ULTIMA_PESTANA, TAB_RESUMEN)
        set(valor) = prefs.edit().putInt(ULTIMA_PESTANA, valor).apply()

    /** Cómo se agrupa la pestaña Inversiones: tipo, entidad o moneda. */
    var grupoInversiones: Int
        get() = prefs.getInt(GRUPO_INVERSIONES, GRUPO_TIPO)
        set(valor) = prefs.edit().putInt(GRUPO_INVERSIONES, valor).apply()

    /** Cómo se reparte el Resumen: tipo, entidad o moneda. */
    var grupoResumen: Int
        get() = prefs.getInt(GRUPO_RESUMEN, GRUPO_TIPO)
        set(valor) = prefs.edit().putInt(GRUPO_RESUMEN, valor).apply()

    /**
     * Las apps Fossify empiezan con el tema «Sistema» (Material You). GInversiones empieza con el
     * tema oscuro y el verde de su icono. Se aplica una sola vez: lo que se elija después en
     * Personalizar colores se respeta.
     */
    fun aplicarTemaInicial() {
        if (prefs.getBoolean(TEMA_INICIAL, false)) return
        isSystemThemeEnabled = false
        prefs.edit().putBoolean(TEMA_INICIAL, true).apply()
    }
}
