# Spec 056 — Motor on-device LiteRT-LM en el flavor independent

Fecha: 2026-12-12
Estado: borrador
RF-546…RF-558 · RNF-288…RNF-295 · HU-1 · HU-2 · HU-3

## Contexto y objetivo

Hoy el flavor `independent` no tiene IA on-device: su `AiModelHost` es un no-op y
`HAS_ON_DEVICE_AI` vale `false`. El flavor `full` usa el binding de llama.cpp
vendorizado en `:lib`. Esa bandera además se usa para cosas que no son de IA (qué APK
descarga el updater, qué atribución pinta Acerca de), así que mezcla dos conceptos:
«este flavor tiene motor on-device» y «este APK es full o independent».

Objetivo: que `independent` tenga un motor on-device propio con LiteRT-LM, sin
depender de `:lib`, NDK ni CMake, y que las banderas de distribución dejen de
confundirse con las de IA.

## Usuarios

Personas que usan Secure Notes sin los servicios de Google y quieren usar un
modelo local en su dispositivo.

## Historias de usuario

- **HU-1.** Como usuario de `independent`, quiero chatear y generar texto con un
  modelo on-device sin instalar el flavor `full`.
- **HU-2.** Como usuario, quiero que Acerca de me diga qué motor on-device usa mi
  APK, sin atribuir llama.cpp cuando no lo llevo.
- **HU-3.** Como usuario de Ollama, quiero conservar las herramientas del agente
  aunque el motor on-device del flavor no las soporte.

## Definiciones

- **Runtime on-device**: motor que ejecuta el modelo local: `llama_cpp` en `full`,
  `litertlm` en `independent`.
- **Flavor de distribución**: `full` (con Google Drive y llama.cpp) o
  `independent` (sin Google Drive y con LiteRT-LM). Es independiente de si hay IA.
- **Conversación LiteRT**: objeto de la API de LiteRT-LM que acumula el contexto de
  una petición y se cierra al terminar.

## Requisitos funcionales

- **RF-546**: EL SISTEMA incorpora LiteRT-LM solo al flavor `independent`, con una
  dependencia de Maven y sin NDK ni CMake.
- **RF-547**: `HAS_ON_DEVICE_AI` vale cierto en los dos flavors; deja de usarse como
  marcador de distribución.
- **RF-548**: CUANDO el updater elige el APK de una release, EL SISTEMA lo hace por
  el flavor de distribución (`full`/`independent`), nunca por la bandera de IA.
- **RF-549**: Acerca de muestra la atribución del runtime en uso: llama.cpp con su
  versión en `full` y LiteRT-LM con la suya en `independent`; nunca atribuye un
  motor que el APK no lleva.
- **RF-550**: En `independent`, el selector de backend ofrece la opción on-device y
  la usa si el usuario la elige, igual que en `full`.
- **RF-551**: CUANDO se carga un modelo, EL SISTEMA inicializa el motor LiteRT en
  segundo plano, deja el estado `READY` si funciona y `ERROR` con mensaje si no;
  la app no se cae por un archivo inválido.
- **RF-552**: CUANDO llega una petición, EL SISTEMA crea una conversación con la
  instrucción de sistema y la historia de mensajes, envía el último mensaje de
  usuario y cierra la conversación al terminar.
- **RF-553**: La generación en streaming entrega los tokens según llegan; SI el
  usuario cancela, ENTONCES se cancela la generación, se cierra la conversación y
  no se publica una respuesta parcial como completa.
- **RF-554**: CUANDO se descarga el modelo (`unload`), EL SISTEMA cierra el motor y
  vuelve a `NOT_LOADED`; una carga posterior empieza de cero.
- **RF-555**: SI el runtime no ofrece gramática, métricas de KV ni posición de
  entrada, ENTONCES esas operaciones no hacen nada o devuelven «sin dato», y la
  interfaz muestra la ausencia (no un cero ni un valor inventado).
- **RF-556**: MIENTRAS el backend on-device use LiteRT, EL SISTEMA no anuncia
  herramientas al modelo; con Ollama las herramientas siguen como hasta hoy.
- **RF-557**: SI el archivo no se puede cargar como modelo LiteRT, ENTONCES la fila
  queda en error con un mensaje legible y el resto de la app sigue funcionando.
- **RF-558**: El catálogo de modelos se separa por flavor: `full` conserva los GGUF
  y `independent` no ofrece ningún modelo GGUF. Las listas y previews toleran un
  catálogo vacío.

## Requisitos no funcionales

- **RNF-288**: Cero dependencias nuevas salvo LiteRT-LM, justificada en esta spec y
  con su licencia Apache-2.0 en `oss-licenses.json`.
- **RNF-289**: El APK solo empaqueta la librería nativa de arm64-v8a; la de x86_64
  del AAR se excluye.
- **RNF-290**: El motor LiteRT se crea solo dentro de `AiModelHost`; ningún
  ViewModel ni Composable lo instancia.
- **RNF-291**: Las decisiones puras (elección de runtime, mapeo de mensajes) se
  prueban sin Robolectric; el motor real se verifica en dispositivo.
- **RNF-292**: Ninguna tarea de `independent` exige NDK, CMake ni el checkout de
  llama.cpp.
- **RNF-293**: Los errores de carga e inferencia se registran sin el texto del
  usuario ni el contenido de la nota.
- **RNF-294**: La app degrada sin métricas, gramática ni KV-cache sin crash, sin
  diálogo de error inesperado y con el estado del modelo visible.
- **RNF-295**: Probar el release con R8 en dispositivo: si el binding JNI necesita
  reglas `keep`, van en `proguard-rules.pro` justificadas.

## Casos límite

- Archivo `.litertlm` corrupto o de otra familia: carga en `ERROR`, no crash.
- RAM insuficiente o modelo demasiado grande: error legible, sin matar el proceso si
  se puede evitar.
- Cancelar a mitad del streaming: no se guarda como respuesta completa.
- Cambiar de modelo: se descarga el anterior antes de cargar el siguiente.
- Ollama desconectado y backend on-device: el chat sigue con LiteRT.
- Catálogo vacío: la UI muestra «no hay modelos» y no evalúa `first()`.

## Fuera de alcance

- Herramientas nativas de LiteRT-LM (registradas en `ConversationConfig`).
- Métricas exactas de contexto, KV-cache y caché de prompt para LiteRT.
- El catálogo LiteRT, la descarga y la importación de `.litertlm` (spec 057).
- Modelos restringidos de Hugging Face (Gemma).
- Cambiar el motor de `full` o `:lib`.

## Criterios de finalización

- `assembleIndependentDebug` compila sin NDK/CMake y con LiteRT-LM.
- En independent, el backend on-device carga un `.litertlm` y responde en chat y
  streaming; sin herramientas anunciadas.
- El updater sigue eligiendo el APK correcto para cada flavor.
- Acerca de atribuye el runtime correcto.
- Las piezas puras están en verde con `:app:testIndependentDebugUnitTest`.

## Dudas abiertas

Ninguna.
