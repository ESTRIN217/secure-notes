# Tareas 084 — Top bar del editor Markup con Material 3 Expressive

- [x] **T1. Mover `SettingsSearchBar` a `:tema/components`.** RF-981, RNF-450
  - Hecho cuando: el componente vive en `:tema`, sin recursos propios; `:app` lo importa desde allí y
    actualiza sus 7 llamadas; `:tema:test` queda en verde.

- [x] **T2. Crear `MarkupEditorTopBar` con reparto compacto/expandido.** RF-982…RF-989
  - Hecho cuando: la barra usa roles y tipografía de `MaterialTheme`, título `titleMediumEmphasized`,
    búsqueda compartida, modo `FilledTonalButton`, Guardar con estado semántico, insets únicos y todos
    los `testTag`; `MarkupEditorApp` la usa y conserva el menú de desbordamiento.

- [x] **T3. Tests puros e invariantes.** RNF-451
  - Hecho cuando: `MarkupTopBarInvariantsTest` cubre el umbral 600 dp, ausencia de tokens de sintaxis y
    `sp` fijos en la barra, conservación de `testTag` y ausencia del `TopAppBar` inline en la app.

- [x] **T4. Compilación y pruebas dirigidas.** RNF-452
  - Hecho cuando: `:tema:test`, `:editor-markup:test`, invariantes de `:app` y compilación
    `:app:compileIndependentDebugKotlin` (y `full` si el host tiene el motor) quedan en verde.

- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 084 se marca implementada, `AGENTS.md` refleja `SettingsSearchBar` en
    `:tema/components` si procede y `MEMORY.md` recoge la entrada.

- [x] **T6. Verificación en dispositivo.**
  - Hecho cuando: se comprueba en ambos anfitriones, claro/oscuro, compacto/expandido y rotación.
