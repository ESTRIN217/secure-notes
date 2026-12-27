package com.estrin217.tema.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.estrin217.tema.AppTheme
import com.estrin217.tema.GlassTokens

val LocalFluentGlassState = compositionLocalOf<HazeState?> { null }

@Composable
fun FluentGlassHost(theme: AppTheme, content: @Composable BoxScope.() -> Unit) {
    val glass = theme.glass
    if (glass == null) {
        Box(modifier = Modifier.fillMaxSize(), content = content)
        return
    }
    val haze = rememberHazeState()
    Box(modifier = Modifier.fillMaxSize().fluentMica(glass)) {
        CompositionLocalProvider(LocalFluentGlassState provides haze) {
            content()
        }
    }
}

fun Modifier.fluentMica(glass: GlassTokens): Modifier = drawBehind {
    drawRect(glass.mica)
    drawCircle(glass.blueHalo, size.minDimension * 0.42f, Offset(size.width * 0.72f, size.height * 0.18f))
    drawCircle(glass.tealHalo, size.minDimension * 0.34f, Offset(size.width * 0.18f, size.height * 0.64f))
    drawCircle(glass.purpleHalo, size.minDimension * 0.30f, Offset(size.width * 0.84f, size.height * 0.78f))
}

@Composable
fun Modifier.fluentGlassSource(): Modifier {
    val haze = LocalFluentGlassState.current
    return if (haze == null) this else hazeSource(haze)
}

@Composable
fun Modifier.fluentGlassBar(radiusDp: Int = 20): Modifier {
    val haze = LocalFluentGlassState.current
    return if (haze == null) this else hazeBlur(
        input = HazeInput.Backdrop(haze),
        style = HazeBlurStyle { blurRadius(radiusDp.dp) },
    )
}

@Composable
fun FluentGlassSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
    content: @Composable () -> Unit,
) {
    val haze = LocalFluentGlassState.current
    val themedModifier = if (haze == null) modifier else modifier.hazeBlur(
        input = HazeInput.Backdrop(haze),
        style = HazeBlurStyle { blurRadius(20.dp) },
    )
    Surface(modifier = themedModifier, shape = shape, color = Color.Transparent, content = content)
}
