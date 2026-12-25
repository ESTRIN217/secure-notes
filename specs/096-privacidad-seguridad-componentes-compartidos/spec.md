# Spec 096 — Pantalla de Privacidad y Seguridad con componentes compartidos y confirmación al quitar la protección
Estado: implementada

## Contexto y objetivo
La pantalla de Privacidad y Seguridad todavía mezcla piezas del lenguaje de ajustes (`SettingsGroupedCard`, `SettingsSwitchRow`) con filas construidas a mano, `AlertDialog` heredados, `OutlinedSecureTextField` repetidos y botones sueltos dentro de una tarjeta. Además, quitar las credenciales de protección se ejecuta al instante, sin pedir confirmación. El objetivo es llevar la pantalla al lenguaje visual de ajustes con las piezas compartidas y añadir una confirmación explícita antes de eliminar la protección.

## Usuarios
- Usuario que crea sus credenciales de protección o gestiona la biometría, el bloqueo automático, las capturas y el cambio de contraseña.
- Usuario que quiere quitar la protección y necesita una confirmación antes de una acción irreversible.
- Quien mantiene la interfaz y necesita que Privacidad y Seguridad use las piezas compartidas de ajustes.

## Historias de usuario
- HU-1. Como usuario, quiero configurar y gestionar la privacidad y seguridad con el mismo aspecto coherente que el resto de ajustes para reconocer cada fila como una acción.
- HU-2. Como usuario, quiero que se me pida confirmación antes de quitar las credenciales de protección para no eliminar la protección por un toque accidental.
- HU-3. Como desarrollador, quiero que la pantalla use las piezas compartidas del lenguaje de ajustes y un campo seguro compartido para no repetir configuración de campos y diálogos.

## Definiciones
- **Campo seguro compartido:** pieza del lenguaje de ajustes para entradas enmascaradas (contraseña o PIN), con la misma superficie de 16 dp sobre `surfaceContainerHigh` que el campo de texto compartido, borde primario al enfocar y soporte de error.
- **Conflicto de confirmación:** diálogo de superficie compartida que explica el efecto de quitar la protección y ofrece Cancelar o Quitar.

## Requisitos funcionales
- RF-96.1: EL SISTEMA muestra el estado de cifrado de extremo a extremo en una tarjeta agrupada con icono, título y subtítulo de estado, en color primario si hay credenciales y de error si no las hay.
- RF-96.2: CUANDO no hay credenciales configuradas, EL SISTEMA muestra la sección de creación con la selección de tipo (PIN o contraseña) en filas de selección compartidas que anuncian el rol de opción de radio y marcan la elegida con un check.
- RF-96.3: EL SISTEMA usa el campo seguro compartido en todos los campos de contraseña o PIN de la pantalla (alta, confirmación, contraseña actual, nueva y confirmación del cambio), conservando las etiquetas y el teclado numérico en modo PIN.
- RF-96.4: EL SISTEMA conserva los `testTag` `setup_password_input`, `confirm_setup_password_btn` y `remove_password_btn`.
- RF-96.5: MIENTRAS se configura una contraseña en modo contraseña y el campo no está vacío, EL SISTEMA muestra la fuerza con etiqueta, color y barra de progreso; en el diálogo de cambio de contraseña, cuando la nueva contraseña no está vacía, muestra etiqueta y color de fuerza.
- RF-96.6: CUANDO el usuario pulsa Guardar en la creación de credenciales, EL SISTEMA valida la longitud mínima (4 en PIN, 6 en contraseña) y la coincidencia, avisa con los mismos mensajes de error y, si es válido, guarda las credenciales y cierra.
- RF-96.7: CUANDO hay credenciales configuradas, EL SISTEMA muestra el resumen de seguridad activa, el interruptor de biometría si está disponible, el interruptor de capturas y recientes, la fila de bloqueo automático con su valor actual, la fila de cambiar contraseña y la fila de eliminar credenciales de protección.
- RF-96.8: CUANDO el usuario pulsa la fila de bloqueo automático, EL SISTEMA abre un diálogo con las opciones de tiempo en filas de selección compartidas y superficie de diálogo compartida; al elegir una opción la guarda y cierra; Cancelar cierra sin cambiar el valor.
- RF-96.9: CUANDO el usuario pulsa la fila de cambiar contraseña, EL SISTEMA abre un diálogo con tres campos seguros (actual, nueva y confirmación) en la superficie compartida; valida que la actual no esté vacía, la longitud mínima y la coincidencia; muestra el error junto al campo correspondiente; si el cambio es correcto, avisa y cierra; si la contraseña actual no es correcta, marca error en el campo actual.
- RF-96.10: CUANDO el usuario pulsa la fila de eliminar credenciales de protección, EL SISTEMA abre un diálogo de confirmación con la superficie compartida, el mensaje del efecto de la acción y las acciones Cancelar y Quitar.
- RF-96.11: SI el usuario cancela la confirmación de quitar la protección, ENTONCES EL SISTEMA cierra el diálogo sin modificar credenciales ni biometría.
- RF-96.12: CUANDO el usuario confirma quitar la protección, EL SISTEMA elimina las credenciales de protección y la biometría como hasta ahora y cierra la pantalla.
- RF-96.13: EL SISTEMA conserva el comportamiento de biometría (disponibilidad, alta con huella y desactivación), capturas y recientes, y el aviso de biometría no disponible.

