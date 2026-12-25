package com.example.ui.settings

import android.util.Log
import android.widget.Toast
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric.Strength
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppConstants
import com.example.AutoLockTimeout
import com.example.PasswordType
import com.example.R
import com.example.ui.viewmodel.NotesViewModel
import com.example.util.BiometricAuthManager
import com.example.util.PasswordStrength
import com.example.util.checkPasswordStrength
import com.example.util.toColor
import com.example.util.toLabelRes
import com.estrin217.tema.components.SettingsDialogShell
import com.estrin217.tema.components.SettingsGroupedCard
import com.estrin217.tema.components.SettingsSecureField
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.SettingsSelectionRow
import com.estrin217.tema.components.groupedCardShape

@Composable
fun PrivacySettingsScreen(
    viewModel: NotesViewModel,
    onDone: () -> Unit = {}
) {
    val isPasswordSet by viewModel.isPasswordSet.collectAsStateWithLifecycle()
    val passwordType by viewModel.passwordType.collectAsStateWithLifecycle()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val screenshotEnabled by viewModel.screenshotEnabled.collectAsStateWithLifecycle()
    val autoLockTimeout by viewModel.autoLockTimeout.collectAsStateWithLifecycle()
    var passwordInput by remember { mutableStateOf("") }
    var passwordConfirm by remember { mutableStateOf("") }
    var pendingEnableBiometric by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showRemoveProtectionDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val biometricManager = remember { BiometricAuthManager(context) }
    val enrollCipher = remember { mutableStateOf<javax.crypto.Cipher?>(null) }

    val enrollLauncher = rememberAuthenticationLauncher(
        object : AuthenticationResultCallback {
            override fun onAuthResult(result: AuthenticationResult) {
                when (result) {
                    is AuthenticationResult.Success -> {
                        result.crypto?.cipher?.let { c ->
                            viewModel.saveBiometricEncryptedPassword(c)
                            viewModel.setBiometricEnabled(true)
                            Toast.makeText(context, context.getString(R.string.biometric_enabled), Toast.LENGTH_SHORT).show()
                        }
                    }
                    is AuthenticationResult.Error -> {
                        Toast.makeText(context, result.errString, Toast.LENGTH_SHORT).show()
                    }
                    is AuthenticationResult.CustomFallbackSelected -> { }
                }
                enrollCipher.value = null
                pendingEnableBiometric = false
            }

            override fun onAuthAttemptFailed() { }
        }
    )

    LaunchedEffect(pendingEnableBiometric) {
        if (!pendingEnableBiometric) return@LaunchedEffect
        if (!biometricManager.isBiometricAvailable()) {
            Toast.makeText(context, context.getString(R.string.biometric_not_available), Toast.LENGTH_SHORT).show()
            pendingEnableBiometric = false
            return@LaunchedEffect
        }
        try {
            biometricManager.createKey(AppConstants.BIOMETRIC_KEY_ALIAS)
            val cipher = biometricManager.getEncryptCipher(AppConstants.BIOMETRIC_KEY_ALIAS)
            enrollCipher.value = cipher
            val request = biometricRequest(
                title = context.getString(R.string.biometric_enable_title),
                AuthenticationRequest.Biometric.Fallback.DeviceCredential,
            ) {
                setSubtitle(context.getString(R.string.biometric_enable_subtitle))
                setMinStrength(Strength.Class3(BiometricPrompt.CryptoObject(cipher)))
            }
            enrollLauncher.launch(request)
        } catch (e: Exception) {
            Log.e("PrivacySettings", "biometric enrollment failed", e)
            Toast.makeText(context, context.getString(R.string.biometric_key_error), Toast.LENGTH_LONG).show()
            enrollCipher.value = null
            pendingEnableBiometric = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingsSectionHeader(title = stringResource(R.string.label_e2e_encryption))
                SecurityStatusCard(isPasswordSet)
            }
            item {
                if (!isPasswordSet) {
                    SetupPasswordSection(
                        passwordType = passwordType,
                        passwordInput = passwordInput,
                        passwordConfirm = passwordConfirm,
                        onPasswordChange = { passwordInput = it },
                        onConfirmChange = { passwordConfirm = it },
                        onTypeChange = { viewModel.setPasswordType(it) },
                        onSave = {
                            when (validateSetupPassword(passwordInput, passwordConfirm, passwordType)) {
                                SetupPasswordError.TOO_SHORT -> Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_password_too_short),
                                    Toast.LENGTH_SHORT
                                ).show()
                                SetupPasswordError.MISMATCH -> Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_passwords_do_not_match),
                                    Toast.LENGTH_SHORT
                                ).show()
                                null -> {
                                    viewModel.setMasterPassword(passwordInput)
                                    onDone()
                                }
                            }
                        }
                    )
                } else {
                    ActiveSecuritySection(
                        passwordType = passwordType,
                        autoLockTimeout = autoLockTimeout,
                        hasBiometric = biometricManager.isBiometricAvailable(),
                        isBiometricEnabled = isBiometricEnabled,
                        screenshotEnabled = screenshotEnabled,
                        onBiometricChange = { enabled ->
                            if (enabled) pendingEnableBiometric = true
                            else viewModel.setBiometricEnabled(false)
                        },
                        onScreenshotChange = { viewModel.setScreenshotEnabled(it) },
                        onAutoLockClick = { showAutoLockDialog = true },
                        onChangePasswordClick = { showChangePasswordDialog = true },
                        onRemoveProtectionClick = { showRemoveProtectionDialog = true }
                    )
                }
            }
        }
    }

    if (showAutoLockDialog) {
        AutoLockDialog(
            selectedMinutes = autoLockTimeout,
            onSelect = { minutes ->
                viewModel.setAutoLockTimeout(minutes)
                showAutoLockDialog = false
            },
            onDismiss = { showAutoLockDialog = false }
        )
    }
    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            passwordType = passwordType,
            onChangePassword = { current, new -> viewModel.changePassword(current, new) },
            onDismiss = { showChangePasswordDialog = false },
            onChanged = {
                Toast.makeText(context, context.getString(R.string.toast_password_changed), Toast.LENGTH_SHORT).show()
                showChangePasswordDialog = false
            }
        )
    }
    if (showRemoveProtectionDialog) {
        RemoveProtectionDialog(
            onDismiss = { showRemoveProtectionDialog = false },
            onConfirm = {
                viewModel.deletePassword()
                showRemoveProtectionDialog = false
                onDone()
            }
        )
    }
}

