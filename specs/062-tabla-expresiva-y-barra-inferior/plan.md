# Plan 062 — Tabla expresiva con TextFieldState y barra inferior conectada

Spec: `specs/062-tabla-expresiva-y-barra-inferior/spec.md` (aprobada 2026-12-13).

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableTableBlock.kt` | Contenedor agrupado, cabecera con rol del tema, `TableCell` con `TextFieldState`, grupo inferior conectado y retirada de la barra flotante superior. | RF-643…650 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de la tabla: estado de texto vigente y grupo inferior, sin barra superior. | RNF-345 |

## Funciones puras

- Ninguna nueva: se reutilizan `groupedCardShape` y los roles del tema. El estado de cada celda lo gestiona `TextFieldState`.

## Algoritmo en pseudocódigo

```
tabla(datos, callbacks):
    superficie(forma = groupedCardShape(0, 1), color = colorPropio o surfaceContainer):
        columna:
            caja de la rejilla (scroll horizontal, canal de 36 dp para tiradores)
            grupoDeBotones(ancho completo):
                itemPersonalizado {
                    caja de 48 dp con arrastre por pulsación larga
                } menú {}
                itemPulsable(texto = «más», icono = MoreVert) { abrir hoja de opciones }
```

```
celda(texto):
    estado = rememberTextFieldState(texto)
    si el texto externo cambia: editar el buffer conservando la selección acotada
    al cambiar el texto: avisar al padre con el texto nuevo
    al pulsar teclas de navegación: mover el foco con la selección actual
```

## Interfaz

- **Tabla**: superficie agrupada de 22 dp, cabecera `surfaceContainerHigh` en negrita, rejilla `outlineVariant`.
- **Grupo inferior**: conectado, dentro de la tarjeta, siempre visible, `fillMaxWidth`; tirador a la izquierda y «más» a la derecha.
- **Celdas**: mismo foco, selección y navegación; cursor con el color del texto.

## Decisiones justificadas

- **D1. El grupo va dentro de la tarjeta.** Decidido por el usuario; alternativa descartada: barra pegada debajo.
- **D2. `menuContent` vacío en el `customItem` del tirador.** El grupo ocupa todo el ancho y no desborda; alternativa descartada: inventar una acción de menú que no exista.
- **D3. Cabecera con `surfaceContainerHigh`.** Es un rol del tema y no un color de acento grande; alternativa descartada: conservar `primaryContainer` translúcido.
- **D4. La celda conserva su selección al recargar.** Se edita el buffer con el rango acotado en vez de usar `setTextAndPlaceCursorAtEnd`, que siempre lleva el cursor al final.

## Estrategia de tests

- Sin lógica pura nueva; `GroupedShapeTest` ya cubre la forma.
- Invariante: `EditableTableBlock.kt` contiene `TextFieldState` y `ButtonGroup`, y no contiene `FloatingToolbar(` ni la cabecera de supresión.
- `./gradlew :app:compileIndependentDebugKotlin` + pruebas dirigidas + revisión visual en dispositivo.
