# Plan 079 — Prefijo de lista alineado arriba

## Archivos y responsabilidades

| Archivo | Cambio | Requisitos |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | `rowAlignment`: arriba para viñeta y numerada (además del código con números de línea). | RF-856, RF-858, RF-860 |
| `app/src/main/java/com/example/ui/ReadOnlyTextBlock.kt` | La misma regla en el bloque de solo lectura. | RF-858 |
| `app/src/main/java/com/example/ui/EditableChecklistBlock.kt` | `Row` de la casilla con alineación superior. | RF-857, RF-858 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` | La checklist de la vista de solo lectura, igual. | RF-858 |

## Algoritmo

No hay lógica nueva: es una decisión de composición.

```
rowAlignment(blockType, showLineNumbers):
  si blockType es BULLET_LIST o NUMBERED_LIST → Top
  si showLineNumbers y blockType es CODE_BLOCK → Top
  si no → CenterVertically

checklist:
  Row(verticalAlignment = Top)
```

## Decisiones

- **D1. `Alignment.Top`, no un `offset`.** El prefijo y la primera línea comparten
  `lineHeight` (24 sp), así que alineados por arriba sus líneas base coinciden solas.
  Alternativa descartada: mantener el centrado y compensar con padding fijo; se rompe en
  cuanto cambia el número de líneas.
- **D2. Se toca también la lectura.** El mismo bloque se pinta editable o no según el foco;
  si solo se arreglara uno, el prefijo saltaría al tocar el bloque.
- **D3. Cita y llamada no se tocan.** Su icono acompaña a toda la tarjeta, no a una línea.

## Estrategia de tests

Es layout: no hay función pura nueva que probar en JVM y las pruebas de captura
(Roborazzi) no corren en este host. Se verifica con la compilación independent en verde,
`EditorInvariantsTest` (vigila el tamaño del editor) y revisión en dispositivo.