@Composable
private fun SecurityStatusCard(isPasswordSet: Boolean) {
    val statusColor = if (isPasswordSet) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    SettingsGroupedCard(index = 0, count = 1) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_e2e_encryption),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        if (isPasswordSet) R.string.security_active else R.string.setup_credentials
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor
                )
            }
        }
    }
}

@Composable
private fun SetupPasswordSection(
    passwordType: PasswordType,
    passwordInput: String,
    passwordConfirm: String,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onTypeChange: (PasswordType) -> Unit,
    onSave: () -> Unit
) {
    SettingsSectionHeader(title = stringResource(R.string.label_setup_password))
    Text(
        text = stringResource(R.string.password_type_label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val types = PasswordType.entries
        types.forEachIndexed { index, type ->
            SettingsSelectionRow(
                title = stringResource(
                    if (type == PasswordType.PIN) R.string.password_type_pin else R.string.password_type_password
                ),
                selected = passwordType == type,
                onClick = { onTypeChange(type) },
                shape = groupedCardShape(index, types.size)
            )
        }
    }
    Spacer(modifier = Modifier.height(12.dp))
    SettingsGroupedCard(index = 0, count = 1) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSecureField(
                value = passwordInput,
                onValueChange = onPasswordChange,
                label = stringResource(
                    if (passwordType == PasswordType.PIN) R.string.label_setup_pin else R.string.label_setup_password
                ),
                keyboardOptions = passwordKeyboardOptions(passwordType),
                modifier = Modifier.testTag("setup_password_input")
            )
            if (passwordType == PasswordType.PASSWORD && passwordInput.isNotEmpty()) {
                PasswordStrengthIndicator(password = passwordInput)
            }
            SettingsSecureField(
                value = passwordConfirm,
                onValueChange = onConfirmChange,
                label = stringResource(R.string.confirm_master_password),
                keyboardOptions = passwordKeyboardOptions(passwordType)
            )
            Text(
                text = stringResource(R.string.label_set_password_msg),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_setup_password_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(id = R.string.btn_save), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ActiveSecuritySection(
    passwordType: PasswordType,
    autoLockTimeout: Long,
    hasBiometric: Boolean,
    isBiometricEnabled: Boolean,
    screenshotEnabled: Boolean,
    onBiometricChange: (Boolean) -> Unit,
    onScreenshotChange: (Boolean) -> Unit,
    onAutoLockClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onRemoveProtectionClick: () -> Unit
) {
    SettingsSectionHeader(title = stringResource(R.string.security_active))
    val cardCount = if (hasBiometric) 6 else 5
    val screenshotIndex = if (hasBiometric) 2 else 1
    val autoLockIndex = screenshotIndex + 1
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ActiveStatusCard(
            passwordType = passwordType,
            index = 0,
            count = cardCount
        )
        if (hasBiometric) {
            SettingsSwitchRow(
                icon = Icons.Default.Fingerprint,
                title = stringResource(R.string.biometric_unlock_label),
                subtitle = stringResource(
                    if (isBiometricEnabled) R.string.biometric_enabled_desc else R.string.biometric_disabled_desc
                ),
                checked = isBiometricEnabled,
                onCheckedChange = onBiometricChange,
                shape = groupedCardShape(1, cardCount)
            )
        }
        SettingsSwitchRow(
            icon = Icons.Default.PhotoCamera,
            title = stringResource(R.string.screenshot_toggle_label),
            subtitle = stringResource(R.string.screenshot_toggle_desc),
            checked = screenshotEnabled,
            onCheckedChange = onScreenshotChange,
            shape = groupedCardShape(screenshotIndex, cardCount)
        )
        SettingsActionRow(
            title = stringResource(R.string.auto_lock_title),
            subtitle = autoLockSummary(autoLockTimeout),
            icon = Icons.Default.Timer,
            iconTint = if (autoLockTimeout != 0L) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            trailingBadge = stringResource(if (autoLockTimeout == 0L) R.string.btn_enable else R.string.btn_change),
            shape = groupedCardShape(autoLockIndex, cardCount),
            onClick = onAutoLockClick
        )
        SettingsActionRow(
            title = stringResource(R.string.change_password),
            icon = Icons.Default.Lock,
            shape = groupedCardShape(autoLockIndex + 1, cardCount),
            onClick = onChangePasswordClick
        )
        SettingsActionRow(
            title = stringResource(R.string.remove_protection),
            icon = Icons.Default.Delete,
            iconTint = MaterialTheme.colorScheme.error,
            titleColor = MaterialTheme.colorScheme.error,
            shape = groupedCardShape(autoLockIndex + 2, cardCount),
            onClick = onRemoveProtectionClick,
            modifier = Modifier.testTag("remove_password_btn")
        )
    }
}

@Composable
private fun ActiveStatusCard(passwordType: PasswordType, index: Int, count: Int) {
    SettingsGroupedCard(index = index, count = count) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.security_active),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(
                        if (passwordType == PasswordType.PIN) R.string.security_pin_type
                        else R.string.security_password_type
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AutoLockDialog(
    selectedMinutes: Long,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsDialogShell(
        title = stringResource(R.string.auto_lock_title),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val options = AutoLockTimeout.entries
            options.forEachIndexed { index, option ->
                SettingsSelectionRow(
                    title = autoLockOptionLabel(option),
                    selected = selectedMinutes == option.minutes,
                    onClick = { onSelect(option.minutes) },
                    shape = groupedCardShape(index, options.size)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    passwordType: PasswordType,
    onChangePassword: (String, String) -> Boolean,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<ChangePasswordError?>(null) }
    val errorText = error?.let { changeError ->
        when (changeError) {
            ChangePasswordError.TOO_SHORT -> stringResource(R.string.toast_password_too_short)
            ChangePasswordError.MISMATCH -> stringResource(R.string.toast_passwords_do_not_match)
            ChangePasswordError.WRONG_CURRENT -> stringResource(R.string.toast_wrong_current_password)
        }
    }

    SettingsDialogShell(
        title = stringResource(R.string.change_password_dialog_title),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSecureField(
                value = current,
                onValueChange = {
                    current = it
                    error = null
                },
                label = stringResource(R.string.change_password_current),
                keyboardOptions = passwordKeyboardOptions(passwordType),
                isError = error == ChangePasswordError.WRONG_CURRENT,
                supportingText = errorText.takeIf { error == ChangePasswordError.WRONG_CURRENT }
            )
            SettingsSecureField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    error = null
                },
                label = stringResource(R.string.change_password_new),
                keyboardOptions = passwordKeyboardOptions(passwordType),
                isError = error == ChangePasswordError.TOO_SHORT,
                supportingText = errorText.takeIf { error == ChangePasswordError.TOO_SHORT }
            )
            if (passwordType == PasswordType.PASSWORD && newPassword.isNotEmpty()) {
                val strength = remember(newPassword) { checkPasswordStrength(newPassword) }
                PasswordStrengthHeader(strength)
            }
            SettingsSecureField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    error = null
                },
                label = stringResource(R.string.change_password_confirm),
                keyboardOptions = passwordKeyboardOptions(passwordType),
                isError = error == ChangePasswordError.MISMATCH,
                supportingText = errorText.takeIf { error == ChangePasswordError.MISMATCH }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                val validationError = validateChangePassword(current, newPassword, confirmPassword, passwordType)
                if (validationError != null) {
                    error = validationError
                } else if (onChangePassword(current, newPassword)) {
                    onChanged()
                } else {
                    error = ChangePasswordError.WRONG_CURRENT
                }
            }) {
                Text(stringResource(R.string.btn_save))
            }
        }
    }
}

