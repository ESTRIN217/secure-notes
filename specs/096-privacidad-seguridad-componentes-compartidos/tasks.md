# Tareas 096 — Pantalla de Privacidad y Seguridad con componentes compartidos
Estado: implementada

- [x] **T1. Crear las reglas puras de contraseña y su test.** RF-96.6, RF-96.9, RNF-96.3
  - Hecho cuando: `PrivacyPasswordRules.kt` expone `passwordMinLength`, `validateSetupPassword`, `validateChangePassword` y `passwordStrengthFraction`; `PrivacyPasswordRulesTest` cubre PIN/contraseña, longitudes, coincidencia, actual vacía y fracciones.
- [x] **T2. Añadir `SettingsSecureField` a `:tema/components`.** RF-96.3, RNF-96.1, RNF-96.2
  - Hecho cuando: el componente usa `OutlinedSecureTextField` con forma de 16 dp, `surfaceContainerHigh`, borde primario enfocado y `isError`/`supportingText`, sin recursos ni dependencias nuevas.
- [x] **T3. Refactorizar la pantalla de Privacidad y Seguridad con las piezas compartidas.** RF-96.1–RF-96.12, RNF-96.5
  - Hecho cuando: la pantalla usa `SettingsGroupedCard`, `SettingsSelectionRow`, `SettingsActionRow`, `SettingsSecureField`, `SettingsDialogShell` y `groupedCardShape`; conserva `testTag`; no usa `AlertDialog` ni `OutlinedSecureTextField` directos; quitar protección pide confirmación.
- [x] **T4. Añadir el mensaje de confirmación a los 9 locales.** RF-96.10, RNF-96.2
  - Hecho cuando: `remove_protection_confirm_message` existe en `values` y los 8 locales restantes, con apóstrofes escapados.
- [x] **T5. Actualizar las invariantes de fuentes.** RNF-96.4
  - Hecho cuando: `SettingsComponentsInvariantsTest` vigila el uso de las piezas compartidas en la pantalla y que `SettingsSecureField` solo se use en ella.
- [x] **T6. Verificar y actualizar la memoria.** Criterio final
  - Hecho cuando: `:tema:test`, las pruebas puras dirigidas de `:app` y la compilación `independent` pasan; la spec queda implementada y `MEMORY.md` actualizado.
