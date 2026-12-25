# Plan 096 — Pantalla de Privacidad y Seguridad con componentes compartidos
Estado: implementada

## Archivos y responsabilidades
- `tema/src/main/java/com/estrin217/tema/components/SettingsSecureField.kt`: campo seguro compartido del lenguaje de ajustes (RF-96.3, RNF-96.1, RNF-96.2).
- `app/src/main/java/com/example/ui/settings/PrivacyPasswordRules.kt`: funciones puras de validación de contraseña y fracción de fuerza (RF-96.6, RF-96.9, RNF-96.3).
- `app/src/main/java/com/example/ui/settings/PrivacySettingsScreen.kt`: composables de estado, alta, seguridad activa, diálogos de bloqueo automático, cambio de contraseña y confirmación de quitar protección (RF-96.1–RF-96.13, RNF-96.5).
- `app/src/main/res/values*/strings.xml`: clave `remove_protection_confirm_message` en los 9 locales (RNF-96.2).
- `app/src/test/java/com/example/PrivacyPasswordRulesTest.kt`: pruebas puras de las reglas (RNF-96.3).
- `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt`: invariantes de uso de piezas compartidas en la pantalla (RNF-96.4).

## Funciones puras
- `passwordMinLength(type: PasswordType): Int` → 4 para PIN, 6 para contraseña.
- `validateSetupPassword(input, confirm, type): SetupPasswordError?` → `TOO_SHORT`, `MISMATCH` o `null`.
- `validateChangePassword(current, new, confirm, type): ChangePasswordError?` → `TOO_SHORT` (incluye actual vacía, comportamiento existente), `MISMATCH` o `null`.
- `passwordStrengthFraction(strength: PasswordStrength): Float` → 0.25, 0.5, 0.75, 1.0.

## Algoritmo
1. La pantalla recoge el estado del ViewModel y mantiene el alta de biometría como hasta ahora.
2. Si no hay contraseña: filas de tipo agrupadas, tarjeta con campos seguros, fuerza y botón de guardar; al guardar valida con `validateSetupPassword`, avisa con toast o llama a `setMasterPassword` y `onDone`.
3. Si hay contraseña: grupo de tarjetas con resumen, biometría (si existe), capturas, bloqueo automático, cambiar contraseña y quitar protección; `cardCount` pasa a 6 con biometría y 5 sin ella.
4. Bloqueo automático abre `SettingsDialogShell` con `SettingsSelectionRow` por opción; seleccionar guarda y cierra.
5. Cambiar contraseña abre `SettingsDialogShell` con tres `SettingsSecureField`; validar con `validateChangePassword`, llamar a `changePassword` del ViewModel y mostrar error por campo o avisar y cerrar.
6. Quitar protección abre `SettingsDialogShell` con mensaje y botones Cancelar/Quitar; confirmar llama a `deletePassword` y `onDone`.

## Decisiones y alternativas
- **Campo seguro en `:tema/components`:** reutiliza `rememberSyncedTextFieldState` y el aspecto de `SettingsTextField`; alternativa descartada: repetir `OutlinedSecureTextField` en la pantalla o migrar también copia de seguridad y bloqueo, fuera de alcance por decisión del usuario.
- **Filas de acción para cambiar y quitar protección:** sustituyen a los dos botones de 50 dp dentro de una tarjeta; alternativa descartada: conservar botones sueltos, que rompen el patrón de filas de ajustes.
- **Confirmación mediante `SettingsDialogShell`:** coherente con los demás diálogos; alternativa descartada: `AlertDialog` o snackbar con deshacer (la eliminación de credenciales no es trivialmente reversible).
- **Errores del cambio por campo:** se marca el campo implicado con `isError` y `supportingText`; alternativa descartada: texto suelto bajo todos los campos, que no indica cuál corregir.
- **Funciones puras de validación:** permiten probar en este host aarch64 sin Robolectric y eliminan condicionales duplicados en la pantalla.

## Estrategia de tests
- `./gradlew :tema:test` para el módulo compartido.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.PrivacyPasswordRulesTest" --tests "com.example.SettingsComponentsInvariantsTest"` (pruebas puras y de invariantes).
- `./gradlew :app:compileIndependentDebugKotlin --rerun` y verificación de recursos AAPT con la tarea de compilación que procese recursos si hace falta.
- La suite Robolectric/Roborazzi completa no corre en este host aarch64; CI la ejecuta en x86_64.

## Cobertura RF
- RF-96.1, RF-96.2, RF-96.5: `PrivacySettingsScreen` con piezas compartidas.
- RF-96.3, RF-96.4: `SettingsSecureField` y `testTag` conservados.
- RF-96.6, RF-96.9: reglas puras y diálogos.
- RF-96.7, RF-96.8, RF-96.10–RF-96.13: secciones y diálogos con el mismo estado del ViewModel y confirmación.
- RNF-96.1–RNF-96.6: piezas compartidas, locales, pruebas puras e invariantes.
