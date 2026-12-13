# Spec 060 — Una sola tipografía para el Markdown de Ajustes

Estado: implementada y verificada en dispositivo (2026-12-13)

## Contexto y objetivo

Las superficies de Markdown de Ajustes (texto legal, changelog de la pantalla de actualización y
notas de release) comparten motor, pero no estilo de texto: pasaban `bodyMedium` y, al aplicarlo,
el motor **sobrescribía la familia** con la tipografía por defecto de Android. El resultado es
que el mismo Markdown podía verse con familia, tamaño o aire distintos según la pantalla, y
distinto también de la interfaz Compose que lo rodea.

El objetivo es que esas tres superficies se vean igual entre sí y como el resto de la app: mismo
estilo de cuerpo del tema y misma familia explícita, sin depender del tema XML ni de la fuente del
dispositivo. El chat con IA queda fuera a propósito: su apariencia está congelada por la spec 018
y no se toca. La vista previa del editor de código conserva su tema propio.

## Usuarios

- Quien lee el texto legal, la hoja de novedades o el detalle de actualización y espera la misma
  letra que en el resto de la app.
- Quien usa una fuente del sistema distinta: las superficies de Ajustes no deben cambiar de
  aspecto según el dispositivo.
- El mantenedor que añade otra superficie de Markdown y no debe decidir de nuevo el estilo.

## Historias de usuario

- HU-1. Como usuario, quiero que el Markdown de Ajustes se vea igual en legal, changelog y actualización, para no notar saltos de letra entre pantallas.
- HU-2. Como usuario, quiero que la tipografía no dependa de la fuente que tenga configurada mi dispositivo, para ver siempre el mismo diseño de la app.
- HU-3. Como mantenedor, quiero un solo estilo y una sola familia compartidos, para no repetir decisiones en cada superficie.

## Definiciones

- **Superficie de Markdown de Ajustes**: texto legal, changelog de actualización y notas de
  release. El chat no entra: conserva la apariencia de la spec 018. La vista previa del editor
  de código es de otro módulo y conserva su tema.
- **Estilo de cuerpo compartido**: `bodyMedium` de la tipografía del tema.
- **Familia compartida**: la familia tipográfica explícita (`sans-serif`) que las superficies de
  Ajustes piden al motor, para no depender del tema ni del dispositivo.
- **Familia heredada**: la tipografía que la vista de texto recibe del tema. La usa el chat y la
  vista previa del editor cuando no se pide una familia.

## Requisitos funcionales

- RF-611. EL SISTEMA usa el mismo estilo de cuerpo en las tres superficies de Markdown de Ajustes.
- RF-612. MIENTRAS el motor aplica un estilo a una vista, EL SISTEMA usa la familia tipográfica compartida cuando quien llama la pide, y conserva la familia de la vista cuando no la pide.
- RF-613. EL SISTEMA aplica al texto el tamaño, el interlineado, el tracking y el grosor del estilo de cuerpo compartido en las tres superficies de Ajustes.
- RF-614. EL SISTEMA conserva en el chat su apariencia actual: color por rol, familia heredada, política de toque y comportamiento de enlaces.
- RF-615. EL SISTEMA conserva en la vista previa del editor de código su tema de sintaxis y su estilo propio.
- RF-616. EL SISTEMA no cambia el contenido, los enlaces ni el comportamiento del Markdown; el cambio es solo tipográfico.

## Requisitos no funcionales

- RNF-326. Sin dependencias nuevas.
- RNF-327. Una prueba de invariantes de fuentes falla si una superficie de Markdown de Ajustes deja de pasar el estilo y la familia compartidos, si la familia se define fuera de su único sitio, o si el motor deja de conservar la familia de la vista cuando no se le pide una.
- RNF-328. La compilación del flavor independent y la del flavor full quedan en verde; la suite completa con capturas sigue siendo de CI x86_64.
- RNF-329. Sin cadenas nuevas: los 9 locales no cambian.
- RNF-330. El texto sigue escalando con el ajuste de fuente del dispositivo.

## Casos límite

- Chat con IA: sin cambios de apariencia; conserva su familia heredada.
- Código en línea: conserva el estilo monoespaciado del motor.
- Encabezados y tablas: Markwon aplica su escala y sus colores sobre el tamaño base.
- Tema claro y oscuro: el color sigue viniendo de la superficie, no del estilo.
- Fuente del sistema al 200 %: el texto crece sin recortarse.
- Enlace tocado: solo abre URLs web, como hoy.
- Vista previa del editor: sin cambios.

## Fuera de alcance

- Cambiar la apariencia del chat: su congelado es de la spec 018.
- Cambiar el motor de Markdown o sus plugins.
- Cambiar la vista previa del editor de código.
- Rediseñar las burbujas del chat.
- Migrar los campos de texto legacy a la API nueva de Compose.

## Criterios de finalización

- Las tres superficies de Ajustes usan el mismo estilo de cuerpo y la misma familia explícita.
- El chat y la vista previa del editor conservan su apariencia.
- Las invariantes y las compilaciones independent y full están en verde.
- El usuario verifica visualmente en dispositivo legal, changelog y actualización.
- `MEMORY.md` queda actualizado.

## Dudas abiertas

- Ninguna. Se decide `bodyMedium` como estilo compartido y `sans-serif` como familia compartida
  de las tres superficies de Ajustes; el chat queda fuera por el congelado de la spec 018 y la
  vista previa del editor no pide familia y conserva la suya.
