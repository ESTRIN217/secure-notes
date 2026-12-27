# Spec 104 — Ocultar píldora flotante en la papelera

Estado: implementada

## Contexto y objetivo

La píldora flotante de vistas de Main (spec 081) permite alternar entre Notas y Archivos, pero en la
sección Papelera no aplica: la vista Archivos no vive ahí y la píldora tapa contenido de la lista de
elementos eliminados. Se oculta cuando la sección activa es Papelera.

## Usuarios

- Usuario de Secure Notes que entra en la sección Papelera desde la navegación lateral.

## Historias de usuario

- HU-1. Como usuario, quiero que la píldora de vistas no aparezca en la papelera para no tapar la lista ni
  ofrecer un cambio de vista que no corresponde.

## Definiciones

- **Píldora flotante**: barra inferior centrada con los accesos Notas y Archivos (spec 081).
- **Sección Papelera**: `NavigationSection.TRASH`.

## Requisitos funcionales

- RF-104.1: MIENTRAS la sección activa es Papelera, EL SISTEMA oculta la píldora flotante de vistas.
- RF-104.2: CUANDO la sección activa no es Papelera y no hay selección múltiple, EL SISTEMA mantiene la
  píldora flotante con su comportamiento actual.
- RF-104.3: MIENTRAS hay selección múltiple activa, EL SISTEMA sigue ocultando la píldora (RF-939).

## Requisitos no funcionales

- RNF-104.1: La visibilidad de la píldora es una función pura con test de unidad, sin `Context`.
- RNF-104.2: Sin dependencias nuevas ni cambios en textos visibles.

## Casos límite

- Entrar en la papelera con la vista Archivos activa: la navegación ya vuelve a Notas (RF-938) y la píldora
  queda oculta.
- Volver desde la papelera a otra sección: la píldora reaparece si no hay selección múltiple.

## Fuera de alcance

- Cambiar el FAB contextual de la papelera.
- Quitar la vista Archivos u otras secciones.

## Criterios de finalización

- La píldora no se pinta en la sección Papelera.
- Tests puros de visibilidad en verde y compilación independent en verde.
- `MEMORY.md` actualizado.
