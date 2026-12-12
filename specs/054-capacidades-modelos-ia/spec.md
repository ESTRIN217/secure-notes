# Spec 054 — Insignias de capacidad en la lista de modelos IA

Fecha: 2026-12-12
Estado: **implementada y verificada en dispositivo** (2026-12-12)
RF-521…RF-534 · RNF-272…RNF-280 · HU-1 · HU-2 · HU-3

## Contexto y objetivo

Las tres listas de modelos de IA (Ajustes → IA, selector del chat y gestor de modelos)
muestran nombre, tamaño, RAM, cuantización y contexto, pero **nada dice qué puede hacer
cada modelo**. Quien elige no sabe si un modelo sirve para herramientas o si admite
imágenes, y peor: un modelo multimodal puede parecer que aceptará una imagen cuando la
app hoy **solo puede enviar texto y llamadas a herramientas** (no hay envío de imágenes
ni de vídeo).

Ollama ya declara capacidades por modelo en la respuesta de `/api/show` (la misma
llamada que hoy se usa para leer el contexto): `completion`, `tools`, `vision`, entre
otras. En on-device, el bucle agente con gramática puede conducir herramientas con
cualquier modelo, pero eso es una capacidad de la app, no del modelo: solo se marca
«Herramientas» si la plantilla de chat del GGUF publicado declara soporte de
herramientas.

Objetivo: que de un vistazo se vea **qué admite el modelo** y **qué puede usar la app**,
sin prometer lo que no se puede hacer.

## Usuarios

Personas que eligen o gestionan modelos de IA en Secure Notes.

## Historias de usuario

- **HU-1.** Como usuario, quiero ver en la fila de cada modelo qué capacidades tiene
  para elegir el adecuado sin abrir sus detalles.
- **HU-2.** Como usuario, quiero distinguir lo que el modelo admite de lo que la app
  puede usar para no esperar un comportamiento que no existe.
- **HU-3.** Como usuario, quiero que la lista no afirme capacidades que nadie ha
  declarado: si no hay dato, no hay insignia.

## Definiciones

- **Capacidad declarada**: la que el propio modelo anuncia (Ollama vía `/api/show`);
  en on-device no hay una fuente fiable por modelo.
- **Capacidad usable**: la declarada que la app sabe aprovechar hoy. Hoy son `TEXT` y
  `TOOL_CALLS`; `IMAGE` no lo es porque la app no puede enviar imágenes.
- **Insignia normal**: capacidad usable (la app puede usarla).
- **Insignia atenuada**: capacidad declarada que la app todavía no puede usar.
- **Declara soporte de herramientas**: la plantilla de chat del archivo GGUF
  incluye una sección para definir herramientas o un formato para emitir/recibir
  llamadas y resultados de herramienta. Una mención genérica en la ficha del
  modelo no cuenta: se lee el archivo que la app ejecuta.
- **Texto** = el modelo genera texto. **Herramientas** = el modelo puede invocar
  herramientas (*tool calls*). **Imagen** = el modelo acepta imágenes de entrada.
- **Vídeo**: no existe hasta que haya soporte real; ni se define ni se pinta.

## Requisitos funcionales

- **RF-521**: EL SISTEMA muestra en la fila de cada modelo de las tres listas
  (Ajustes → IA, selector del chat y gestor de modelos) las insignias de capacidad
  conocidas de ese modelo, con el mismo contenido para el mismo modelo en las tres.
- **RF-522**: SI el modelo declara que genera texto, ENTONCES EL SISTEMA muestra la
  insignia «Texto» en estilo normal.
- **RF-523**: SI el modelo declara que puede invocar herramientas, ENTONCES EL SISTEMA
  muestra la insignia «Herramientas» en estilo normal.
- **RF-524**: SI el modelo declara que acepta imágenes y la app no puede enviarlas,
  ENTONCES EL SISTEMA muestra la insignia «Imagen» en estilo atenuado.
- **RF-525**: SI la app llega a poder usar una capacidad antes atenuada, ENTONCES la
  insignia pasa a estilo normal sin cambiar la lista de capacidades declaradas.
- **RF-526**: PARA los modelos de Ollama, EL SISTEMA toma las capacidades declaradas
  de la respuesta de `/api/show` que ya se consulta por modelo (`completion` →
  Texto, `tools` → Herramientas, `vision` → Imagen); las cadenas desconocidas se
  ignoran.
- **RF-527**: SI no hay capacidad declarada para un modelo, ENTONCES EL SISTEMA no
  pinta insignias para él; la ausencia de dato nunca se interpreta como «no lo admite»
  ni se sustituye por una lista fija.
