package com.example.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.estrin217.markdown.MarkdownText
import com.example.R
import com.example.data.updates.GithubRelease
import com.example.ui.markdown.MarkdownTypeface
import com.example.ui.markdown.markdownBodyStyle
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsGroupedCard

/**
 * Spec 049, RF-400. Notas de una release en hoja modal. El motor Markdown se provee una sola vez en
 * la pantalla que llama, nunca por release (spec 018). El texto se entrega literal: son notas de
 * GitHub, donde el HTML crudo es legítimo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseNotesSheet(
    release: GithubRelease,
    installed: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = releaseNotesTitle(
                        stringResource(R.string.update_release_notes_title),
                        stringResource(R.string.app_name),
                        release.version
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                if (installed) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SettingsBadge(text = stringResource(R.string.update_installed_badge))
                }
            }
            Text(
                text = release.date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            SettingsGroupedCard(index = 0, count = 1) {
                MarkdownText(
                    markdown = release.body,
                    color = MaterialTheme.colorScheme.onSurface,
                    textStyle = markdownBodyStyle(),
                    typeface = MarkdownTypeface
                )
            }
        }
    }
}
