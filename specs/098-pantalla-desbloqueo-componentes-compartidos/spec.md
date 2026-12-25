# Spec 098 — Pantalla de desbloqueo con componentes compartidos
Estado: implementada

## Contexto y objetivo
`LockScreen` conserva una tarjeta propia con borde, textos de cabecera con tamaños y pesos fijos, un color verde literal, un campo seguro directo y realimentación de error en textos sueltos. El objetivo es llevar la pantalla al lenguaje de ajustes compartido reutilizando `SettingsGroupedCard`, `SettingsBadge` y `SettingsSecureField`, sin cambiar el flujo de desbloqueo ni sus textos.

## Usuarios
- Usuario que desbloquea la app con contraseña, PIN o biometría.
- Usuario que ve un error de contraseña o un aviso de límite de intentos.
- Quien mantiene la interfaz y quiere que el desbloqueo use las mismas piezas que el resto de ajustes.

## Historias de usuario
- HU-1. Como usuario, quiero que la pantalla de desbloqueo se vea coherente con los ajustes y el resto de la app.
- HU-2. Como usuario, quiero ver el error de contraseña o el límite de intentos junto al campo que debo corregir.
- HU-3. Como desarrollador, quiero que el desbloqueo reutilice las piezas compartidas y no repita campos, tarjetas ni estilos manuales.

## Requisitos funcionales
- RF-98.1: EL SISTEMA muestra la tarjeta de desbloqueo con la superficie compartida `SettingsGroupedCard`, conservando el `Scaffold`, el centrado y el padding de la pantalla.
- RF-98.2: EL SISTEMA muestra el icono de candado, el nombre de la app con un rol tipográfico del tema y el estado de cifrado con `SettingsBadge`, sin tamaños, pesos ni colores literales.
- RF-98.3: EL SISTEMA usa `SettingsSecureField` para la contraseña o PIN, conserva el teclado numérico en modo PIN y mantiene el `testTag` `password_input`.
- RF-98.4: CUANDO la contraseña es incorrecta o hay límite de intentos, EL SISTEMA muestra el mensaje correspondiente en el texto de apoyo del campo compartido; si coinciden ambos, muestra los dos mensajes.
- RF-98.5: EL SISTEMA conserva el botón principal de desbloqueo con su `testTag` `unlock_button` y el estado deshabilitado durante el límite de intentos.
- RF-98.6: CUANDO la biometría está activada y disponible, EL SISTEMA muestra el botón de desbloqueo biométrico con su icono, conservando la autenticación y los avisos existentes.
- RF-98.7: EL SISTEMA conserva las firmas de `LockScreenContent` y `LockScreenUiState`, los textos existentes y todos los `testTag`.

## Requisitos no funcionales
- RNF-98.1: Sin dependencias ni cadenas nuevas; no se tocan locales.
- RNF-98.2: Sin tamaños de fuente, pesos de fuente ni colores literales en `LockScreen`.
- RNF-98.3: Las invariantes de fuentes vigilan que Desbloqueo use las piezas compartidas y que `SettingsSecureField` solo se use en Privacidad, Backup y Desbloqueo.
- RNF-98.4: `:tema:test`, las pruebas puras dirigidas de `:app` y la compilación `independent` quedan en verde.
- RNF-98.5: La captura `greeting.png` se regenera donde Roborazzi pueda ejecutarse; en este host aarch64 no corre.

## Casos límite
- Contraseña incorrecta y límite de intentos activos a la vez: se muestran ambos mensajes.
- Límite de intentos activo: el campo queda en error y el botón principal deshabilitado.
- Biometría no disponible o fallida: se conservan los avisos existentes.
- Error corregido al editar la contraseña: se limpia el estado de error como hasta ahora.

## Fuera de alcance
- Cambiar la lógica de desbloqueo, biometría o límite de intentos.
- Cambiar la firma de `LockScreenContent` o `LockScreenUiState`.
- Sustituir los botones por filas de ajustes.

## Criterios de finalización
- `LockScreen` usa `SettingsGroupedCard`, `SettingsBadge` y `SettingsSecureField`, sin `OutlinedCard`, `OutlinedSecureTextField`, colores literales ni estilos manuales.
- Las invariantes y la documentación de `SettingsSecureField` están actualizadas.
- Las pruebas y la compilación pasan y `MEMORY.md` queda actualizado.

## Dudas abiertas
- Ninguna: el usuario confirmó reutilizar `SettingsSecureField`, usar `SettingsBadge` y mostrar la realimentación en el `supportingText`.
