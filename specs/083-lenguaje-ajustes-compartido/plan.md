# Plan 083 — Lenguaje de ajustes compartido y diálogo «Nuevo archivo»

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `tema/.../tema/components/GroupedShapes.kt` | Radios y formas compartidas (`groupedCardShape`, `groupedRowShape`, `badgeShape`). | RF-970, RF-972 |
| `tema/.../tema/components/SettingsDialogShell.kt` | Superficie de diálogo del lenguaje de ajustes. | RF-970, RF-973 |
| `tema/.../tema/components/SettingsCards.kt` | `SettingsGroupedCard`, `SettingsSectionHeader`, `SettingsBadge`. | RF-970, RF-971 |
| `tema/.../tema/components/SettingsTextField.kt` | Campo de texto compartido del lenguaje de ajustes. | RF-970, RF-974 |
| `app/.../ui/settings/SettingsComponents.kt` | Se queda con las piezas propias de `:app`; importa las movidas. | RF-971 |
| `app/.../ui/TagDialogParts.kt` | `TagNameField` delega en `SettingsTextField`; `TagColorPicker` queda igual. | RF-971, RF-975 |
| `editor-markup/.../ui/components/EditorDialogs.kt` | `NewFileDialog` con el lenguaje de ajustes compartido. | RF-976…RF-979 |
| `editor-markup/.../ui/components/FilesPanel.kt` | Consume `groupedCardShape` de `:tema`. | RF-970, RF-972 |
| `tema/src/test/.../components/GroupedShapesTest.kt` | Test JVM puro de la forma agrupada, movido del editor. | RNF-446 |
| `app/src/test/.../GroupedShapeTest.kt` | Importa las formas desde `:tema`. | RNF-447 |
| `.github/workflows/test.yml` | Incluye `:tema:test` y usa `:editor-markup:test`. | RNF-448 |
| `AGENTS.md` | Documenta `:tema/components` como catálogo compartido. | RF-970 |

## Decisión de módulo

Se elige `:tema` (opción A) frente a crear `:ui-comun`:

- `:editor-markup` ya depende de `:tema`; no hace falta tocar el grafo de módulos.
- `:tema` es el catálogo visual compartido y no tiene recursos propios; las piezas nuevas siguen esa regla.
- Un módulo nuevo solo añadiría configuración, CI y documentación para mover el mismo código.

Las filas interactivas de ajustes (`SettingsActionRow`, `SettingsSelectionRow`, `SettingsSwitchRow`) se
quedan en `:app` porque el diálogo del editor no las necesita y no se quiere ampliar la superficie pública
sin uso real.

## Algoritmo de `NewFileDialog`

```
SettingsDialogShell(título = «Nuevo archivo», onDismiss):
  SettingsTextField(nombre, error, icono limpiar, IME Done → submitFile)
  si error == null: texto de ayuda
  si hay tipo detectado:
    SettingsGroupedCard(0, 1):
      Icono + nombre del lenguaje + texto de tipo detectado + SettingsBadge(extensión)
  si no hay punto y es texto plano:
    SettingsGroupedCard(0, 1): pista de extensión
  Row(end): TextButton(Cancelar) + Button(Crear, habilitado si no está en blanco)
```

La validación y el cálculo de `finalName` se mantienen idénticos; el alta se dispara desde el botón y desde
`KeyboardActions(onDone = { submitFile() })`.

## Estrategia de tests

- `GroupedShapesTest` en `:tema`: formas verticales, horizontales y suelos (`count <= 1`, extremos, centro).
- `GroupedShapeTest` y las invariantes de `:app` (`SettingsComponentsInvariantsTest`,
  `SheetsSettingsLanguageInvariantsTest`, etc.): mismo comportamiento tras cambiar el paquete.
- Compilación de `:editor-markup` y `:app` en `independent`; compilación `full` si el host tiene el motor
  para el flavor. En CI basta con `independent`.
- En dispositivo: abrir «Nuevo archivo» desde el editor y desde Archivos en Main; comprobar campo, error,
  tarjeta de tipo detectado, pista de extensión y creación.
