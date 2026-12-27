# Plan 104 — Ocultar píldora flotante en la papelera

Estado: implementada

## Archivos y responsabilidades

- `app/src/main/java/com/example/ui/MainContentView.kt`: función pura `mainViewSwitcherVisible` que decide
  si la píldora se pinta según la sección y la selección múltiple.
- `app/src/main/java/com/example/ui/MainListScreen.kt`: usa la regla pura para condicionar `MainViewSwitcher`.
- `app/src/test/java/com/example/MainViewSwitcherVisibilityTest.kt`: cubre la regla para todas las secciones
  y la selección múltiple.

## Funciones puras propuestas

- `mainViewSwitcherVisible(selectionActive: Boolean, section: NavigationSection): Boolean`: falsa con
  selección activa o en `NavigationSection.TRASH`; verdadera en el resto.

## Algoritmo

1. En la composición se consulta la regla pura con `isSelectionActive` y `currentSection`.
2. Si devuelve `false`, no se compone `MainViewSwitcher`.

## Interfaz

- Sin cambios visuales fuera de la papelera.
- No se añaden cadenas ni recursos.

## Decisiones y alternativas

- Se centraliza la condición en una función pura en vez de ampliar el `if` del composable, para probarla sin
  Robolectric.

## Estrategia de tests

- Test puro: visible en HOME, FAVORITES y ARCHIVED sin selección; oculta en TRASH sin selección; oculta
  con selección activa en cualquier sección.

## Cobertura RF

- RF-104.1–104.3: regla pura y llamada desde `MainListScreen`.
- RNF-104.1–104.2: test puro sin nuevos recursos ni dependencias.
