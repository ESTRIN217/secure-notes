# Tareas 060 — Una sola tipografía para el Markdown de la app

Orden de dependencia. Cada tarea se hace de una en una: primero el test en rojo, después el
código, después la prueba en verde, y se marca aquí.

- [x] **T1. El motor acepta una familia y conserva la heredada.** RF-612, RF-613
  - `MarkdownText` gana `typeface: Typeface? = null`; `aplicarEstilo` usa esa familia cuando
    llega y la de la vista cuando no; KDoc actualizada.
  - Hecho cuando: no queda ninguna referencia a `Typeface.DEFAULT` en el motor y compila.

- [x] **T2. Estilo y familia compartidos en las superficies de Ajustes.** RF-611, RF-613, RF-614, RNF-330
  - `MarkdownTypography.kt` con `markdownBodyStyle()` (`bodyMedium`) y `MarkdownTypeface`
    (`Typeface.SANS_SERIF`); legal, changelog y actualización los pasan. El chat no se toca.
  - Hecho cuando: las tres superficies de Ajustes compilan y el chat conserva su apariencia.

- [x] **T3. Invariante y verificación.** RNF-327, RNF-328
  - `MarkdownSurfacesInvariantsTest` vigila los cuatro call sites y la caída del motor.
  - Hecho cuando: la prueba dirigida y `:app:compileIndependentDebugKotlin` y
    `:app:compileFullDebugKotlin` quedan en verde, el usuario revisa en dispositivo y
    `MEMORY.md` queda actualizado.
