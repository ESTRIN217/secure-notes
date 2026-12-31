# Secure Notes

Bloc de notas Android con **cifrado real en el dispositivo**, **editor por bloques estilo Notion** e **IA 100 % local opcional**. El cifrado es por nota y viene activo por defecto, y tus prompts jamás tocan la nube.

[![Latest release](https://img.shields.io/github/v/release/ESTRIN217/secure-notes?style=for-the-badge&labelColor=0d1117)](https://github.com/ESTRIN217/secure-notes/releases)
![License](https://img.shields.io/badge/license-MIT-blue.svg)
![minSdk](https://img.shields.io/badge/minSdk-28-blue.svg)
![targetSdk](https://img.shields.io/badge/targetSdk-37-blue.svg)
![Kotlin](https://img.shields.io/badge/kotlin-2.4.21-7F52FF.svg)
[![Testing status](https://github.com/ESTRIN217/secure-notes/actions/workflows/test.yml/badge.svg)](https://github.com/ESTRIN217/secure-notes/actions/workflows/test.yml)

<img src="public/assets/banner.png" width="720" alt="Secure Notes: Bloc de notas para Android con cifrado real"/>

## Por qué existe

Notion es cómodo pero tus notas viven en sus servidores. Las apps de notas cifradas suelen tener editores pobres. Secure Notes une las tres cosas sin concesiones:

| Necesidad | Secure Notes |
|---|---|
| **Privacidad real** | AES-256-GCM + PBKDF2 (200 000 iteraciones). Salt e IV aleatorios por nota. Cifrado por nota, activo por defecto y con interruptor en el propio editor. Sin la contraseña maestra es matemáticamente imposible descifrar, ni siquiera para el desarrollador o Google. |
| **Editor a la altura** | WYSIWYG por bloques: títulos H1–H4, listas, checklists, tablas con texto enriquecido, desplegables, citas, código con resaltado, LaTeX, imágenes, audio, dibujo, pestañas múltiples y menú `/`; además editor Markup con resaltado y búsqueda/reemplazo. |
| **IA sin nube** | Agente opcional (desactivado por defecto): llama.cpp on-device (flavor `full`) u Ollama/LM Studio en tu LAN (ambos flavors), con herramientas para consultar y editar notas y RAG sobre ellas. Cero APIs externas, cero entrenamiento con tus datos. |

## 📸 Capturas de Pantalla

<table align="center">
  <tr>
    <td align="center">
      <img src="public/assets/vista-principal.png" width="220" alt="Tu biblioteca de notas"/>
    </td>
    <td align="center">
      <img src="public/assets/editor.png" width="220" alt="Editor con texto enriquecido"/>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="public/assets/busqueda-y-filtro.png" width="220" alt="Busca y filtra tus notas"/>
    </td>
    <td align="center">
      <img src="public/assets/asistente-ia.png" width="220" alt="Asistente IA sin nube"/>
    </td>
  </tr>
</table>

### Capturas en tablet

<table align="center">
  <tr>
    <td align="center">
      <img src="public/assets/vista-principal-tablet.png" width="420" alt="Biblioteca de notas de Secure Notes en una tablet Android"/>
    </td>
    <td align="center">
      <img src="public/assets/editor-tablet.png" width="420" alt="Editor por bloques de Secure Notes en una tablet Android"/>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="public/assets/busqueda-y-filtro-tablet.png" width="420" alt="Búsqueda y filtros de notas en una tablet Android"/>
    </td>
    <td align="center">
      <img src="public/assets/asistente-ia-tablet.png" width="420" alt="Asistente de IA de Secure Notes en una tablet Android"/>
    </td>
  </tr>
</table>

---

## ✨ Características clave

* **Cifrado por nota** con contraseña maestra, biometría y pantalla de privacidad dedicada.
* **Editor por bloques** con formato enriquecido en línea, barra flotante, deshacer/rehacer, drag & drop y autoguardado; editor Markup con resaltado y búsqueda/reemplazo.
* **Organización**: etiquetas, favoritos, archivadas, colores, drag & drop en rejilla, búsqueda en tiempo real (incluye cifradas con sesión abierta), subpáginas L2 y vista Notas/Archivos.
* **Multimedia**: imágenes, vídeo, audio, voz, archivos, dibujos, visor PDF integrado, anotador de reuniones (transcripción y resúmenes con IA) y papelera de archivos del editor (90 días).
* **Sincronía opcional**: Google Drive (`appDataFolder`, cifrado antes de subir, solo flavor `full`), backup local JSON crudo v3 y exportación TXT/Markdown/PDF/HTML/JSON en ambos flavors.
* **IA local opcional**: chat con streaming, historial persistente, adjuntos de contexto y acciones insertables en la nota; agente local con herramientas, aprobación de escrituras y modelos GGUF importados.
* **Diagnóstico honesto**: registro de fallos local (incluye ANR y cierres del sistema), con informe que puedes revisar y enviar a GitHub solo si lo decides.
* **9 locales**, temas de color (`default` adaptativo, `dynamic` desde Android 12, temas de Terminal y Fluent 2), widgets rediseñados y burbuja flotante. Compatible con Android 9+ (`minSdk 28`).

> 📖 Manual del editor (bloques, gestos, sintaxis): [docs/EDITOR.md](docs/EDITOR.md) · Guía de desarrollo del editor: [docs/EDITOR_DEV.md](docs/EDITOR_DEV.md)

---

## 🌎 Idiomas soportados

Español (VE), Español (ES), Español (419), Português (BR/PT), Français, Italiano, English (US/GB). Las secciones legales están traducidas en todos los locales.

---

## 🏗️ Arquitectura de un vistazo

```mermaid
flowchart LR
    UI["Compose UI<br/>(Screen / Navigator)"] --> VM["ViewModels<br/>(StateFlow)"]
    VM --> DAO["Room DAOs"]
    DAO --> DB[("Room DB")]
    VM --> CR["CipherService<br/>(AES-256-GCM)"]
    VM --> SYNC["GoogleDriveSyncService<br/>(OkHttp, solo full)"]
    VM --> AI["AIService<br/>(Ollama / On-Device solo full)"]
```

MVVM de una sola app (`:app` + módulos propios `:visor-pdf`, `:visor-media`, `:editor-markup`, `:markdown`, `:tema` y binding `:lib` vendorizado de llama.cpp, solo en `full`; el motor vive fuera del repo, en `$HOME/llama.cpp`), DI manual por `ViewModelProvider.Factory`, sin frameworks. Detalle completo: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · Principios: [docs/GUIDELINES.md](docs/GUIDELINES.md).

---

## 📋 Requisitos previos

| Herramienta | Versión |
|---|---|
| JDK | 17 |
| Gradle / AGP / Kotlin | 9.9.3 / 9.5.1 / 2.4.21 |
| Android SDK | `compileSdk 37.2`, `targetSdk 37`, `minSdk 28` |
| NDK / CMake (solo IA on-device) | 30.0.14904198 / 3.31.6 (fijado en `lib/build.gradle.kts`) |
| llama.cpp | motor nativo externo en `$HOME/llama.cpp` (solo este host); en el repo solo se vendoriza el binding `lib/`. Si falta el motor, la build nativa falla a propósito (CI compila `:app` solo con el flavor `independent`, que no lo necesita) |
| Firma | `key.properties` (copia desde `key.properties.template`) |
| Google (solo flavor `full`, sync/Drive) | `app/src/full/google-services.json` (el flavor `independent` lleva un placeholder) |

> Solo se compila `arm64-v8a`. El plugin de secretos lee `.env` (ver `.env.example`); hoy ningún secreto es consumido: la IA no usa API keys.

## 🌱 Variantes de compilación

| Flavor | IA on-device (llama.cpp) | IA por red (Ollama/LM Studio) | Google Drive |
|---|---|---|---|
| `full` (por defecto) | ✅ | ✅ | ✅ |
| `independent` | ❌ | ✅ | ❌ (backup local, exportación y cifrado siguen) |

Ambos comparten `applicationId`, base de datos y copias de seguridad: `independent` ignora lo que no aplica sin perder datos. Los APK se nombran `Secure-Notes-<flavor>-<buildType>-arm64-v8a.apk`.

## 🚀 Instalación y guía rápida

```bash
git clone https://github.com/ESTRIN217/secure-notes.git
cd secure-notes
cp key.properties.template key.properties   # completa tus datos de firma
# (solo flavor full) coloca tu app/src/full/google-services.json
./gradlew assembleFullDebug                # APK en app/build/outputs/apk/full/debug/
./gradlew assembleIndependentDebug         # sin llama.cpp ni Google Drive
./gradlew test                             # unitarios + Robolectric + Roborazzi
# CI ejecuta :app:testIndependentDebugUnitTest y los tests de módulos; en aarch64 la suite completa no termina (Roborazzi NATIVE): usa pruebas puras/dirigidas
```

Si el build se comporta raro (caché de configuración o KSP), `./gradlew clean --no-configuration-cache`.

## 🗂️ Estructura del proyecto

```
secure-notes/
├── app/                 # :app — UI, ViewModels, Room, cifrado, IA, sync
│   └── src/main/{java/com/example/{ui,data,util},res,assets}
├── visor-pdf/           # :visor-pdf — visor PDF (PdfRenderer + androidx.pdf)
├── visor-media/         # :visor-media — galería audio/vídeo (Media3 + Coil3)
├── editor-markup/       # :editor-markup — editor Markup con resaltado
├── markdown/            # :markdown — motor GFM compartido (chat, legal, preview)
├── tema/                # :tema — catálogo de temas compartido (paletas y esquemas)
├── lib/                 # :lib — binding llama.cpp vendorizado (solo flavor full)
├── public/              # raíz publicada en Firebase Hosting (página de marca, HTML/CSS)
├── docs/                # EDITOR, EDITOR_DEV, GUIDELINES, ARCHITECTURE, ROADMAP, adr/
├── .github/             # CI + plantillas de issues/PRs
├── CHANGELOG.md         # historial por versión (Keep a Changelog)
├── THIRD-PARTY-NOTICES  # licencias runtime distribuidas en el APK
└── LICENSE              # MIT
```

---

## ⚖️ Términos, privacidad e IA (resumen)

La fuente de verdad legal vive en la app (**Ajustes > Legal**), traducida a los 9 locales:

- **Términos**: app "tal cual"; tú custodias tu contraseña maestra (si la pierdes, nadie puede recuperar tus notas).
- **Privacidad**: cifrado/descifrado exclusivamente en tu dispositivo; backups cifrados antes de subir.
- **IA**: opcional, desactivada por defecto, on-device o LAN; jamás nube ni entrenamiento externo.
- **Drive**: opcional, carpeta privada `AppData`, OAuth 2.0, revocable en Ajustes.
- **Licencias OSS**: Ajustes > Legal > Licencias (fuente: `app/src/main/assets/oss-licenses.json`).

Para reportar vulnerabilidades de forma privada, ver [SECURITY.md](SECURITY.md).

---

## 🤝 Contribución y licencia

Lee [CONTRIBUTING.md](CONTRIBUTING.md) (estilo, tests, flujo de PRs) y el [CHANGELOG.md](CHANGELOG.md). Decisiones de diseño: [docs/adr/](docs/adr/). Dependencias y sus licencias: [THIRD-PARTY-NOTICES](THIRD-PARTY-NOTICES).

Este proyecto está licenciado bajo la Licencia MIT — ver [LICENSE](LICENSE).

---

<p align="center">
  Desarrollado con pasión por <b>ESTRIN217</b>.
</p>

<p align="center">
  Hecho con ❤️ en Venezuela.
</p>
