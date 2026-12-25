# Spec 097 — Copia de seguridad y restauración con componentes compartidos
Estado: implementada

## Contexto y objetivo
`BackupRestoreScreen` ya usa algunas piezas del lenguaje de ajustes, pero conserva tres `AlertDialog` heredados, un `OutlinedSecureTextField` directo, un desplegable de intervalo construido con `ExposedDropdownMenuBox`/`OutlinedTextField` y textos con pesos manuales. La sección de nube (`DriveCloudSection`, flavor `full`) también fija pesos de fuente a mano y usa botones sueltos para las acciones de subir y restaurar. El objetivo es llevar ambas superficies al lenguaje de ajustes compartido y reutilizar `SettingsSecureField` sin cambiar el comportamiento.

## Usuarios
- Usuario que crea copias de seguridad locales, restaura una copia o gestiona la copia automática en la nube.
- Usuario que elige cada cuánto se hace la copia automática.
- Quien mantiene la interfaz y quiere que Copia de seguridad use las mismas piezas que el resto de ajustes.

## Historias de usuario
- HU-1. Como usuario, quiero que los avisos y diálogos de copia de seguridad tengan el mismo aspecto que el resto de diálogos de ajustes.
- HU-2. Como usuario, quiero elegir el intervalo de copia automática con opciones claras y reconocibles como selección única.
- HU-3. Como desarrollador, quiero que Copia de seguridad reutilice los componentes compartidos y no repita campos ni diálogos heredados.

## Definiciones
- **Copia de seguridad:** pantalla de Copia y Restauración (`BackupRestoreScreen`) junto con la sección de nube (`DriveCloudSection`) del flavor `full`.
- **Campo seguro compartido:** `SettingsSecureField` de `:tema/components`, creado en la spec 096 para Privacidad y Seguridad y ampliado aquí a la restauración de copias.

## Requisitos funcionales
- RF-97.1: EL SISTEMA muestra los tres avisos de copia de seguridad (contraseña de restauración, copia en la nube encontrada y conflicto de versiones) con la superficie de diálogo compartida (`SettingsDialogShell`), conservando títulos, mensajes, iconos decorativos y textos de acción.
- RF-97.2: CUANDO se pide la contraseña de una copia cifrada, EL SISTEMA usa `SettingsSecureField` en el diálogo y conserva el aviso, el botón Cancelar, el botón Descifrar y restaurar, y las llamadas al ViewModel con contraseña vacía al cancelar o cerrar.
- RF-97.3: CUANDO se muestra el aviso de copia en la nube encontrada, EL SISTEMA ofrece No ahora y Restaurar, conservando sus callbacks actuales.
- RF-97.4: CUANDO se muestra el conflicto de versiones, EL SISTEMA muestra el mensaje con las fechas y la diferencia calculadas como hasta ahora y ofrece Sobrescribir y Descargar con sus callbacks actuales; cerrar por fuera conserva `dismissVersionConflict`.
- RF-97.5: CUANDO la copia automática está activa, EL SISTEMA muestra una fila de acción compartida con el intervalo actual y, al pulsarla, abre un diálogo con las cuatro opciones de intervalo en filas de selección compartidas; elegir una opción guarda el intervalo y cierra; Cancelar cierra sin cambiar.
- RF-97.6: EL SISTEMA conserva el resto de la pantalla de copia de seguridad: carga esqueleto con tarjetas agrupadas, sección de nube condicionada por `HAS_GOOGLE_DRIVE`, tarjetas de cifrado/copia automática/copia local, `ButtonGroup` de exportar e importar, `SettingsBadge`, `testTag` existentes y el `contentPadding` horizontal de 16 dp.
- RF-97.7: EN la sección de nube, EL SISTEMA muestra las acciones de subir y restaurar con `ButtonGroup` (con sus iconos y deshabilitadas mientras hay sincronización) y conserva la acción de enlazar/desenlazar, el icono, la insignia y el progreso ondulado.
- RF-97.8: EL SISTEMA usa roles tipográficos para los títulos de las tarjetas de nube y de copia local, sin pesos de fuente manuales en las dos superficies.

## Requisitos no funcionales
- RNF-97.1: Sin dependencias nuevas ni cadenas nuevas; se reutilizan claves existentes.
- RNF-97.2: Las invariantes de fuentes vigilan que `BackupRestoreScreen` use los diálogos, filas y campo seguro compartidos y no use `AlertDialog`, `OutlinedSecureTextField`, `OutlinedTextField` ni `ExposedDropdownMenuBox`; que `DriveCloudSection` use `ButtonGroup` y no fije `fontWeight`; y que `SettingsSecureField` solo se use en Privacidad y Seguridad y en Copia de seguridad (no en `LockScreen`).
- RNF-97.3: Sin colores literales ni tamaños de fuente manuales; se conservan los roles del tema.
- RNF-97.4: `:tema:test`, las invariantes dirigidas y la compilación `independent` quedan en verde.
- RNF-97.5: Esta spec amplía la decisión de la spec 096 sobre el uso exclusivo de `SettingsSecureField` en Privacidad y Seguridad; `LockScreen` sigue fuera de alcance.

## Casos límite
- Contraseña de restauración vacía al pulsar Descifrar y restaurar: se envía igual que antes.
- Aviso de conflicto cerrado por fuera: llama a `dismissVersionConflict`, no a una acción de resolución.
- Sincronización en curso: subir, restaurar y desenlazar siguen deshabilitados.
- Intervalo desconocido almacenado: la fila muestra el valor en bruto y el diálogo conserva las cuatro opciones conocidas.
- Copia automática desactivada: no se muestra la fila de intervalo.

## Fuera de alcance
- Cambiar la lógica de creación, cifrado, subida o restauración de copias.
- Cambiar el `LockScreen` o los demás usos de campos seguros.
- Cambiar `BackupViewModel`, `BackupAttachmentHelper` o la persistencia.

## Criterios de finalización
- `BackupRestoreScreen` usa `SettingsDialogShell`, `SettingsSelectionRow`, `SettingsActionRow` y `SettingsSecureField`; `DriveCloudSection` usa `ButtonGroup` y roles tipográficos.
- No quedan `AlertDialog`, `OutlinedSecureTextField`, `OutlinedTextField` ni `ExposedDropdownMenuBox` en `BackupRestoreScreen`.
- Las pruebas puras y las invariantes dirigidas pasan y la compilación `independent` queda en verde.
- `MEMORY.md` se actualiza.

## Dudas abiertas
- Ninguna: el usuario confirmó el diálogo de intervalo, incluir `DriveCloudSection` y reutilizar `SettingsSecureField`.
