# Spec 051 — Agente IA local con herramientas, traza y recuperación semántica

Estado: **implementada y verificada en dispositivo** (2026-12-05), herramientas incluidas
(`search_notes` y `get_note` confirmadas por el usuario). 160 tests de `data/ai` en verde y ambos
flavors compilan; el binding nativo compila con GBNF. La suite completa con Roborazzi se verifica en
CI x86_64.

## Contexto y objetivo

El asistente actual responde en Streaming y, cuando el texto termina en el prefijo de protocolo de
herramientas, ejecuta **una sola** herramienta y hace una segunda petición sin volver a anunciarlas.
No hay bucle de decisión, límite de pasos, identidad de invocación ni traza visible: el usuario ve
una respuesta, no el trabajo que la precedió. El backend on-device no recibe herramientas en absoluto
y su motor solo conserva el prompt de sistema y el último mensaje de usuario, porque el resto del
historial vive en el caché de contexto acumulado.

El documento `agente-ia.md` aportado por el usuario describe un agente como un ciclo *percibir →
razonar → actuar → observar* con herramientas, memoria y gobernanza. Esta spec adopta ese ciclo en
la app sin sacar datos del dispositivo: cuatro herramientas de notas y entorno ya registradas pasan a
ser actuadores de un bucle, el backend on-device obtiene salida estructurada mediante la gramática
GBNF que ya soporta llama.cpp, y el usuario conserva el control mediante aprobación de escrituras,
tope de pasos y cancelación.

Se **enmienda** la spec 043 en un punto: la cláusula que reserva el anuncio de herramientas a Ollama
y las excluye de on-device. Pasa a permitirse en on-device **solo** dentro del protocolo estructurado
de esta spec. El resto de la 042 y la 043 (cinco herramientas, conjunto global de deshabilitadas,
viaje en la copia, sin subagentes ni comandos slash) sigue vigente.

## Usuarios

- Usuario del chat que quiere que el asistente resuelva tareas de varios pasos en lugar de responder
  una sola vez.
- Usuario que quiere ver qué herramientas se usaron y qué devolvieron antes de la respuesta.
- Usuario que quiere aprobar o rechazar la creación de una nota antes de que se escriba.
- Usuario sin conexión que usa un modelo local y quiere las mismas capacidades con salvaguardas
  explícitas para modelos pequeños.
- Usuario con muchas notas que quiere que el asistente use contenido relevante sin subirlo a ningún
  servidor.

## Historias de usuario

- HU-1. Como usuario del chat, quiero que el asistente use herramientas, observe los resultados y
  continúe hasta responder, para resolver tareas que requieren más de una acción.
- HU-2. Como usuario del chat, quiero ver la secuencia de pasos y resultados, para saber de dónde
  sale la respuesta.
- HU-3. Como usuario, quiero confirmar antes de que se cree una nota, para conservar el control de
  las escrituras en mis datos.
- HU-4. Como usuario sin conexión, quiero que el modelo local también pueda usar herramientas, con
  una salida estructurada que no dependa de que el modelo "acierte" el formato.
- HU-5. Como usuario con notas acumuladas, quiero que el asistente encuentre pasajes relevantes en
  el dispositivo, para responder con mi propio contenido sin exponerlo.

## Definiciones

- **Paso**: una consulta al modelo más, si procede, las acciones y observaciones que le siguen.
- **Bucle agente**: repetición de *decidir → actuar → observar* hasta respuesta final, tope de pasos,
  cancelación o error irrecuperable.
- **Observación**: resultado de una herramienta, asociado a la invocación que lo produjo, que se
  devuelve al modelo en la siguiente consulta.
- **Traza**: historial visible de pasos del turno actual: decisión, herramienta, observación y
  respuesta. No es el historial de conversación persistido.
- **Salida estructurada on-device**: respuesta forzada por gramática a una de dos alternativas:
  invocación de herramienta (`name`, `args`) o respuesta final con texto.
- **Recuperación local**: selección de fragmentos de notas del propio dispositivo por similitud con
  la petición, inyectados al modelo como contexto con el identificador de su nota.
- **Herramienta activa**: registrada y no incluida en el conjunto global de deshabilitadas de la
  spec 042. solo las activas pueden aparecer en el catálogo o invocarse.
- **Ventana del motor on-device**: 8192 tokens, constante vigente de las specs 034/037/039.

## Enmienda a la spec 043

