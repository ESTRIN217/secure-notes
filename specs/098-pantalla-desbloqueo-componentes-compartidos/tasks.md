# Tareas 098 — Pantalla de desbloqueo con componentes compartidos
Estado: implementada

- [x] **T1. Refactorizar LockScreen con piezas compartidas.** RF-98.1–RF-98.7, RNF-98.2
  - Hecho cuando: usa `SettingsGroupedCard`, `SettingsBadge` y `SettingsSecureField`, conserva `LockScreenContent`, `LockScreenUiState`, los textos y los `testTag`, y no quedan tarjeta, campo ni estilos manuales.
- [x] **T2. Actualizar la documentación de SettingsSecureField y las invariantes.** RNF-98.3
  - Hecho cuando: el KDoc incluye Desbloqueo, la invariante permite el componente en Privacidad, Backup y Desbloqueo, y la nueva invariante vigila `LockScreen`.
- [x] **T3. Verificar y actualizar la memoria.** Criterio final
  - Hecho cuando: `:tema:test`, las pruebas puras dirigidas y la compilación `independent` pasan; la spec queda implementada y `MEMORY.md` actualizado.