- **RF-528**: PARA los modelos on-device, EL SISTEMA muestra «Texto» en estilo
  normal y muestra «Herramientas» en estilo normal solo si la plantilla de chat del
  GGUF publicado declara soporte de herramientas. Con «Herramientas»: SmolLM3 3B,
  Qwen 2.5 0.5B, Qwen3 0.6B, Qwen3.5 0.8B, Qwen 2.5 1.5B, Qwen3 1.7B, Qwen3.5 2B,
  Qwen3.5 4B, Gemma 4 E2B, Gemma 4 E4B, DeepSeek-R1-Distill-Qwen 1.5B y Phi-4 Mini.
  Sin «Herramientas»: SmolLM2 360M, SmolLM2 1.7B, Gemma 3 1B, Gemma 3 2B (sin dato
  público), Gemma 2 2B, Llama 3.2 1B, Llama 3.2 3B, Phi-3 Mini y Phi-3.5 Mini.
- **RF-529**: PARA un modelo local importado, del que no se ha consultado la
  plantilla, EL SISTEMA muestra solo «Texto»; la ausencia de dato nunca habilita
  «Herramientas».
- **RF-530**: EL SISTEMA no pinta ninguna insignia de vídeo, porque no hay soporte ni
  declaración de soporte que la respalde.
- **RF-531**: MIENTRAS haya al menos una insignia atenuada visible, EL SISTEMA muestra
  una leyenda que explica que el modelo lo admite pero la app aún no puede usarlo.
- **RF-532**: La insignia atenuada expone esa misma explicación como descripción de
  accesibilidad; la normal expone solo su nombre.
- **RF-533**: EL SISTEMA pinta las insignias en orden fijo: Texto, Herramientas,
  Imagen; las capacidades ausentes no dejan hueco.
- **RF-534**: SI la conexión con Ollama no se ha probado o falló, ENTONCES los modelos
  de Ollama no muestran insignias (no hay dato), mientras los on-device conservan las
  suyas.

## Requisitos no funcionales

- **RNF-272**: Cero dependencias nuevas; se reutiliza la llamada a `/api/show`
  existente, sin peticiones de red adicionales.
- **RNF-273**: La decisión de qué insignia corresponde a un modelo es una función
  pura, sin `Context`, `android` ni `androidx`, y se prueba con tests JVM normales.
- **RNF-274**: Todo texto visible sale de `strings.xml` y existe en los 9 locales.
- **RNF-275**: Las filas estrechas (selector del chat) no se desbordan: las insignias
  son compactas y, si no caben, se recortan o envuelven sin tapar las acciones.
- **RNF-276**: Funciones de ≤20 líneas con guard clauses, según las convenciones del
  proyecto.
- **RNF-277**: El mapeo de capacidades es total y tolerante: entradas vacías,
  duplicadas o desconocidas producen un resultado válido, nunca una excepción.
- **RNF-278**: Un modelo con muchas capacidades no altera el orden ni el estado
  seleccionado de la fila.
- **RNF-279**: La app no muestra «Imagen» como normal en ningún caso mientras no pueda
  enviar imágenes; una prueba lo fija.
- **RNF-280**: La asignación on-device de «Herramientas» se fija desde la plantilla del
  GGUF que la app descarga, no desde la ficha comercial, y una prueba fija la lista de
  RF-528: añadir o quitar un modelo del catálogo obliga a revisar sus capacidades.

## Casos límite

- Ollama sin `capabilities` en la respuesta (versión antigua): sin insignias.
- Lista de capacidades vacía, duplicada o con cadenas desconocidas: solo se pinta lo
  reconocido.
- Modelo con visión pero sin herramientas: Texto normal + Imagen atenuada.
- Modelo de embeddings sin `completion`: sin insignia de Texto.
- Ollama desconectado: los modelos de Ollama quedan sin insignias y no hay leyenda.
- Modelo importado local con nombre de archivo raro: solo Texto.
- La ficha del modelo menciona *function calling* pero la plantilla del GGUF no lo
  declara: sin insignia de Herramientas (la ausencia no niega la capacidad).
- Plantilla del GGUF no consultable (repositorio inaccesible): sin insignia de
  Herramientas, como un dato ausente cualquiera.
- Capacidad declarada que se añade al soporte de la app en el futuro: pasa a normal
  automáticamente.

## Fuera de alcance

- Vídeo: no se define ni se pinta hasta que exista soporte real.
- Generar imagen o vídeo.
- Enviar imágenes o vídeo al modelo (es otro cambio, de chat y de motor).
- Soporte multimodal on-device (requiere proyector de visión).
- Filtrar, buscar u ordenar por capacidad.
- La vista de detalles del modelo (spec 040) y el panel del modelo seleccionado.
- Cambiar el catálogo de modelos.

## Criterios de finalización

- Las tres listas muestran las mismas insignias para el mismo modelo.
- Ninguna fila muestra «Imagen» como normal ni «Vídeo».
- Las etiquetas y la leyenda existen en los 9 locales.
- Los tests puros del mapeo y del estilo están en verde con `./gradlew test`.
- Sin dependencias nuevas y sin llamadas de red nuevas.

## Dudas abiertas

Ninguna.
