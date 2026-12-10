# Conserva la información de tipos genéricos que usan algunas librerías
-keepattributes Signature
-keepattributes *Annotation*

# Quita el aviso «You are using a fake version of the app» de Fossify Commons
-assumenosideeffects class org.fossify.commons.extensions.ActivityKt {
    void showModdedAppWarning(org.fossify.commons.activities.BaseSimpleActivity);
}

# La librería nunca comprueba si está instalada la app Thank You de Fossify:
# así no consulta otras apps ni copia de ellas colores ni fuentes
-assumevalues class org.fossify.commons.extensions.ContextKt {
    boolean isThankYouInstalled(android.content.Context) return false;
    boolean isThankYouFontsSupported(android.content.Context) return false;
    boolean canAccessGlobalConfig(android.content.Context) return false;
}