@Composable
private fun RemoveProtectionDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    SettingsDialogShell(
        title = stringResource(R.string.remove_protection),
        onDismiss = onDismiss
    ) {
        Text(
            text = stringResource(R.string.remove_protection_confirm_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(R.string.remove))
            }
        }
    }
}

@Composable
private fun PasswordStrengthIndicator(password: String) {
    val strength = remember(password) { checkPasswordStrength(password) }
    val strengthColor = strength.toColor()
    Column {
        PasswordStrengthHeader(strength)
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { passwordStrengthFraction(strength) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = strengthColor,
            trackColor = strengthColor.copy(alpha = 0.2f)
        )
        if (strength == PasswordStrength.WEAK || strength == PasswordStrength.MEDIUM) {
            Text(
                text = stringResource(R.string.password_suggestion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun PasswordStrengthHeader(strength: PasswordStrength) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.password_strength),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(strength.toLabelRes()),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = strength.toColor()
        )
    }
}

@Composable
private fun autoLockSummary(timeout: Long): String = when {
    timeout < 0 -> stringResource(R.string.auto_lock_immediately)
    timeout == 0L -> stringResource(R.string.auto_lock_disabled)
    else -> stringResource(R.string.auto_lock_timeout_desc, timeout)
}

@Composable
private fun autoLockOptionLabel(option: AutoLockTimeout): String = stringResource(
    when (option) {
        AutoLockTimeout.IMMEDIATELY -> R.string.auto_lock_immediately
        AutoLockTimeout.DISABLED -> R.string.auto_lock_off
        AutoLockTimeout.MINUTE_1 -> R.string.auto_lock_1min
        AutoLockTimeout.MINUTES_5 -> R.string.auto_lock_5min
        AutoLockTimeout.MINUTES_15 -> R.string.auto_lock_15min
        AutoLockTimeout.MINUTES_30 -> R.string.auto_lock_30min
    }
)

private fun passwordKeyboardOptions(type: PasswordType) = KeyboardOptions(
    keyboardType = if (type == PasswordType.PIN) KeyboardType.NumberPassword else KeyboardType.Password
)
