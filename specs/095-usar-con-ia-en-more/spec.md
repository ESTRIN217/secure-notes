# Spec 095 — Usar con la IA desde el diálogo More del editor
Estado: implementada

## Contexto y objetivo
El editor de notas permite compartir una nota en varios formatos, pero no reutilizar su contenido como instrucciones para la IA. El chat tiene un System Prompt editable y el Anotador de reuniones guarda las instrucciones de cada formato en una nota normal. Esta spec añade una acción «Usar con la IA» al diálogo More del editor para llevar la nota actual a cualquiera de esos dos destinos sin copiar y pegar.

## Usuarios
- Usuario que escribe en una nota las instrucciones de comportamiento de su asistente y quiere guardarlas como System Prompt sin salir del editor.
- Usuario que escribe una plantilla de resumen de reuniones y quiere convertirla en un formato reutilizable.

## Historias de usuario
- HU-1. Como usuario, quiero usar el contenido de mi nota como instrucciones del agente con una sola acción, para no copiarlo a mano en Ajustes.
- HU-2. Como usuario, quiero usar mi nota como instrucción de la IA para reuniones, para reutilizarla como formato de resumen.

## Definiciones
- **Instrucciones para el agente:** el System Prompt personalizado del chat, el mismo que editan Ajustes de IA y el diálogo del chat.
- **Instrucción de la IA para reuniones:** la instrucción de un formato de resumen de reuniones, que vive en una nota (spec 080).
- **Formato personalizado:** formato de resumen registrado en la app que apunta a una nota cuya instrucción se resuelve de su contenido.

## Requisitos funcionales
- RF-95.1: CUANDO el usuario abre el diálogo More del editor de notas, EL SISTEMA muestra una sección «IA» con la acción «Usar con la IA» además de las acciones existentes.
- RF-95.2: CUANDO el usuario pulsa «Usar con la IA», EL SISTEMA cierra el diálogo y abre una hoja modal inferior con exactamente dos opciones: «Usar como instrucciones para el agente» y «Usar como instrucción de la IA para reuniones». La hoja se puede descartar.
- RF-95.3: CUANDO el usuario elige «Usar como instrucciones para el agente» y la nota tiene contenido, EL SISTEMA guarda el título y el cuerpo de la nota, convertidos a texto plano y sin adjuntos, como System Prompt del chat.
- RF-95.4: SI ya hay un System Prompt guardado no vacío y distinto del texto de la nota, ENTONCES EL SISTEMA pide confirmación antes de sustituirlo; si el usuario cancela, el System Prompt no cambia.
- RF-95.5: SI la nota no tiene contenido para usar como instrucciones, ENTONCES EL SISTEMA avisa y no modifica el System Prompt.
- RF-95.6: CUANDO se guarda el System Prompt desde esta acción, EL SISTEMA muestra un aviso de que se aplicará al siguiente mensaje y no envía ninguna petición.
- RF-95.7: CUANDO el usuario elige «Usar como instrucción de la IA para reuniones» y la nota tiene contenido, EL SISTEMA registra la nota actual como formato de resumen personalizado con su título como nombre (o el nombre de reserva si no tiene título), añade la etiqueta «Formato» si falta y guarda esos cambios.
- RF-95.8: SI la nota todavía no tiene fila guardada, ENTONCES EL SISTEMA la guarda primero y usa el id resultante para el registro; si no hay contenido, avisa y no registra nada.
- RF-95.9: SI la nota actual ya está registrada como formato, ENTONCES EL SISTEMA no crea otra entrada y avisa de que ya es un formato de resumen de reuniones.
- RF-95.10: CUANDO se registra la nota como formato, EL SISTEMA muestra de inmediato el aviso de nota de formato en el editor y añade el formato a la hoja de Formato, sin cambiar el formato predeterminado.

## Requisitos no funcionales
- RNF-95.1: No se añaden dependencias ni servicios externos.
- RNF-95.2: Todas las cadenas visibles nuevas salen de `strings.xml` y se añaden a los 9 locales.
- RNF-95.3: La conversión de la nota a instrucciones y la decisión de qué entrada de formato registrar viven en funciones puras con pruebas JVM.
- RNF-95.4: Se conservan los `testTag` existentes del diálogo More y los nuevos elementos tienen `testTag` estable.
- RNF-95.5: El contenido de la nota no se escribe en logs.

## Casos límite
- Nota sin título con contenido: las instrucciones usan solo el cuerpo y el formato toma el nombre de reserva.
- Nota solo con título: el título es el texto de las instrucciones y también cuenta como contenido.
- Nota vacía: ninguna de las dos opciones modifica nada.
- El System Prompt ya es igual al texto de la nota: se aplica sin pedir confirmación.
- La nota ya es formato de fábrica o personalizado: no se duplica la entrada.
- Nota nueva todavía sin fila: se guarda antes de registrar el formato.
- Nota cifrada: se usan el título y el contenido ya descifrados del editor; el registro del formato apunta al id de la nota.

## Fuera de alcance
- Cambiar el almacenamiento o el cifrado del System Prompt.
- Crear una copia de la nota para usarla como formato.
- Cambiar el formato predeterminado de reuniones desde esta acción.
- Editar el nombre del formato desde el diálogo More.

## Criterios de finalización
- El diálogo More muestra «Usar con la IA» y abre una hoja con las dos opciones.
- Ambas opciones aplican el contenido de la nota con las confirmaciones y avisos descritos.
- Existen pruebas puras para la conversión y el registro de formato.
- La compilación independiente y las pruebas dirigidas pasan.
- `MEMORY.md` se actualiza con esta entrega.

## Dudas abiertas
- Ninguna.
