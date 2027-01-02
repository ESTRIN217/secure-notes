# Publicación de releases

Proceso para publicar Secure Notes en GitHub Releases, F-Droid e IzzyOnDroid.
La fuente de verdad de la versión es `app/build.gradle.kts` (`versionCode` /
`versionName`): se suben los dos a la vez y `versionCode` nunca baja.

## 1. Preparar la versión

1. Redactar la sección de la versión en `CHANGELOG.md`.
2. Subir `versionCode` y `versionName` en `app/build.gradle.kts`.
3. Añadir el changelog de la versión en
   `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (máx. 500 caracteres).
4. Compilar y probar:
   - `./gradlew assembleFullRelease assembleIndependentRelease`
   - `./gradlew test` (suite completa en CI x86_64; aquí solo pruebas puras).
5. Commit, tag `vX.Y.Z` y push del tag.

## 2. GitHub Release

- Título `Secure Notes X.Y.Z` y el texto del `CHANGELOG.md` como notas.
- Adjuntar los APK:
  - `Secure-Notes-full-release-arm64-v8a.apk`
  - `Secure-Notes-independent-release-arm64-v8a.apk`
- **Checksums**: el updater de la app busca el primer SHA-256 de 64 hex en el
  cuerpo de la release. Si se publican dos APK, **no** poner los dos hashes en el
  cuerpo (verificaría el segundo con el hash del primero): subir cada hash como
  asset aparte, `Secure-Notes-<flavor>-release-arm64-v8a.apk.sha256`, que el
  updater ya sabe resolver por nombre.

## 3. F-Droid (repositorio oficial)

### Qué variante puede entrar

Solo `independent`. `full` usa Google Play Services / Credential Manager y
Google Drive, que la política de inclusión de F-Droid no acepta (Firebase y GMS
son ejemplos explícitos de dependencias no libres). `independent` no incluye
`:lib`, así que no necesita NDK.

En la **4.3.1**, `independent` **no lleva updater propio**: no muestra la
entrada de Ajustes, no consulta GitHub, no descarga/instala APK y su manifiesto
no declara `REQUEST_INSTALL_PACKAGES`, `ShizukuProvider` ni
`UpdateInstallReceiver`. El updater volverá a estar disponible en la próxima
release; el flavor `full` lo conserva en 4.3.1 para GitHub Releases.

### Requisitos ya cubiertos

- Código público con licencia MIT y tags por release.
- Metadata upstream en `fastlane/metadata/android/en-US/` (descripciones,
  icono, capturas y changelog).
- `key.properties` no existe en el buildserver: la firma de release es opcional
  (`app/build.gradle.kts`) y el APK sale sin firmar para que lo firme la tienda.
- `fastlane/metadata/android/en-US/full_description.txt` declara Android 9+
  (`minSdk = 28`) y aclara que la variante de F-Droid no tiene updater propio
  en 4.3.1 y que volverá en la próxima release.

### Pasos

1. Fork de <https://gitlab.com/fdroid/fdroiddata>.
2. Crear `metadata/com.estrin217.securenotes.yml` con el borrador de abajo.
3. `fdroid lint com.estrin217.securenotes` y abrir un merge request **siguiendo la
   plantilla `Default.md`** (el motivo del cierre de !60929 fue no seguirla).
4. Comprobar `fdroid rewritemeta`: el YAML debe dejar `output:` en dos líneas
   con el espacio final que introduce la herramienta.

```yaml
Categories:
  - Note
  - Writing
License: MIT
AuthorName: ESTRIN217
WebSite: https://notes-502213.web.app
SourceCode: https://github.com/ESTRIN217/secure-notes
IssueTracker: https://github.com/ESTRIN217/secure-notes/issues
Changelog: https://github.com/ESTRIN217/secure-notes/releases

AutoName: Secure Notes

RepoType: git
Repo: https://github.com/ESTRIN217/secure-notes

Binaries: 
  https://github.com/ESTRIN217/secure-notes/releases/download/v%v/Secure-Notes-independent-release-arm64-v8a.apk

Builds:
  - versionName: 4.3.1
    versionCode: 8
    commit: a49933a0d892de86654015bf89a1a28356d446f6
    gradle:
      - independent
    output: 
      app/build/outputs/apk/independent/release/Secure-Notes-independent-release-arm64-v8a.apk

