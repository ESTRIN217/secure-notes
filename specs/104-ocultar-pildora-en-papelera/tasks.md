# Tareas 104 — Ocultar píldora flotante en la papelera

- [x] **T1. Regla pura de visibilidad con test.** RF-104.1–104.3, RNF-104.1
  - Hecho cuando: `MainViewSwitcherVisibilityTest` cubre todas las secciones con y sin selección múltiple.

- [x] **T2. Aplicar la regla en Main.** RF-104.1, RF-104.2, RNF-104.2
  - Hecho cuando: `MainListScreen` no compone `MainViewSwitcher` en Papelera y conserva el resto.

- [x] **T3. Verificación y memoria.** Criterio final
  - Hecho cuando: test puro dirigido y compilación independent en verde, y `MEMORY.md` actualizado.
