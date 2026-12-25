package com.example

import com.example.ui.settings.ChangePasswordError
import com.example.ui.settings.SetupPasswordError
import com.example.ui.settings.passwordMinLength
import com.example.ui.settings.passwordStrengthFraction
import com.example.ui.settings.validateChangePassword
import com.example.ui.settings.validateSetupPassword
import com.example.util.PasswordStrength
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Spec 096: reglas puras de contraseña de Privacidad y Seguridad. JVM puro, sin Robolectric. */
class PrivacyPasswordRulesTest {

    @Test
    fun `minimum length is four for PIN and six for password`() {
        assertEquals(4, passwordMinLength(PasswordType.PIN))
        assertEquals(6, passwordMinLength(PasswordType.PASSWORD))
    }

    @Test
    fun `setup rejects a short credential`() {
        assertEquals(
            SetupPasswordError.TOO_SHORT,
            validateSetupPassword("123", "123", PasswordType.PIN)
        )
        assertEquals(
            SetupPasswordError.TOO_SHORT,
            validateSetupPassword("12345", "12345", PasswordType.PASSWORD)
        )
    }

    @Test
    fun `setup rejects a mismatched confirmation`() {
        assertEquals(
            SetupPasswordError.MISMATCH,
            validateSetupPassword("1234", "1235", PasswordType.PIN)
        )
    }

    @Test
    fun `setup accepts a valid PIN or password`() {
        assertNull(validateSetupPassword("1234", "1234", PasswordType.PIN))
        assertNull(validateSetupPassword("Clave1!", "Clave1!", PasswordType.PASSWORD))
    }

    @Test
    fun `change rejects an empty or short input`() {
        assertEquals(
            ChangePasswordError.TOO_SHORT,
            validateChangePassword("", "Nueva1!", "Nueva1!", PasswordType.PASSWORD)
        )
        assertEquals(
            ChangePasswordError.TOO_SHORT,
            validateChangePassword("Vieja1!", "123", "123", PasswordType.PIN)
        )
    }

    @Test
    fun `change rejects a mismatched confirmation`() {
        assertEquals(
            ChangePasswordError.MISMATCH,
            validateChangePassword("Vieja1!", "Nueva1!", "Otra1!", PasswordType.PASSWORD)
        )
    }

    @Test
    fun `change accepts valid input`() {
        assertNull(validateChangePassword("Vieja1!", "Nueva1!", "Nueva1!", PasswordType.PASSWORD))
    }

    @Test
    fun `strength fractions grow with each level`() {
        assertEquals(0.25f, passwordStrengthFraction(PasswordStrength.WEAK))
        assertEquals(0.5f, passwordStrengthFraction(PasswordStrength.MEDIUM))
        assertEquals(0.75f, passwordStrengthFraction(PasswordStrength.STRONG))
        assertEquals(1.0f, passwordStrengthFraction(PasswordStrength.VERY_STRONG))
    }
}
