# Plan 087 — Diálogo «Ir a la línea» con el lenguaje de ajustes

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/components/EditorDialogs.kt` | `JumpToLineDialog` pasa a `SettingsDialogShell` + `SettingsTextField` con ayuda, error y acciones al pie. | RF-1009…RF-1015 |
| `editor-markup/src/main/res/values*/strings.xml` (8 locales) | Nueva cadena `jump_line_label`; resto de textos reutilizados. | RF-1010, RF-1016 |
| `editor-markup/src/test/.../JumpToLineDialogInvariantsTest.kt` | Invariante de fuentes del diálogo, `testTag` y cadena en todos los locales del editor. | RNF-464 |
| `specs/087-dialogo-ir-a-linea-lenguaje-ajustes/` | Spec, plan y tareas. | — |

## Algoritmo

```
JumpToLineDialog(totalLines, onDismiss, onJump):
  invalidLineMessage = stringResource(jump_line_invalid, totalLines)
  lineInput = remember mutableStateOf("")
  error = remember mutableStateOf<String?>(null)

  SettingsDialogShell(title = menu_jump_line, onDismiss):
    SettingsTextField(
      value = lineInput,
      onValueChange = { lineInput = it.filter(Char::isDigit); error = null },
      label = jump_line_label,
      isError = error != null,
      supportingText = error,
      keyboardOptions = KeyboardOptions(keyboardType = Number),
      modifier = testTag("jump_line_input")
    )
    si error == null:
      Spacer(8dp)
      Text(jump_line_hint(totalLines), bodySmall, onSurfaceVariant)

    Spacer(24dp)
    Row(End):
      TextButton(onDismiss) { Text(cancel) }
      Spacer(8dp)
      Button(onClick = submit, testTag("jump_line_confirm_btn")) { Text(go) }

  submit:
    num = lineInput.toIntOrNull()
    si num != null y num in 1..totalLines:
      onJump(num); onDismiss()
    si no:
      error = invalidLineMessage
```

## Decisiones

- **`SettingsTextField` en vez de `OutlinedTextField`.** Aporta la superficie de 16 dp sobre
  `surfaceContainerHigh` y el borde primario solo al enfocar, como `NewFileDialog` (spec 083).
- **Etiqueta corta nueva `jump_line_label` y ayuda con `jump_line_hint`.** `SettingsTextField` exige
  etiqueta; usar la ayuda larga («Introduce el número de línea (1 - N):») como etiqueta flotante se
  recorta en pantallas estrechas y tamaños de texto grandes. Alternativa descartada: reutilizar
  `menu_jump_line` (duplicaría el título) o ampliar `SettingsTextField` con etiqueta opcional (cambia
  una pieza compartida por un solo diálogo).
- **Ayuda oculta con error, como en `NewFileDialog`.** El texto de apoyo del campo ya ocupa ese lugar y
  mostrar los dos apila mensajes redundantes. Alternativa descartada: dejar la ayuda siempre arriba y
  meter el error solo debajo.
- **Acciones al pie con `TextButton` + `Button`.** Sigue el mismo patrón que `NewFileDialog` y
  `LanguageSelectorDialog`; se conservan `cancel`, `go` y `testTag("jump_line_confirm_btn")`.
- **Sin función pura nueva.** La validación `toIntOrNull` + rango es la misma lógica que ya vivía en el
  diálogo; el cambio es solo de presentación y no añade reglas nuevas.

## Estrategia de tests

- `JumpToLineDialogInvariantsTest` (fuente sin comentarios):
  - El bloque `JumpToLineDialog` contiene `SettingsDialogShell(`, `SettingsTextField(`,
    `jump_line_label`, `jump_line_hint`, `jump_line_invalid`, `jump_line_input` y
    `jump_line_confirm_btn`, y no contiene `AlertDialog(` ni `OutlinedTextField(`.
  - `jump_line_label` existe en los 8 `strings.xml` del editor.
- `:editor-markup:testDebugUnitTest`, `:tema:testDebugUnitTest`, invariantes dirigidas de `:app`
  (`SettingsComponentsInvariantsTest`, `SheetsSettingsLanguageInvariantsTest`) y compilación de los
  flavors disponibles en el host.