## Requisitos no funcionales
- RNF-96.1: Sin dependencias nuevas; el campo seguro compartido usa Material 3 y el resto del lenguaje de ajustes.
- RNF-96.2: Sin cadenas nuevas salvo el mensaje de confirmación de quitar la protección, presente en los 9 locales de la app; el resto reutiliza claves existentes.
- RNF-96.3: La validación de alta y cambio de contraseña y la fracción de fuerza se calculan en funciones puras con prueba JUnit.
- RNF-96.4: Las invariantes de fuentes vigilan que Privacidad y Seguridad use los componentes compartidos, no use `AlertDialog` ni `OutlinedSecureTextField` directos, y que el campo seguro compartido solo se use en esta pantalla.
- RNF-96.5: La pantalla no fija tamaños de fuente ni usa colores literales; respeta la escala tipográfica y los roles de color del tema.
- RNF-96.6: `:tema:test`, las pruebas puras dirigidas de `:app` y la compilación `independent` quedan en verde.

## Casos límite
- Contraseña actual vacía en el cambio: error de longitud junto al campo actual, como el mensaje existente.
- Nueva contraseña más corta que el mínimo o distinta de la confirmación: error correspondiente sin llamar al almacenamiento.
- Contraseña actual incorrecta devuelta por el modelo: error junto al campo actual.
- Biometría no disponible: el interruptor no se muestra; si se intenta activar y falla el alta, se avisa y no queda activada.
- Bloqueo automático desactivado: la fila muestra Desactivado y la acción Cambiar/Activar según el valor actual.
- Cancelar cualquier diálogo: no cambia ningún estado ni credencial.

## Fuera de alcance
- Migrar `BackupRestoreScreen` o `LockScreen` al campo seguro compartido.
- Cambiar la lógica criptográfica o los métodos del ViewModel.
- Sustituir otros diálogos ajenos a esta pantalla.
- Cambiar el comportamiento de validación de contraseñas.

## Criterios de finalización
- La pantalla usa las piezas compartidas de ajustes y el campo seguro compartido, sin `AlertDialog` ni `OutlinedSecureTextField` directos.
- Quitar la protección pide confirmación y solo elimina al confirmar.
- Existen pruebas puras para las reglas de contraseña y las invariantes de fuentes actualizadas.
- `:tema:test`, las pruebas dirigidas y la compilación `independent` pasan.
- `MEMORY.md` se actualiza con esta entrega.

## Dudas abiertas
- Ninguna: el usuario confirmó las filas de acción, el uso exclusivo del campo seguro compartido en esta pantalla y añadir el diálogo de confirmación.
