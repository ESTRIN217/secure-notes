# Changelog — Secure Notes

Formato [Keep a Changelog](https://keepachangelog.com/es-ES/1.0.0/) y
[SemVer](https://semver.org/lang/es/). Migra y reemplaza los antiguos
`v2.0.md`, `v3.0.md` y `v4.0.md` sueltos de la raíz.

## [Unreleased]

## [4.3.1] — 2027-01-02

### Cambiado

- **Variante `independent` sin updater en esta versión:** Secure Notes 4.3.1 para F-Droid e
  IzzyOnDroid no muestra ni ejecuta el actualizador propio, y su manifiesto deja de declarar
  permisos de instalación y el proveedor de Shizuku; las actualizaciones de esa variante se
  gestionan desde la tienda. **El updater volverá a estar disponible en la próxima release**;
  la variante `full` lo conserva en esta versión.

### Corregido

- Evitado el cierre inesperado de `ButtonGroup` en Copia de seguridad y en las acciones de
  tabla al recibir un ancho fijo (bug de Material3 1.5.0).

## [4.3.0] — 2027-01-01

### Añadido

- Descargas de modelos on-device atómicas, con validación antes de publicar el
  archivo y progreso limitado para evitar actualizaciones excesivas.

- **Anotador de reuniones** (spec 080): bloque que graba o recibe audio, lo
  transcribe y genera resúmenes con IA según el formato de reunión (entrevistas,
  llamadas de cliente, standups…), con mensaje de consentimiento, página de
  reunión y etiquetas. Permite moverlo a otra nota, eliminarlo con deshacer y
  ajustar idioma, formato y consentimiento.
- **Vista de Archivos en Main** (spec 081): alterna entre Notas y Archivos con una
  barra flotante, FAB contextual y el panel de archivos compartido con el editor.
- **Papelera de archivos del editor** (spec 102): los archivos borrados se envían
  a la papelera, se pueden restaurar o eliminar definitivamente, se limpian a los
  90 días y se borran con «Vaciar papelera». Incluye migración Room v2→v3.
- **Adjuntar archivos desde Code Files** (spec 105): el bloque de archivo puede
  apuntar a un archivo del espacio interno de la app sin copiarlo.
- **Lista de tareas desde el FAB** (spec 094): crea una nota con un checklist
  inicial; el botón `+` añade tareas solo en notas creadas con esta acción.
- **«Usar con IA» en el diálogo More** (spec 095): lleva el contenido de la nota
  al System Prompt del chat o a un formato de resumen de reuniones.
- **Búsqueda y reemplazo globales en el editor Markup**, con `SearchReplaceBar`.
- **Menú de acciones sobre archivos** en la lista del editor Markup.
- **Subpáginas L2** (spec 100): estructura de datos y dominio con jerarquía
  padre/hijo persistente y soporte para mover, restaurar, duplicar y exportar
  subárboles.
- **Temas de Terminal** (spec 101): diez temas de Material 3 con fondos propios,
  incluido AMOLED negro puro.
- **Tema Windows 11 Fluent 2** (spec 107): nuevo tema fijo claro con paleta
  propia para el editor y los bloques de código.
- **Widgets** (spec 110): rediseño de separación, jerarquía y legibilidad en los
  tres widgets; `QuickNoteWidget` gana modo cápsula 2x1 y forma radial tipo
  cookie; los botones del widget rápido tienen acciones propias.
- **Copia de seguridad en JSON crudo v3**, con restauración fiel y copia completa.
- **El Markdown exporta las tablas como CSV incrustado**.
- **Captura de fallos**: registro de ANR y cierres del sistema.
- **Compatibilidad con Android 9 (API 28)**: `minSdk` baja a 28 con guardas para
  las APIs superiores.

### Cambiado

- **Ajustes e interfaz**: lenguaje visual unificado y expresivo en Ajustes,
  búsqueda, tarjetas, rail, drawer, hojas y diálogos. Privacidad y Seguridad,
  Backup/Restauración, desbloqueo y componentes duplicados migran a los
  componentes compartidos; al quitar la protección se pide confirmación.
- **Búsqueda**: barras unificadas con `SettingsSearchBar` y placeholders
  consistentes.
- **Actualizador**: detalle rediseñado, instaladores verificados y estado
  persistido.
- **Editor de notas**: texto enriquecido en celdas de tabla, contenido y resumen
  de desplegables, y listas de tareas; barra de formato sobre celdas de tabla con
  deshacer; conversión de texto separado por comas, guiones o tabulaciones en
  tabla; atajos Markdown al escribir; barra de formato flotante centrada sobre el
  teclado; barra de desplazamiento arrastrable; navegación de cursor entre bloques
  y con flechas laterales en tablas; arrastre de bloques más fluido; transición
  compartida entre lista y editor; tabla expresiva con `TextFieldState`.
- **Editor Markup**: top bar y zona inferior con Material 3 Expressive; paneles,
  búsqueda, reemplazo y diálogos con el lenguaje de ajustes compartido;
  resaltado de JSON en una pasada y fuera del hilo principal; «Compartir» envía
  el archivo como adjunto con su nombre y extensión, incluidos los cambios en
  memoria y archivos externos.
- **Asistente IA**: al abrirse se adjunta la selección actual de la nota.
- **Temas**: el tema se comparte en toda la app y el cambio en Ajustes se
  refleja de inmediato en las demás pantallas; `default` pasa a ser adaptativo y
  `dynamic` solo se ofrece desde Android 12.
- **Exportación**: el texto enriquecido de tablas, desplegables y resúmenes llega
  a los exportadores.
- **Compose**: migración de los campos de texto a las APIs modernas
  (`TextFieldState`, `SecureTextField` y `OutputTransformation`).

### Corregido

- Números de línea alineados con el ajuste de línea en el editor Markup.
- Botón de nota individual del widget anclado en la esquina y título destacado.
- Espaciado y disposición de los widgets corregidos.
- `vscode_dark` alineado con VS Code Dark Modern.
- Píldora flotante oculta en la papelera.
- Traza real conservada en los fallos de aplicación y manejador instalado antes
  de inicializar los proveedores de contenido.
- Estado de desbloqueo compartido sin cierre inesperado de `SettingsActivity`.
- Resaltado sintáctico aplicado al cargar sin esperar a un toque.
- Vista previa Markdown repartida a mitades y apilada en móvil.
- Barras de búsqueda unificadas y con placeholders correctos.
- About y búsqueda adaptados a pantallas pequeñas.
- Muertes forzadas del sistema no informadas como fallo.
- Eliminados título duplicado y texto lateral del prompt de formatos.
- Resumen del modelo saneado y formato Auto afinado.
- Prefijo de lista alineado con la primera línea.
- La barra del informe de fallos respeta la barra de navegación.
- La IA no aborta si no se puede aplicar la plantilla de chat del modelo.
- ANR y cierres del sistema registrados sin borrar el informe.
- Formato enriquecido conmutado correctamente sobre todo el rango.
- Selección del IME recibida en orden.
- Negrita conmutable y selección conservada tras usar la barra superior.

### Eliminado

- Panel flotante de IA del editor de notas.
- Ítem «Editor Markup» del FAB principal.

## [4.2.0] — 2026-12-06

Versión del agente local: el asistente IA pasa de responder a **actuar** con un
bucle de herramientas, se ancla al editor en tablet/PC, acepta modelos GGUF
importados del almacenamiento y unifica ajustes y actualizaciones en pantallas
más coherentes.

### Añadido

- **Agente IA local con herramientas** (spec 051): bucle percibir → razonar →
  actuar → observar, con tope de pasos, aprobación de escrituras y cancelación;
  traza persistida y RAG sobre tus notas. En on-device, salida estructurada
  mediante gramática GBNF.
- Búsqueda de notas del asistente por tokens descifrados (sin acentos,
  minúsculas, sin plurales), con más peso al título y referencias numéricas
  («1», «la 1») para leer la nota encontrada.
- **Asistente IA anclado al editor en tablet/PC** (spec 050): en ventanas
  ≥600 dp se abre en un panel compacto a la derecha del editor; en móvil no
  cambia nada.
- **Importar modelos GGUF del almacenamiento compartido** (spec 052): selector
  del sistema, progreso, cancelación y borrado, junto a los modelos
  descargados.
- Catálogo on-device por familias, con Qwen3.5, SmolLM3, Gemma 4 E4B y
  Phi-4 Mini.
- **Actualizaciones con historial integrado** (spec 049): changelog fusionado
  en el updater, notas Markdown de cada release en hoja modal, compartir APK y
  estados del botón con tamaño de descarga e instaladores Android/Root/Shizuku.
- Drawer principal MD3 Expressive sin logo, con indicador secundario y
  `VerticalDivider` en tablet/PC.
- Nuevo icono «candado de bloques»; retirada de los antiguos.
- Widgets: espaciado de lista mejorado, nota única a pantalla completa y quick
  widget adaptativo.

### Cambiado

- **Ajustes unificados** (spec 048): todas las sub-pantallas usan las mismas
  filas y tarjetas de `SettingsComponents`, sin dos formas de pintar lo mismo.
- Asistente IA: drawer y rail unificados, búsqueda como destino propio,
  `ChatSessionCard` estilo ajustes, menú en `ModalBottomSheet` y compartir
  conversación desde las tres pantallas; los chats nuevos vacíos se descartan.
- Editor: barra de herramientas arriba en pantallas grandes, barras sin
  `Outlined`, título con placeholder y tipografía de título.
- Gradle, dependencias y SDK actualizados a 37; tests migrados a JUnit 6
  (Jupiter).

### Corregido

- Altura de la barra flotante acotada en modo búsqueda del editor.
- Avisos de Kotlin de la compilación `full` eliminados.
- La tarjeta de llama.cpp se oculta en el flavor `independent` (sin IA
  on-device).

## [4.1.0] — 2026-11-22

Versión de consolidación: ajustes rediseñados, asistente IA más accesible y
expresivo, y dos variantes de compilación para elegir qué servicios usar.

### Añadido

- **Variantes de compilación**: flavor `full` (por defecto: IA on-device y Google
  Drive) e `independent` (sin llama.cpp ni Google Drive; mantiene Ollama/LM Studio,
  copia local, exportación y cifrado). Mismo `applicationId`, base de datos y
  formato de copia: los datos se conservan y lo no aplicable se ignora.
- Los APK llevan flavor y tipo de build en el nombre
  (`Secure-Notes-<flavor>-<buildType>-arm64-v8a.apk`).
- CI ejecuta `:app:testIndependentDebugUnitTest` además de los tests de los módulos
  librería, sin NDK ni `google-services.json` real.
- Selector de backend y sección de modelos on-device ocultos en `independent`;
  backend guardado `ondevice` cae a Ollama en esa variante.

### Cambiado

- Ajustes como Activity propia con lista/detalle adaptativos, búsqueda de
  categorías y acceso por atajo (spec 044).
- Asistente IA: panel de gestión de modelos, detalle de contexto y métricas del
  motor, System Message y herramientas, y fila de acciones de burbuja en lugar de
  gestos de arrastre (specs 033–043).
- Accesibilidad y expresividad M3 en el chat: semántica de selección, estados y
  transiciones, rail colapsable y tabla adaptable (specs 045–047).
- El motor llama.cpp se resuelve desde `$HOME/llama.cpp`; sigue fuera del repo.
- Ajustes visuales del editor (viñeta de lista y barra de tabla compacta); compilación
  incremental de Kotlin/KSP reactivada.
- Todas las funciones de las specs 032–047 verificadas en dispositivo.

### Corregido

- La nota nueva vacía ya no se persiste ni dispara el guard (spec 032).
- Invariantes del chat actualizados para la fila de acciones (swipe eliminado).
- `:lib` no se configura en tareas `independent-only`, evitando exigir licencias
  del NDK en CI.

## [4.0.0] — 2026-10-18

La versión que convierte a Secure Notes en un bloc de notas completo: editor
WYSIWYG por bloques, visores y editor de código como módulos propios, IA 100 %
local, sincronización con Google Drive y temas para toda la app.

### Añadido

**Editor de notas por bloques (reescrito)**
- Editor WYSIWYG por bloques estilo Notion: párrafos, H1–H4, listas (viñetas,
  numerada y de tareas), colapsables, citas, destacados, divisor y enlaces a página.
- Bloques multimedia reales insertables con el menú `/` o la barra `+`: imagen,
  vídeo (local o web, con miniatura 16:9), audio, voz, archivo, marcador web
  (con favicon) y dibujo. Todos se pueden duplicar, mover, convertir y eliminar.
- Formato enriquecido en línea con barra flotante: negrita, itálica, subrayado,
  tachado, código, sub/superíndice, color de texto y de fondo, familia y tamaño;
  `richTextJson` es la fuente de verdad y todo render pasa por `ensureSegments()`.
- Ecuaciones LaTeX en línea, renderizadas y editables desde el propio bloque.
- Tablas: encabezado como fila, tiradores de 48 dp, celdas multilínea y anchos
  adaptativos con scroll horizontal.
- Markdown GFM en el editor (tablas, regla horizontal, auto-enlaces, escapado con
  backslash, blockquotes y listas anidadas) con **vista previa nativa, sin WebView**.
- Menú `/` de comandos, arrastrar y soltar para reordenar, deshacer/rehacer y
  autoguardado.

**Pestañas y visores**
- Pestañas múltiples de notas con LRU (máx. 10; el borrador nunca se cierra solo).
- Pestañas de multimedia, PDF y ficheros de texto dentro de la app, sin cambiar de
  pantalla; los visores exponen slots para integrarse como pestaña.
- Visor PDF (`:visor-pdf`, motor clásico + `androidx.pdf`) y visor multimedia
  (`:visor-media`, Media3/ExoPlayer y Coil3) como módulos propios.

**Editor de código**
- Módulo `:editor-de-codigo`: resaltado de sintaxis, numeración, ajuste de línea,
  pestañas estilo VS Code, búsqueda/reemplazo, barra rápida de símbolos y SAF, con
  Activity propia y también como pestaña del editor de notas.

**IA 100 % local**
- Asistente opcional, **desactivado por defecto**: Ollama / LM Studio en la LAN y
  llama.cpp on-device (catálogo GGUF y `ModelDownloader` desde Hugging Face).
- Chat con streaming, historial persistente y buscable, sesiones vinculadas a notas,
  adjuntos de notas o ficheros como contexto y acciones (escribir, resumir, reescribir,
  traducir, corregir) con vista previa e inserción en la nota.

**Captura rápida**
- Widgets de pantalla de inicio (Glance): nota única con configuración, lista de las
  últimas 7 y nota rápida.
- Burbuja flotante de nota rápida sobre otras apps (servicio en primer plano) y
  mosaico de ajustes rápidos.
- Cinco atajos en la pulsación larga del icono del lanzador, incluidos "nueva nota",
  búsqueda y el editor de código.
- Selección múltiple coherente en la lista (toque, pulsación larga y cierre con atrás).

**Cifrado, copia y datos**
- Cifrado por nota activo por defecto (AES-256-GCM + PBKDF2-HMAC-SHA256, 200 000
  iteraciones, salt e IV por nota) con interruptor en el propio editor.
- Sincronización opcional con Google Drive (`appDataFolder`, scope `drive.appdata`):
  login con Credential Manager, refresh de token, progreso por etapas, sync periódica
  con WorkManager y resolución de conflictos por `lastModified`.
- Copia de seguridad local (SAF) y en la nube que incluye **los ajustes, el tema y los
  adjuntos** (ZIP), con restauración.
- Exportación a TXT/Markdown/PDF/HTML/JSON con adjuntos; **PDF con formato enriquecido
  e imágenes**, **HTML autocontenido** con media web incrustada y **Markdown con
  carpeta `media/`** en ZIP.
- Administrador de almacenamiento con detección de huérfanos, protección de adjuntos
  referenciados y limpieza de caché.

**Diagnóstico, temas y privacidad**
- Registro de fallos **local** con informe revisable y envío a GitHub solo si lo decides.
- Temas de color para toda la app (claro, oscuro, dinámico y catálogo propio) en el
  módulo `:tema`, compartidos por el editor de código y el bloque de nota.
- Registro del sistema **sin contenido del usuario** (23 sitios) y sin Firebase Analytics.
- Actualizaciones con verificación **SHA-256**, selección de APK por ABI, caché de 24 h
  y progreso de descarga.

**Idiomas y documentación**
- **9 locales**: es-419 (neutro LATAM, base), es-VE, es-ES, pt-BR, pt-PT, fr, it,
  en-US y en-GB, incluidas las secciones legales.
- README reescrito con banner y capturas; `ARCHITECTURE`, `GUIDELINES`, `ROADMAP`,
  contribución y seguridad; ADR-0001 a ADR-0004; licencias centralizadas
  (`oss-licenses.json` + `THIRD-PARTY-NOTICES`).

### Cambiado
- El editor de notas se descompuso en capas (`BlockEditor`, `BlockRow` y un componente
  por tipo), con más estado en `StateFlow` y funciones puras para las decisiones.
- El Markdown lo pinta un motor propio (`:markdown`) en **todas** las superficies
  (chat, texto legal, changelog, actualización y vista previa del editor).
- El resaltado de código es **uno solo**, compartido entre el bloque de la nota y el
  editor de código (`:tema`).
- El motor de IA se materializa de forma perezosa a través de `AiModelHost`; no recarga
  los pesos al arrancar.
- La comunicación con la red usa OkHttp para todo (Drive y Ollama/LM Studio).

### Corregido
- Una **nota nueva ya no se duplica** al adjuntar o autoguardar; el editor recuerda el
  id de su propia escritura y atrás guarda sin preguntar por lo ya guardado.
- El editor de código **persiste las URI compartidas** y el administrador de
  almacenamiento respeta su índice de recientes (no borra lo referenciado).
- El **tema elegido viaja y se restaura** con la copia de seguridad.
- Una pestaña de **vídeo web ya no se cierra sola** y se rotula por su identificador.
- Las copias y exportaciones **preservan la estructura de ficheros** y siempre incluyen
  los adjuntos.

### Eliminado
- Firebase Analytics y dependencias declaradas sin uso (Retrofit, Moshi, la librería de
  Markdown de terceros).
- Código y recursos muertos: 69 ficheros y unas 3 500 líneas.

## [3.0.0] — Settings Overhaul

### Añadido
- Settings Hub central (Apariencia, Idioma, Privacidad y Seguridad, Almacenamiento
  y Datos, Información) con widgets MD3 Expressive compartidos.
- Pantallas dedicadas: Privacy & Security (contraseña maestra), Backup & Restore
  (local SAF + nube), Update Info (GitHub API) y About.
- Modo oscuro tri-estado (Sistema/Apagado/Encendido) y colores dinámicos
  configurables; selección de idioma con cambio instantáneo.
- Respaldo local: exportar/importar notas + etiquetas como JSON.

## [2.0.0] — Editor enriquecido

### Añadido
- Drag & drop para reordenar notas en rejilla (orden persistente).
- Suite WYSIWYG: negrita/itálica/subrayado/tachado, código en línea,
  sub/superíndices, color de texto y fondo, encabezados, listas, checklists,
  bloques de código, citas, sangrías, enlaces, búsqueda en el editor,
  deshacer/rehacer, familias tipográficas y tamaño de fuente.
- Barra flotante de estilo, más acciones (compartir TXT/Markdown/PDF/HTML/JSON),
  TTS, lienzo de dibujo, grabación de voz y adjuntos.
- Localización EN/ES-VE/PT-BR del editor.

[4.2.0]: https://github.com/ESTRIN217/secure-notes/releases/tag/v4.2.0
[4.1.0]: https://github.com/ESTRIN217/secure-notes/releases/tag/v4.1.0
[4.0.0]: https://github.com/ESTRIN217/secure-notes/releases/tag/v4.0.0
[3.0.0]: https://github.com/ESTRIN217/secure-notes/releases/tag/v3.0.0
[2.0.0]: https://github.com/ESTRIN217/secure-notes/releases/tag/v2.0.0
