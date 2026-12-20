# Plan — Spec 075

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/ui/ScreenTransition.kt` (nuevo, puro) | Decidir si el cambio de pantalla es el par lista ↔ editor y en qué dirección se desliza. |
| `app/src/test/java/com/example/ui/ScreenTransitionTest.kt` (nuevo) | Pruebas JVM de la decisión. |
| `app/src/main/java/com/example/MainActivity.kt` | `transitionSpec` de `AnimatedContent`: spec propio para el par, genérico para el resto. |

## Funciones puras

```kotlin
fun isMainEditorPair(from: Screen, to: Screen): Boolean
fun slideDirection(isBackNavigation: Boolean): Int   // -1 atrás, 1 adelante
```

`Screen` es una clase sellada normal (sus métodos `@Composable` no se ejecutan al instanciarla),
así que la decisión se prueba sin Android.

## Algoritmo de la transición

En `AnimatedContent.transitionSpec`:

1. `direction = slideDirection(isBackNavigation)`.
2. Si `isMainEditorPair(initialState, targetState)`:
   - entra: `slideInHorizontally(tween(350, FastOutSlowInEasing)) { direction * it }` + `fadeIn(tween(350))`.
   - sale: `slideOutHorizontally(tween(350, FastOutSlowInEasing)) { -direction * it / 3 }` + `fadeOut(tween(200))`.
   - La pantalla que sale se desplaza un tercio, no el ancho entero: es el efecto shared axis,
     las dos capas no se separan del todo.
3. Si no, el spec genérico actual (deslizamiento a ancho completo + fundido), sin cambios.

## Decisiones

1. **Solo el par recibe spec propio** en vez de retocar la genérica: el resto de la navegación
   ya está verificada y no se toca. Alternativa descartada: animar todas las pantallas más fuerte.
2. **La decisión es pura** (`isMainEditorPair`) para probarla en JVM; `AnimatedContent` recibe
   `initialState`/`targetState`, así que no hace falta estado extra en la Activity.
3. **Salida a un tercio del ancho** en lugar de espejo completo: da profundidad sin que la
   pantalla pesada del editor tenga que recorrer toda la pantalla mientras compone.

## Estrategia de tests

- `ScreenTransitionTest` (JVM): lista → editor y editor → lista son el par; editor → editor no;
  lista → búsqueda no; dirección adelante/atrás.
- `:app:compileIndependentDebugKotlin` y prueba dirigida.
- Comprobación visual en dispositivo (pendiente).
