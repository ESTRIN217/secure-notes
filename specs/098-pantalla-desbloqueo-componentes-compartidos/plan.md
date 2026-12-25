# Plan 098 — Pantalla de desbloqueo con componentes compartidos
Estado: implementada

## Archivos y responsabilidades
- `app/src/main/java/com/example/ui/LockScreen.kt`: tarjeta con `SettingsGroupedCard`, cabecera con roles tipográficos y `SettingsBadge`, campo con `SettingsSecureField`, realimentación en `supportingText` y botones sin estilos manuales (RF-98.1–RF-98.7, RNF-98.2).
- `tema/src/main/java/com/estrin217/tema/components/SettingsSecureField.kt`: documentar el uso en Desbloqueo (RNF-98.3).
- `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt`: ampliar el alcance permitido de `SettingsSecureField` y vigilar las piezas de Desbloqueo (RNF-98.3).

## Algoritmo
1. Sustituir `OutlinedCard` y su borde por `SettingsGroupedCard(index = 0, count = 1)`, conservando el `Column` centrado.
2. En la cabecera, usar `Icons.Default.Lock` con color del tema, `headlineMedium` para `app_name` y `SettingsBadge` para `status_encrypted`.
3. Sustituir el campo directo por `SettingsSecureField` con `keyboardOptions` según `PasswordType`, `testTag("password_input")` y `supportingText` construido con los mensajes de error y límite.
4. Eliminar `LockFeedback`; el campo marca `isError` cuando hay algún mensaje y muestra uno o ambos textos.
5. En los botones, conservar `testTag("unlock_button")`, el estado deshabilitado y la biometría, eliminando tamaños y pesos manuales; el icono biométrico pasa a ser decorativo porque el texto ya etiqueta el botón.
6. Actualizar invariantes y ejecutar las comprobaciones.

## Decisiones y alternativas
- **`SettingsBadge` para el estado de cifrado:** reutiliza una pieza compartida y elimina el verde literal; alternativa descartada: texto con color semántico propio.
- **Realimentación en `SettingsSecureField`:** evita textos sueltos y asocia el error al campo, igual que el cambio de contraseña; alternativa descartada: conservar `LockFeedback`.
- **Botones Material 3 sin piezas de ajustes:** la pantalla tiene una acción principal y una alternativa biométrica, no filas de navegación; alternativa descartada: convertir acciones en `SettingsActionRow`.

## Estrategia de tests
- `./gradlew :tema:test`.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.SettingsComponentsInvariantsTest" --tests "com.example.PrivacyPasswordRulesTest"`.
- `./gradlew :app:compileIndependentDebugKotlin --rerun`.
- La captura `greeting.png` queda pendiente de regenerar en un host con Roborazzi.

## Cobertura RF
- RF-98.1, RF-98.2: tarjeta y cabecera compartidas.
- RF-98.3, RF-98.4: campo seguro y realimentación en `supportingText`.
- RF-98.5, RF-98.6: botones y biometría conservados.
- RF-98.7: firmas, textos y `testTag` invariantes.
- RNF-98.1–RNF-98.5: sin recursos nuevos, invariantes, verificación y nota de captura.
