# Tareas 054 — Insignias de capacidad en la lista de modelos IA

Orden de dependencia. Cada tarea termina en verde antes de pasar a la siguiente.

- [x] **T1. Modelo puro de capacidades y sus pruebas.**
  RF-522…RF-525, RF-533, RNF-273, RNF-277, RNF-279
  - Hecho cuando: `ModelCapabilityTest` prueba el mapeo de Ollama (conocidas,
    desconocidas, vacías), el orden fijo, normal vs atenuada y que imagen nunca es
    normal; el test nace en rojo y pasa con `ModelCapability.kt`.

- [x] **T2. Capacidades del catálogo on-device.**
  RF-528, RF-529, RNF-280
  - Hecho cuando: cada modelo de RF-528 declara lo que la spec dice y un test
    compara el mapa completo del catálogo; un modelo nuevo sin revisar rompe el test.

- [x] **T3. Leer capacidades de Ollama.**
  RF-526, RF-527, RF-534, RNF-272
  - Hecho cuando: `testConnection` sigue haciendo una sola petición por modelo y
    `OllamaConnectionInfo` expone contexto y capacidades; sin conexión, mapa vacío.

- [x] **T4. Transportar capacidades hasta las superficies.**
  RF-521, RF-534
  - Hecho cuando: `ConnectionState.Connected` y `ModelSelectorState` llevan el mapa y
    el selector y el gestor lo reciben desde la pantalla del chat.

- [x] **T5. Composable compartido de insignias y textos.**
  RF-531, RF-532, RNF-274, RNF-275
  - Hecho cuando: `CapabilityBadges` pinta normal/atenuada con accesibilidad, la
    leyenda solo aparece con alguna atenuada, y las cadenas existen en los 9 locales.

- [x] **T6. Insignias en Ajustes → IA.**
  RF-521, RF-528
  - Hecho cuando: cada fila on-device de la lista de Ajustes muestra sus insignias y
    la fila sigue leyéndose sin desbordarse.

- [x] **T7. Insignias en el selector del chat.**
  RF-521, RF-526, RNF-275
  - Hecho cuando: las filas on-device y de Ollama del selector muestran las insignias
    en una línea compacta sin tapar favorito ni acciones.

- [x] **T8. Insignias y leyenda en el gestor de modelos.**
  RF-521, RF-526, RF-531, RNF-278
  - Hecho cuando: las filas del gestor muestran lo mismo que el selector para el mismo
    modelo y la leyenda aparece solo si hay alguna atenuada en lo renderizado.

- [x] **T9. Verificación final y memoria.**
  RNF-272, RNF-276, RNF-279
  - Hecho cuando: `:app:testIndependentDebugUnitTest` (clase nueva) y
    `:app:compileIndependentDebugKotlin` están en verde, no hay dependencias nuevas y
    `MEMORY.md` registra la decisión del criterio de plantilla.