AllowedAPKSigningKeys: fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 4.3.1
CurrentVersionCode: 8
```

> **Nota para el reenvío:** 4.3.1 es la primera release con la spec 113: en
> `independent` el updater queda apagado en esta versión y **volverá en la
> próxima release**. El `commit` del YAML es el hash completo del tag `v4.3.1`.
> `fdroid rewritemeta` normaliza `output:` a dos líneas y deja un espacio final
> tras los dos puntos; si se copia el YAML hay que conservarlo o el job de
> rewritemeta fallará.

### Firma: el punto crítico

F-Droid firma con **su** clave salvo que se configure un build reproducible con
`AllowedAPKSigningKeys`. Con claves distintas, el APK de F-Droid **no** se puede
instalar encima del de GitHub (hay que desinstalar y se pierden los datos salvo
copia). Huella SHA-256 de nuestra clave de firma:

```
fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f
```

Recomendación: intentar el build reproducible desde el principio y declarar esa
huella en `AllowedAPKSigningKeys`. Si no se consigue, asumir la firma de
F-Droid y documentar el conflicto en las notas de la release.

### Riesgos conocidos y respuesta en la MR

- `compileSdk 37.2`, build-tools `37.0.0`, Gradle 9.9.3, AGP 9.5.1 y JDK 17: el
  buildserver de F-Droid debe tener esa plataforma; si no, la build falla hasta
  que la actualicen.
- El plugin `com.google.gms.google-services` se aplica a todas las variantes
  (con el `google-services.json` de relleno en `independent`). No mete GMS en
  el APK; se explica en la MR para que un revisor no lo confunda con una
  dependencia no libre.
- `android:usesCleartextTraffic="true"`: necesario para Ollama / LM Studio por
  HTTP en localhost o LAN configurados por el usuario. Ningún servicio del
  desarrollador recibe tráfico; se justifica en la MR y en la issue de
  IzzyOnDroid.
- Shizuku y `REQUEST_INSTALL_PACKAGES` solo existen en el manifiesto de `full`
  desde la spec 113. Las librerías de Shizuku permanecen en el classpath común
  porque comparten código con `full`, pero `independent` no declara su proveedor
  ni el permiso de instalación.
- Mismo `applicationId` para los dos flavors: quien tenga `full` de GitHub y
  actualice desde F-Droid recibiría el `independent` (mismos datos, pierde Drive
  e IA on-device). Documentarlo en las notas de la release de F-Droid.

### Borrador de MR (plantilla `Default.md`)

Título: `New app: Secure Notes`

```markdown
## Abstract for new app inclusion

### Please introduce the functions and usage of your app in summary, and also attach some screenshots.

Secure Notes is a privacy-first, offline-capable notes app for Android. Notes are
encrypted on-device with AES-256-GCM and a key derived from the user's master
password (PBKDF2-HMAC-SHA256, 200,000 iterations); encryption is enabled by
default. It includes a Notion-style block editor (headings, lists, checklists,
tables, code blocks, callouts, media blocks, drawings, PDF viewer and LaTeX),
tags, favorites, archive, search, local encrypted backup/restore, export to
TXT/Markdown/PDF/HTML/JSON, home-screen widgets and 9 languages. An optional AI
assistant can talk to a user-configured Ollama/LM Studio server on the LAN; the
`full` flavor adds on-device llama.cpp and Google Drive, and the `independent`
flavor submitted here has neither and, in 4.3.1, no built-in updater (the
updater returns in the next release). No telemetry, no
analytics, no ads, no trackers. Screenshots are in
`fastlane/metadata/android/en-US/images/phoneScreenshots/`.

### Please elaborate why you wrote this app. Please highlight the unique functions it provides over other similar apps in F-Droid.

I wanted a notes app where encryption is the default and the user keeps control of
all data: no account, no cloud requirement, local backups and optional AI that
runs locally or on the user's own network. The combination of a block editor,
client-side AES-256-GCM, optional local AI and a privacy-focused Android client
with widgets and a floating quick-note bubble is not available in a single app
I could find. The app is actively maintained and the source is public under MIT.

## Checklist

### Policy

