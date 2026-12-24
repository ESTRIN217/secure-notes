# Spec 087 — Diálogo «Ir a la línea» con el lenguaje de ajustes

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

El diálogo `JumpToLineDialog` del editor Markup sigue usando `AlertDialog`, un `OutlinedTextField`
heredado y botones Material por defecto. La spec 083 llevó las piezas del lenguaje de ajustes a
`:tema/components` y migró `NewFileDialog`; la spec 086 hizo lo propio con `LanguageSelectorDialog` y
dejó explícitamente fuera este diálogo.

El objetivo es aplicar a «Ir a la línea» el mismo lenguaje visual de ajustes (`SettingsDialogShell` y
`SettingsTextField`) sin cambiar su validación, sus callbacks, sus textos ni sus `testTag`.

## Usuarios

- Quien salta a una línea desde el menú del editor Markup.
- Quien mantiene la interfaz y necesita que los diálogos del editor y de ajustes compartan lenguaje.

## Historias de usuario

- HU-1. Como usuario, quiero que el diálogo «Ir a la línea» se vea como los demás diálogos y hojas de
  la app.
- HU-2. Como usuario, quiero seguir escribiendo una línea, viendo el error si es inválida y saltando a
  la línea con las mismas acciones y textos.
- HU-3. Como desarrollador, quiero reutilizar las piezas compartidas sin duplicar código ni invertir
  la dependencia entre módulos.

## Definiciones

- **Lenguaje de ajustes**: superficie redondeada de 28 dp (`SettingsDialogShell`), campo redondeado de
  16 dp sobre `surfaceContainerHigh` (`SettingsTextField`), tipografía del tema y acciones al pie.
- **Diálogo «Ir a la línea»**: `JumpToLineDialog` de `:editor-markup`.

## Requisitos funcionales

- RF-1009. EL SISTEMA muestra `JumpToLineDialog` sobre `SettingsDialogShell` con el título
  `menu_jump_line` y sin `AlertDialog`.
- RF-1010. EL SISTEMA usa `SettingsTextField` para el número de línea, con teclado numérico, una sola
  línea, etiqueta `jump_line_label` y `testTag("jump_line_input")`.
- RF-1011. CUANDO el usuario escribe, EL SISTEMA conserva solo dígitos y limpia el error previo.
- RF-1012. MIENTRAS no hay error, EL SISTEMA muestra `jump_line_hint` bajo el campo en `bodySmall` y
  color `onSurfaceVariant`; SI hay error, ENTONCES EL SISTEMA lo muestra en el texto de apoyo del campo
  con `jump_line_invalid` y oculta la ayuda.
- RF-1013. CUANDO el usuario confirma, EL SISTEMA convierte el texto a número y, si está entre 1 y
  `totalLines`, invoca `onJump` y después `onDismiss`; SI no lo está o no es un número, ENTONCES fija el
  error de línea inválida sin cerrar el diálogo.
- RF-1014. EL SISTEMA coloca al pie las acciones Cancelar (`TextButton`) e Ir (`Button` con
  `testTag("jump_line_confirm_btn")`), conservando `cancel` y `go`.
- RF-1015. CUANDO el diálogo se cierra por fuera o por atrás, EL SISTEMA invoca `onDismiss` sin llamar a
  `onJump`.
- RF-1016. EL SISTEMA añade la cadena `jump_line_label` a todos los locales del editor y reutiliza
  `menu_jump_line`, `jump_line_hint`, `jump_line_invalid`, `go` y `cancel`.

## Requisitos no funcionales

- RNF-462. Sin dependencias ni artefactos nuevos en el APK.
- RNF-463. La dirección de dependencias se conserva: `:app` → `:editor-markup` → `:tema`; no se
  modifica `:tema` ni `:app`.
- RNF-464. Una invariante de fuentes en `:editor-markup` vigila el uso de las piezas compartidas, la
  ausencia de `AlertDialog`/`OutlinedTextField` y la conservación de los `testTag` y la cadena nueva en
  todos los locales del editor.
- RNF-465. Las pruebas de `:tema` y `:editor-markup`, las invariantes dirigidas de `:app` y las
  compilaciones disponibles en el host quedan en verde.

## Casos límite

- Entrada vacía: al confirmar se marca error de línea inválida y el diálogo sigue abierto.
- Entrada no numérica: se descartan los caracteres no dígitos al escribir.
- `0`, números mayores que `totalLines` o fuera de rango de `Int`: error de línea inválida.
- Edición tras un error: el error desaparece y vuelve a mostrarse la ayuda.
- Números con ceros a la izquierda: se interpretan por su valor numérico.
- Tema claro, oscuro y dinámico: se usan los roles del tema, sin colores literales.
- Texto grande: la ayuda y el error quedan en el texto de apoyo/ayuda del campo; la etiqueta es corta.

## Fuera de alcance

- Migrar otros diálogos del editor (`ConfirmDeleteDialog` u otros).
- Cambiar la validación, los callbacks, el rango aceptado o el comportamiento de salto.
- Modificar `SettingsDialogShell`, `SettingsTextField` o cualquier pieza de `:tema`.
- Cambiar el resto de textos o traducciones existentes.

## Criterios de finalización

- `JumpToLineDialog` usa `SettingsDialogShell` y `SettingsTextField`, conserva sus textos, validación,
  callbacks y `testTag`, y ya no usa `AlertDialog` ni `OutlinedTextField`.
- `jump_line_label` existe en todos los locales del editor.
- Invariante de fuentes nueva y suites dirigidas en verde.
