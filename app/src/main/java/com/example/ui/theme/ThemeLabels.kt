package com.example.ui.theme

import com.estrin217.tema.AppTheme
import com.example.R

/**
 * El nombre visible de cada tema (spec 025, D9, RNF-102; spec 101).
 *
 * Vive en `:app` y no en `:tema` porque son palabras de la interfaz, y las palabras de la interfaz salen de los
 * `strings.xml` de `:app` —los nueve idiomas están aquí— mientras que el módulo del catálogo es solo datos. La
 * consecuencia buscada es que el catálogo no tenga ni un recurso: catorce claves en el sitio donde ya viven las
 * otras cadenas.
 *
 * Es una función pura con catorce entradas: el selector la puede probar sin montar nada.
 */
fun labelRes(theme: AppTheme): Int = when (theme.id) {
    "dynamic" -> R.string.theme_dynamic
    "default" -> R.string.theme_default
    "vscode_dark" -> R.string.theme_vscode_dark
    "one_dark" -> R.string.theme_one_dark
    "monokai" -> R.string.theme_monokai
    "github_light" -> R.string.theme_github_light
    "light" -> R.string.theme_light
    "tokyo_night" -> R.string.theme_tokyo_night
    "dracula" -> R.string.theme_dracula
    "nord" -> R.string.theme_nord
    "solarized_dark" -> R.string.theme_solarized_dark
    "github_dark" -> R.string.theme_github_dark
    "black_amoled" -> R.string.theme_black_amoled
    "windows_11_fluent" -> R.string.theme_windows_11_fluent
    else -> error(
        "el tema '${theme.id}' no tiene nombre. El catálogo tiene catorce temas y este no es uno de ellos: " +
            "o falta la entrada aquí, o sobra en AppThemes.",
    )
}