La spec 043 queda enmendada **solo** en la restricción que reserva el anuncio de herramientas a
Ollama: con backend on-device, el asistente podrá anunciar el catálogo de herramientas activas como
parte del protocolo estructurado de esta spec y ejecutar las invocaciones resultantes. Esta
habilitación no se aplica a ningún otro flujo (in-place, editor anclado, resumen, corrección).

Los RF-308…RF-313 y RNF-197…RNF-204 de la 043 siguen vigentes: las cinco herramientas, el checkbox
maestro, el contador `n/m`, el wire format de fecha e información y el viaje del conjunto en la copia
no cambian.

## Requisitos funcionales

- **RF-425**: CUANDO el usuario envía un mensaje al chat, EL SISTEMA opera como agente: decide,
  puede invocar herramientas activas, incorpora las observaciones y repite hasta entregar una
  respuesta final. Verificable: con una petición que requiera dos herramientas, la traza contiene al
  menos dos pasos con sus observaciones antes de la respuesta final.
- **RF-426**: EL SISTEMA limita cada turno a un máximo de **5 pasos** y **3 invocaciones** por paso.
  Al alcanzar el tope, entrega la mejor respuesta obtenida y marca el estado del turno como «límite
  de pasos alcanzado» sin hacer una consulta adicional. Verificable: un modelo que siempre pide otra
  herramienta se detiene en el paso 5 y la UI lo indica.
- **RF-427**: CUANDO el modelo solicita una o más herramientas, EL SISTEMA las ejecuta, guarda cada
  resultado como observación y consulta de nuevo al modelo con esas observaciones; la respuesta
  final no contiene etiquetas ni fragmentos del protocolo. Verificable: la burbuja final no incluye
  `tool_call`,`<observation>` ni JSON de invocación.
- **RF-428**: EL SISTEMA conserva un identificador por invocación y asocia cada observación a ese
  identificador, de modo que dos invocaciones simultáneas no se mezclen. Verificable: con dos
  invocaciones en un paso, cada resultado se envía de vuelta con el identificador de su invocación.
- **RF-429**: SI una herramienta falla o devuelve un error, ENTONCES EL SISTEMA inyecta ese error como
  observación y deja que el modelo reintente o responda; el error no se muestra como respuesta final
  ni cierra la conversación. Verificable: tras un fallo hay un paso más y la respuesta final es texto.
- **RF-430**: MIENTRAS una herramienta está en ejecución, EL SISTEMA muestra en el chat el estado
  «ejecutando <herramienta>»; al terminar, muestra su observación en la traza. Verificable: el estado
  cambia antes de que aparezca la observación y desaparece cuando esta se publica.
- **RF-431**: CUANDO el agente decide crear una nota, EL SISTEMA muestra un **diálogo modal** de
  confirmación con el título y un fragmento del contenido, y **no escribe** hasta que el usuario
  pulse «aprobar». Cerrar el diálogo por fuera o pulsar «rechazar» equivale a rechazar. Verificable:
  sin interacción del usuario no aparece ninguna nota nueva.
- **RF-432**: CUANDO el usuario rechaza la confirmación, EL SISTEMA no crea la nota, inyecta como
  observación que la acción fue rechazada y permite al modelo continuar con otra acción o respuesta.
- **RF-433**: MIENTRAS una confirmación está pendiente, EL SISTEMA mantiene el turno en espera sin
  lanzar más consultas; SI el usuario cancela la generación, ENTONCES descarta la confirmación sin
  ejecutar la acción.
- **RF-434**: EL SISTEMA muestra la traza del turno **dentro de la burbuja de la respuesta, encima
  del texto, y también en la burbuja de streaming mientras se genera**, con un paso por decisión,
  herramienta y observación, **sin encabezado «Pasos del agente» ni etiqueta «Respuesta»**: la
  respuesta es el contenido de la burbuja y se entiende al entregarse. **La etiqueta «Resultado» solo
  aparece para observaciones de error o rechazo**; los resultados correctos no se muestran como paso.
  Nombres accesibles y sin tiempos estimados. Verificable: la traza enumera solo herramientas y fallos
  previos, aparece antes del contenido y no contiene latencias inventadas.
- **RF-435**: MIENTRAS se genera la respuesta final, EL SISTEMA entrega tokens progresivamente,
  también con backend on-device. Verificable: la burbuja crece antes de que el turno se marque como
  terminado en ambos backends.
