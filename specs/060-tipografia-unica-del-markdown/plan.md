# Plan 060 — Una sola tipografía para el Markdown de Ajustes

Spec: `specs/060-tipografia-unica-del-markdown/spec.md` (aprobada 2026-12-13).

Cambio tipográfico y de accesibilidad: no se toca el contenido, los enlaces ni la política de
toque (RF-614, RF-616).

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `markdown/src/main/java/com/estrin217/markdown/MarkdownText.kt` | `aplicarEstilo` usa la familia compartida cuando se le pasa y conserva la de la vista cuando no; KDoc actualizada. | RF-612, RF-613 |
| `app/src/main/java/com/example/ui/markdown/MarkdownTypography.kt` (nuevo) | Único sitio de la familia (`sans-serif`) y del estilo de cuerpo (`bodyMedium`) que comparten las tres superficies de Ajustes. | RF-611, RF-613 |
| `app/src/main/java/com/example/ui/markdown/ChatMarkdownText.kt` | Sin cambios: conserva la apariencia congelada de la spec 018. | RF-614 |
| `app/src/main/java/com/example/ui/settings/LegalInfoScreen.kt` | Pasa la familia compartida junto al estilo; entra en la invariante. | RF-611 |
| `app/src/main/java/com/example/ui/settings/ChangelogSheet.kt` | Pasa la familia compartida junto al estilo; entra en la invariante. | RF-611 |
| `app/src/main/java/com/example/ui/settings/UpdateInfoScreen.kt` | Pasa la familia compartida junto al estilo; entra en la invariante. | RF-611 |
| `app/src/test/java/com/example/MarkdownSurfacesInvariantsTest.kt` (nuevo) | Las tres superficies de Ajustes pasan el estilo y la familia compartidos, y el motor no fuerza la familia por defecto. | RNF-327 |
| `MEMORY.md` | Estado al cerrar la spec. | — |

## Piezas puras

- `estiloDeGrueso(grosor: FontWeight?): Int` ya existe y no cambia: decide normal o negrita.
- La invariante de fuentes es la pieza verificable: lee los archivos y falla si vuelve el
  `Typeface` por defecto o si un call site pierde el estilo.

## Algoritmo en pseudocódigo

```
aplicarEstilo(vista, estilo, densidad, familia):
    si estilo.fontSize especificado: vista.setTextSize(...)
    base = familia ?: vista.typeface
    si estilo.fontWeight != null:
        vista.typeface = Typeface.create(base, estiloDeGrueso(estilo.fontWeight))
    si no, si familia != null: vista.typeface = familia
    si estilo.letterSpacing especificado: vista.letterSpacing = ...
    si estilo.lineHeight especificado: vista.setLineSpacing(...)

MarkdownDeAjustes(markdown, color):
    MarkdownText(markdown, color, textStyle = markdownBodyStyle(), typeface = MarkdownTypeface)
```

- `markdownBodyStyle()` es `MaterialTheme.typography.bodyMedium` y `MarkdownTypeface` es
  `Typeface.SANS_SERIF`, ambos en `MarkdownTypography.kt`.
- `Typeface.create(base, estilo)` devuelve la **misma familia** con el estilo pedido; cuando no
  se pasa familia, la base es la que ya tiene la vista (vista previa del editor).

## Interfaz visible

- Legal, changelog y actualización con el mismo tamaño, interlineado, tracking y familia
  efectiva.
- El chat no cambia: conserva su familia heredada, su color por rol y sus gestos. El código en
  línea sigue monoespaciado.

## Decisiones justificadas

- **D1. Las tres superficies de Ajustes fijan una familia compartida (`sans-serif`) y el motor la
  acepta como parámetro.** Así no dependen del tema ni de la fuente del dispositivo, y la vista
  previa del editor puede seguir sin pedirla y conservar la suya. Alternativa descartada:
  conservar la familia heredada, que en este dispositivo no coincide con la interfaz; alternativa
  descartada: forzarla dentro del motor, que cambiaría también la vista previa del editor.
- **D2. El chat queda fuera.** Su apariencia está congelada por la spec 018 y el usuario la
  restauró: conserva la familia heredada y no pasa estilo. Alternativa descartada: darle también
  `bodyMedium`; relevaba ese congelado y no es lo pedido.
- **D3. La invariante vive en `:app` y lee también el motor en `../markdown/`.** Es una sola
  prueba para las dos mitades de la regla; alternativa descartada: duplicarla en el módulo del
  motor.

## Estrategia de tests

- `MarkdownSurfacesInvariantsTest` (JVM puro):
  - cada uno de los tres archivos de Ajustes contiene `markdownBodyStyle()` y `MarkdownTypeface`;
  - `MarkdownTypography.kt` es el único sitio de las dos definiciones;
  - `MarkdownText.kt` conserva `vista.typeface` como caída y no contiene `Typeface.DEFAULT`.
- Comandos:
  - `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.MarkdownSurfacesInvariantsTest"`
  - `./gradlew :app:compileIndependentDebugKotlin`
  - `./gradlew :app:compileFullDebugKotlin`
- Revisión visual en dispositivo por el usuario antes de cerrar.

## Cobertura de RF

| RF | Dónde |
|---|---|
| RF-611, RF-613 | Las tres pantallas de Ajustes (`LegalInfoScreen`, `ChangelogSheet`, `UpdateInfoScreen`) |
| RF-612 | `MarkdownText.kt` |
| RF-614 | Chat sin cambios: familia heredada, color por rol y toque intactos; lo vigilan las pruebas de la 018 |
| RF-615 | `MarkdownPreviewPane` no se toca |
| RF-616 | Sin cambios de contenido ni enlaces; lo vigilan las pruebas existentes |
| RNF-326…RNF-330 | Sin dependencias ni cadenas; invariante; compilaciones independent/full |
