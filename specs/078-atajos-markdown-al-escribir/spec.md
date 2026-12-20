# Spec 078 — Atajos Markdown al escribir

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

El editor guarda formato enriquecido por tramos (`richTextJson`), pero al escribir en el
campo editable las marcas Markdown se quedan literales: `**hola**` se ve con asteriscos y
`# Título` no convierte el bloque. La vista de lectura ya las interpreta, así que el mismo
texto cambia de aspecto al salir de la edición.

El objetivo es que, **al completar una marca**, el editor la traduzca al formato nativo y
consuma los caracteres de la marca: nada se convierte a medio escribir.

## Usuarios

- Quien escribe y da formato a notas desde el teclado, sin abrir la barra de formato.

## Historias de usuario

- HU-1. Como autor, quiero escribir `**palabra**` y ver negrita sin pulsar la barra, para no
  cortar el ritmo de escritura.
- HU-2. Como autor, quiero escribir `# ` al inicio y que el bloque sea un título, para
  estructurar la nota sin abrir el menú de bloques.
- HU-3. Como autor, quiero `- `, `1. ` y `> ` para listas y citas, y `- [ ] ` para tareas.
- HU-4. Como autor, quiero que `2 * 3 * 4` o `nombre_archivo` sigan siendo texto literal,
  para que el atajo no estropee lo que escribo.

## Definiciones

- **Marca**: la sintaxis Markdown que rodea o precede al contenido (`**`, `# `, `- `…).
- **Marca completa**: la de bloque cuando se escribe el espacio que la cierra; la inline
  cuando se escribe el delimitador de cierre.
- **Rango insertado**: el tramo de texto que la última edición añadió, en coordenadas del
  texto nuevo. El disparo se decide con él, no solo con la posición del cursor, para que un
  IME que inserta varias letras de golpe no se salte la marca.

## Requisitos funcionales

- RF-839. CUANDO el rango insertado completa una marca de título al inicio del bloque
  (`# `, `## `, `### ` o `#### `), EL SISTEMA consume la marca y convierte el bloque en
  HEADING1…4.
- RF-840. CUANDO el rango insertado completa `- `, `* ` o `+ ` al inicio, EL SISTEMA consume
  la marca y convierte el bloque en viñeta.
- RF-841. CUANDO el rango insertado completa `1. ` al inicio, EL SISTEMA consume la marca y
  convierte el bloque en lista numerada.
- RF-842. CUANDO el rango insertado completa `> ` al inicio, EL SISTEMA consume la marca y
  convierte el bloque en cita.
- RF-843. CUANDO una viñeta recibe `[ ] `, `[x] ` o `[X] ` al inicio, EL SISTEMA consume la
  marca y la convierte en elemento de lista de tareas, marcado o sin marcar.
- RF-844. CUANDO el rango insertado completa `**texto**` o `__texto__`, EL SISTEMA consume
  las marcas y aplica negrita al contenido.
- RF-845. CUANDO el rango insertado completa `*texto*` o `_texto_`, EL SISTEMA consume las
  marcas y aplica cursiva al contenido.
- RF-846. CUANDO el rango insertado completa `~~texto~~`, EL SISTEMA consume las marcas y
  aplica tachado al contenido.
- RF-847. CUANDO el rango insertado completa `` `texto` `` (una tirada de acentos del mismo
  tamaño), EL SISTEMA consume las marcas y aplica código en línea al contenido.
- RF-848. CUANDO el rango insertado completa `[texto](url)`, EL SISTEMA consume los
  corchetes y el destino y deja el texto como enlace a `url`.
- RF-849. SI la marca está escapada con barra invertida o el delimitador no puede abrir o
  cerrar según las reglas GFM, ENTONCES EL SISTEMA no convierte y deja el texto literal.
- RF-850. SI la edición borra texto, ENTONCES EL SISTEMA no convierte.
- RF-851. MIENTRAS el IME compone texto, EL SISTEMA no convierte.
- RF-852. SI el campo es de un bloque de código o se edita en modo plano, ENTONCES EL SISTEMA
  no convierte.
- RF-853. CUANDO una conversión de bloque se aplica, EL SISTEMA actualiza tipo, contenido y
  meta del bloque en una sola operación y mantiene el foco y el cursor al final del
  contenido convertido.
- RF-854. SI la marca no tiene representación en el editor (`##### `, `2. `, setext `===`,
  regla `---`), ENTONCES EL SISTEMA la deja literal.
- RF-855. Las conversiones inline aplican en todos los campos editables compartidos; las de
  bloque solo donde el editor de la nota ofrece el destino.

## Requisitos no funcionales

- RNF-424. La decisión de qué convertir y el resultado son funciones puras con prueba en JVM.
- RNF-425. Sin dependencias nuevas.
- RNF-426. Sin regresión de rendimiento: se descarta la edición en cuanto el rango insertado
  no contiene ningún carácter disparador, sin recorrer el texto en cada tecla.

## Casos límite

- Marca sin cerrar: `**hola` no convierte.
- Énfasis pegado a letras (`a*b*c`) no convierte; con espacios (`a *b* c`) sí.
- Una tirada de acentos de apertura solo cierra con la misma longitud.
- El contenido de una marca inline no se reinterpreta: `**a *b* c**` deja `*b*` literal
  hasta que su propia marca se complete.
- Elegir `1. ` convierte; `2. ` no, porque la lista se numera por posición.
- `##### ` y `###### ` no tienen tipo de bloque en el editor.
- Un pegado que completa una marca convierte igual: no se distingue el origen de la
  inserción.
- El marcador de bloque solo se reconoce al inicio del bloque, no dentro del texto.

## Fuera de alcance

- Regla horizontal `---`, encabezados setext (`===`), enlaces por referencia, autolinks,
  tablas, imágenes y bloques de código fence.
- La tarjeta flotante de nota rápida más allá de las marcas inline que ya comparte.

## Criterios de finalización

- `MarkdownShortcutsTest` y `TextFieldEditDecisionTest` en verde.
- `:app:compileIndependentDebugKotlin` en verde.
- Revisión en dispositivo: escribir cada marca, comprobar que no convierte a medio escribir,
  que el cursor queda bien y que deshacer se comporta como se describió.

## Dudas abiertas

Ninguna: el momento (al completar la marca), el alcance (títulos, listas, cita, tarea y
estilos inline) y el destino del `#` (tipo de bloque) se decidieron con el usuario.
