package com.estrin217.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Un tema de la app: un identificador y, si es fijo, un único lado con sus colores (spec 025, spec 101).
 *
 * Un tema fijo lleva **un solo** [ColorScheme], su [isDark] explícito y su [syntax]; no tiene dos lados que
 * el ajuste de modo pueda invertir. Un tema dinámico ([isDynamic]) no lleva nada de eso y sigue al sistema.
 *
 * De ahí los nulos y el `require` del constructor: las dos formas no se mezclan.
 */
data class AppTheme(
    val id: String,
    val isDynamic: Boolean = false,
    val isDark: Boolean? = null,
    val scheme: ColorScheme? = null,
    val syntax: SyntaxTheme? = null,
    val glass: GlassTokens? = null,
) {
    init {
        val vacio = isDark == null && scheme == null && syntax == null && glass == null
        val completo = isDark != null && scheme != null && syntax != null
        require(if (isDynamic) vacio else completo) {
            "el tema '$id' está a medias: un tema fijo lleva un solo esquema, su lado y la paleta, y uno " +
                "dinámico ninguno (dinámico=$isDynamic, oscuro=${isDark != null}, esquema=${scheme != null}, " +
                "paleta=${syntax != null})"
        }
    }
}

/**
 * Los catorce temas de la app (spec 025, RF-160; spec 101; spec 107).
 *
 * Los seis de siempre conservan su orden e identificador. Los siete nuevos vienen de los temas Material de
 * Terminal; `one_dark` y `monokai` no se duplican y `md3_expressive` lo cubre `dynamic`. `default`, que era
 * el único con dos esquemas escritos a mano, se queda con su lado claro; los demás fijos eligen el lado que
 * ya describía su nombre o su paleta.
 */
object AppThemes {

    /** El tema del sistema: sin colores propios, se los pide a Android. */
    val dynamic = AppTheme(id = "dynamic", isDynamic = true)

    /** El morado de la app antes de la spec 025, con un único esquema claro. */
    val default = AppTheme(
        id = "default",
        isDark = false,
        scheme = lightColorScheme(primary = PURPLE_40, secondary = PURPLE_GREY_40, tertiary = PINK_40),
        syntax = SyntaxThemes.Standard,
    )

    val vscodeDark = AppTheme(
        id = "vscode_dark",
        isDark = true,
        scheme = VSCodePalettes.darkModern(),
        syntax = SyntaxThemes.VSCodeDark,
    )

    val oneDark = fixed(
        id = "one_dark",
        isDark = true,
        seeds = ThemeSeeds(primary = Color(0xFF89B4FA), secondary = Color(0xFF94E2D5), tertiary = Color(0xFFF9E2AF)),
        syntax = SyntaxThemes.OneDark,
    )

    val monokai = fixed(
        id = "monokai",
        isDark = true,
        seeds = ThemeSeeds(primary = Color(0xFFF92672), secondary = Color(0xFFA6E22E), tertiary = Color(0xFFE6DB74)),
        syntax = SyntaxThemes.Monokai,
    )

    val githubLight = fixed(
        id = "github_light",
        isDark = false,
        seeds = ThemeSeeds(primary = Color(0xFF0969DA), secondary = Color(0xFF8250DF), tertiary = Color(0xFF1A7F37)),
        syntax = SyntaxThemes.GitHubLight,
    )

    val light = AppTheme(
        id = "light",
        isDark = false,
        scheme = TerminalPalettes.light(),
        syntax = SyntaxThemes.Light,
    )

    val tokyoNight = AppTheme(
        id = "tokyo_night",
        isDark = true,
        scheme = TerminalPalettes.tokyoNight(),
        syntax = SyntaxThemes.TokyoNight,
    )

    val dracula = AppTheme(
        id = "dracula",
        isDark = true,
        scheme = TerminalPalettes.dracula(),
        syntax = SyntaxThemes.Dracula,
    )

    val nord = AppTheme(
        id = "nord",
        isDark = true,
        scheme = TerminalPalettes.nord(),
        syntax = SyntaxThemes.Nord,
    )

    val solarizedDark = AppTheme(
        id = "solarized_dark",
        isDark = true,
        scheme = TerminalPalettes.solarizedDark(),
        syntax = SyntaxThemes.SolarizedDark,
    )

    val githubDark = AppTheme(
        id = "github_dark",
        isDark = true,
        scheme = TerminalPalettes.githubDark(),
        syntax = SyntaxThemes.GitHubDark,
    )

    val blackAmoled = AppTheme(
        id = "black_amoled",
        isDark = true,
        scheme = TerminalPalettes.blackAmoled(),
        syntax = SyntaxThemes.BlackAmoled,
    )
    val windows11Fluent = AppTheme(
        id = "windows_11_fluent",
        isDark = false,
        scheme = Fluent2Palettes.light(),
        syntax = SyntaxThemes.Fluent2,
        glass = Fluent2Glass.tokens,
    )

    /** El catálogo, en el orden en que se pintan en el selector de Ajustes. */
    val all = listOf(
        dynamic, default, vscodeDark, oneDark, monokai, githubLight,
        light, tokyoNight, dracula, nord, solarizedDark, githubDark, blackAmoled,
        windows11Fluent,
    )

    /**
     * El tema de un identificador guardado, o el dinámico si no se sabe cuál (RF-165).
     *
     * No lanza ni con `null` ni con basura: un identificador de otra versión o corrupto tiene que dejar la app con
     * el tema de siempre, no con una pantalla en negro.
     */
    fun byId(id: String?): AppTheme = all.firstOrNull { it.id == id } ?: dynamic

    /** El esquema del tema fijo, o `null` si el tema se lo deja al sistema (RF-161, spec 101). */
    fun schemeFor(theme: AppTheme): ColorScheme? = theme.scheme

    /**
     * La paleta con la que se pinta el editor de código (RF-166).
     *
     * El editor se pinta entero con su paleta —fondo, canal, línea activa—, así que necesita una paleta completa.
     * Un tema sin colores propios no puede tenerla, y la del editor de siempre es la que se ve hoy.
     */
    fun editorPalette(theme: AppTheme): SyntaxTheme = theme.syntax ?: SyntaxThemes.VSCodeDark

    /**
     * La paleta con la que se pinta un bloque de código dentro de una nota (RF-167, RF-168).
     *
     * No es la del editor: un bloque no tiene fondo propio ni línea activa, así que suelta las superficies y deja
     * que las ponga el tema Material de la pantalla. Y cuando el tema no trae paleta, cae a la del bloque de
     * siempre, que es distinta de la del editor a propósito: son dos superficies que ya se veían de dos maneras.
     */
    fun notePalette(theme: AppTheme): SyntaxTheme =
        (theme.syntax ?: SyntaxThemes.Standard).forNoteBlock()

    /** Un tema fijo generado: su único esquema sale de las tres semillas, una vez, al cargarse el catálogo. */
    private fun fixed(id: String, isDark: Boolean, seeds: ThemeSeeds, syntax: SyntaxTheme) = AppTheme(
        id = id,
        isDark = isDark,
        scheme = TonalScheme.scheme(seeds, dark = isDark),
        syntax = syntax,
    )
}

// Los morados de siempre, los de `app/ui/theme/Color.kt` antes de la spec 025. Moverlos aquí es parte del cambio:
// el catálogo de la app no puede vivir a medias en dos módulos.
private val PURPLE_40 = Color(0xFF6650A4)
private val PURPLE_GREY_40 = Color(0xFF625B71)
private val PINK_40 = Color(0xFF7D5260)
