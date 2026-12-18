# Spec 069 — El lenguaje de ajustes en las hojas de opciones de bloque

Estado: implementada y verificada en dispositivo (2026-12-18)

## Contexto y objetivo

Las hojas de opciones de bloque (`BlockOptionsSheet`, la que abren tabla, audio, imagen, vídeo,
dibujo, fichero, marcador, código, página…) pintan sus acciones con una fila propia: una
`Surface` pulsable con icono y texto, y un `Switch` aparte para los interruptores. El resto de la
app ya habla el lenguaje de `SettingsComponents`: filas agrupadas con semántica propia, tarjetas
para contenido especial y cabeceras de sección.

El objetivo es que la hoja compartida use esas piezas una sola vez, de modo que tabla y audio (y
el resto de bloques) ganen la misma semántica y el mismo aspecto, sin cambiar ninguna acción.

## Usuarios

- Quien abre las opciones de un bloque y espera los mismos controles que en ajustes.
- Quien usa lector de pantalla y necesita que un interruptor se anuncie como interruptor.
- El mantenedor que no quiere dos lenguajes visuales para las mismas filas.

## Historias de usuario

- HU-1. Como usuario, quiero que la hoja de tabla y audio se vea como ajustes para no percibir saltos de estilo.
- HU-2. Como usuario de lector de pantalla, quiero que el interruptor de cabecera se anuncie y se active como tal.
- HU-3. Como mantenedor, quiero que las hojas reutilicen las filas compartidas para arreglar una sola vez su semántica.

## Definiciones

- **Hoja de opciones de bloque**: el `ModalBottomSheet` que abre el botón «más» de un bloque.
- **Fila de ajuste**: `SettingsActionRow`, `SettingsSwitchRow` o `SettingsSelectionRow`.

## Requisitos funcionales

- RF-753. EL SISTEMA pinta las acciones de las hojas de bloque con las filas del lenguaje de ajustes.
- RF-754. EL SISTEMA pinta los interruptores de las hojas con la fila de interruptor compartida y su semántica.
- RF-755. EL SISTEMA pinta las opciones exclusivas (velocidad de audio) con la fila de selección.
- RF-756. EL SISTEMA agrupa el contenido especial de las hojas (colores de tabla, acciones de audio) en tarjetas agrupadas.
- RF-757. EL SISTEMA mantiene las mismas acciones, su orden, sus textos y su comportamiento en todas las hojas.

## Requisitos no funcionales

- RNF-398. Sin cadenas ni dependencias nuevas.
- RNF-399. Las filas conservan la forma agrupada y el contraste del tema claro y oscuro.
- RNF-400. Una invariante de fuentes vigila que la hoja use las filas compartidas y no vuelva a las propias.
- RNF-401. La compilación del flavor independent y las pruebas puras quedan en verde.

## Casos límite

- Acción destructiva: el texto y el icono usan el rol de error.
- Acción deshabilitada: no responde y se atenúa, como antes.
- Interruptor: pulsar la fila entera y pulsar el switch hacen lo mismo.
- Selección exclusiva: la opción elegida se anuncia como marcada y las demás como no marcadas.
- Hoja con contenido después de las acciones: conserva su orden (acciones y luego el contenido).

## Fuera de alcance

- Cambiar qué acciones tiene cada bloque.
- Rediseñar el contenido propio de cada hoja más allá de agruparlo (reproductor de audio, swatches).
- Llevar el lenguaje de ajustes a otras superficies que no sean estas hojas.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `SheetsSettingsLanguageInvariantsTest` en verde con la invariante reforzada.
- En dispositivo: hoja de tabla (colores), hoja de audio (guardar/velocidad/eliminar) y una hoja de otro bloque (imagen o vídeo) con el mismo aspecto; tema claro y oscuro.

## Dudas abiertas

Ninguna: se restyla la hoja compartida entera y se reutilizan los componentes de ajustes (decidido
con el usuario antes de implementar).
