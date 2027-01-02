# Roadmap — Secure Notes

Visión: el bloc con editor de nivel Notion donde la privacidad no es un extra sino
la arquitectura (cifrado client-side + IA local).

## Corto plazo

* ✅ Publicada la release **v4.0.0** firmada `arm64-v8a` con sus notas en GitHub Releases (2026-10-18).
* ✅ Publicada la release **v4.1.0** (`full` + `independent`), tag y notas en GitHub Releases (2026-11-22).
* ✅ Publicada la release **v4.2.0** (`full` + `independent`), tag y notas en GitHub Releases (2026-12-06).
* ✅ Publicada la release **v4.3.0** (`full` + `independent`) con APK y checksums separados en GitHub Releases (2027-01-01).
* ✅ Publicada la release **v4.3.1** (`full` + `independent`): `independent` sin updater en esta versión (volverá en la próxima release) (2027-01-02).
* ✅ Informe de fallos (spec 020) verificado en dispositivo (2026-11-22).

## Mediano plazo

* **Migraciones Room reales**: eliminar `fallbackToDestructiveMigration()` antes de
  cualquier cambio de esquema (hoy destruiría datos en silencio).
* Cobertura Roborazzi de Legal/About/Licenses y del editor (bloques + tablas).
* ✅ Suite completa verificada en host `x86_64` (spec 002: 842 tests, 0 fallos). En `aarch64` se usan
  pruebas puras y dirigidas: con Robolectric 4.18.1 los tests aislados corren, pero la suite completa
  aborta con SIGABRT en `GreetingScreenshotTest` (Roborazzi 1.80, `GraphicsMode.NATIVE`). CI (`test.yml`) ejecuta en verde los tests de los módulos
  librería y `:app:testIndependentDebugUnitTest` (flavor `independent`, sin `:lib`/NDK).

## Largo plazo

* Repositorio opcional si aparece una segunda fuente de datos (hoy YAGNI).
* ✅ Resuelto: el flavor `independent` compila sin Google Drive ni `google-services.json` real
  (placeholder propio), con el mismo `applicationId`.
