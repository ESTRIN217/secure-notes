# Tareas — Spec 110: Rediseño visual de widgets

- [x] **T1. Definir y probar la métrica pura de separación.** RF-1, RF-4.
  - Escribir primero pruebas para 8 dp entre elementos, cero después del último, lista vacía o un elemento y entradas fuera de rango.
  - Añadir `WidgetLayoutMetrics.kt` para resolver el espacio en dp sin `Context` ni Glance.
  - Hecho cuando: las pruebas se observaron fallar antes del helper y pasan después; no queda espacio final tras la última tarjeta.

- [x] **T2. Separar las tarjetas del widget de lista.** RF-1, RF-2, RF-7.
  - Usar el helper en la composición de la colección para que el espacio sea contenido explícito entre tarjetas, no padding que el host pueda absorber.
  - Mantener forma, título, resumen, fecha, estados informativos y acción de apertura.
  - Hecho cuando: build y pruebas dirigidas pasan, y en el launcher se observa el fondo entre tarjetas de al menos 8 dp en los tamaños inicial, mínimo y redimensionado.

- [x] **T3. Mejorar la lectura del widget de nota individual.** RF-3, RF-6, RF-7.
  - Delimitar el área desplazable respecto del título y reservar la región del control de apertura.
  - Mantener íntegros los estados con nota, vacío y bloqueado, y el destino actual del botón.
  - Hecho cuando: el cuerpo se desplaza sin quedar bajo el botón y los estados no se solapan en tamaños inicial y mínimo.

- [x] **T4. Separar y dimensionar las acciones rápidas.** RF-4, RF-5, RF-6.
  - Aplicar el hueco visible de 8 dp entre tiles de fila y objetivos de 48 dp en la composición radial donde el tamaño lo permita.
  - Conservar las decisiones compacto/radial/fila, acciones, etiquetas accesibles y colores de tema.
  - Hecho cuando: las pruebas de `QuickWidgetLayout` pasan, cada acción sigue abriendo el destino actual y no hay superficies adyacentes pegadas en tamaños compacto, radial y fila.

- [x] **T5. Validar los tres widgets y cerrar la spec.** RF-1 a RF-7, RNF-1 a RNF-3.
  - Ejecutar `./gradlew :app:testIndependentDebugUnitTest` y `./gradlew :app:assembleIndependentDebug`; intentar `./gradlew test` y registrar cualquier limitación conocida del host.
  - Instalar/actualizar el build debug en el dispositivo autorizado y revisar los tres widgets en launcher, tamaños mínimo/inicial/redimensionado, temas claro/oscuro y estados vacío/bloqueado; tomar capturas sin exponer contenido personal.
  - Hecho cuando: compilación y pruebas dirigidas pasan, las observaciones visuales cumplen los criterios, se documenta qué pruebas no pudieron completarse y `spec.md` queda implementada con MEMORY actualizado.
