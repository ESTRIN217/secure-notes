# Spec 083 — Lenguaje de ajustes compartido y diálogo «Nuevo archivo»

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

El diálogo «Nuevo archivo» del editor Markup todavía usa `AlertDialog` y campos heredados, mientras el
resto de la app habla el lenguaje visual de ajustes (superficie redondeada de 28 dp, tarjetas agrupadas,
insignias, cabeceras y campos de 16 dp). Las piezas que forman ese lenguaje viven en `:app`, y
`:editor-markup` no puede depender de `:app` porque la dependencia va en un solo sentido. Hasta ahora la
forma agrupada se había replicado dentro del editor (enmienda 053b, RNF-270), y esa duplicación se paga en
cada retoque.

Queremos que las piezas base del lenguaje de ajustes vivan en un módulo que ambos consuman, sin duplicar
código, y aplicar el lenguaje al diálogo «Nuevo archivo» conservando su comportamiento.

## Relación con la enmienda 053b

Esta spec **sustituye** la decisión de RNF-270 de replicar `groupedCardShape` dentro de `:editor-markup`.
La forma agrupada y las demás piezas compartidas pasan a `:tema/components`, que `:editor-markup` ya conoce,
y la copia local del editor se elimina.

## Usuarios

- Quien crea un archivo desde el editor Markup o desde la vista Archivos de Main.
- Quien mantiene la interfaz y necesita un único origen para las piezas del lenguaje de ajustes.

## Historias de usuario

- HU-1. Como usuario, quiero que el diálogo «Nuevo archivo» se vea como los demás diálogos y hojas de la
  app.
- HU-2. Como usuario, quiero seguir creando archivos con la misma validación, nombre por defecto y acciones
  que hasta ahora.
- HU-3. Como desarrollador, quiero compartir las piezas del lenguaje de ajustes entre `:app` y
  `:editor-markup` sin copiarlas ni invertir la dependencia entre módulos.

## Definiciones

- **Piezas compartidas del lenguaje de ajustes**: forma agrupada (`groupedCardShape`/`groupedRowShape`),
  radios exteriores e interior, forma de insignia, `SettingsGroupedCard`, `SettingsSectionHeader`,
  `SettingsBadge`, `SettingsDialogShell` y `SettingsTextField`.
- **Diálogo «Nuevo archivo»**: `NewFileDialog` en `:editor-markup`.

## Requisitos funcionales

- RF-970. EL SISTEMA expone las piezas compartidas del lenguaje de ajustes en `:tema/components`, con una
  sola implementación consumida por `:app` y `:editor-markup`.
- RF-971. EL SISTEMA conserva el aspecto actual de `:app`: mover las piezas de paquete no cambia su
  configuración visual, textos ni comportamiento.
- RF-972. EL SISTEMA elimina la copia local de la forma agrupada de `:editor-markup` (RNF-270 de la
  enmienda 053b queda sustituido).
- RF-973. `SettingsDialogShell` pinta un diálogo con superficie redondeada de 28 dp sobre
  `surfaceContainerLow`, título `titleLarge` alineado a la izquierda, acción de cabecera opcional y
  contenido con un espacio de 16 dp bajo la cabecera.
- RF-974. `SettingsTextField` pinta un campo de una línea con forma de 16 dp, contenedor
  `surfaceContainerHigh`, borde primario al enfocar y transparente al no enfocar, con etiqueta,
  placeholder, error, texto de apoyo, icono final, opciones de teclado y acciones de teclado opcionales.
- RF-975. `TagNameField` delega en `SettingsTextField` en vez de repetir la configuración del campo.
- RF-976. `NewFileDialog` usa `SettingsDialogShell` como superficie.
- RF-977. `NewFileDialog` usa `SettingsTextField` para el nombre, conservando la etiqueta, la pista, el
  texto de ayuda, el borrado con la X, la validación de nombre vacío o con caracteres ilegales, el mensaje
  de error y el alta con Enter.
- RF-978. `NewFileDialog` muestra el tipo detectado en una `SettingsGroupedCard` con icono, nombre del
  lenguaje, texto de tipo detectado e insignia con la extensión; para texto plano sin punto muestra la
  pista de extensión en una tarjeta agrupada, como hasta ahora.
- RF-979. `NewFileDialog` conserva los textos visibles, los `testTag` `new_file_name_input` y
  `new_file_create_btn`, la acción Cancelar, la acción Crear deshabilitada con el nombre en blanco y los
  callbacks `onDismiss` y `onCreate`.
- RF-980. EL SISTEMA conserva la dirección de dependencias `:app` → `:editor-markup` → `:tema`; ningún
  módulo depende de `:app` ni se añade un módulo nuevo.

## Requisitos no funcionales

- RNF-445. Sin dependencias nuevas ni artefactos nuevos en el APK: las piezas usan Compose/Material3 que
  ambos módulos ya tienen.
- RNF-446. La forma agrupada se prueba con test JVM puro en `:tema`.
- RNF-447. Las invariantes de fuentes de `:app` que vigilan el uso del lenguaje de ajustes siguen en
  verde tras mover las piezas.
- RNF-448. `:tema:test`, `:editor-markup:test` y la compilación y pruebas dirigidas de `:app` en flavor
  `independent` quedan en verde; CI incluye `:tema:test` y corrige el nombre del módulo del editor.
- RNF-449. Sin cadenas nuevas: se reutilizan las existentes en los locales del editor y de la app.

## Casos límite

- Nombre vacío o solo espacios: «Crear» deshabilitado; Enter o pulsar Crear muestra el error.
- Nombre con caracteres ilegales (`/ \ : * ? " < > |`): error de nombre inválido y sin tarjeta de tipo.
- Nombre sin punto ni nombre especial (`dockerfile`, `gemfile`): se crea con `.txt`; si es texto plano se
  muestra la pista de extensión.
- Nombre con punto y lenguaje desconocido o texto plano: sin tarjeta de tipo detectado.
- Nombre de lenguaje reconocido: tarjeta agrupada con nombre, tipo detectado e insignia de extensión.
- Nombre existente o error al crear: el diálogo mantiene el comportamiento actual de los callbacks.

## Fuera de alcance

- Migrar el resto de diálogos del editor Markup (`JumpToLineDialog`, `ConfirmDeleteDialog`, etc.).
- Mover filas de ajustes (`SettingsActionRow`, `SettingsSelectionRow`, `SettingsSwitchRow`) si no las
  necesita el diálogo.
- Cambiar textos, traducciones o comportamiento de creación de archivos.
- Crear un módulo `:ui-comun`.

## Criterios de finalización

- Las piezas compartidas viven solo en `:tema/components` y las consumen `:app` y `:editor-markup`.
- `GroupedShapes.kt` del editor ya no existe; su test vive en `:tema`.
- `NewFileDialog` usa el shell, el campo, la tarjeta y la insignia compartidos conservando su
  comportamiento.
- Tests de `:tema`, invariantes dirigidas de `:app`, pruebas de `:editor-markup` y compilación
  `independent` en verde.
