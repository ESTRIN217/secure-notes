# Plan — Spec 110: Rediseño visual de widgets

## Alcance técnico

Solo se cambian las superficies Glance y, si hiciera falta para mantener su vista previa coherente, los previews XML. Se preservan datos, orden, mensajes, intents y tema. No se modifica Gradle ni se añaden dependencias.

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/widget/WidgetLayoutMetrics.kt` (nuevo) | Centralizar el espacio entre elementos y resolver en una función pura el espacio inferior de una tarjeta según índice y cantidad, sin dejar un hueco después de la última. | RF-1, RF-4 |
| `app/src/test/java/com/example/widget/WidgetLayoutMetricsTest.kt` (nuevo) | Verificar el espacio entre elementos, el último elemento y las listas con cero o una tarjeta antes de conectar el helper a Glance. | RF-1, RF-4 |
| `app/src/main/java/com/example/widget/NotesListWidget.kt` | Renderizar cada tarjeta con un separador explícito dentro del contenido de la fila de Glance, manteniendo títulos, resúmenes, fechas, forma y acción de apertura. No confiar únicamente en el `padding` que rodea la tarjeta, pues ya existe en la implementación y no se aprecia en la captura. | RF-1, RF-2, RF-7 |
| `app/src/main/java/com/example/widget/SingleNoteWidget.kt` | Mantener título y control de apertura diferenciados del viewport desplazable; reservar espacio para el control sin ocultar texto y conservar los estados informativos. | RF-3, RF-6, RF-7 |
| `app/src/main/java/com/example/widget/QuickNoteWidget.kt` | Aumentar el espacio visible entre superficies de la fila, llevar a 48 dp los objetivos radiales que hoy son de 44 dp cuando el layout lo permita, y conservar iconos, descripciones, colores y acciones. | RF-4, RF-5, RF-6 |
| `app/src/test/java/com/example/widget/QuickWidgetLayoutTest.kt` | Mantener verificados los puntos de corte actuales entre diseño compacto, radial y fila si el trabajo requiere ajustar esas decisiones. | RF-5 |
| `app/src/test/java/com/example/widget/WidgetParagraphsTest.kt` y `app/src/test/java/com/example/WidgetNotesTest.kt` | Confirmar que la adaptación visual no altera el contenido desplazable ni la selección/resumen de notas. | RF-2, RF-3, RF-7 |

## Funciones puras

- `widgetGapAfter(index, itemCount)` (nuevo): devuelve el espacio común en dp para cada elemento que tenga otro elemento detrás; devuelve cero para el último y para índices fuera de rango. No recibe `Context` ni depende de Glance.
- Los umbrales de `quickWidgetLayout(widthDp, heightDp)` se conservan. Ya son una decisión pura con pruebas propias; solo se cambian si la validación del diseño demuestra que una composición deja de caber, y cualquier ajuste irá precedido por actualizar sus pruebas.

## Algoritmo

```text
constante espacioEntreSuperficies = 8 dp

para cada (índice, nota) en notas:
    renderizar tarjeta completa y clicable
    espacio = widgetGapAfter(índice, totalNotas)
    si espacio > 0:
        renderizar Spacer de altura espacio

si el widget rápido usa fila:
    conservar la distribución de cinco acciones
    aplicar 4 dp de padding horizontal a cada tile
    // 4 dp por tile a cada lado produce 8 dp visibles entre superficies
si usa disposición radial:
    conservar las cuatro acciones y el botón +
    usar objetivo táctil de 48 dp cuando el espacio lo permita
si usa disposición compacta:
    conservar solo el botón +

para la nota individual:
    conservar el título fuera de la lista desplazable
    limitar el viewport del contenido antes de la región del botón
    mantener el botón accesible y la acción de apertura actual
```

La composición final se ajusta a las limitaciones reales de `LazyColumn`/`RemoteViews`: el separador debe permanecer visible en el launcher, no solo en la cadena de modificadores.

## Interfaz

No cambia la interfaz pública ni los intents de los widgets. Se añade solo el helper puro de espaciado, consumido internamente por `NotesListWidget` y por sus pruebas.

## Decisiones y alternativas

- **Separador explícito entre tarjetas**, en vez de confiar en padding externo. La lista ya usa `padding(bottom = 10.dp)` y aun así la captura muestra tarjetas contiguas; un separador declarado como contenido de la colección hace visible la separación en el layout resultante.
- **Un espacio compartido de 8 dp**, en vez de valores visuales distintos por widget. Hace verificable el requisito y evita que lista y acciones rápidas vuelvan a parecer una sola superficie.
- **No sustituir Glance ni añadir dependencias de testing.** Los widgets existentes ya usan Glance Material 3; añadir otra tecnología no es necesario para este cambio visual y contradiría el principio de stack mínimo.
- **No cambiar las decisiones compacto/radial/fila por anticipado.** Ya existen una función pura y pruebas; conservarlas evita regresiones mientras se corrige la separación y el tamaño táctil.

## Estrategia de pruebas y verificación

1. En la tarea de implementación, escribir primero `WidgetLayoutMetricsTest` y comprobar que falla antes de añadir el helper.
2. Ejecutar las pruebas unitarias dirigidas para espaciado, layout rápido, párrafos y notas; después `./gradlew :app:testIndependentDebugUnitTest`.
3. Compilar con `./gradlew :app:assembleIndependentDebug`; esta variante evita NDK y credenciales de Google y valida los recursos y Kotlin de la app.
4. Verificar el diseño en un launcher real en tamaño inicial, mínimo y redimensionado, en claro y oscuro, con estados vacíos/bloqueados y texto largo. Separar el resultado visual del resultado de compilación. Hay un dispositivo Android conectado; instalar o actualizar la app y cambiar su pantalla de inicio requerirá permiso explícito del usuario.
5. `./gradlew test` se considera una comprobación adicional, no sustituto del punto 4. La guía del repo registra que la suite completa aborta con SIGABRT en este host aarch64 en los tests Roborazzi; no se atribuirá ese fallo al cambio visual.

## Secuencia de implementación propuesta

- Añadir primero las pruebas puras del espacio y luego el helper.
- Corregir la separación de la lista y validarla en el host.
- Ajustar nota individual y acciones rápidas manteniendo los flujos existentes.
- Ejecutar comprobaciones dirigidas/build y verificación visual; actualizar `MEMORY.md` al completar la spec.
