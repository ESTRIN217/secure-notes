package com.example.ui.settings

import androidx.compose.foundation.layout.WindowInsets
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.util.OssLibrary
import com.example.util.loadOssLicenses
import com.estrin217.tema.components.groupedCardShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var ossLibraries by remember { mutableStateOf<List<OssLibrary>>(emptyList()) }

    LaunchedEffect(Unit) {
        ossLibraries = loadOssLicenses(context.applicationContext)
    }

    val openUrl = { url: String ->
        if (url.isNotBlank()) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e("LicensesScreen", "openUrl failed", e)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Licencia de la app: fila de acción con la forma de tarjeta única.
                SettingsActionRow(
                    title = stringResource(R.string.licenses_app_license),
                    subtitle = stringResource(R.string.license_mit_estrin),
                    trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    shape = groupedCardShape(0, 1),
                    onClick = { openUrl("https://github.com/ESTRIN217/secure-notes/blob/master/LICENSE") }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            item {
                // Cada biblioteca es una fila: mismas tarjetas agrupadas, sin divisores.
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ossLibraries.forEachIndexed { index, lib ->
                        val subtitle =
                            if (lib.version.isNotBlank()) "${lib.license} · ${lib.version}" else lib.license
                        SettingsActionRow(
                            title = lib.name,
                            subtitle = subtitle,
                            trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            shape = groupedCardShape(index, ossLibraries.size),
                            onClick = { openUrl(lib.url) }
                        )
                    }
                }
            }
        }
    }
}
