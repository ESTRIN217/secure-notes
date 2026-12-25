package com.example.ui.settings

import com.example.PasswordType
import com.example.util.PasswordStrength

/** Errores de validación al crear credenciales de protección (spec 096). */
internal enum class SetupPasswordError { TOO_SHORT, MISMATCH }

/** Errores de validación al cambiar la contraseña maestra (spec 096). */
internal enum class ChangePasswordError { TOO_SHORT, MISMATCH, WRONG_CURRENT }

/** Longitud mínima de la credencial según el tipo (RF-96.6). */
internal fun passwordMinLength(type: PasswordType): Int =
    if (type == PasswordType.PIN) 4 else 6

/** Valida la creación de credenciales: longitud mínima y coincidencia (RF-96.6). */
internal fun validateSetupPassword(
    input: String,
    confirm: String,
    type: PasswordType
): SetupPasswordError? = when {
    input.length < passwordMinLength(type) -> SetupPasswordError.TOO_SHORT
    input != confirm -> SetupPasswordError.MISMATCH
    else -> null
}

/**
 * Valida el cambio de contraseña antes de consultar el almacenamiento (RF-96.9). Una contraseña
 * actual vacía conserva el aviso de longitud existente.
 */
internal fun validateChangePassword(
    current: String,
    new: String,
    confirm: String,
    type: PasswordType
): ChangePasswordError? = when {
    current.isEmpty() || new.length < passwordMinLength(type) -> ChangePasswordError.TOO_SHORT
    new != confirm -> ChangePasswordError.MISMATCH
    else -> null
}

/** Progreso de la barra de fuerza de contraseña (RF-96.5). */
internal fun passwordStrengthFraction(strength: PasswordStrength): Float = when (strength) {
    PasswordStrength.WEAK -> 0.25f
    PasswordStrength.MEDIUM -> 0.5f
    PasswordStrength.STRONG -> 0.75f
    PasswordStrength.VERY_STRONG -> 1.0f
}
