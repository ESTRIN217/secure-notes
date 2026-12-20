# Tareas — Spec 077

- [x] **T1. Tri-estado del toolbar.** RF-833, RF-834, RNF-421
  - Hecho cuando: `computeToolbarStyle` devuelve `active`/`mixed` sobre todo el rango y `FormattingToggleTest` cubre ACTIVE, MIXED e INACTIVE.

- [x] **T2. Conservar la selección tras aplicar.** RF-836
  - Hecho cuando: `commitSegmentsWithSelection` publica el rango y una segunda pulsación conmuta el mismo rango.

- [x] **T3. Normalización y formatos ajenos.** RF-835, RF-838
  - Hecho cuando: los tramos equivalentes contiguos se fusionan y quitar negrita conserva cursiva y el resto de campos.

- [x] **T4. Historial único.** RF-837
  - Hecho cuando: una recarga externa del campo limpia su historial de deshacer.

- [x] **T5. Verificación y memoria.** RNF-422, RNF-423
  - Hecho cuando: las pruebas puras y `:app:compileIndependentDebugKotlin` en verde, comprobado en dispositivo y `MEMORY.md` actualizado.
