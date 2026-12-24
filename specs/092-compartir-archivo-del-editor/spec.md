# Spec 092 — «Compartir» envía el archivo del editor como adjunto

Estado: implementada

## Contexto y objetivo

El menú del editor Markup decía «Compartir script» y construía un `ACTION_SEND` con
`EXTRA_TEXT`: la app destino recibía el contenido pegado como texto, sin nombre ni extensión.
El objetivo es que el menú diga «Compartir» y que se envíe el archivo abierto como adjunto, con su
nombre, incluyendo los cambios en memoria y los archivos externos.

## Historias de usuario

- HU-1. Como usuario, quiero pulsar «Compartir» y que la app destino reciba el archivo con su
  nombre y extensión para guardarlo o abrirlo como archivo.
- HU-2. Como usuario, quiero que se comparta lo que tengo escrito ahora mismo aunque no haya
  guardado ni el archivo tenga ruta física local.

## Requisitos funcionales

- RF-1037. EL SISTEMA muestra la acción del menú como «Compartir» (y su equivalente en cada
  locale del editor).
- RF-1038. CUANDO el usuario pulsa «Compartir», EL SISTEMA escribe una instantánea UTF-8 con el
  nombre del archivo abierto y el contenido en memoria en `cacheDir/share/`, y lanza
  `ACTION_SEND` con `EXTRA_STREAM` apuntando a su URI del `FileProvider`, tipo MIME por extensión
  y `FLAG_GRANT_READ_URI_PERMISSION`; no usa `EXTRA_TEXT`.
- RF-1039. SI el nombre del archivo trae rutas o caracteres no válidos, ENTONCES EL SISTEMA lo
  reduce a un nombre seguro dentro de `cacheDir/share/`, cayendo a `script` si queda vacío, `.`
  o `..`.
- RF-1040. SI la instantánea o la URI fallan, ENTONCES EL SISTEMA registra el fallo y no cierra
  el editor.

## Requisitos no funcionales

- RNF-482. La instantánea se escribe en `Dispatchers.IO`, nunca en el hilo principal.
- RNF-483. Sin dependencias ni manifiesto nuevos: se usa el `FileProvider` existente de `:app`
  con su `cache-path` y `androidx.core` ya declarado en `:editor-markup`.
- RNF-484. Pruebas JVM puras de la instantánea y el saneado del nombre, invariante de fuentes del
  intent y de los textos; `:editor-markup:compileDebugKotlin` y las pruebas dirigidas en verde.

## Casos límite

- Archivo SAF (`content://`) o sin ruta física: se comparte la instantánea local.
- Cambios sin guardar: la instantánea usa `textFieldValue.text`.
- Sin archivo activo: nombre por defecto `script`.
- Nombre con `/`, `\`, `..` o caracteres reservados: se sanea sin salir de la carpeta.
- Dos envíos del mismo nombre: se sobrescribe la instantánea con el contenido más reciente.

## Fuera de alcance

- Compartir varios archivos o carpetas.
- Cambiar el `FileProvider` de `:app` o su `file_paths.xml`.
- Limpiar la caché de instantáneas más allá de sobrescribir la del mismo nombre.

## Criterios de finalización

- El menú se llama «Compartir» en todos los locales del editor.
- El intent lleva `EXTRA_STREAM`, URI del `FileProvider` y permiso de lectura, sin `EXTRA_TEXT`.
- Pruebas puras, invariantes y compilación de `:editor-markup` en verde.
