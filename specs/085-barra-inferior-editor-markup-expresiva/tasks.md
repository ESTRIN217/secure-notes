# Tareas 085 — Zona inferior del editor Markup con Material 3 Expressive

- [x] **T1. Tests puros e invariantes de la zona inferior.** RF-992…RF-998, RNF-455
  - Hecho cuando: `MarkupBottomBarInvariantsTest` prueba `statusBarLayoutFor` (599/600 dp) y las
    invariantes de fuentes, y falla en rojo antes de existir los componentes.
- [x] **T2. Extraer `MarkupEditorStatusBar` semántica.** RF-991, RF-992, RF-995…RF-998, RF-1000
  - Hecho cuando: el archivo nuevo contiene la barra con `surfaceContainerLow`, `AssistChip` de
    lenguaje, `IconButton` de zoom de 48 dp, tipografía del tema y reparto compacto/expandido, y
    `MarkupEditorApp` la usa sin la barra inline.
- [x] **T3. Modernizar `QuickSymbolBar`.** RF-991…RF-994, RF-1000
  - Hecho cuando: la barra no recibe `SyntaxTheme`, usa chips tonales, teclas compactas con objetivo
    táctil de 48 dp, roles semánticos y conserva todos los `testTag` y callbacks.
- [x] **T4. Compilación y pruebas dirigidas.** RNF-456
  - Hecho cuando: `:editor-markup:test` (o prueba dirigida) queda en verde y las invariantes
    dirigidas de `:app` y la compilación del flavor disponible en el host también.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 085 figura implementada, `MEMORY.md` recoge la entrada y `AGENTS.md`
    refleja la regla de la chrome inferior si aporta.
