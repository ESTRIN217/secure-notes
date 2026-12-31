# Spec 057 — Modelos LiteRT en el flavor independent

Fecha: 2026-12-12
Estado: borrador
RF-559…RF-571 · RNF-296…RNF-302 · HU-1 · HU-2 · HU-3

## Contexto y objetivo

Tras la spec 056, `independent` tiene motor LiteRT-LM, pero toda la gestión de
modelos sigue hablando GGUF: `ModelImporter` fuerza la extensión `.gguf` y valida la
firma GGUF, `ModelDownloader` hace lo mismo al descargar y al listar importados, y el
catálogo es único y compartido. Un `.litertlm` no se puede importar, descargar,
listar ni borrar desde la app.

Objetivo: que cada flavor gestione el formato de modelo que su motor entiende,
`independent` ofrezca modelos LiteRT abiertos y permita importar cualquier
`.litertlm`, y `full` quede exactamente como está hoy.

## Usuarios

Personas que usan `independent` y quieren descargar o importar un modelo local, y
personas de `full` que no deben notar ningún cambio.

## Historias de usuario

- **HU-1.** Como usuario de `independent`, quiero descargar modelos LiteRT abiertos
  desde la lista sin tener que buscar el archivo a mano.
- **HU-2.** Como usuario de `independent`, quiero importar un `.litertlm` que ya
  tengo en el almacenamiento, incluido uno restringido descargado fuera de la app.
- **HU-3.** Como usuario de `full`, quiero que mi catálogo, importación y descarga
  GGUF sigan funcionando igual.

## Definiciones

- **Formato del flavor**: extensión y validación que el motor del flavor entiende:
  `.gguf` con firma GGUF en `full`, `.litertlm` en `independent`.
- **Modelo del catálogo**: entrada declarada con repositorio, nombre de archivo,
  tamaño y RAM.
- **Modelo importado**: archivo copiado desde el almacenamiento compartido al
  directorio privado de modelos.
- **Modelo restringido**: repositorio de Hugging Face que exige aceptar términos
  (p. ej. Gemma); no se ofrece para descargar desde la app.

## Requisitos funcionales

- **RF-559**: EL SISTEMA decide el formato del modelo con una sola pieza por flavor,
  usada por descarga, importación, listado, borrado y apertura; nunca hay dos
  reglas distintas de «esto es un modelo».
- **RF-560**: CUANDO termina una descarga, EL SISTEMA solo la marca completada si el
  archivo cumple el formato del flavor; si no, la borra y da error.
- **RF-561**: La importación acepta el formato del flavor, conserva la extensión
  real del nombre elegido y nunca la cambia por otra.
- **RF-562**: El registro de modelos importados se deriva del disco con el formato
  del flavor, así un borrado externo se auto-sana.
- **RF-563**: En `independent`, el catálogo ofrece modelos LiteRT abiertos de
  `litert-community` (SmolLM2 360M, Qwen3 0.6B, Phi-4 Mini y DeepSeek-R1-Distill
  1.5B), cada uno con repositorio, archivo exacto, tamaño y RAM mínima y
  recomendada declarados.
- **RF-564**: SI un modelo exige aceptar términos en Hugging Face, ENTONCES no se
  lista para descarga; SI el usuario consigue el archivo por otra vía, ENTONCES
  puede importarlo a mano.
- **RF-565**: SI el archivo elegido no cumple el formato del flavor, ENTONCES se
  rechaza con un mensaje legible y no queda ningún archivo parcial.
- **RF-566**: Los textos visibles de importación y descarga hablan de «archivo de
  modelo», no de GGUF, y existen en los 9 locales.
- **RF-567**: Las acciones de borrar y eliminar usan el nombre real del archivo del
  modelo en el flavor vigente.
- **RF-568**: Las listas toleran catálogo vacío, solo importados y modelos ocultos o
  favoritos sin evaluar `first()`.
- **RF-569**: El tamaño y la RAM que se muestran salen del catálogo declarado; en
  `independent` no se leen metadatos GGUF del archivo.
- **RF-570**: SI la descarga responde 401/403 (modelo restringido o sin permiso),
  ENTONCES se muestra un error legible y no se deja un archivo a medias.
- **RF-571**: En `full`, el catálogo de 21 GGUF, la importación `.gguf`, la descarga
  y la validación siguen exactamente como hoy.

## Requisitos no funcionales

- **RNF-296**: Cero dependencias nuevas.
- **RNF-297**: La decisión «este archivo es un modelo de este flavor» es una función
  pura, sin `Context`, y se prueba con tests JVM normales.
- **RNF-298**: Ninguna tarea de `independent` exige NDK, CMake ni llama.cpp.
- **RNF-299**: Las cadenas nuevas o cambiadas existen en los 9 locales.
- **RNF-300**: El contenido de los modelos no se registra en logs; solo nombres,
  tamaños y códigos HTTP.
- **RNF-301**: Una prueba fija el catálogo de `independent` para que añadir o quitar
  un modelo obligue a revisar sus tamaños y RAM.
- **RNF-302**: La importación y la descarga conservan progreso, cancelación y
  aviso de espacio libre de la spec 052.

## Casos límite

- Archivo sin extensión o con mayúsculas (`.LITERTLM`): se acepta si el formato lo
  permite, conservando el nombre.
- Archivo `.gguf` importado en `independent`: se rechaza.
- Archivo `.litertlm` importado en `full`: se rechaza.
- Nombre repetido: se resuelve con sufijo, como hoy.
- Repositorio restringido: error de descarga, no crash.
- Espacio insuficiente: aviso antes de copiar.

## Fuera de alcance

- Leer metadatos del `.litertlm` (contexto, cuantización, plantilla).
- Mostrar capacidades de modelo para LiteRT más allá de lo que ya hace la spec 054.
- Añadir modelos restringidos o tokens de Hugging Face a la app.
- Cambiar el motor (spec 056).

## Criterios de finalización

- `independent` descarga un modelo abierto del catálogo, lo carga y responde.
- `independent` importa un `.litertlm` externo y lo lista.
- `full` no cambia: sus 21 modelos, importación y descarga GGUF siguen en verde.
- Los 9 locales están sincronizados y la pieza de formato tiene tests puros.

## Dudas abiertas

Ninguna.
