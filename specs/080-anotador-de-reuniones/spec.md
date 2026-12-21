# Spec 080 — Anotador de reuniones

Estado: implementada (pendiente de verificación en dispositivo)

## Contexto y objetivo

Una nota no sirve solo para escribir: a veces la información llega hablando. El Anotador es un
bloque nuevo que graba (o recibe) el audio de una reunión, lo transcribe y resume el resultado
con IA, con formatos de resumen según el tipo de reunión (entrevista, llamada de cliente,
standup…) y un aviso de consentimiento para quien está al otro lado o alrededor.

El objetivo es que una reunión se convierta en una nota útil sin salir del editor: empezar a
grabar, ver la transcripción y el resumen, y poder mover, copiar o eliminar el resultado como
cualquier otro bloque.

## Usuarios

- Quien documenta reuniones, entrevistas, llamadas o standups mientras ocurren.
- Quien recibe un audio ya grabado y quiere la transcripción y el resumen sin escucharlo entero.
- Quien lee la nota después y necesita el resumen o la transcripción por separado.

## Historias de usuario

- HU-1. Como asistente a una reunión, quiero empezar a transcribir con un toque para no perder
  lo que se dice mientras tomo notas.
- HU-2. Como entrevistador, quiero elegir el formato «Entrevistas con candidatos» para que el
  resumen tenga lo que me interesa de cada candidato.
- HU-3. Como lector posterior, quiero copiar el resumen y la transcripción juntos para
  pegarlos donde los necesite.
- HU-4. Como autor de una nota, quiero mover el anotador a otra nota o eliminarlo con deshacer,
  como cualquier otro bloque.
- HU-5. Como persona con un audio ya grabado, quiero subirlo y obtener el mismo resultado que
  con una grabación en vivo.
- HU-6. Como participante de la reunión, quiero escuchar un mensaje de consentimiento antes de
  que se grabe nada.

## Definiciones

- **Reunión**: cada anotador concreto dentro de una nota, con su título, su transcripción y su
  resumen propios.
- **Transcripción**: texto del audio de la reunión, en orden y atribuido en la medida en que el
  motor lo permita.
- **Resumen IA**: texto generado por IA a partir de la transcripción (y de lo que se haya
  escrito en la reunión), siguiendo un **formato de resumen**.
- **Formato de resumen**: plantilla con nombre e instrucción para la IA. Hay formatos de
  fábrica y personalizados; uno de ellos es el predeterminado.
- **Consentimiento**: mensaje que avisa a la reunión de que se está transcribiendo, y que se
  puede reproducir con voz o copiar como texto.

## Requisitos funcionales

### El bloque y sus estados

- RF-861. EL SISTEMA ofrece el Anotador como tipo de bloque insertable desde el menú `/` del
  editor, con su nombre e icono.
- RF-862. EL SISTEMA muestra en el bloque el título de la reunión, editable en línea, que
  empieza como «Nueva reunión».
- RF-863. EL SISTEMA tiene cuatro estados por reunión: inactivo, grabando, procesando y
  completado.
- RF-864. MIENTRAS la reunión está inactiva, EL SISTEMA muestra la cabecera, el botón
  «Comenzar a transcribir», un texto de ayuda y la barra inferior.
- RF-865. CUANDO se pulsa «Comenzar a transcribir», EL SISTEMA pide los permisos que falten y,
  si se conceden, pasa a grabando.
- RF-866. MIENTRAS graba, EL SISTEMA muestra el botón «Detener» con el color de error o activo,
  un temporizador y un indicador de captura de audio.
- RF-867. MIENTRAS graba, EL SISTEMA actualiza el temporizador al menos cada segundo, en
  formato `mm:ss` y `h:mm:ss` a partir de una hora.
- RF-868. CUANDO se pulsa «Detener», EL SISTEMA pasa a procesando y muestra un indicador de
  progreso mientras transcribe y resume.
- RF-869. CUANDO termina el proceso, EL SISTEMA pasa a completado y muestra dos secciones: el
  resumen de la IA y la transcripción.
- RF-870. EL SISTEMA conserva por reunión el estado, el título, la transcripción, el resumen,
  el formato, el idioma y las preferencias de consentimiento al cerrar y reabrir la nota.

### Acciones del bloque

- RF-871. CUANDO se pulsa el menú de edición de la cabecera, EL SISTEMA muestra la opción
  «Copiar contenidos», que copia al portapapeles el resumen y la transcripción.
