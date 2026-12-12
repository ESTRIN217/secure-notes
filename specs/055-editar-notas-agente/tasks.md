# Tareas 055 — Herramienta del agente para editar notas

- [x] **T1. Contenido resultante puro y sus pruebas.**
  RF-541, RF-542, RNF-282
  - Hecho cuando: `NoteEditPlanTest` prueba reemplazo, añadir conservando bloques,
    añadir sobre legacy y añadir vacío; nace en rojo y pasa con `NoteEditPlan.kt`.

- [x] **T2. ToolSpec de `edit_note` y registro.**
  RF-535, RNF-286
  - Hecho cuando: la herramienta está registrada en `AiViewModel`, los invariantes
    cuentan seis y `ToolRegistryTest`/`AgentInvariantsTest` están en verde.

- [x] **T3. Resolución de nota compartida y manejador de edición.**
  RF-536…RF-540, RF-544, RF-545, RNF-284, RNF-285
  - Hecho cuando: `get_note` conserva su comportamiento, editar por id y por título
    funciona, se preservan los metadatos, una nota cifrada se re-cifra con el mismo
    salt/iv y una nota en papelera no se edita.

- [x] **T4. Confirmación, intención y diálogo.**
  RF-535, RF-543, RNF-283, RNF-287
  - Hecho cuando: `edit_note` pide confirmación, el resumen enseña la nota, la
    intención de edición anuncia búsqueda/lectura/edición, el diálogo tiene título
    propio y existe en los 9 locales.

- [x] **T5. Verificación final y memoria.**
  RNF-281, RNF-286, RNF-287
  - Hecho cuando: `:app:testIndependentDebugUnitTest` del paquete `data.ai` y
    `:app:compileIndependentDebugKotlin` están en verde, sin dependencias nuevas, y
    `MEMORY.md` registra la herramienta y la regla de confirmación.