- **RF-436**: CUANDO el backend es on-device, EL SISTEMA fuerza la salida del modelo a una de las dos
  alternativas de la definición «salida estructurada on-device» mediante gramática GBNF; no acepta
  texto libre en los pasos de decisión. Verificable: la gramática propuesta contiene la alternativa
  de invocación y la de respuesta final, y se activa antes de cada paso del bucle.
- **RF-437**: CUANDO el backend es on-device, EL SISTEMA incluye en el primer paso el catálogo de
  herramientas activas con sus parámetros y restringe los nombres invocables a ese catálogo. Una
  herramienta deshabilitada o desconocida no puede invocarse. Verificable: el catálogo generado
  contiene solo nombres activos y la gramática deriva de él.
- **RF-438**: CUANDO el backend es Ollama, EL SISTEMA usa las tool calls nativas del modelo,
  conserva sus identificadores y vuelve a anunciar las herramientas activas en cada paso del bucle.
  Verificable: en el segundo paso la petición sigue llevando el catálogo y los mensajes de
  observación están asociados a su identificador.
- **RF-439**: SI el modelo on-device produce una salida que no encaja con la forma estructurada
  aunque la gramática esté activa, ENTONCES EL SISTEMA aplica el parser tolerante **una sola vez** y,
  si tampoco encaja, entrega la respuesta parcial sin más intentos. Verificable: una salida rota
  genera como máximo un intento de recuperación y termina el turno.
- **RF-440**: EL SISTEMA acota el tamaño de cada observación inyectada al modelo para no desbordar la
  ventana de 8192 tokens del motor on-device; la traza visible al usuario conserva el resultado
  completo. Verificable: una herramienta que devuelve 20 000 caracteres produce una observación
  truncada en el prompt y una entrada completa en la traza.
- **RF-441**: CUANDO comienza un turno del agente, EL SISTEMA recupera hasta **3** fragmentos de
  notas del dispositivo por similitud con la petición y los inyecta al modelo como contexto con el
  identificador de cada nota. Verificable: con notas que contienen y no contienen una palabra clave,
  el contexto inyectado contiene solo los fragmentos relevantes y sus identificadores.
- **RF-442**: EL SISTEMA mantiene el índice de recuperación **solo en memoria** y **guarda la traza
  del turno en la conversación**, asociada a la respuesta del asistente, para poder mostrarla al
  reabrir la sesión. Ninguno de los dos sale del dispositivo. Verificable: al cerrar y reabrir la
  conversación, los pasos siguen visibles en la burbuja y no existe ningún fichero de índice.
- **RF-443**: EL SISTEMA conserva exactamente **cinco** herramientas registradas y el control global
  de activación de la 042/043; ni la traza ni la confirmación añaden herramientas ni cambian el
  conjunto de deshabilitadas. Verificable: el número de registros y el contador `n/m` siguen siendo
  cinco e `n/5`.
- **RF-444**: CUANDO el usuario cancela la generación o se cierra la conversación, EL SISTEMA detiene
  el bucle, retira la gramática activa del motor y descarta la confirmación pendiente. Verificable:
  tras cancelar no se ejecuta ninguna herramienta pendiente y la gramática queda inactiva.
- **RF-445**: EL SISTEMA no anuncia herramientas deshabilitadas en el catálogo on-device ni en la
  petición Ollama, aunque sigan registradas, y una invocación con ese nombre se trata como
  desconocida. Verificable: con una herramienta deshabilitada, ni el catálogo ni la gramática la
  incluyen.
- **RF-446**: CUANDO el mensaje del usuario no pide buscar, crear, guardar ni leer notas, ni fecha,
  hora o información del entorno —por ejemplo un saludo o una pregunta conversacional—, EL SISTEMA
  responde con texto final **sin anunciar herramientas** en ningún backend y sin invocarlas.
  Verificable: con «hola», el catálogo y la gramática on-device no contienen herramientas y la traza
  no tiene eventos de herramienta.
- **RF-447**: SI el usuario rechaza una acción propuesta, EL SISTEMA no vuelve a proponer esa misma
  herramienta en el mismo turno y las consultas restantes permiten solo respuesta final. Verificable:
  tras un rechazo no aparece una segunda tarjeta ni una segunda invocación de la misma herramienta.
