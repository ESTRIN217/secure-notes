package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.estrin217.tema.AppTheme
import com.estrin217.tema.AppThemes
import com.estrin217.tema.Contrast
import com.estrin217.tema.LocalAppTheme

/**
 * El tema de toda la app (spec 025, RF-162; spec 101; spec 111).
 *
 * Un tema fijo usa su **único** esquema e ignora `darkTheme`; uno adaptativo elige su lado claro u oscuro con
 * `darkTheme`; el dinámico decide entre el claro y el oscuro con `darkTheme` y los colores del sistema. También
 * publica [LocalAppTheme] para que el editor de código y los bloques de nota pinten con el tema sin conocer la
 * preferencia.
 *
 * El `Context` se sigue leyendo solo en la rama dinámica: los temas con colores propios no lo necesitan.
 */
@Composable
fun MyApplicationTheme(
  appTheme: AppTheme = AppThemes.dynamic,
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalAppTheme provides appTheme) {
    MaterialTheme(
      colorScheme = AppThemes.schemeFor(appTheme, darkTheme) ?: dynamicScheme(darkTheme),
      typography = Typography,
      content = content,
    )
  }
}

/** Los colores que le pide al sistema, que es lo único que aquí necesita un `Context`. */
@Composable
private fun dynamicScheme(darkTheme: Boolean): ColorScheme {
  val context = LocalContext.current
  return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

/**
 * El lado real con el que hay que pintar un `isDark` local (spec 101; spec 111).
 *
 * Un tema fijo manda con su propio [AppTheme.isDark]; el adaptativo y el dinámico se lo deciden la esquema que
 * el tema material ya puso, así que se mira su superficie. Así los fondos de nota y los puntos de color del
 * filtro respetan el tema elegido, aunque el modo del sistema esté en el lado contrario.
 */
@Composable
fun currentThemeIsDark(): Boolean {
  val appTheme = LocalAppTheme.current
  return appTheme.isDark ?: (Contrast.relativeLuminance(MaterialTheme.colorScheme.surface) < 0.5)
}
