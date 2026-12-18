# Plan 069 — El lenguaje de ajustes en las hojas de opciones de bloque

## Decisiones

### D1. Se restyla la hoja compartida, no cada bloque

`BlockOptionsSheet` es el único sitio donde vive el lenguaje de las hojas. Se cambia una vez y
tabla, audio, imagen, vídeo, dibujo, fichero, marcador, código y página heredan el cambio.

- *Alternativa descartada:* tocar solo las hojas de tabla y audio. Dejaría dos lenguajes para las
  mismas filas y el siguiente bloque volvería a divergir.

### D2. Se reutilizan las filas de ajustes

`SettingsActionRow`, `SettingsSwitchRow` y `SettingsSelectionRow` ya tienen la semántica
(pulsación, interruptor, radio), la forma agrupada y la tipografía. `BlockOptionsSheet` solo elige
cuál toca.

- *Alternativa descartada:* imitar solo el aspecto con las filas actuales. Habría que repetir la
  semántica y se volvería a quedar atrás.

### D3. Las extensiones a `SettingsComponents` llevan valores por defecto

`SettingsActionRow` gana `enabled`, `titleColor` y `trailingArrow`; todos conservan el
comportamiento actual de las pantallas de ajustes. La flecha se apaga en las hojas de bloque
porque ninguna acción navega a otra pantalla.

### D4. La velocidad de audio es una selección, no seis interruptores

`BlockSheetAction` gana `selected`: una opción exclusiva se pinta como fila de radio con su check.
Los interruptores de verdad (cabecera de fila/columna de la tabla) siguen con `toggle`.

- *Alternativa descartada:* dejar la velocidad como interruptores. Seis switches donde solo uno
  puede estar encendido mienten sobre el modelo de selección.

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `ui/settings/SettingsComponents.kt` | Los tres parámetros nuevos de `SettingsActionRow` y el color de título de la fila. |
| `ui/BlockOptionsSheet.kt` | `BlockSheetRow` elige entre las tres filas de ajustes; `selected` en el modelo; se retira la fila propia y el divisor. |
| `ui/EditableTableBlock.kt` | Sección de color con `SettingsSectionHeader` y `SettingsGroupedCard`. |
| `ui/EditableAudioBlock.kt` | `menuMas` con `SettingsActionRow` (se retira `AudioSheetRow`); velocidad con `selected`. |
| `test/.../SheetsSettingsLanguageInvariantsTest.kt` | Invariantes de la hoja compartida y de tabla/audio. |

## Algoritmo

```
para cada grupo de acciones (agrupadas por dividerBefore):
    para cada acción con su índice:
        forma = groupedCardShape(índice, tamaño del grupo)
        si selected != null -> SettingsSelectionRow(título, selected, onClick, forma, icono)
        si toggle  != null -> SettingsSwitchRow(título, toggle, onClick, forma, icono, enabled)
        si no              -> SettingsActionRow(título, onClick, forma, icono, colores, enabled,
                                                 sin flecha)
```

## Estrategia de tests

- `SheetsSettingsLanguageInvariantsTest`:
  - La hoja usa las tres filas compartidas y no un `Switch` propio.
  - La tabla usa cabecera de sección y tarjeta agrupada.
  - El audio usa `SettingsActionRow` y `selected` para la velocidad, y no `AudioSheetRow`.
- `:app:compileIndependentDebugKotlin` valida el resto.
- En dispositivo: aspecto y semántica con lector de pantalla, en claro y oscuro.

## Cobertura

| RF | Dónde |
|---|---|
| RF-753 | D1, D2; `BlockSheetRow` |
| RF-754 | D2; `SettingsSwitchRow` |
| RF-755 | D4; velocidad de audio |
| RF-756 | Tabla y audio con `SettingsGroupedCard` |
| RF-757 | Las llamadas existentes no cambian de firma ni de orden |
