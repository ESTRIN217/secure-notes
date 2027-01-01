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

### Requisitos ya cubiertos

- Código público con licencia MIT y tags por release.
- Metadata upstream en `fastlane/metadata/android/en-US/` (descripciones,
  icono, capturas y changelog).
- `key.properties` no existe en el buildserver: la firma de release es opcional
  (`app/build.gradle.kts`) y el APK sale sin firmar para que lo firme la tienda.

### Pasos

1. Fork de <https://gitlab.com/fdroid/fdroiddata>.
2. Crear `metadata/com.estrin217.securenotes.yml` con el borrador de abajo.
3. `fdroid lint com.estrin217.securenotes` y abrir un merge request.

```yaml
Categories:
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

Builds:
  - versionName: 4.2.0
    versionCode: 6
    commit: v4.2.0
    gradle:
      - independent
    output: 
      app/build/outputs/apk/independent/release/Secure-Notes-independent-release-arm64-v8a.apk

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 4.2.0
CurrentVersionCode: 6
```

> `fdroid rewritemeta` normaliza `output:` a dos líneas y deja un espacio final tras los dos
> puntos; si se copia el YAML hay que conservarlo o el job de rewritemeta fallará.

### Firma: el punto crítico

F-Droid firma con **su** clave salvo que se configure un build reproducible con
`AllowedAPKSigningKeys`. Con claves distintas, el APK de F-Droid **no** se puede
instalar encima del de GitHub (hay que desinstalar y se pierden los datos salvo
copia). Huella SHA-256 de nuestra clave de firma:

```
fede0c164a6dd62c8b0752f77be8722ddd0bc74715b7b17f3aa4b9ba0e2a105f
```

Recomendación: intentar el build reproducible desde el principio y declarar esa
huella en `AllowedAPKSigningKeys`.

### Riesgos conocidos

- `compileSdk 37.2`, build-tools `37.0.0`, Gradle 9.9.3, AGP 9.5.1 y JDK: el
  buildserver de F-Droid debe tener esa plataforma; si no, la build falla hasta
  que la actualicen.
- El plugin `com.google.gms.google-services` se aplica a todas las variantes
  (con el `google-services.json` de relleno en `independent`). No mete GMS en
  el APK, pero es un punto que un revisor puede preguntar.
- `android:usesCleartextTraffic="true"`: necesario para Ollama por HTTP en
  localhost/LAN. IzzyOnDroid pide justificarlo y una Network Security
  Configuration; F-Droid lo revisará.
- Mismo `applicationId` para los dos flavors: quien tenga `full` de GitHub y
  actualice desde F-Droid recibiría el `independent` (mismos datos, pierde Drive
  e IA on-device). Documentarlo en las notas de la release de F-Droid.

## 4. IzzyOnDroid

Repositorio complementario de F-Droid, mantenido en Codeberg. Solicitud en
<https://codeberg.org/IzzyOnDroid/repodata/issues> (su metadata vive allí, no
en este repo).

- Requisitos: licencia FOSS, sin trackers, Fastlane metadata **en el repo**
  (ya añadida), releases etiquetadas y APK adjunto a la release de GitHub,
  firmado por el desarrollador y de **≤ 30 MB**.
- Tamaño actual de referencia (4.1.0): `independent` 14 MB (entra);
  `full` 63 MB (por encima del límite).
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

## 5. Checklist de la 4.2.0

- [x] Commitear `public/` (web) y la metadata de `fastlane/`.
- [x] Tag `v4.2.0` y GitHub Release con los APK y sus `.sha256`.
- [x] Merge request en `fdroiddata`: [!60929](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/60929) (abierto).
- [ ] Solicitud en IzzyOnDroid.
- [x] Actualizar `docs/ROADMAP.md` al publicar.
- [x] `firebase deploy` si cambia la web.

## 6. Preparación de la 4.3.0

- [x] `versionName = 4.3.0` y `versionCode = 7`.
- [x] Notas en `CHANGELOG.md` y Fastlane (`7.txt`, máx. 500 caracteres).
- [x] Commit de preparación y push de `main`.
- [x] Compilar `full` e `independent` y verificar los APK release.
- [x] Ejecutar la suite en CI x86_64 (1697 tests independientes).
- [x] Crear el tag `v4.3.0` y la GitHub Release con ambos APK y sus `.sha256` separados.
- [x] Actualizar el roadmap al publicar.
- [ ] Actualizar la metadata de F-Droid al publicar.
- [ ] Solicitar inclusión en IzzyOnDroid.
