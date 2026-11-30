# Tareas — Spec 048

- [x] **T1. Crear `SettingsComponentsInvariantsTest` en rojo.** RF-396.
  Hecho cuando: el test compila, falla enumerando pantallas con `SettingsWidgets` y no depende de Robolectric.

- [x] **T2. Añadir `SettingsSwitchRow`, `SettingsActionRow` y `SettingsGroupedCard` a `SettingsComponents.kt`.** RF-389, RF-392, RF-393.
  Hecho cuando: los tres composables existen, usan `Surface`/`groupedCardShape`, `MaterialTheme` y sin colores literales.

- [x] **T3. Migrar `SettingsCategoryDetail.kt` y `LanguageOptions.kt`.** RF-390…RF-394.
  Hecho cuando: `Section`/`RowDivider` desaparecen y las filas usan los componentes nuevos sin cambiar callbacks.

- [x] **T4. Migrar `PrivacySettingsScreen.kt`.** RF-390…RF-394.
  Hecho cuando: no quedan tiles antiguos; diálogos, radio buttons y progreso intactos.

- [x] **T5. Migrar `BackupRestoreScreen.kt`.** RF-390…RF-394.
  Hecho cuando: `EncryptionSection` y `LocalSection` usan filas/tarjetas nuevas; lógica de copia intacta.

- [x] **T6. Migrar `StorageManagerScreen.kt`.** RF-390…RF-394.
  Hecho cuando: secciones y herramientas usan los componentes nuevos; analyze/borrado intactos.

- [x] **T7. Migrar `UpdateInfoScreen.kt`.** RF-390…RF-394.
  Hecho cuando: estados de descarga y ajustes usan los componentes nuevos; ViewModel intacto.

- [x] **T8. Migrar `AboutScreen.kt`, `LicensesScreen.kt` y `ChangelogSheet.kt`.** RF-390…RF-394.
  Hecho cuando: no quedan tiles antiguos en esos archivos.

- [x] **T9. Migrar `AiSettingsScreen.kt`.** RF-390…RF-394.
  Hecho cuando: configuración Ollama, modelos y descarga usan filas/tarjetas nuevas; paneles especiales conservados.

- [x] **T10. Migrar los 5 consumidores de `ui/` y borrar `SettingsWidgets.kt`.** RF-395.
  Hecho cuando: `AttachmentAiSheet`, `MoreFormattingSheet`, `MoreOptionsDialog`, `ShareFormatSheet` y el bloque de `NoteEditorScreen` usan los componentes nuevos, el archivo viejo no existe y `docs/GUIDELINES.md` nombra `SettingsComponents.kt` como patrón centralizado.

- [x] **T11. Validar y cerrar.** RF-396.
  Hecho cuando: invariante en verde, compilación y `testIndependentDebugUnitTest` correctos, sin `Color(0x…)` nuevo, `MEMORY.md` actualizado y spec marcada como implementada.
- [x] **T12. Restaurar el padding horizontal de Copia y Almacenamiento.** RF-395 (corrección).
  Hecho cuando: ambas listas declaran `PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)`, el `Snackbar` no lleva padding propio y el invariante nuevo pasa.
- [x] **T13. Recuperar `SettingsBadge` en Acerca de.** RF-389 (corrección, 2026-11-30).
  Hecho cuando: `SettingsBadge` vive en `SettingsComponents.kt`, `AboutScreen` lo usa con guardas para las etiquetas nullable y el invariante deja de tratarlo como widget retirado.
