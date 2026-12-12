package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.CapabilityAvailability
import com.example.data.ai.CapabilityBadge
import com.example.data.ai.ModelCapability

/**
 * Insignias de capacidad de un modelo (spec 054, RF-521): normal si la app puede usarla,
 * atenuada si el modelo la declara pero la app todavía no. Una sola pieza para las tres listas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapabilityBadges(badges: List<CapabilityBadge>, modifier: Modifier = Modifier) {
    if (badges.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        badges.forEach { badge -> CapabilityChip(badge) }
    }
}

@Composable
private fun CapabilityChip(badge: CapabilityBadge) {
    val etiqueta = stringResource(badge.capability.labelRes())
    val atenuada = badge.availability == CapabilityAvailability.MODEL_ONLY
    val explicacion = stringResource(R.string.model_cap_model_only)
    val modifier = if (atenuada) {
        Modifier.clearAndSetSemantics { contentDescription = "$etiqueta. $explicacion" }
    } else {
        Modifier
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (atenuada) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
        border = if (atenuada) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = modifier
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = if (atenuada) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

/** Explica el estilo atenuado; solo se pinta si hay alguna insignia atenuada visible (RF-531). */
@Composable
fun CapabilityLegend(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.model_cap_model_only),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

private fun ModelCapability.labelRes(): Int = when (this) {
    ModelCapability.TEXT -> R.string.model_cap_text
    ModelCapability.TOOL_CALLS -> R.string.model_cap_tools
    ModelCapability.IMAGE -> R.string.model_cap_image
}
