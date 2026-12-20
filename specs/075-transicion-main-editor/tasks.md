# Tareas — Spec 075

- [x] **T1. Decisión pura del par.** RF-822, RF-823, RF-824, RF-825, RNF-416
  - Hecho cuando: `ScreenTransition.kt` decide el par y la dirección, y `ScreenTransitionTest` está en verde.

- [x] **T2. Transición propia en la navegación.** RF-822, RF-823, RF-824
  - Hecho cuando: `MainActivity` aplica el shared axis X más marcado solo al par lista ↔ editor y el resto conserva el actual; `:app:compileIndependentDebugKotlin` en verde.

- [x] **T3. Verificación y memoria.** RNF-417
  - Hecho cuando: comprobación visual en dispositivo y `MEMORY.md` actualizado.