- RF-872. CUANDO se pulsa «Abrir en pantalla completa», EL SISTEMA expande la reunión a una
  vista de pantalla completa para leerla y editarla con comodidad, y se puede volver al bloque.
- RF-873. CUANDO se pulsa el botón de ajustes de la cabecera, EL SISTEMA abre la hoja de
  Acciones.
- RF-874. CUANDO se pulsa el selector de formato de la barra inferior, EL SISTEMA abre la hoja
  de Formato.

### Consentimiento en la barra inferior

- RF-875. EL SISTEMA muestra en la barra inferior un texto legal de una sola línea, truncado
  con elipsis cuando no cabe.
- RF-876. CUANDO se pulsa el icono de voz, EL SISTEMA reproduce el mensaje de consentimiento
  con la voz del sistema, con el idioma de la app cuando esté disponible.
- RF-877. CUANDO se pulsa el icono de copia, EL SISTEMA copia al portapapeles exactamente
  «Estoy usando la IA de Secure Notes para transcribir esta reunión y generar notas a partir de
  ella.».

### Hoja de Acciones

- RF-878. LA HOJA de Acciones ofrece: subir audio, idioma, formato, consentimiento, mover a y
  eliminar, agrupados por bloques con su valor actual a la derecha.
- RF-879. CUANDO se elige «Subir audio», EL SISTEMA abre el selector de archivos del sistema
  limitado a audio y, al elegir un archivo, pasa al estado procesando con ese audio.
- RF-880. CUANDO se elige «Idioma», EL SISTEMA abre la hoja de idioma con los idiomas
  soportados por la transcripción y marca el activo.
- RF-881. CUANDO se elige un idioma, EL SISTEMA lo usa para las siguientes transcripciones de
  esa reunión y lo muestra en la fila de la hoja de Acciones.
- RF-882. CUANDO se elige «Formato», EL SISTEMA abre la hoja de Formato.
- RF-883. CUANDO se elige «Consentimiento», EL SISTEMA abre la hoja de Consentimiento.
- RF-884. CUANDO se elige «Mover a», EL SISTEMA abre un selector de nota destino y, al
  elegirla, mueve la reunión a esa nota.
- RF-885. CUANDO se elige «Eliminar», EL SISTEMA elimina la reunión de la nota actual y ofrece
  deshacerlo con un aviso Snackbar.
- RF-886. SI se pide eliminar una reunión que está grabando, ENTONCES EL SISTEMA detiene la
  grabación antes de eliminarla.

### Hoja de Formato

- RF-887. LA HOJA de Formato lista los formatos con su icono y su nombre, marca el
  predeterminado y marca con un check el formato activo.
- RF-888. CUANDO se toca una fila, EL SISTEMA la convierte en el formato activo de la reunión.
- RF-889. CUANDO se pulsa el menú de desbordamiento de una fila, EL SISTEMA ofrece
  «Establecer como predeterminado» y, al elegirlo, ese formato pasa a ser el predeterminado.
- RF-890. CUANDO se pulsa la acción de abrir una plantilla, EL SISTEMA muestra su instrucción
  para la IA y permite editarla.
- RF-891. CUANDO se pulsa «Agregar formato personalizado», EL SISTEMA abre un formulario con
  «Nombre del formato» e «Instrucción para la IA» y, al guardarlo, el formato aparece en la
  lista.
- RF-892. EL SISTEMA conserva entre sesiones los formatos personalizados, sus instrucciones y
  el formato predeterminado.

### Hoja de Consentimiento

- RF-893. LA HOJA de Consentimiento tiene un interruptor de reproducción automática del
  mensaje.
- RF-894. MIENTRAS la reproducción automática está activa, EL SISTEMA reproduce el mensaje de
  consentimiento al empezar a transcribir.
- RF-895. CUANDO se pulsa «Reproducir mensaje de consentimiento», EL SISTEMA ejecuta una
  reproducción de prueba del mensaje de voz.

### Procesando y completado

- RF-896. MIENTRAS una reunión está procesando, EL SISTEMA no permite iniciar otra grabación ni
  otro proceso en ella.
- RF-897. SI el proceso falla, ENTONCES EL SISTEMA muestra el error, conserva el audio o la
  transcripción disponibles y permite reintentar sin volver a grabar.
- RF-898. MIENTRAS la reunión está completada, EL SISTEMA muestra el resumen y la transcripción
  como pestañas o secciones colapsables.