- [x] The app complies with the [inclusion policy](https://f-droid.org/docs/Inclusion_Policy). It has been publicly maintained and released under MIT; if the 6-month condition needs evidence, the release history and tags are public in the repository.
- [x] The original app author has been notified (and does not oppose the inclusion). I am the author and maintainer (`ESTRIN217`).
- [x] The upstream app source code repo contains the app metadata in a [Fastlane](https://gitlab.com/snippets/1895688) folder structure (`fastlane/metadata/android/en-US/`: title, short description, full description, icon, phone screenshots and changelogs 6 and 7). The `en-US` locale is included.

### Docs

- [x] I have read [the guide](https://gitlab.com/fdroid/fdroiddata/-/blob/master/CONTRIBUTING.md).
- [x] The metadata follows the best practice in [the templates](https://gitlab.com/fdroid/fdroiddata/tree/master/templates).
- [x] I have read the [Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/) and verified the YAML.
- [x] I have read the [Quick Start Guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

### Merge Request Setup

- [x] Title follows `New app: app name` (`New app: Secure Notes`).
- [x] The fdroiddata fork is public and the branch is not protected.
- [x] I read the Git guide; the branch is based on current `master` and has no unrelated commits.
- [x] Related fdroiddata/RFP issues are referenced: previous MR !60929 was closed only because the MR template was not followed; no RFP exists for this app.
- [x] Only one app is submitted in this MR.

### Metadata

- [x] Metadata is in `metadata/com.estrin217.securenotes.yml`.
- [x] Metadata is valid YAML with LF line endings.
- [x] No summary/description/changelog/images were added in this MR; they come from upstream Fastlane.
- [x] Releases are tagged (`v4.3.1` and earlier) and AutoUpdateMode is enabled (`Version`, `UpdateCheckMode: Tags`).
- [x] The repository has an issue tracker (`https://github.com/ESTRIN217/secure-notes/issues`) and contact info for the author.
- [x] `AuthorName: ESTRIN217` is present.
- [x] No external repos or srclibs are needed by the `independent` flavor; the native `llama.cpp` engine is only for the excluded `full` flavor.
- [x] Reproducible Builds: requested; developer signing key SHA-256 is `fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f` (intended for `AllowedAPKSigningKeys` if the buildserver confirms a reproducible build). If not reproducible, we accept F-Droid's signature; users of the GitHub `full` APK must reinstall.
- [x] ABI split is not needed: the `independent` APK is arm64-v8a only and below the size limit (~14 MB).
- [x] Only the latest version is kept in the metadata.
- [x] No disabled versions are added.
- [x] `commit` is a full hash (`a49933a0d892de86654015bf89a1a28356d446f6` for 4.3.1).
- [x] Exact category from the list: `Writing`.

### Pipeline

- [x] All pipelines should pass; local/CI build for `independent` is green (`.github/workflows/test.yml`) and the MR pipeline will be checked after opening.
- [x] Warnings/errors in the Reports tab will be fixed or explained in the MR (see notes below).
- [x] The project uses GitLab's FOSS runner quota; no payment or phone verification is involved.

## Notes for reviewers

- **Variant:** only `independent` is built by F-Droid. `full` needs Google Play
  Services/Credential Manager and Google Drive, and also bundles the on-device
  `llama.cpp` engine; it is distributed on GitHub Releases and is not part of
  this request.
- **Updater disabled in 4.3.1 only:** in this version `independent` has no
  self-updater, no `REQUEST_INSTALL_PACKAGES`, no exported Shizuku provider and
  no `UpdateInstallReceiver`; F-Droid handles updates. The updater is planned
  to return in the next release.
- **Reproducible build:** `Binaries:` points to the signed upstream `independent`
  APK of each GitHub Release and `AllowedAPKSigningKeys` declares the developer
  certificate SHA-256 `fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f`.
- **Cleartext traffic:** `usesCleartextTraffic="true"` is only to let users
  point Ollama/LM Studio at an `http://` endpoint on localhost or their LAN.
  There is no developer-operated backend and no telemetry.
- **Google Services Gradle plugin:** applied for the excluded `full` flavor;
  `independent` uses a placeholder `google-services.json` and the resulting APK
  contains no Google Play Services dependency.
- **Build:** JDK 17, Android SDK `compileSdk 37.2`, build-tools `37.0.0`,
  Gradle 9.9.3, AGP 9.5.1, Kotlin 2.4.21. Build command:
  `./gradlew :app:assembleIndependentRelease --no-configuration-cache`.

/label ~"New App"
```

Si se referencia una issue RFP, añadir `Closes rfp#N` antes de `/label` y
eliminar el párrafo que dice que no existe.

## 4. IzzyOnDroid

Repositorio complementario de F-Droid, mantenido en Codeberg. Solicitud en
<https://codeberg.org/IzzyOnDroid/repodata/issues> (su metadata vive allí, no
en este repo). La issue anterior (#1052) se cerró pidiendo la plantilla nueva
**App Inclusion Request**; hay que usar ese formulario en lugar de texto libre.

- Requisitos: licencia FOSS, sin trackers, Fastlane metadata **en el repo**
  (ya añadida), releases etiquetadas y APK adjunto a la release de GitHub,
  firmado por el desarrollador y de **≤ 30 MB**.
- Tamaño actual de referencia: `independent` ~14 MB (entra); `full` ~63 MB
  (por encima del límite y con Google Drive).
- Borrador de metadata (Izzy mantiene el resto de campos):

```yaml
Categories:
  - Writing
License: MIT
AuthorName: ESTRIN217
SourceCode: https://github.com/ESTRIN217/secure-notes
IssueTracker: https://github.com/ESTRIN217/secure-notes/issues
Changelog: https://github.com/ESTRIN217/secure-notes/releases
WebSite: https://notes-502213.web.app
AutoName: Secure Notes
MaintainerNotes:
  Method: github-release
Fastlane: https://github.com/ESTRIN217/secure-notes/tree/main/fastlane/metadata/android
FastlaneFeatures: shortdesc,fulldesc,icon,screenshots,changelog
AllowedAPKSigningKeys: fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f
AutoUpdateMode: Version v%v
UpdateCheckMode: Tags
```

Con `Method: github-release` e `AllowedAPKSigningKeys` Izzy distribuye nuestro
APK firmado, así que las actualizaciones siguen funcionando. Si lo reconstruye y
firma con su clave, se aplica el mismo conflicto que en F-Droid.

### Borrador de issue `App Inclusion Request`

Título: `[AppRequest] Secure Notes`

**Guidelines**

- [x] I am the developer of the app.
- [x] The app complies with the [App Inclusion Policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/).
- [x] The app is not already listed in the repo or issue tracker.
- [x] The [Fastlane](https://izzyondroid.org/docs/general/Fastlane/) folder is available in the app's repo.

**App meta-data**

- **Link to the source code:** `https://github.com/ESTRIN217/secure-notes`
- **Link to app in another app store:** `https://github.com/ESTRIN217/secure-notes/releases` (GitHub Releases; F-Droid MR en revisión)
- **License used:** `MIT`
- **Categories:** `Writing`
- **Summary:** Encrypted notes, block editor and fully local AI for Android.
- **Description:** Secure Notes is a privacy-first, offline-capable notes app. Notes are encrypted on-device with AES-256-GCM and a key derived from the master password (PBKDF2-HMAC-SHA256, 200,000 iterations), encryption on by default. It includes a Notion-style block editor (headings, lists, checklists, tables, code blocks, callouts, media blocks, drawings, PDF viewer and LaTeX), tags, favorites, archive, search, encrypted local backup/restore, export to TXT/Markdown/PDF/HTML/JSON, home-screen widgets, a floating quick-note bubble and 9 languages. Optional AI uses a user-configured Ollama/LM Studio server on the LAN; the requested `independent` flavor has no Google Drive, no on-device `llama.cpp` and, in 4.3.1, no built-in updater (it returns in the next release); updates come from your repository. No telemetry, analytics, ads or trackers; network access is only used for user-configured services.

**Technical instructions**

- **Build instructions:**

```bash
git clone https://github.com/ESTRIN217/secure-notes.git
cd secure-notes
./gradlew :app:assembleIndependentRelease --no-configuration-cache
```

JDK 17, Android SDK `compileSdk 37.2`, build-tools `37.0.0`, Gradle 9.9.3,
AGP 9.5.1, Kotlin 2.4.21. No NDK/CMake is needed for `independent` (the native
engine is only in the excluded `full` flavor). `key.properties` is optional;
without it the release APK is unsigned. CI: `.github/workflows/test.yml`.
The APK is `app/build/outputs/apk/independent/release/Secure-Notes-independent-release-arm64-v8a.apk`.

**AI Tools Usage**

- **Assistance Level:** `Substantial – Used throughout development`
- **"AI" Tool(s):** `OpenCode (AI coding agent with different models)`
- **What did the tools help with, and how?** AI was used as a coding assistant for implementation, refactoring, debugging, tests and documentation across the project. The human developer reviewed and edited all generated output and ran builds/tests; the architecture, product decisions and releases remain human-owned.
- **AI Accountability:**
  - [x] The human developer(s) reviewed and edited all "AI"-generated outputs.
  - [x] The human developer(s) ran manual tests and manually verified all changes.

**Further Notices**

- Please use the GitHub Releases APK of the `independent` flavor (`Secure-Notes-independent-release-arm64-v8a.apk`, ~14 MB, signed with key `fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f`). In 4.3.1 it has no self-updater (it returns in the next release), so updates work through your repository.
- `full` is not requested: it exceeds 30 MB, depends on Google Drive/Play Services and includes the `llama.cpp` engine. Both flavors share `applicationId`, so users of the GitHub `full` APK should not switch to `independent` without a backup.
- `usesCleartextTraffic="true"` is needed for user-configured Ollama/LM Studio endpoints over HTTP in localhost/LAN; there is no developer backend.
- Previous issue #1052 was closed asking for the new App Inclusion Request template; this is a fresh request using it. Previous F-Droid MR !60929 was closed because the MR template was not followed.

## 5. Historial de solicitudes

### 4.2.0

- [x] Commitear `public/` (web) y la metadata de `fastlane/`.
- [x] Tag `v4.2.0` y GitHub Release con los APK y sus `.sha256`.
- [x] MR en `fdroiddata`: [!60929](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/60929) — **cerrado** el 6-dic-2026 por `linsui` («Merge Request template is not followed.»); el pipeline solo falló en `fdroid rewritemeta`, el resto pasó.
- [x] Issue en IzzyOnDroid: [#1052](https://codeberg.org/IzzyOnDroid/repodata/issues/1052) — **cerrada** el 7-dic-2026 pidiendo una nueva issue con la plantilla «App Inclusion Request».
- [x] Actualizar `docs/ROADMAP.md` al publicar.
- [x] `firebase deploy` si cambia la web.

### 4.3.0

- [x] `versionName = 4.3.0` y `versionCode = 7`.
- [x] Notas en `CHANGELOG.md` y Fastlane (`7.txt`, máx. 500 caracteres).
- [x] Commit de preparación y push de `main`.
- [x] Compilar `full` e `independent` y verificar los APK release.
- [x] Ejecutar la suite en CI x86_64 (1697 tests independientes).
- [x] Crear el tag `v4.3.0` y la GitHub Release con ambos APK y sus `.sha256` separados.
- [x] Actualizar el roadmap al publicar.

### 4.3.1

- [x] `versionName = 4.3.1` y `versionCode = 8`.
- [x] Notas en `CHANGELOG.md` y Fastlane (`8.txt`, máx. 500 caracteres), destacando que `independent` no tiene updater en esta versión y vuelve en la próxima.
- [x] Spec 113 implementada: updater apagado en `independent`, permisos/proveedor Shizuku fuera de su manifiesto y metadata de Fastlane corregida a Android 9+.
- [x] Commit de preparación de la versión.
- [x] Crear el tag `v4.3.1`, compilar `full` e `independent` y publicar la GitHub Release con ambos APK y sus `.sha256`.
- [x] YAML de F-Droid con el hash completo del tag `v4.3.1`.
- [x] Actualizar `docs/ROADMAP.md` al publicar.
- [x] Reenviar MR a F-Droid con la plantilla `Default.md` completada: [!65607](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/65607).
- [x] Reenviar issue a IzzyOnDroid con la plantilla «App Inclusion Request»: [#1323](https://codeberg.org/IzzyOnDroid/repodata/issues/1323).
