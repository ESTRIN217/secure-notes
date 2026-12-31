# Spec 111 — Tema predeterminado adaptativo y dinámico condicional
Estado: implementada

## Contexto y objetivo

Hoy `default` es un tema fijo claro y solo `dynamic` sigue el ajuste Sistema/Encendido/Apagado. Además, `dynamic` se ofrece siempre aunque los colores dinámicos de Material 3 solo existan desde Android 12 (API 31), y `minSdk` es 28. El objetivo es que `default` tenga lado claro y oscuro propios y siga el sistema/ajuste, y que `dynamic` no se ofrezca ni se aplique en dispositivos que no lo soportan.

## Usuarios

Personas que usan Secure Notes y eligen tema o modo oscuro, especialmente en dispositivos anteriores a Android 12.

## Historias de usuario

- HU-1. Como persona que usa el tema «Default», quiero que tenga modo oscuro y siga el sistema para no quedar forzado a un tema claro.
- HU-2. Como persona con un dispositivo sin colores dinámicos, quiero ver solo temas que funcionen de verdad en mi dispositivo.

## Requisitos funcionales

- RF-1: EL SISTEMA conserva en `default` su esquema claro actual (morados `#6650A4`, `#625B71`, `#7D5260`) y le añade un esquema oscuro propio (`#D0BCFF`, `#CCC2DC`, `#EFB8C8`).
- RF-2: CUANDO el tema activo es `default`, EL SISTEMA resuelve su lado con `DarkModeOption` (`SYSTEM` sigue al sistema; `ON` fuerza oscuro; `OFF` fuerza claro) y pinta el esquema correspondiente.
- RF-3: LA fila «Modo oscuro» de Ajustes se muestra cuando el tema activo es `default` o `dynamic`; para un tema fijo no se muestra.
- RF-4: SI el dispositivo no soporta colores dinámicos (API < 31), ENTONCES EL SISTEMA oculta `dynamic` del selector de temas.
- RF-5: SI un dispositivo sin colores dinámicos tiene `dynamic` guardado, migrado del interruptor antiguo o restaurado de una copia, ENTONCES EL SISTEMA usa `default` como tema efectivo sin alterar el identificador guardado hasta que se elija otro.
- RF-6: EL SISTEMA mantiene el catálogo de catorce temas, la opción inicial `dynamic` cuando está disponible y los demás temas fijos sin cambios.
- RF-7: LA vista previa de `default` en el selector usa su lado claro u oscuro según el modo activo; la de `dynamic` sigue usando los colores Material de la pantalla.

## Requisitos no funcionales

- RNF-1: La disponibilidad de colores dinámicos y la resolución del tema son funciones puras probadas sin `Context` ni Robolectric.
- RNF-2: No se añaden dependencias; se sigue usando Compose Material 3.
- RNF-3: Se conservan las etiquetas existentes en los nueve locales, sin claves nuevas de texto visible.

## Casos límite

- Dispositivo API 30 con tema guardado `dynamic`, sin tema, o con identificador desconocido: efectivo `default`.
- El respaldo leído en dispositivo sin colores dinámicos refleja `default` como tema en uso.
- Un tema fijo distinto de `default` sigue ignorando el ajuste de modo y el sistema.
- `default` claro y oscuro cumplen contraste WCAG AA en los pares de Ajustes y en los esquemas del catálogo.

## Fuera de alcance

- Cambiar la paleta de sintaxis `Standard` de `default`.
- Añadir más temas adaptativos o modificar los esquemas de los temas fijos existentes.
- Cambiar la opción inicial de la app: `dynamic` sigue siendo la de fábrica donde está disponible.

## Criterios de finalización

- Pruebas puras de `:tema` y `:app` cubren ambos lados de `default`, la resolución con y sin colores dinámicos, el filtrado del selector y el respaldo.
- Compila la variante `independentDebug` y pasan las pruebas dirigidas.
- `AGENTS.md` y `MEMORY.md` reflejan las nuevas reglas y el estado.

## Dudas abiertas

- Ninguna: las tres decisiones acordadas con el usuario son opción inicial `dynamic`, `default` obedece el modo manual y `dynamic` se resuelve a `default` sin borrar el identificador guardado.