- RF-899. EL SISTEMA genera el resumen siguiendo la instrucción del formato activo.
- RF-900. SI la IA no está disponible o no hay modelo configurado, ENTONCES EL SISTEMA conserva
  la transcripción y avisa de que el resumen no se pudo generar.
- RF-901. SI la transcripción queda vacía (silencio o audio sin voz), ENTONCES EL SISTEMA no
  inventa un resumen y lo indica.

### Privacidad de la transcripción

- RF-902. SI el dispositivo tiene reconocimiento de voz on-device disponible, ENTONCES EL
  SISTEMA lo usa para transcribir.
- RF-903. SI solo hay reconocedor del sistema sin modo on-device, ENTONCES EL SISTEMA avisa de
  que el audio puede procesarse fuera del dispositivo y no empieza a transcribir sin
  confirmación.
- RF-904. EL SISTEMA transcribe audio subido solo cuando haya un motor que pueda hacerlo; si no
  lo hay, conserva el audio y lo indica en vez de fingir una transcripción.

## Requisitos no funcionales

- RNF-428. Sin dependencias nuevas salvo que el motor de transcripción lo exija; en tal caso se
  justifica en esta spec y aparece en `oss-licenses.json`.
- RNF-429. El audio y la transcripción no salen del dispositivo, salvo que el motor de
  transcripción elegido lo haga, decisión que debe constar explícitamente aquí y en el
  consentimiento que se lee.
- RNF-430. Todo texto nuevo sale de `strings.xml` y está en los 9 locales.
- RNF-431. El estado de la reunión sobrevive a la rotación y al cierre de la app.
- RNF-432. La grabación no bloquea la interfaz: el temporizador, el indicador y los botones
  siguen respondiendo.
- RNF-433. Los controles tienen descripción de contenido y el estado no se comunica solo por
  color.
- RNF-434. La reunión participa en las exportaciones de la nota como el resto de bloques, sin
  romperlas.
- RNF-435. La compilación del flavor independent queda en verde.

## Casos límite

- Permiso de micrófono denegado: no se empieza a grabar y se explica qué falta.
- No hay motor de transcripción disponible en el dispositivo.
- Se sale de la pantalla o la app pasa a segundo plano mientras se graba.
- Se elimina el bloque mientras graba.
- Se cambia el idioma con una reunión ya transcrita.
- Audio subido vacío, corrupto o de un formato no soportado.
- Se mueve la reunión a otra nota mientras está grabando.
- Se edita la instrucción de un formato que ya se usó en un resumen existente.
- La IA devuelve un resumen vacío o más largo de lo esperado.

## Fuera de alcance

- Edición de audio, eliminación de ruido o separación de hablantes más allá de lo que dé el
  motor.
- Traducción del resumen o de la transcripción.
- Compartir la reunión fuera de la app.
- Reuniones en tiempo real entre varios dispositivos.

## Criterios de finalización

- Spec aprobada y plan y tareas revisados.
- Máquina de estados de la reunión cubierta por pruebas puras.
- `:app:compileIndependentDebugKotlin` en verde.
- Verificación en dispositivo de los cuatro estados y de las tres hojas.

## Dudas abiertas

- [RESUELTO] **Motor de transcripción**: se implementa primero el reconocedor del sistema, con
  el modelo local de voz a texto anotado como camino futuro. La transcripción de audio subido
  queda limitada a lo que el motor disponible permita (RF-904).
- [RESUELTO] **Privacidad**: on-device cuando esté disponible; si no, se avisa antes de usar el
  servicio del sistema (RF-902, RF-903).
- [RESUELTO] **«Mover a»**: mueve el bloque de la reunión a otra nota (RF-884).
- [RESUELTO] **«Mostrar indicador de cámara»**: se retira, no forma parte del bloque.
- [RESUELTO] **Dónde vive el resultado**: dentro del bloque (`meta["meeting"]`); el audio subido,
  si existe, se guarda como adjunto.
- [RESUELTO] **Idiomas**: el reconocedor usa la etiqueta BCP-47 elegida de la lista de idiomas de
  la app; vacía = idioma del sistema.

## Enmienda 080a — rediseño acordado (estado, vistas y formatos como notas)

Se conserva lo de arriba; esto lo amplía y sustituye donde choque.

### Estados y vistas

