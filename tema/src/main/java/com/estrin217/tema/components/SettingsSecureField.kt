package com.estrin217.tema.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Campo seguro del lenguaje de ajustes (spec 096): misma superficie de 16 dp sobre
 * `surfaceContainerHigh` y borde primario al enfocar que [SettingsTextField], con entrada
 * enmascarada y soporte de error. Lo usan Privacidad y Seguridad, la restauración de copias
 * de seguridad (spec 097) y la pantalla de desbloqueo (spec 098).
 */
@Composable
fun SettingsSecureField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    enabled: Boolean = true
) {
    val state = rememberSyncedTextFieldState(value, onValueChange)
    OutlinedSecureTextField(
        state = state,
        label = { Text(label) },
        isError = isError,
        supportingText = supportingText?.let { text -> { Text(text) } },
        keyboardOptions = keyboardOptions,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth()
    )
}