- **RF-448**: EL SISTEMA ejecuta **como máximo una herramienta distinta por turno** y, una vez
  ejecutada, la siguiente consulta del turno permite solo respuesta final. **SI el modelo emite
  tool calls pese a esa restricción, EL SISTEMA las descarta y responde con la observación obtenida.**
  Verificable: con un modelo que siempre pide `get_datetime`, la herramienta se ejecuta una sola vez
  y el turno termina con el resultado legible de la herramienta, sin bucle.
- **RF-450**: CUANDO la respuesta final procede de `get_datetime`, EL SISTEMA muestra la fecha larga
  localizada del instante devuelto, con el patrón `EEEE, d 'de' MMMM 'de' yyyy` en español —p. ej.
  «viernes, 4 de diciembre de 2026»—, y el patrón equivalente en cada idioma. Verificable: con el ISO
  `2026-12-04T10:00:57-04:00` y locale `es-VE`, la burbuja lee «viernes, 4 de diciembre de 2026».
- **RF-451**: CUANDO el usuario pregunta por la hora —«qué hora es», «dame la hora»— y no por la
  fecha, EL SISTEMA responde con la hora local en formato de 12 horas con meridiano en mayúsculas,
  con la plantilla localizada: en español «son las 4:24 P.M». Verificable: con el ISO
  `2026-12-04T16:24:00-04:00` y locale `es-VE`, la burbuja lee exactamente «son las 4:24 P.M».
- **RF-452**: CUANDO el usuario pide la fecha **y** la hora a la vez, EL SISTEMA responde con la
  fecha larga capitalizada y la hora de 12 horas sin puntos en el meridiano, unidas por una raya:
  «Viernes, 4 de diciembre de 2026 — 4:38 PM.». Verificable: con el ISO
  `2026-12-04T16:38:00-04:00` y locale `es-VE`, la burbuja lee exactamente esa cadena.
- **RF-457**: CUANDO el modelo invoca `search_notes`, EL SISTEMA compara por **tokens normalizados**
  (sin acentos, minúsculas, sin palabras vacías ni plural) contra **título y contenido ya
  descifrados** en memoria, con más peso para el título, y devuelve `[id] título: extracto` en orden
  de relevancia. SI no hay coincidencia, ENTONCES devuelve los títulos disponibles (id y título) en
  vez de «no encontrado», para que el modelo elija. Sin contraseña maestra, una nota cifrada se
  muestra como «[Encrypted]» y nunca con su texto cifrado. Verificable: «busca la nota de
  bienvenida» encuentra la nota titular «¡Te damos la bienvenida…» incluso si la consulta llega
  traducida al inglés, y `max_results` acota la salida.
- **RF-456**: CUANDO el mensaje del usuario pide **buscar** notas, EL SISTEMA anuncia solo
  `search_notes`; cuando pide **leer** una nota concreta, solo `get_note`. SI el modelo invoca
  `get_note` sin id ni título, EL SISTEMA no responde «null»: ejecuta la búsqueda con el último
  mensaje del usuario y devuelve las coincidencias (id y título) para que el modelo pueda reintentar.
  Verificable: «busca la nota de bienvenida» ofrece `search_notes`; un `get_note` vacío responde con
  la lista de coincidencias, no con un error de id inválido.
- **RF-455**: CUANDO el modelo invoca `get_note` con un título en lugar de un id numérico —o con
  «la nota de bienvenida»—, EL SISTEMA resuelve la referencia por id, por título exacto o por título
  parcial entre las notas no borradas, y devuelve esa nota. Si no hay coincidencia, responde con un
  mensaje que invita a usar `search_notes`. Verificable: con una nota «Bienvenida», «la nota de
  bienvenida» devuelve su contenido y no «invalid id».
- **RF-454**: CUANDO el modelo invoca `get_info`, EL SISTEMA devuelve **texto legible, no JSON**, con
  el nombre de la app, su versión actual, el sistema operativo y su versión, y las versiones de
  **llama.cpp** y **Ollama** cuando se pueden consultar —p. ej. «Secure Notes 4.1.0, Android 13
  (API 33), llama.cpp 1.0.0, Ollama 0.5.7»—. Un dato no disponible se **omite**, nunca se inventa.
  Sin cwd, rutas, modelo de dispositivo ni identificadores.

### Enmienda de 2026-12-04 (RF-454)

