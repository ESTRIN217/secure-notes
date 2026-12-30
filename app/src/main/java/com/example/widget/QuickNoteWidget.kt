package com.example.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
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
            QuickWidgetLayout.RADIAL -> RadialActionsLayout(context, size.width, size.height)
            QuickWidgetLayout.PILL -> PillActionsLayout(context, size.height)
            QuickWidgetLayout.ROW -> RowActionsLayout(context)
        }
    }

    @Composable
    private fun PillActionsLayout(context: Context, height: Dp) {
        val iconSize = (height * 0.32f).coerceIn(30.dp, 40.dp)
        val plusSize = (height * 0.36f).coerceIn(32.dp, 44.dp)
        Row(
            modifier = GlanceModifier.fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .appWidgetBackground()
                .cornerRadius(999.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleActionButton(
                context, R.drawable.lightbulb, R.string.widget_quick_add, iconSize,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant
            )
            Text(
                text = context.getString(R.string.app_name),
                modifier = GlanceModifier.defaultWeight().padding(horizontal = 4.dp),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                ),
                maxLines = 2
            )
            CircleActionButton(
                context, R.drawable.add_24px, R.string.widget_quick_add, plusSize,
                GlanceTheme.colors.primary, GlanceTheme.colors.onPrimary
            )
        }
    }

    @Composable
    private fun CircleActionButton(
        context: Context,
        @DrawableRes icon: Int,
        @StringRes label: Int,
        size: Dp,
        background: ColorProvider,
        tint: ColorProvider
    ) {
        Box(
            modifier = GlanceModifier.size(size)
                .background(background).cornerRadius(size / 2)
                .clickable(actionStartActivity(newNoteIntent(context))),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(icon),
                contentDescription = context.getString(label),
                modifier = GlanceModifier.size((size * 0.52f).coerceIn(18.dp, 24.dp)),
                colorFilter = ColorFilter.tint(tint)
            )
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
    private fun RadialActionsLayout(context: Context, width: Dp, height: Dp) {
        val cookieSize = minOf(width, height).coerceAtLeast(120.dp)
        val innerPadding = (cookieSize * 0.10f).coerceIn(12.dp, 24.dp)
        val plusSize = (cookieSize * 0.28f).coerceIn(44.dp, 64.dp)

        Box(
            modifier = GlanceModifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .size(cookieSize)
                    .appWidgetBackground(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.widget_radial_cookie),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.widgetBackground)
                )
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    RadialCorners(context)
                    PlusButton(context, modifier = GlanceModifier.size(plusSize))
                }
            }
        }
    }

    @Composable
    private fun RadialCorners(context: Context) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Top
            ) {
                CornerIcon(context, R.drawable.check_box, R.string.block_checklist, QuickWidgetAction.TASK_LIST)
                Spacer(modifier = GlanceModifier.defaultWeight())
                CornerIcon(context, R.drawable.mic, R.string.voice_note_recorder, QuickWidgetAction.AUDIO)
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Bottom
            ) {
                CornerIcon(context, R.drawable.draw, R.string.fab_drawing, QuickWidgetAction.DRAWING)
                Spacer(modifier = GlanceModifier.defaultWeight())
                CornerIcon(context, R.drawable.photo_camera, R.string.label_option_camera, QuickWidgetAction.CAMERA)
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
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RowActionTile(
                context, R.drawable.add_24px, R.string.widget_quick_add,
                GlanceTheme.colors.primaryContainer, GlanceTheme.colors.onPrimaryContainer, 28,
                leadingGap = false
            )
            RowActionTile(
                context, R.drawable.check_box, R.string.block_checklist,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16,
                action = QuickWidgetAction.TASK_LIST
            )
            RowActionTile(
                context, R.drawable.mic, R.string.voice_note_recorder,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16,
                action = QuickWidgetAction.AUDIO
            )
            RowActionTile(
                context, R.drawable.draw, R.string.fab_drawing,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16,
                action = QuickWidgetAction.DRAWING
            )
            RowActionTile(
                context, R.drawable.photo_camera, R.string.label_option_camera,
                GlanceTheme.colors.surfaceVariant, GlanceTheme.colors.onSurfaceVariant, 16,
                action = QuickWidgetAction.CAMERA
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
    private fun CornerIcon(
        context: Context,
        @DrawableRes icon: Int,
        @StringRes label: Int,
        action: QuickWidgetAction
    ) {
        Box(
            modifier = GlanceModifier.size(48.dp).cornerRadius(12.dp)
                .clickable(actionStartActivity(quickWidgetIntent(context, action))),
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
        leadingGap: Boolean = true,
        action: QuickWidgetAction? = null
    ) {
        if (leadingGap) Spacer(modifier = GlanceModifier.width(WIDGET_SURFACE_GAP_DP.dp))
        val intent = action?.let { quickWidgetIntent(context, it) } ?: newNoteIntent(context)
        Box(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                .background(background).cornerRadius(radiusDp.dp)
                .clickable(actionStartActivity(intent)),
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
