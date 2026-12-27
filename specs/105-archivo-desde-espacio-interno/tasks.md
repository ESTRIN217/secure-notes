# Tareas 105 — Archivo desde el espacio interno (Code Files)

- [x] **T1. Resolución de ruta local con test.** RF-105.3, RF-105.4, RNF-105.1
  - Hecho cuando: `CodeFileLocalPathTest` en verde y `CodeFileStore.localPathOf` disponible.

- [x] **T2. Diálogo de origen y hoja de archivos internos.** RF-105.1, RF-105.3, RF-105.6, RNF-105.3
  - Hecho cuando: los composables existen y las cadenas están en los 9 locales.

- [x] **T3. Conectar los tres puntos de entrada y la selección.** RF-105.1–105.5, RNF-105.2
  - Hecho cuando: añadir, reemplazar y la hoja de voz abren el diálogo; elegir interno aplica la ruta y
    avisa si falta el archivo; el store se crea solo al abrir la opción interna.

- [x] **T4. Verificación y memoria.** Criterio final
  - Hecho cuando: tests dirigidos y compilación independent en verde, y `MEMORY.md` actualizado.