La spec 043 RF-311 fijaba `get_info` como `{note, os}`. Se mantiene la restricción de privacidad
(sin cwd ni identificadores) y se sustituye la nota fija por los datos reales de esta spec. El resto
de la 043 sigue vigente.
- **RF-449**: CUANDO el mensaje pide la hora, EL SISTEMA anuncia solo `get_datetime`; cuando pide
  información del entorno, solo `get_info`; cuando pide crear, solo `create_note`; cuando pide buscar
  o leer notas, solo `search_notes` y `get_note`. Verificable: con «qué hora es» el catálogo y la
  gramática on-device contienen únicamente `get_datetime`.

### Enmienda de 2026-12-04 (RF-446/RF-447, RNF-256)

Tras probar con Gemma 3 1B se vio que, con el catálogo completo, un saludo producía invocaciones de
`create_note` encadenadas aunque el usuario las rechazara. Estos tres requisitos se añaden sin
modificar ningún RF anterior: la gramática y el catálogo se limitan a la intención de herramienta
detectada en el mensaje, y un rechazo cierra la opción de herramientas para el resto del turno.

## Requisitos no funcionales

- **RNF-245**: Las decisiones —formato y parser de invocaciones, gramática, decodificación
  progresiva, límite de pasos, confirmación y ranking de recuperación— viven en piezas **puras** sin
  dependencias del sistema operativo ni de Compose, con pruebas JVM sin Robolectric.
- **RNF-246**: La gramática se genera de forma determinista a partir del conjunto de herramientas
  activas, de modo que cambiar una herramienta cambia la gramática sin tocar el texto de la regla.
  El motor valida la gramática al activarla; una gramática inválida se convierte en error de la app,
  nunca en terminación del proceso nativo.
- **RNF-247**: **Sin dependencias nuevas** (principio 1 de la constitución). La recuperación local se
  implementa con lógica propia del proyecto; no se añade una base vectorial ni una librería de
  embeddings.
- **RNF-248**: Privacidad (principio 5): las notas se descifran solo en memoria para construir el
  índice de cada turno; no se persiste texto en claro; no hay telemetría, ni contenido de notas en
  logs, ni peticiones de red nuevas más allá de las ya existentes para Ollama y descargas de modelos.
- **RNF-249**: Todo texto visible nuevo sale de recursos en los **9 locales de una vez**, con
  apóstrofes escapados. La traza y la tarjeta de confirmación usan roles del tema, objetivos táctiles
  de al menos 48 dp, nombres accesibles y respetan la preferencia de movimiento reducido; sin
  colores literales nuevos.
- **RNF-250**: Los composables solo pintan estado y lanzan eventos; cero accesos a base de datos o
  cifrado desde la interfaz; funciones de hasta 20 líneas con guard clauses; identificadores y
  mensajes de log en inglés, comentarios y documentación en español.
- **RNF-251**: El modelo on-device sigue materializándose solo a través de su anfitrión existente,
  con carga perezosa, liberación al cerrar la superficie y rebote al pasar a segundo plano. Nunca se
  destruye el motor; la gramática se activa por paso y se retira al terminar o cancelar.
- **RNF-252**: La migración **11→12** añade una columna anulable `agentStepsJson` a `conversations`;
  es aditiva y el histórico anterior queda con `null` (sin pasos que mostrar). El índice de
  recuperación sigue sin persistirse y Room sigue guardando un turno por mensaje, sin tabla nueva.
- **RNF-253**: Verificación: pruebas JVM puras y dirigidas en verde en este host (`aarch64`), donde
  la suite completa con capturas no termina; compilación del flavor sin motor; compilación y prueba
  en dispositivo del cambio nativo del binding; suite completa en verde en CI `x86_64`.
- **RNF-254**: Invariantes de fuentes: el número de herramientas sigue siendo cinco; el análisis de
  invocaciones y la gramática viven en una sola pieza y no se reescriben en el ViewModel; el modelo
  nativo sigue teniendo un único anfitrión; la constante de 8192 tokens no se deriva del modelo.
- **RNF-256**: Cancelar la generación **no** crea un turno de error ni una burbuja roja: la
  cancelación del usuario no es un fallo del modelo. El aviso de error solo aparece para fallos reales
  de inferencia o herramienta.
- **RNF-255**: La decodificación progresiva de la respuesta final on-device no muestra secuencias de
  escape parciales ni caracteres de control: emite texto legible solo cuando el carácter o la secuencia
  están completos, incluso si el stream se corta en mitad de un escape.

