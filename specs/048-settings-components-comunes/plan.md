# Plan — Spec 048

## Archivos y responsabilidades
- `app/src/main/java/com/example/ui/settings/SettingsComponents.kt`: única fuente de las filas
  (`SettingsSwitchRow`, `SettingsActionRow`), el envoltorio `SettingsGroupedCard` y los ya
  existentes `groupedCardShape`, `SettingsSectionHeader`, `SettingsBadge`, búsqueda y filas del
  hub. RF-389, RF-390.
- 5 archivos de `ui/` que reutilizaban los mismos widgets (`AttachmentAiSheet`,
  `MoreFormattingSheet`, `MoreOptionsDialog`, `ShareFormatSheet`, `NoteEditorScreen`) y
  `src/full/.../DriveCloudSection.kt`: migración puntual de los mismos componentes. RF-395.
- 11 pantallas de `ui/settings/`: sustituyen `SettingsSectionTitle` → `SettingsSectionHeader`,
  `SettingsCardGroup` → `Column(spacedBy(2.dp))` o `SettingsGroupedCard`, y los tiles → filas
  nuevas. RF-390…RF-394.
- `SettingsWidgets.kt`: se borra al terminar la migración. RF-395.
- `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt`: invariante de fuentes,
  puro (sin Robolectric), con el estilo de `SettingsNavigationInvariantsTest`. RF-396.
- `docs/GUIDELINES.md` y `MEMORY.md`: dejan de nombrar los widgets retirados y registran la
  decisión. RF-395.

## Funciones puras
- `groupedCardShape(index, count)` ya es pura y se conserva como única regla de forma (RF-392).
- El invariante de fuentes es una función pura sobre el texto de los archivos: quita comentarios
  y literales antes de buscar, igual que `SettingsNavigationInvariantsTest` (RF-396).
- No hay lógica de decisión nueva que necesite `Context`.

## Algoritmo (pseudocódigo)
```
para cada pantalla de ajustes:
    cabecera -> SettingsSectionHeader(title = stringResource(...))
    grupo de filas -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SettingsSwitchRow(title, subtitle, icon, checked, onCheckedChange,
                          shape = groupedCardShape(i, n))
        SettingsActionRow(title, subtitle, icon, onClick, trailingBadge,
                          shape = groupedCardShape(i, n))
    }
    contenido especial -> SettingsGroupedCard(index = i, count = n) { ... }
    borrar HorizontalDivider entre filas
```
`groupedCardShape`: una sola fila → 22 dp; primera → 22 arriba / 6 abajo; última → 6 arriba /
22 abajo; intermedia → 6 dp. Sin cambios respecto a la spec 044.

## Interfaz de los componentes nuevos
```
SettingsSwitchRow(title, checked, onCheckedChange, shape,
                  subtitle = null, icon = null, modifier = Modifier)
SettingsActionRow(title, onClick, shape, subtitle = null, icon = null,
                  iconTint = colorScheme.primary, trailingBadge = null,
                  trailingIcon = null, modifier = Modifier)
SettingsGroupedCard(index, count, modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
```
`trailingIcon = null` dibuja `KeyboardArrowRight`; si se pasa `trailingBadge`, dibuja el badge.

## Decisiones justificadas
- **Adaptar, no copiar literalmente** (alternativa descartada: copiar `SettingsComponents.kt` tal
  cual). La referencia lleva textos hardcoded y `Color(0xFF…)` en `EngineStatusCard`, que
  incumplen los principios 5 y 6 de la constitución.
- **Mantener `groupedCardShape` como única regla de forma** (alternativa: un `shape` por pantalla).
  Ya está probado por el uso en el hub de la spec 044 y evita dos sistemas de esquinas.
- **`Surface(onClick)` en vez de `clickable`** (alternativa: conservar los tiles actuales). Es el
  patrón de la referencia y da un único objetivo de pulsación accesible (RNF-233).
- **Envoltorio `SettingsGroupedCard` para contenido especial** (alternativa: `Surface` inline en
  cada pantalla). Evita repetir color, padding y forma en 11 archivos.
- **Eliminar divisores** (alternativa: mantenerlos dentro de las tarjetas). El patrón agrupado
  ya comunica la pertenencia al grupo con las esquinas y el espacio de 2 dp.

## Estrategia de tests
1. Crear `SettingsComponentsInvariantsTest` primero y verlo fallar (rojo): detecta los usos
   actuales de `SettingsWidgets` en las 11 pantallas. Se ejecuta con
   `./gradlew :app:testIndependentDebugUnitTest --tests com.example.SettingsComponentsInvariantsTest`
   (prueba pura: corre en este host `linux/aarch64`, donde Robolectric no funciona).
2. Implementar componentes y migrar pantallas; la misma prueba pasa a verde.
3. Comprobar compilación y suite de módulos:
   `./gradlew :app:compileIndependentDebugKotlin` y `./gradlew :app:testIndependentDebugUnitTest`.
4. Revisión de fuentes: sin `Color(0x…)` en `ui/settings/`, sin literales en `Text(`, 9
   `strings.xml` sincronizados (no se esperan claves nuevas).

## Cobertura de RF
| Parte del plan | RF |
|---|---|
| Componentes nuevos en `SettingsComponents.kt` | 389, 392 |
| Migración de cabeceras y filas en 11 pantallas | 390, 391, 392, 393, 394 |
| Borrado de `SettingsWidgets.kt` y guías | 395 |
| Prueba de invariantes y validación | 396 |
