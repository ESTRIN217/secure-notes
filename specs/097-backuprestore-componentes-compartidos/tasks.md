# Tareas 097 — Copia de seguridad y restauración con componentes compartidos
Estado: implementada

- [x] **T1. Migrar los diálogos de BackupRestoreScreen a SettingsDialogShell y SettingsSecureField.** RF-97.1–RF-97.4, RNF-97.2
  - Hecho cuando: los tres diálogos usan el shell compartido, el de contraseña usa `SettingsSecureField` y se conservan textos, iconos decorativos, callbacks y `dismissVersionConflict` al cerrar por fuera.
- [x] **T2. Cambiar el intervalo de copia automática a fila de acción y diálogo de selección.** RF-97.5, RF-97.6
  - Hecho cuando: `EncryptionSection` usa `SettingsActionRow` y `AutoBackupIntervalDialog` con `SettingsSelectionRow`; no quedan `ExposedDropdownMenuBox` ni `OutlinedTextField`; se conservan los cuatro valores y el cierre al elegir.
- [x] **T3. Refactorizar DriveCloudSection con ButtonGroup y roles tipográficos.** RF-97.7, RF-97.8
  - Hecho cuando: subir y restaurar usan `ButtonGroup` con iconos y `enabled = !isSyncing`; se conservan enlazar/desenlazar, el progreso ondulado y la insignia; no hay `fontWeight` manual.
- [x] **T4. Actualizar invariantes y documentación del campo seguro.** RNF-97.2, RNF-97.5
  - Hecho cuando: `SettingsComponentsInvariantsTest` vigila BackupRestore, DriveCloudSection y que `SettingsSecureField` solo se use en Privacidad y Backup; `SettingsSecureField` documenta ambos usos.
- [x] **T5. Verificar y actualizar la memoria.** Criterio final
  - Hecho cuando: `:tema:test`, las pruebas puras dirigidas y la compilación `independent` pasan; la spec queda implementada y `MEMORY.md` actualizado.
