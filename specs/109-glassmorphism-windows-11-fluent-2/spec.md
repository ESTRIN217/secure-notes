# Spec 109 — Glassmorphism Windows 11 Fluent 2
Estado: implementada
## Contexto y objetivo
El tema `windows_11_fluent` existe desde la spec 107, pero actualmente solo sustituye paletas y superficies opacas. El usuario quiere que represente el acabado acrílico/vitral de Windows 11 Fluent 2, incluido un fondo Mica y efectos de cristal con desenfoque real de lo que queda detrás.

El alcance es la Fase 1: Main, Ajustes y la barra superior del editor. Los visores, chat, dibujo, bloqueo, búsqueda completa y el editor Markup quedan fuera de esta entrega.
## Usuarios
- Quien usa el tema claro Windows 11 Fluent 2 y espera superficies acrílicas.
- Quien usa cualquier otro tema y no debe notar cambios visuales ni nuevos costes.
- Quien mantiene la app y necesita reglas probables sin añadir estado Android a los componentes compartidos.
## Historias de usuario
- HU-1. Como usuario de `windows_11_fluent`, quiero fondos Mica y superficies con cristal para reconocer el lenguaje Fluent 2.
- HU-2. Como usuario con tema fijo claro, quiero que las barras y tarjetas difuminen el contenido que pasa detrás sin perder legibilidad.
- HU-3. Como usuario de otro tema, quiero que la interfaz conserve su aspecto plano actual.
- HU-4. Como mantenedor, quiero que los tokens y decisiones de contraste sean puros y probables con JUnit.
## Definiciones
- **Glassmorphism Fluent 2:** fondo Mica con halos suaves, superficies translúcidas, borde de luz, tinte neutro y desenfoque del contenido detrás de la superficie.
- **Fuente de Haze:** elemento de contenido marcado para que Haze pueda capturar y difuminar el fondo.
- **Nivel de cristal:** `thin`, `regular` o `thick`; diferencia radio de transparencia pero no modifica el `ColorScheme`.
- **Superficie opt-in:** un componente solo usa cristal cuando el tema activo expone `glass != null`.
## Requisitos funcionales
- RF-1: CUANDO el tema activo sea `windows_11_fluent`, EL SISTEMA pintará el fondo raíz de Main, Ajustes y el editor con Mica `#F3F3F3` y halos azul, teal y morado de baja intensidad.
- RF-2: CUANDO el tema activo sea `windows_11_fluent`, EL SISTEMA aplicará backdrop blur real a las barras superiores, buscador, rail de navegación, FAB, tarjetas agrupadas de Ajustes y diálogos de Ajustes incluidos en el alcance.
- RF-3: CUANDO el tema activo no tenga configuración de cristal, EL SISTEMA conservará superficies opacas y sin modificaciones visuales respecto al comportamiento anterior.
- RF-4: EL SISTEMA mantendrá un `GlassTokens` puro en `:tema` con fondo, tintes, bordes, brillo, niveles y radios, sin importar `android` ni `androidx.compose.runtime`.
- RF-5: EL SISTEMA añadirá componentes compartidos reutilizables en `:tema/components` para fondo, fuente de desenfoque y superficie acrílica.
- RF-6: EL SISTEMA marcará como fuente de Haze el contenido desplazable de Main y Ajustes y como superficie la barra superior del editor.
- RF-7: EL SISTEMA aplicará al texto y controles de superficies acrílicas los pares existentes de contraste; no cambiará los roles del `ColorScheme` ni relajar los umbrales.
- RF-8: EL SISTEMA respetará Haze adaptive/quality balanceado y evitará efectos costosos en animaciones de desplazamiento continuas.
- RF-9: LOS diálogos de Ajustes usarán la entrada de fuentes disponible para leer el fondo de su ventana sin perder el recorte, borde y forma de Fluent 2.
- RF-10: CUANDO se guarde/restaure el tema `windows_11_fluent`, EL SISTEMA seguirá resolviendo al mismo tema y activará su configuración de cristal de forma derivada, sin persistir tokens adicionales.
## Requisitos no funcionales
- RNF-1: Haze será una dependencia nueva real y justificada; se declarará como `haze` y `haze-blur` 2.3.0 en el catálogo de versiones.
- RNF-2: Haze aparecerá en `oss-licenses.json` con licencia Apache-2.0 y su procedencia.
- RNF-3: Los datos y cálculos de cristal serán probables con JUnit puro sin Robolectric ni `Context`.
- RNF-4: Las funciones nuevas de UI tendrán como máximo 20 líneas cuando sea razonable y guard clauses antes de anidamiento.
- RNF-5: Ningún texto visible nuevo usará literales fuera de `strings.xml`; no se requieren cadenas nuevas para el efecto visual.
- RNF-6: `./gradlew :tema:testDebugUnitTest`, las pruebas puras dirigidas de `:app` y `assembleIndependentDebug` deberán terminar en verde.
## Casos límite
- El tema dinámico con sistema oscuro/no oscuro no debe recibir configuración de cristal.
- Un tema fijo distinto de Windows no debe alterar sus colores ni solicitar una fuente Haze innecesaria.
- Un texto sobre tint translúcido compuesto sobre Mica debe conservar 4.5:1 y los acentos 3:1.
- Una vista sin estado Haze no debe llamar a APIs de Haze ni romper el tema plano.
- Una fuente Haze en una lista debe continuar siendo válida al aplicar filtros, reciclado y scroll.
- El visor completo de diálogo puede usar `HazeInput.Sources`; no se asumirá que el backdrop nativo cruza ventanas.
## Fuera de alcance
- Cristal en chat, dibujo, bloqueo, visores, búsqueda completa y `:editor-markup`.
- Variantes oscura o dinámica de Fluent 2.
- Cambios en los 48 roles de `ColorScheme` o en `SyntaxTheme`.
- Relajar umbrales AA.
- Persistir explícitamente los tokens de vidrio en preferencias o respaldo.
## Criterios de finalización
- `windows_11_fluent` lleva `glass != null` y todos los demás temas siguen con `glass == null`.
- Las superficies incluidas difuminan el fondo real con Haze y conservan el aspecto en tema plano si cambia el tema.
- El fondo Mica y los halos están presentes solo en las raíces incluidas del tema Fluent 2.
- Las pruebas puras de tokens, catálogo y contrastes pasan.
- Dependencia y licencia documentadas.
- `MEMORY.md` actualizado al cerrar la entrega.