- RF-905. EL SISTEMA añade el estado **pausado**: CUANDO se pausa una grabación, EL SISTEMA deja
  de capturar y congela el temporizador; CUANDO se reanuda, vuelve a capturar y sigue contando
  desde el tiempo guardado.
- RF-906. EL SISTEMA muestra un selector de vista con **Resumen**, **Notas** y **Transcripción**,
  y la vista activa decide qué contenido se pinta.
- RF-907. MIENTRAS la reunión está en curso o completada, EL SISTEMA permite escribir notas
  manuales separadas del resumen IA.
- RF-908. EL SISTEMA muestra la transcripción en tramos con su marca de tiempo, y en el bloque
  solo pinta los tramos más recientes cuando no está expandido.
- RF-909. MIENTRAS procesa, EL SISTEMA muestra una checklist de etapas (pendiente, activa,
  hecha): cargar audio (solo con audio subido), transcribir y leer la transcripción.
- RF-910. SI no hay transcripción ni resumen, ENTONCES EL SISTEMA muestra un mensaje de fallo de
  captura con la sugerencia de revisar el micrófono y el audio del sistema.
- RF-911. CUANDO termina el resumen, EL SISTEMA pone un título corto autogenerado si el título
  estaba vacío; el título sigue siendo editable.
- RF-912. MIENTRAS graba, EL SISTEMA pinta un ecualizador con el nivel real del micrófono.

### Acciones

- RF-913. EL SISTEMA adapta la hoja de Acciones a la fase: antes de grabar ofrece subir audio;
  después ofrece **reanudar transcripción** y **generar resumen nuevamente**.
- RF-914. CUANDO se reanuda una transcripción, EL SISTEMA vuelve a capturar y agrega el texto a
  la transcripción existente conservando el tiempo.
- RF-915. CUANDO se pide generar el resumen nuevamente, EL SISTEMA pasa a procesar y rehace el
  resumen con el formato activo.
- RF-916. CUANDO se elimina la transcripción, EL SISTEMA la borra (con su resumen y audio) y
  vuelve a inactivo conservando las notas manuales, con opción de deshacer.

### Formatos como notas

- RF-917. EL SISTEMA guarda la instrucción de cada formato en una nota; la acción de abrir un
  formato abre esa nota en el editor y «agregar formato personalizado» crea una nota nueva desde
  la plantilla.
- RF-918. EL SISTEMA no elimina un formato de la app aunque su nota desaparezca de la lista: al
  volver a editar el formato se recrea la nota desde su plantilla.
- RF-919. CUANDO se abre una nota que es instrucción de un formato, EL SISTEMA muestra un aviso
  de que su contenido influye en el resumen de las reuniones.
- RF-920. EL FORMATO **Auto** no se puede editar ni tiene nota.
- RF-921. CUANDO se pulsa `[OpenInFull]`, EL SISTEMA abre la **misma nota** en una vista de
  anotador a pantalla completa (editor de notas con los controles del anotador), sin crear una
  nota nueva.

### Límites

- RF-922. SI no hay modelo local de voz a texto, ENTONCES EL SISTEMA no ofrece subir audio.
- RF-923. EL SISTEMA incluye las notas manuales junto a la transcripción en el prompt del
  resumen.

## Enmienda 080b — la nota enlazada es la reunión

Sustituye a RF-921 (que abría la misma nota). Decisión acordada: `[OpenInFull]` abre una **nota
enlazada aparte en el editor real**, y esa nota es la fuente de verdad.

- RF-924. CUANDO se inserta el bloque Anotador, EL SISTEMA crea su nota enlazada y la registra en
  la lista principal.
- RF-925. LA NOTA enlazada es la fuente de verdad de la reunión; el bloque incrustado la muestra
  y escribe en ella.
- RF-926. CUANDO se pulsa `[OpenInFull]`, EL SISTEMA abre la nota enlazada en el editor de notas
  (no un diálogo que lo imite), con los controles del anotador.
- RF-927. SI la nota enlazada se borra de la lista, ENTONCES EL SISTEMA avisa en el bloque y
  ofrece recrearla desde la última copia.
- RF-928. EL SISTEMA conserva en el bloque incrustado una copia de recuperación de la reunión.
- RF-929. EL BLOQUE dueño dentro de la nota enlazada es el que guarda la reunión.
- RF-930. LA VISTA expandida mantiene los controles de grabación.
- RF-931. SI se elimina el bloque incrustado, ENTONCES EL SISTEMA conserva la nota enlazada en la
  lista.
