package com.example.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.components.SquareIconButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import com.example.R

class QuickNoteWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                QuickNoteContent(context)
            }
        }
    }

    @Composable
    private fun QuickNoteContent(context: Context) {
        val size = LocalSize.current
        when (quickWidgetLayout(size.width.value, size.height.value)) {
            QuickWidgetLayout.COMPACT -> CompactPlusLayout(context)
            QuickWidgetLayout.RADIAL -> RadialActionsLayout(context)
            QuickWidgetLayout.ROW -> RowActionsLayout(context)
        }
    }

    @Composable
    private fun CompactPlusLayout(context: Context) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlusButton(context)
        }
    }

    @Composable
    private fun RadialActionsLayout(context: Context) {
        Box(
            modifier = GlanceModifier.fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .appWidgetBackground()
                .cornerRadius(28.dp)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            RadialCorners(context)
            PlusButton(context, modifier = GlanceModifier.size(56.dp))
        }
    }

    @Composable
    private fun RadialCorners(context: Context) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Top) {
                CornerIcon(context, R.drawable.widget_checklist_24px, R.string.block_checklist)
                Spacer(modifier = GlanceModifier.defaultWeight())
                CornerIcon(context, R.drawable.widget_mic_24px, R.string.voice_note_recorder)
            }
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Bottom) {
                CornerIcon(context, R.drawable.widget_draw_24px, R.string.fab_drawing)
                Spacer(modifier = GlanceModifier.defaultWeight())
                CornerIcon(context, R.drawable.widget_camera_24px, R.string.label_option_camera)
            }
        }
    }

    @Composable
    private fun RowActionsLayout(context: Context) {
        Row(
            modifier = GlanceModifier.fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .appWidgetBackground()
                .cornerRadius(24.dp)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Todas las acciones abren nueva nota hasta conectar flujos dedicados (pendiente de spec).
            RowActionTile(
                context, R.drawable.add_24px, R.string.widget_quick_add,
                GlanceTheme.colors.primaryContainer, GlanceTheme.colors.onPrimaryContainer, 28,
                leadingGap = false
            )
            RowActionTile(
                context, R.drawable.widget_checklist_24px, R.string.block_checklist,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16
            )
            RowActionTile(
                context, R.drawable.widget_mic_24px, R.string.voice_note_recorder,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16
            )
            RowActionTile(
                context, R.drawable.widget_draw_24px, R.string.fab_drawing,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16
            )
            RowActionTile(
                context, R.drawable.widget_camera_24px, R.string.label_option_camera,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16
            )
        }
    }

    @Composable
    private fun PlusButton(context: Context, modifier: GlanceModifier = GlanceModifier) {
        SquareIconButton(
            modifier = modifier,
            imageProvider = ImageProvider(R.drawable.add_24px),
            contentDescription = context.getString(R.string.widget_quick_add),
            onClick = actionStartActivity(newNoteIntent(context))
        )
    }

    @Composable
    private fun CornerIcon(context: Context, @DrawableRes icon: Int, @StringRes label: Int) {
        // Todas las acciones abren nueva nota hasta conectar flujos dedicados (pendiente de spec).
        Box(
            modifier = GlanceModifier.size(48.dp).cornerRadius(12.dp)
                .clickable(actionStartActivity(newNoteIntent(context))),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(icon),
                contentDescription = context.getString(label),
                modifier = GlanceModifier.size(24.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)
            )
        }
    }

    @Composable
    private fun RowScope.RowActionTile(
        context: Context,
        @DrawableRes icon: Int,
        @StringRes label: Int,
        background: ColorProvider,
        tint: ColorProvider,
        radiusDp: Int,
        leadingGap: Boolean = true
    ) {
        if (leadingGap) Spacer(modifier = GlanceModifier.width(WIDGET_SURFACE_GAP_DP.dp))
        Box(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                .background(background).cornerRadius(radiusDp.dp)
                .clickable(actionStartActivity(newNoteIntent(context))),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(icon),
                contentDescription = context.getString(label),
                modifier = GlanceModifier.size(24.dp),
                colorFilter = ColorFilter.tint(tint)
            )
        }
    }
}

class QuickNoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickNoteWidget()
}
