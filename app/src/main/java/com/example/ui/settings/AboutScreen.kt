package com.example.ui.settings

import androidx.compose.foundation.layout.WindowInsets
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.BuildConfig
import com.example.CrashReportActivity
import com.example.R
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.SettingsGroupedCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onNavigateToLegalInfo: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val platformLabel = stringResource(R.string.platform_android)
    val unknownLabel = stringResource(R.string.platform_unknown)
    val version = remember { BuildConfig.VERSION_NAME }
    val archLabel = remember {
        if (Build.SUPPORTED_ABIS.isNotEmpty()) {
            Build.SUPPORTED_ABIS[0].uppercase()
        } else {
            unknownLabel
        }
    }

    // Marca llama.cpp: glifo claro sobre temas oscuros, glifo oscuro sobre temas claros.
    // Se mira el esquema real (no isSystemInDarkTheme) para respetar el modo forzado de la app.
    val llamaIcon = if (MaterialTheme.colorScheme.background.luminance() <= 0.5f) {
        R.drawable.llama_cpp_icon_dark
    } else {
        R.drawable.llama_cpp_icon_light
    }
    val openUrl = { url: String ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("AboutScreen", "openUrl failed", e)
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                HeaderCard(
                    image = R.mipmap.ic_launcher,
                    appName = stringResource(R.string.app_name),
                    imageContentDescription = stringResource(R.string.app_name),
                    version = version,
                    platformLabel = platformLabel,
                    archLabel = archLabel
                )
                // La tarjeta de llama.cpp solo tiene sentido con IA on-device (flavor full).
                if (BuildConfig.HAS_ON_DEVICE_AI) {
                    Spacer(modifier = Modifier.height(4.dp))
                    // Marca llama.cpp: glifo claro para temas oscuros, glifo oscuro para temas claros
                    HeaderCard(
                        image = llamaIcon,
                        appName = "Llama.cpp",
                        imageContentDescription = null,
                        version = BuildConfig.LLAMA_CPP_VERSION,
                        platformLabel = platformLabel,
                        archLabel = archLabel,
                        onClick = { openUrl("https://github.com/ggml-org/llama.cpp") }
                    )
                }
            }

            item {
                // Fila única: su propia tarjeta con la forma agrupada de un elemento.
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = stringResource(R.string.about_encryption),
                        subtitle = stringResource(R.string.about_desc),
                        icon = Icons.Default.Lock,
                        shape = groupedCardShape(0, 1),
                        onClick = {}
                    )
                }
            }

            item {
                // El informe de fallos, siempre accesible: el aviso de arranque puede no verse si la
                // app se cerró antes de pintarlo. Su pantalla es una Activity propia y no toca la bóveda.
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = stringResource(R.string.crash_report_title),
                        subtitle = stringResource(R.string.about_crash_report_desc),
                        icon = Icons.Default.Warning,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        shape = groupedCardShape(0, 1),
                        onClick = {
                            context.startActivity(Intent(context, CrashReportActivity::class.java))
                        }
                    )
                }
            }

            item {
                SettingsSectionHeader(title = stringResource(R.string.about_developer))
                DeveloperCard(
                    onWebsiteClick = { openUrl("https://notes-502213.web.app") },
                    onGithubClick = { openUrl("https://github.com/ESTRIN217") }
                )
            }

            item {
                SettingsSectionHeader(title = stringResource(R.string.about_useful_links))
                // Cuatro filas consecutivas: cada una es su tarjeta, separadas 2 dp y sin divisores.
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = stringResource(R.string.about_terms),
                        subtitle = stringResource(R.string.about_terms_desc),
                        icon = Icons.Outlined.Description,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        shape = groupedCardShape(0, 4),
                        onClick = onNavigateToLegalInfo
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.about_licenses),
                        subtitle = stringResource(R.string.about_licenses_desc),
                        icon = Icons.Default.Code,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        shape = groupedCardShape(1, 4),
                        onClick = onNavigateToLicenses
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.about_view_repo),
                        subtitle = stringResource(R.string.about_repo_subtitle),
                        icon = Icons.Default.Code,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        shape = groupedCardShape(2, 4),
                        onClick = { openUrl("https://github.com/ESTRIN217/secure-notes") }
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.about_license),
                        subtitle = stringResource(R.string.about_license_desc),
                        icon = Icons.Outlined.Description,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        shape = groupedCardShape(3, 4),
                        onClick = { openUrl("https://github.com/ESTRIN217/secure-notes/blob/master/LICENSE") }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.about_footer),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderCard(
    image: Any?,
    appName: String,
    imageContentDescription: String?,
    version: String?,
    modifier: Modifier = Modifier,
    platformLabel: String? = null,
    archLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .let {
                if (onClick != null) {
                    it.clip(panelShape).clickable(role = Role.Button, onClick = onClick)
                } else {
                    it
                }
            },
        shape = panelShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // En pantalla pequeña el icono y el padding fijos no dejan sitio al nombre ni a los badges.
            val compact = maxWidth < 400.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 16.dp else 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = image,
                    contentDescription = imageContentDescription,
                    modifier = Modifier
                        .size(if (compact) 64.dp else 80.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(if (compact) 12.dp else 20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appName,
                        style = (if (compact) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.headlineMedium
                        }).copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // FlowRow: los badges saltan de línea en vez de recortarse fuera de la tarjeta.
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Etiquetas sueltas (no acompañan a una fila): badge compartido del tema.
                        if (platformLabel != null) {
                            SettingsBadge(text = platformLabel)
                        }
                        if (version != null) {
                            SettingsBadge(text = stringResource(R.string.update_current_version_label, version))
                        }
                        if (archLabel != null) {
                            SettingsBadge(text = archLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperCard(
    onWebsiteClick: () -> Unit,
    onGithubClick: () -> Unit
) {
    // Contenido especial: tarjeta agrupada en lugar del Card con borde (spec 048, RF-393).
    SettingsGroupedCard(index = 0, count = 1) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = "https://github.com/ESTRIN217.png",
                    contentDescription = stringResource(R.string.about_developer),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.about_developer_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = stringResource(R.string.about_developer_role),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val socials = listOf(
                    Triple(Icons.Default.Language, stringResource(R.string.about_website), onWebsiteClick),
                    Triple(Icons.Default.Code, stringResource(R.string.about_github), onGithubClick)
                )
                // En pantalla pequeña dos botones en fila no caben: se apilan a ancho completo.
                if (maxWidth < 320.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        socials.forEach { (icon, label, action) ->
                            SocialButton(
                                icon = icon,
                                label = label,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = action
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        socials.forEach { (icon, label, action) ->
                            SocialButton(
                                icon = icon,
                                label = label,
                                modifier = Modifier.weight(1f),
                                onClick = action
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