## Casos límite

- Varias invocaciones en un mismo paso: cada una con su identificador y su observación asociada;
  ninguna respuesta se cruza.
- Herramienta deshabilitada nominalmente invocada por el modelo: se trata como desconocida, se
  inyecta el error como observación y el bucle continúa.
- Salida on-device cortada en mitad de un escape (`\"`, `\uXXXX`) o en mitad de una etiqueta: no se
  emite texto parcial, y el parser tolerante se usa como máximo una vez.
- Modelo pequeño que decide invocar herramientas indefinidamente: el bucle se detiene en el paso 5 y
  marca el estado de límite sin consultas extra.
- Herramienta que devuelve un resultado muy grande: observación truncada en el prompt, resultado
  completo en la traza.
- Confirmación de creación pendiente mientras se rota la pantalla o se cierra la conversación: se
  conserva mientras el turno siga vivo y se descarta al cerrar o cancelar; nunca se escribe por
  accidente.
- Sin notas descifradas disponibles o sin clave maestra: no se inyecta contexto recuperado y el
  agente opera con el resto de la información del turno.
- Cambio de backend entre turnos: cada turno usa el protocolo de su backend desde el primer paso; no
  se mezclan gramática on-device con tool calls nativos en el mismo turno.
- Notas con contenido sensible: el índice existe solo en memoria y se descarta al terminar la sesión.

## Fuera de alcance

- Cambiar las cinco herramientas existentes: nombres, descripciones, parámetros y formatos de
  respuesta siguen igual que en las specs 042 y 043.
- Añadir herramientas nuevas (búsqueda en web, navegación, acceso a ficheros, intents, comandos
  shell, identificadores del dispositivo).
- Subagentes, comandos «slash», configuración por conversación o planes persistentes fuera de la
  traza del turno.
- Modificar el motor externo de llama.cpp ni incorporarlo al repositorio; la gramática se apoya en
  la API que el motor ya expone.
- Gramática o JSON estricto en Ollama: ese backend sigue usando tool calls nativas.
- Persistir la traza, el índice de recuperación ni embeddings; recuperación sobre conversaciones o
  memorias (estas ya tienen pinned y resúmenes).
- Cambiar la ventana de 8192 tokens, el anillo de contexto, las métricas reales ni el detalle de KV
  cache de las specs 034/037/039/041.
- Cambiar las pantallas de in-place (resumir/corregir), el panel anclado del editor (spec 050), el
  historial de chats, la búsqueda de chats ni los ajustes de herramientas (spec 042/043).
- Cambiar el formato del conjunto de deshabilitadas, su clave de preferencia ni su viaje en la copia.

## Criterios de finalización

- Un turno que requiere dos herramientas produce una traza con dos observaciones y una respuesta
  final sin marcas de protocolo, en ambos backends.
- El bucle se detiene en el tope de 5 pasos / 3 invocaciones, marca el estado y responde; cancelar
  detiene toda ejecución y retira la gramática.
- `create_note` espera aprobación; rechazar no escribe y se inyecta la observación de rechazo.
- On-device genera salida estructurada por gramática derivada de las herramientas activas; Ollama
  preserva identificadores y reanuncia herramientas en cada paso.
- La recuperación local inyecta hasta 3 fragmentos con identificadores, sin índice persistido.
- Textos nuevos en los 9 locales; invariantes de fuente en verde; pruebas JVM dirigidas y
  compilación del flavor sin motor en verde; build complejo y prueba en dispositivo anotados como
  pendientes de verificación por el usuario; `MEMORY.md` actualizado.

## Dudas abiertas

- [RESUELTA] Backends: ambos; on-device con protocolo estructurado y gramática, Ollama con tool
  calls nativas.
- [RESUELTA] Presentación: streaming de la respuesta final más traza de pasos en el chat.
- [RESUELTA] Escrituras: `create_note` requiere aprobación explícita; rechazo inyecta observación.
- [RESUELTA] Memoria: recuperación local propia sobre notas, sin librerías nuevas ni índice en disco.
- [RESUELTA] Gramática: una sola alternativa `tool`/`final` y decodificación progresiva del texto;
  el motor externo no se modifica.
- [RESUELTA] El índice vive solo en memoria; la traza se guarda en la conversación (migración 11→12)
  y se pinta dentro de la burbuja, encima de la respuesta.
