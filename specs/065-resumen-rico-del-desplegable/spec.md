# Spec 065 — Texto enriquecido en el resumen del desplegable

Estado: implementada; pendiente de verificación en dispositivo

## Contexto y objetivo

La spec 064 hizo enriquecido el **contenido** del bloque desplegable, pero el **resumen**
(título) sigue siendo texto plano: se guarda como cadena en `meta["summary"]` y se edita con
un campo simple. Esta spec lo lleva al mismo campo de texto enriquecido que el resto de
bloques, de modo que la barra de formato pueda aplicar negrita, cursiva, color… también al
título, y que la vista de lectura lo pinte con su formato.

El resumen debe seguir siendo legible como texto plano por todo lo que lo consume hoy
(búsqueda, Markdown, HTML, PDF, TTS e importación de notas antiguas), así que el bloque
guarda el enriquecido **y** su proyección plana.

## Usuarios

Quien escribe notas en el editor.

## Historias de usuario

- HU-1. Como autor, quiero dar formato al título de un desplegable, para que se vea igual al
  editarlo que al leerlo.
- HU-2. Como autor, quiero que la barra de formato actúe sobre el título cuando lo tengo
  seleccionado, y sobre el contenido cuando edito el contenido, sin confundirse.

## Requisitos funcionales

- RF-721. EL SISTEMA edita el resumen del bloque desplegable como texto enriquecido con el
  mismo campo que los demás bloques de texto.
- RF-722. EL SISTEMA mantiene sincronizados el resumen enriquecido y su proyección plana, de
  modo que búsqueda, exportaciones, lectura plana y TTS siguen leyendo el texto.
- RF-723. CUANDO se formatea una selección del resumen desde la barra, EL SISTEMA aplica el
  formato al rango del resumen y no al contenido.
- RF-724. CUANDO la barra inserta texto con el resumen enfocado, EL SISTEMA lo inserta en el
  resumen; con el contenido enfocado, en el contenido.
- RF-725. CUANDO se pega o se teclea un salto de línea en el resumen, EL SISTEMA corta el
  bloque en dos conservando el enriquecido a cada lado.
- RF-726. EL SISTEMA pinta el resumen enriquecido también en la vista de lectura.
- RF-727. EL SISTEMA conserva la compatibilidad con notas antiguas cuyo resumen solo tiene
  texto plano.
- RF-728. EL SISTEMA conserva deshacer y rehacer, y la navegación entre bloques, en los dos
  campos del desplegable.

## Requisitos no funcionales

- RNF-381. Sin dependencias nuevas; la compilación del flavor independent y las pruebas
  puras y de Compose quedan en verde.
- RNF-382. Las exportaciones (Markdown, HTML, PDF) y TTS siguen leyendo la proyección plana,
  sin cambios de comportamiento.
- RNF-383. La selección pendiente se aplica solo al campo que la originó.

## Casos límite

- Un resumen sin datos enriquecidos se lee como un único tramo plano.
- Un resumen vacío no escribe datos enriquecidos vacíos que oculten la proyección.
- Los dos campos del bloque comparten selección pendiente y estilo pendiente: el campo no
  enfocado no debe consumirlos.

## Fuera de alcance

- Llevar el enriquecido a Markdown, HTML, PDF o TTS: siguen con la proyección plana.
- Cambiar el formato guardado del contenido del desplegable (spec 064).

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- Pruebas puras del resumen y del enrutado de selección en verde, más el test Compose de
  selección del resumen (rojo→verde).
- En dispositivo: dar formato al título, al contenido y comprobar que cada uno recibe lo suyo;
  cortar el resumen con Enter; plegar/desplegar; deshacer.

## Dudas abiertas

Ninguna: edición completa con lectura enriquecida y exportaciones planas, decidido con el
usuario.

### Enmienda 065a — resumen enriquecido en los exportadores (2026-12-17)

- RF-729. EL SISTEMA exporta el resumen del desplegable con su formato en Markdown, HTML y
  PDF; TXT y TTS siguen leyendo su proyección plana.
- RNF-382 queda revisado por esta enmienda: los exportadores con formato dejan de usar la
  proyección plana del resumen. TXT y TTS no cambian porque son texto plano por naturaleza.
