package com.example.ui

import android.widget.Toast
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.AuthenticationRequest.Biometric.Strength
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.AppConstants
import com.example.PasswordType
import com.example.R
import com.example.ui.viewmodel.NotesViewModel
import com.example.util.BiometricAuthManager
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsGroupedCard
import com.estrin217.tema.components.SettingsSecureField

@Composable
fun LockScreen(viewModel: NotesViewModel) {
    var password by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val passwordType by viewModel.passwordType.collectAsState()
    val isRateLimited by viewModel.isRateLimited.collectAsState()
    val rateLimitRemaining by viewModel.rateLimitRemainingSeconds.collectAsState()
    val biometricManager = remember { BiometricAuthManager(context) }

    val authLauncher = rememberAuthenticationLauncher(
        object : AuthenticationResultCallback {
            override fun onAuthResult(result: AuthenticationResult) {
                when (result) {
                    is AuthenticationResult.Success -> {
                        val cipher = result.crypto?.cipher
                        if (cipher != null && viewModel.unlockWithBiometricCipher(cipher)) {
                            Toast.makeText(context, context.getString(R.string.toast_unlocked), Toast.LENGTH_SHORT).show()
                        } else {
                            hasError = true
                        }
                    }
                    is AuthenticationResult.Error -> {
                        Toast.makeText(context, result.errString, Toast.LENGTH_SHORT).show()
                    }
                    is AuthenticationResult.CustomFallbackSelected -> { }
                }
            }

            override fun onAuthAttemptFailed() { }
        }
    )

    fun triggerBiometric() {
        if (!biometricManager.isBiometricAvailable()) {
            Toast.makeText(context, context.getString(R.string.biometric_not_available), Toast.LENGTH_SHORT).show()
            return
        }
        val cipher = biometricManager.getDecryptCipher(
            AppConstants.BIOMETRIC_KEY_ALIAS,
            android.util.Base64.decode(
                viewModel.getBiometricIv(),
                android.util.Base64.NO_WRAP
            )
        )
        if (cipher == null) {
            Toast.makeText(context, context.getString(R.string.biometric_key_error), Toast.LENGTH_SHORT).show()
            return
        }
        val request = biometricRequest(
            title = context.getString(R.string.biometric_unlock_title),
            AuthenticationRequest.Biometric.Fallback.DeviceCredential,
        ) {
            setSubtitle(context.getString(R.string.biometric_unlock_subtitle))
            setMinStrength(Strength.Class3(BiometricPrompt.CryptoObject(cipher)))
        }
        authLauncher.launch(request)
    }

    LaunchedEffect(Unit) {
        if (isBiometricEnabled) triggerBiometric()
    }

    LockScreenContent(
        state = LockScreenUiState(
            password = password,
            hasError = hasError,
            passwordType = passwordType,
            isRateLimited = isRateLimited,
            rateLimitRemaining = rateLimitRemaining,
            isBiometricEnabled = isBiometricEnabled,
            isBiometricAvailable = isBiometricEnabled && biometricManager.isBiometricAvailable(),
        ),
        onPasswordChange = {
            password = it
            hasError = false
        },
        onUnlock = {
            if (viewModel.unlockApp(password)) {
                hasError = false
                Toast.makeText(context, context.getString(R.string.toast_unlocked), Toast.LENGTH_SHORT).show()
            } else {
                hasError = true
            }
        },
        onBiometricUnlock = ::triggerBiometric,
    )
}

internal data class LockScreenUiState(
    val password: String,
    val hasError: Boolean,
    val passwordType: PasswordType,
    val isRateLimited: Boolean,
    val rateLimitRemaining: Long,
    val isBiometricEnabled: Boolean,
    val isBiometricAvailable: Boolean,
)

@Composable
internal fun LockScreenContent(
    state: LockScreenUiState,
    onPasswordChange: (String) -> Unit,
    onUnlock: () -> Unit,
    onBiometricUnlock: () -> Unit,
) {
    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LockCard(state, onPasswordChange, onUnlock, onBiometricUnlock)
        }
    }
}

@Composable
private fun LockCard(
    state: LockScreenUiState,
    onPasswordChange: (String) -> Unit,
    onUnlock: () -> Unit,
    onBiometricUnlock: () -> Unit,
) {
    SettingsGroupedCard(
        index = 0,
        count = 1,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LockHeader()
            Spacer(modifier = Modifier.height(24.dp))
            LockPasswordInput(state, onPasswordChange)
            Spacer(modifier = Modifier.height(24.dp))
            LockActions(state, onUnlock, onBiometricUnlock)
        }
    }
}

@Composable
private fun LockHeader() {
    Icon(
        imageVector = Icons.Default.Lock,
        contentDescription = stringResource(R.string.lock_icon),
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(64.dp)
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(id = R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(8.dp))
    SettingsBadge(text = stringResource(id = R.string.status_encrypted))
}

@Composable
private fun LockPasswordInput(
    state: LockScreenUiState,
    onPasswordChange: (String) -> Unit,
) {
    val feedback = lockFeedbackText(state)
    SettingsSecureField(
        value = state.password,
        onValueChange = onPasswordChange,
        label = stringResource(id = R.string.label_enter_password),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (state.passwordType == PasswordType.PIN) KeyboardType.NumberPassword else KeyboardType.Password
        ),
        modifier = Modifier.testTag("password_input"),
        isError = feedback != null,
        supportingText = feedback
    )
}

@Composable
private fun lockFeedbackText(state: LockScreenUiState): String? = when {
    state.hasError && state.isRateLimited ->
        stringResource(id = R.string.error_wrong_password) + "\n" +
            stringResource(R.string.error_rate_limit, state.rateLimitRemaining)
    state.hasError -> stringResource(id = R.string.error_wrong_password)
    state.isRateLimited -> stringResource(R.string.error_rate_limit, state.rateLimitRemaining)
    else -> null
}

@Composable
private fun LockActions(
    state: LockScreenUiState,
    onUnlock: () -> Unit,
    onBiometricUnlock: () -> Unit,
) {
    Button(
        onClick = onUnlock,
        enabled = !state.isRateLimited,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("unlock_button")
    ) {
        Text(text = stringResource(id = R.string.label_unlock))
    }
    if (state.isBiometricEnabled && state.isBiometricAvailable) {
        Spacer(modifier = Modifier.height(16.dp))
        BiometricUnlockButton(onBiometricUnlock)
    }
}

@Composable
private fun BiometricUnlockButton(onBiometricUnlock: () -> Unit) {
    OutlinedButton(
        onClick = onBiometricUnlock,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Fingerprint,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.biometric_unlock_button))
    }
}
