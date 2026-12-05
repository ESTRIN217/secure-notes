# Spec 052 — Importar modelos GGUF del almacenamiento compartido

Estado: implementada (2026-12-05). Verificada con 33 tests dirigidos en verde y el flavor
`independent` compilado en este host; la suite completa con Roborazzi sigue siendo de CI x86_64.

## Contexto y objetivo

El catálogo on-device es fijo (`MODEL_CATALOG`) y la única forma de tener un modelo en disco es
descargarlo de Hugging Face. Quien ya dispone de un `.gguf` en el dispositivo (descargado por otra
vía, copiado por USB, compartido por otra app) no puede usarlo sin red.

El objetivo es permitir importar cualquier GGUF válido desde el almacenamiento compartido mediante
el selector de documentos del sistema, de modo que aparezca junto a los demás modelos y se pueda
seleccionar, cargar, usar y borrar como uno descargado.

## Usuarios

Quien usa la IA on-device y ya tiene el fichero del modelo en el dispositivo.

## Historias de usuario

- HU-1. Como usuario de IA on-device, quiero importar un GGUF de mi almacenamiento para usarlo sin descargarlo.
- HU-2. Como usuario, quiero ver el progreso de la importación y poder cancelarla para no quedarme sin espacio a medias.
- HU-3. Como usuario, quiero que el modelo importado aparezca en el selector y en Ajustes, con su aviso de RAM, y poder borrarlo.

## Definiciones

- **Modelo importado**: `.gguf` presente en el almacenamiento privado de modelos que no pertenece al catálogo.
- **Nombre único**: nombre de fichero que no colisiona con otro ya existente en el directorio de modelos.

## Requisitos funcionales

- RF-458. CUANDO el usuario pulsa «Importar modelo» en el panel de modelos o en Ajustes de IA, EL SISTEMA abre el selector de documentos del sistema.
- RF-459. CUANDO el usuario elige un fichero, EL SISTEMA comprueba la cabecera GGUF antes de darlo por importado.
- RF-460. SI el fichero no es un GGUF válido, ENTONCES EL SISTEMA no lo registra y muestra un aviso.
- RF-461. SI el espacio libre es menor que el tamaño del fichero, ENTONCES EL SISTEMA no inicia la copia y muestra un aviso.
- RF-462. MIENTRAS se copia, EL SISTEMA muestra el progreso y ofrece cancelar.
- RF-463. SI el usuario cancela o la copia falla, ENTONCES EL SISTEMA elimina los restos parciales.
- RF-464. CUANDO termina la copia, EL SISTEMA muestra el modelo en el selector, el panel y Ajustes sin reiniciar.
- RF-465. SI el nombre del fichero coincide con un modelo del catálogo, ENTONCES EL SISTEMA lo trata como ese modelo y no crea una entrada duplicada.
- RF-466. SI ya existe otro fichero con ese nombre, ENTONCES EL SISTEMA asigna un nombre único.
- RF-467. EL SISTEMA identifica cada modelo importado de forma estable por su nombre de fichero.
- RF-468. CUANDO un modelo importado se borra desde la app, EL SISTEMA deja de listarlo y, si era el activo, suelta sus pesos.
- RF-469. EL SISTEMA permite seleccionar, cargar, usar y borrar un modelo importado igual que uno descargado.
- RF-470. SI el modelo importado supera la RAM disponible, ENTONCES EL SISTEMA lo marca con el mismo aviso de riesgo que el catálogo.
- RF-471. EL SISTEMA muestra el origen local del modelo importado en lugar de un enlace a Hugging Face.
- RF-472. CUANDO el fichero importado desaparece del almacenamiento, EL SISTEMA deja de listarlo al refrescar.

## Requisitos no funcionales

- RNF-257. La copia y la validación ocurren fuera del hilo principal.
- RNF-258. No se añaden permisos: se usa el selector del sistema (SAF).
- RNF-259. El URI elegido no se retiene: el contenido se copia al almacenamiento privado.
- RNF-260. Ningún fichero parcial queda registrado como modelo.
- RNF-261. Las cadenas nuevas existen en los 9 locales.
- RNF-262. Las decisiones (nombre único, estimación de RAM, fusión de listas, etiquetas) son funciones puras con test JVM.

## Casos límite

- Fichero de varios GB cancelado a mitad: no deja `.part` ni entrada en la lista.
- Nombre sin extensión `.gguf`: se normaliza a `.gguf` para que el escaneo lo encuentre.
- Fichero importado dos veces: la segunda vez recibe un nombre único (sufijo).
- Tamaño desconocido por el proveedor: se copia igualmente y un error de E/S se reporta como fallo.
- Modelo importado seleccionado y borrado desde el administrador de almacenamiento: deja de listarse al refrescar; si estaba cargado, el motor conserva el inodo hasta soltarlo.

## Fuera de alcance

- Subir o compartir modelos.
- Editar metadatos del GGUF.
- Backend Ollama.
- Incluir los `.gguf` (ni su lista) en la copia de seguridad.
- Convertir modelos desde safetensors.

## Criterios de finalización

- Importar un GGUF real desde el selector y poder chatear con él.
- Cancelar y volver a importar sin restos.
- Un modelo importado se lista, se borra y se auto-sana si el fichero desaparece.
- Tests puros de las reglas en verde.

## Dudas abiertas

- Ninguna.
