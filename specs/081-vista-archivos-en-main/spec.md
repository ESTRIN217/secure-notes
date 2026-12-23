# Spec 081 — Vista de Archivos en Main con barra flotante

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

El editor Markup ya tiene un panel de archivos (`FilesDrawerSheet`) con buscador, lista, «Abrir» y «Nuevo»,
alcanzable solo desde el propio editor. La pantalla principal, en cambio, solo muestra notas. Queremos ver y
gestionar esos mismos archivos desde Main, alternando con las notas mediante una barra flotante de dos accesos,
sin duplicar el panel: el editor conserva su hoja como segundo acceso.

## Usuarios

- Usuario de Secure Notes que crea notas y también archivos de código/texto en el editor Markup.

## Historias de usuario

- HU-1. Como usuario, quiero alternar entre Notas y Archivos desde Main para llegar a mis archivos sin abrir el
  editor.
- HU-2. Como usuario, quiero que el FAB cambie con la vista para no ver acciones que no aplican.
- HU-3. Como usuario, quiero importar un archivo externo como nota desde Notas y como archivo desde Archivos.
- HU-4. Como usuario del editor, quiero seguir abriendo el panel de archivos desde dentro del editor.

## Definiciones

- **Barra flotante de vistas**: píldora flotante, abajo y centrada, con dos accesos: Notas y Archivos.
- **Vista Archivos**: el contenido de Main pasa a ser el panel de archivos del editor; no es una sección de la
  navegación.
- **Abrir**: vincular un documento externo por SAF y editarlo en su sitio, sin copiarlo a `code_files`.
- **Importar**: copiar el documento externo al almacén propio del editor (`code_files`) y abrirlo.

## Requisitos funcionales

### Barra flotante y navegación

- RF-932. EL SISTEMA muestra en Main una barra flotante, abajo y centrada, con dos accesos: Notas y Archivos.
- RF-933. CUANDO el usuario pulsa Notas, EL SISTEMA muestra la lista de notas con su barra superior, chips,
  buscador y FAB de siempre.
- RF-934. CUANDO el usuario pulsa Archivos, EL SISTEMA sustituye el contenido central de Main por el panel de
  archivos del editor sin cambiar de sección.
- RF-935. MIENTRAS la vista Archivos está activa, EL SISTEMA marca ese acceso como seleccionado y oculta chips
  de etiquetas, rejilla de notas y estados vacíos de notas.
- RF-936. CUANDO el usuario pulsa atrás con la vista Archivos activa, EL SISTEMA vuelve a la vista Notas sin
  salir de Main.
- RF-937. EL SISTEMA arranca en Notas y conserva la vista activa al rotar.
- RF-938. CUANDO el usuario elige una sección de la navegación lateral con la vista Archivos activa, EL SISTEMA
  vuelve a Notas en esa sección.
- RF-939. MIENTRAS hay una selección múltiple de notas activa, EL SISTEMA oculta la barra flotante de vistas.
- RF-940. MIENTRAS la vista Archivos está activa, EL SISTEMA muestra en la barra superior el icono de
  navegación, el título «Archivos» y el avatar; oculta la píldora de búsqueda de notas, ver/ordenar y las
  acciones de sección.

### FAB contextual

- RF-941. MIENTRAS la vista Archivos está activa, EL SISTEMA oculta del FAB Texto, Audio, Dibujo e Imagen.
- RF-942. MIENTRAS la vista Archivos está activa, EL SISTEMA muestra en el FAB Abrir y Nuevo.
- RF-943. MIENTRAS la vista Notas está activa, EL SISTEMA no muestra Abrir ni Nuevo.
- RF-944. EL SISTEMA conserva en la vista Archivos el resto de acciones del FAB: asistente IA (si está activo),
  Editor Markup, Importar archivo y modo flotante.

### Abrir

- RF-945. CUANDO el usuario pulsa Abrir en la vista Archivos, EL SISTEMA lanza el selector de documentos del
  sistema.
- RF-946. CUANDO el usuario elige un documento en Abrir, EL SISTEMA persiste el permiso de lectura/escritura y
  lo abre en el editor vinculado a su URI original, sin copiarlo a `code_files`.
- RF-947. SI el documento no se puede leer o supera el límite del editor, ENTONCES EL SISTEMA avisa y no crea
  ninguna entrada vacía.
