# Plan 097 — Copia de seguridad y restauración con componentes compartidos
Estado: implementada

## Archivos y responsabilidades
- `app/src/main/java/com/example/ui/settings/BackupRestoreScreen.kt`: diálogos con `SettingsDialogShell`, restauración con `SettingsSecureField`, fila de intervalo con `SettingsActionRow`, diálogo de intervalo con `SettingsSelectionRow`, títulos con roles tipográficos (RF-97.1–RF-97.6, RF-97.8).
- `app/src/full/java/com/example/ui/settings/DriveCloudSection.kt`: acciones de nube con `ButtonGroup` y título sin peso manual (RF-97.7, RF-97.8).
- `tema/src/main/java/com/estrin217/tema/components/SettingsSecureField.kt`: solo actualizar la documentación de su uso (RNF-97.5).
- `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt`: invariantes de BackupRestore, DriveCloudSection y alcance de `SettingsSecureField` (RNF-97.2).

## Algoritmo
1. Sustituir los tres `AlertDialog` por composables privados con `SettingsDialogShell`:
   - `RestorePasswordDialog`: mensaje + `SettingsSecureField` + Cancelar / Descifrar y restaurar; limpiar la contraseña local al cerrar o confirmar.
   - `CloudBackupPromptDialog`: icono decorativo + mensaje + No ahora / Restaurar.
   - `VersionConflictDialog`: icono decorativo + mensaje con `formatBackupTime`/`formatBackupDiff` + Sobrescribir / Descargar; `onDismiss` separado llama a `dismissVersionConflict`.
2. En `EncryptionSection`, sustituir la tarjeta con `ExposedDropdownMenuBox` por `SettingsActionRow` con `trailingBadge` del intervalo actual; al pulsar abrir `AutoBackupIntervalDialog` con las cuatro opciones en `SettingsSelectionRow`; seleccionar llama a `onAutoBackupIntervalChange` y cierra.
3. Quitar `@OptIn(ExperimentalMaterial3Api::class)` de `EncryptionSection` y usar `titleMediumEmphasized` en títulos de tarjeta.
4. En `DriveCloudSection.CloudSection`, cambiar el `Row` de dos `OutlinedButton` por `ButtonGroup` con `clickableItem` (icono, `enabled = !isSyncing`), añadir `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`, y conservar las acciones de enlazar/desenlazar, el progreso ondulado y los textos.
5. Actualizar las invariantes y ejecutar las comprobaciones.

## Decisiones y alternativas
- **Intervalo con fila de acción + diálogo de selección:** misma semántica de selección única que el bloqueo automático de Privacidad y reutiliza piezas existentes; alternativa descartada: conservar el desplegable y extender `SettingsTextField` con `readOnly`/anclaje de menú, que añade API y mantiene un patrón distinto al resto de ajustes.
- **`ButtonGroup` para subir/restaurar en la nube:** ya se usa en Copia local y admite icono y `enabled`; alternativa descartada: mantener los dos `OutlinedButton` en un `Row`.
- **Enlazar/desenlazar como `OutlinedButton`:** son una acción única de ancho completo dentro de la tarjeta, no una selección ni un grupo; alternativa descartada: convertirlas en filas de ajuste fuera de la tarjeta, que cambiaría la jerarquía.
- **Campo seguro compartido en la restauración:** reutiliza la pieza de la spec 096 y amplía su alcance; alternativa descartada: mantener `OutlinedSecureTextField` directo en Backup.

## Estrategia de tests
- `./gradlew :tema:test`.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.SettingsComponentsInvariantsTest" --tests "com.example.PrivacyPasswordRulesTest"`.
- `./gradlew :app:compileIndependentDebugKotlin --rerun`.
- No hay pruebas de UI instrumentadas; la verificación visual queda pendiente de dispositivo.

## Cobertura RF
- RF-97.1–RF-97.4: diálogos compartidos en `BackupRestoreScreen`.
- RF-97.5: `EncryptionSection` + `AutoBackupIntervalDialog`.
- RF-97.6: conservación de tarjetas, `ButtonGroup` local, insignias y padding.
- RF-97.7–RF-97.8: `DriveCloudSection` con `ButtonGroup` y roles tipográficos.
- RNF-97.1–RNF-97.5: sin cadenas/dependencias nuevas, invariantes actualizadas y compilación independiente.
