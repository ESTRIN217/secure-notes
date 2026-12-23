package com.example.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.estrin217.tema.components.SettingsBadge
import com.example.ui.settings.panelShape
import java.util.Locale

/**
 * Tarjeta de detalle de la ocupación del contexto (spec 037, RF-266…RF-270). **Solo pinta** y recibe
 * todo derivado: no decide estado (lo decide el campo al tocar el anillo) ni lee el ViewModel.
 *
 * Diseño: superficie del lenguaje de ajustes (`surfaceContainer`, forma de panel, sin borde ni
 * divisores) y métricas con la tipografía del tema; el tamaño lo decide quien la monta —compacta en
 * el menú ≥600 dp y a ancho completo en la hoja—. Las métricas se marcan con «~» cuando el detalle no
 * es exacto (RF-270). Spec 041: sub-líneas de caché condicionales.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContextDetailCard(detail: ContextDetail, modifier: Modifier = Modifier) {
    val fraction = contextUsageFraction(detail.usedTokens, detail.windowTokens)
    val pct = formatPercentUsed(fraction)
    val remaining = (detail.windowTokens - detail.usedTokens).coerceAtLeast(0)
    val avgSpeed = detail.avgTokensPerSecond?.let { tps ->
        String.format(Locale.US, "%.1f", tps).let { formatted ->
            stringResource(R.string.chat_msg_tok_per_s, formatted)
        }
    }

    Surface(
        shape = panelShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DetailHeader(detail)
            LinearWavyProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.chat_context_pct_used, pct),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.chat_context_remaining, formatTokensCompact(remaining)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(R.string.chat_context_usage_details),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MetricSectionLabel(stringResource(R.string.chat_context_across_all_turns))
            MetricRow(stringResource(R.string.chat_context_prompt_evaluated), TokAmount(detail.totalPromptTokens))
            if (detail.totalCachedTokens != null) {
                MetricCaption(stringResource(R.string.chat_context_reused_kv, detail.totalCachedTokens))
            }
            MetricRow(stringResource(R.string.chat_context_tokens_generated), TokAmount(detail.totalGeneratedTokens))
            MetricSectionLabel(stringResource(R.string.chat_context_this_turn_kv))
            MetricRow(stringResource(R.string.chat_context_prompt), TokAmount(detail.turnPromptRowTokens ?: detail.turnPromptTokens ?: 0))
            if (detail.turnPairFreshTokens != null && detail.turnCachedTokens != null) {
                MetricCaption(stringResource(R.string.chat_context_fresh_cached, detail.turnPairFreshTokens, detail.turnCachedTokens))
            }
            MetricRow(stringResource(R.string.chat_context_generated), TokAmount(detail.turnGeneratedTokens ?: 0))
            MetricSectionLabel(stringResource(R.string.chat_context_kv_total))
            MetricRow(stringResource(R.string.chat_context_kv_total), TokAmount(detail.usedTokens))
            if (avgSpeed != null) {
                MetricRow(stringResource(R.string.chat_context_avg_speed), avgSpeed)
            }
        }
    }
}

@Composable
private fun DetailHeader(detail: ContextDetail) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.chat_context_details_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        SettingsBadge(
            stringResource(
                R.string.chat_context_of,
                formatTokensCompact(detail.usedTokens),
                formatTokensCompact(detail.windowTokens)
            )
        )
    }
}

@Composable
private fun MetricSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun TokAmount(value: Int): String =
    stringResource(R.string.chat_context_tok, value)

@Composable
private fun MetricRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MetricCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
