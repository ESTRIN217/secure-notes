# Spec 075 — Transición entre la lista y el editor

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

Toda la navegación comparte una única transición de deslizamiento horizontal con fundido. El
paso entre la lista de notas y el editor es el más frecuente y el que más se nota: merece una
transición propia, más marcada, sin tocar el resto de pantallas.

## Usuarios

- Quien abre y cierra notas continuamente desde la lista.

## Historias de usuario

- HU-1. Como autor, quiero que abrir y cerrar una nota se sienta como un cambio de nivel, para
  entender de un vistazo si entré o salí del editor.

## Requisitos funcionales

- RF-822. CUANDO se abre una nota desde la lista, EL SISTEMA anima el paso con un deslizamiento
  horizontal compartido (el editor entra desde la derecha) y fundido, más marcado que la
  transición genérica.
- RF-823. CUANDO se vuelve del editor al listado, EL SISTEMA invierte el movimiento (el editor
  sale hacia la derecha).
- RF-824. MIENTRAS se cambia entre cualquier otro par de pantallas, EL SISTEMA conserva la
  transición genérica existente.
- RF-825. SI se pasa de una nota a otra nota (enlace entre notas) o de otra pantalla al editor,
  ENTONCES EL SISTEMA no aplica la transición propia del par.

## Requisitos no funcionales

- RNF-416. La decisión de qué par de pantallas usa la transición propia es una función pura con
  prueba en JVM (sin Android).
- RNF-417. Sin dependencias nuevas.

## Casos límite

- Con las animaciones del sistema desactivadas no se ve ninguna transición: es una decisión del
  dispositivo, no de la app.
- El editor es una pantalla pesada: si el deslizamiento da tirones, se podrá cambiar a un
  fade-through sin tocar la decisión del par.

## Fuera de alcance

- Rediseñar el resto de transiciones de la app.
- Shared element entre la tarjeta de la nota y el editor.

## Criterios de finalización

- `ScreenTransitionTest` en verde.
- `:app:compileIndependentDebugKotlin` en verde.
- Comprobación visual en dispositivo abriendo y cerrando una nota.

## Dudas abiertas

Ninguna: tipo de transición y alcance decididos con el usuario.
