# Tareas 068 — La cita y el resumen del desplegable sin énfasis impuesto

- [x] **T1. El resumen del editor y de la lectura sin negrita.** RF-749
  - Hecho cuando: ninguno de los dos `textStyle` del resumen lleva `FontWeight.Medium`.

- [x] **T2. La cita activa e inactiva sin cursiva.** RF-750
  - Hecho cuando: las ramas `QUOTE` de los dos bloques de texto no llevan `FontStyle.Italic` y conservan el color.

- [x] **T3. Las exportaciones con formato.** RF-751, RF-752
  - Hecho cuando: `<summary>` neutraliza la negrita del navegador, el PDF no pinta negrita en el resumen ni cursiva en la cita, y los spans explícitos no cambian.

- [x] **T4. Invariantes y documentación.** RNF-395, RNF-396, RNF-397
  - Hecho cuando: `CollapsibleExportTest` y `SheetsSettingsLanguageInvariantsTest` quedan en verde, la compilación independent también y `MEMORY.md` está actualizado.