- RF-948. SI el documento elegido en Abrir ya tiene una entrada con el mismo nombre, ENTONCES EL SISTEMA abre
  esa entrada y la vincula a la URI elegida en vez de crear un duplicado.

### Nuevo

- RF-949. CUANDO el usuario pulsa Nuevo en la vista Archivos, EL SISTEMA muestra el mismo diálogo de archivo
  nuevo del editor (nombre e idioma).
- RF-950. CUANDO el usuario confirma el diálogo, EL SISTEMA crea el archivo en el almacén del editor, actualiza
  la lista y lo abre en el editor Markup.

### Importar

- RF-951. MIENTRAS la vista Notas está activa, Importar archivo conserva el flujo actual completo (selector,
  diálogo de importar como nota / abrir en editor / ver PDF).
- RF-952. MIENTRAS la vista Archivos está activa, CUANDO el usuario pulsa Importar archivo, EL SISTEMA lanza el
  selector de documentos del sistema.
- RF-953. CUANDO el usuario elige un documento en Importar archivo desde Archivos, EL SISTEMA copia el contenido
  a `code_files`, actualiza la lista y lo abre en el editor.
- RF-954. SI al importar ya existe una entrada con ese nombre, ENTONCES EL SISTEMA guarda la copia con un nombre
  único y no modifica la existente.

### Lista

- RF-955. EL SISTEMA muestra en la vista Archivos la misma lista de archivos que el panel del editor: buscador
  por nombre, fila con lenguaje, tamaño y origen, y selección.
- RF-956. CUANDO el usuario toca un archivo de la lista, EL SISTEMA lo abre en la Activity del editor Markup.
- RF-957. CUANDO el usuario pulsa borrar en una fila de la vista Archivos, EL SISTEMA pide confirmación y, si se
  acepta, borra los metadatos y el contenido físico y actualiza la lista.
- RF-958. SI la lista está vacía, ENTONCES EL SISTEMA muestra un estado vacío con acceso a Nuevo e Importar.
- RF-959. SI falla la apertura de un archivo, ENTONCES EL SISTEMA avisa y lo registra sin datos del contenido.

### Segundo acceso

- RF-960. EL SISTEMA mantiene el panel de archivos como hoja modal dentro del editor Markup, con el mismo
  contenido y las mismas acciones que hoy.
- RF-961. EL SISTEMA abre desde Main un archivo concreto del editor (por identificador), no solo el último
  editado.

## Requisitos no funcionales

- RNF-436. El panel de archivos es una sola pieza compartida entre Main y el editor; un cambio en la lista se
  ve en los dos.
- RNF-437. La base de datos del editor no se abre al arrancar Main: solo al abrir la vista Archivos.
- RNF-438. Las lecturas/escrituras de archivos van en `Dispatchers.IO`; nada de E/S en el hilo principal.
- RNF-439. La decisión de qué acciones del FAB se ven es una función pura con test de unidad.
- RNF-440. Todo texto visible nuevo está en los 9 locales de `:app` y los 8 del módulo del editor.
- RNF-441. Sin dependencias nuevas.

## Casos límite

- Documento externo sin permiso de escritura: se abre igual (solo lectura) y guardar puede fallar en silencio,
  como ya hace el editor con los documentos SAF de solo lectura.
- Archivo cuyo contenido físico ya no existe: la fila sigue, abrir avisa y se ofrece borrar.
- Rotación con la vista Archivos activa: se conserva la vista y el diálogo de Nuevo.
- Archivo con el mismo nombre al importar: nombre único, sin pisar.
- Archivo abierto ya en una pestaña del editor: abrirlo desde Main lo reutiliza.

## Fuera de alcance

- Convertir Archivos en una sección de la navegación lateral.
- Importar carpetas completas desde Main (sigue solo en el editor).
- Editar en Main: la edición sigue en el editor.
- Cambiar la barra de notas o sus secciones.

## Criterios de finalización

- Cambiar de vista con la píldora y con atrás.
- FAB correcto en cada vista.
- Abrir, Nuevo e Importar se comportan como arriba.
- El panel del editor sigue funcionando.
- Tests puros en verde y `:app:compileIndependentDebugKotlin` en verde.

## Dudas abiertas

- Ninguna bloqueante.
