# kn-25-licencias
Release: 0.2. Story KN-25 (`📋 Backlog/Historias/KN-25.md`, still ❓ propuesta). Branch `feat/kn-25-licencias` off `release/0.2`, own worktree. Mode full-delegation, Kenai only, no wire change. Spec: `design/kenai-pantallas/31-licencias.html`; today `LicencesScreen` dumps `assets/licenses` in monospace. Plan: `odd/tasks/kenai-parallel-plan.md`, wave D (parallel with KN-24; it needs KN-21's notice line merged first). Sizing: ~430 authored lines, 2 work units.

## Specs
- S1: «Dado Ajustes → Licencias, entonces hay un aviso MIT con su titular, una sección «Código abierto» con el repositorio y cómo contribuir, y una tabla «Biblioteca · licencia» con el identificador SPDX (artboard 31).»
- S2: «Dado que la app usa una biblioteca, entonces aparece en la tabla con su licencia real y su versión; si una no declara licencia, se dice en vez de suponerla.»
- S3: «Dado que toco una entrada, entonces se abre el texto completo de esa licencia (artboard 31).»
- S4: «Dado el archivo de licencias que ya viaja en la app, entonces se sigue pudiendo leer entero, sin perder ningún aviso.»
- S5: «Dado que la tabla y el archivo no coinciden, entonces gana el archivo y la diferencia queda anotada.»

## Tasks
- T1 (S1, S2, S5) `core/Licences.kt` grows the table as data: one entry per library with its SPDX identifier and version, an `unknown` result for a library that declares no licence (S2, never a guessed identifier), and the rule that the file wins when the table and `assets/licenses` disagree (S5 — the disagreement is reported, in a unit test, not silently dropped). The entries come from `NOTICES.txt` (sections 3 and 4: ZXing 3.5.3 Apache-2.0; AndroidX / Compose / CameraX / Kotlin Apache-2.0) and from `build.gradle.kts` / `gradle/libs.versions.toml` for the versions. Unit test `LicencesTest` extended: every library in the file has a row, every row exists in the file, no row without an SPDX id or `unknown`.
- T2 (S1, S3, S4) `ui/LicencesScreen.kt` drawn as artboard 31: the MIT notice with its holder (the text of `MIT.txt` and `NOTICES.txt` section 1, still read from assets), the «open source» section with `Attribution.REPO_URL` and the contribution line, the «Library · licence» table, and each entry opening the full text it points at (S3). The whole file stays readable end to end (S4) — the table is an index over it, never a replacement. Copy in EN/ES through i18n; the legal texts themselves are not translated.
- T3 (S1) Decide and record how the table is kept: typed by hand from the file (a test fails when the file grows a library) or generated at build by `scripts/` — the human's choice (open questions); the chosen route is written in this document before the unit is committed.
- T4 Device check: long library names in the table — NOT for the child, UNVERIFIED on a device until then.

## Allowed edit surfaces
app/src/main/kotlin/com/kenai/android/core/Licences.kt, app/src/main/kotlin/com/kenai/android/ui/LicencesScreen.kt, app/src/main/assets/licenses/NOTICES.txt, app/src/main/kotlin/com/kenai/android/Attribution.kt (read only, unless the contribution line needs a URL), app/src/main/res/values/strings.xml, app/src/main/res/values-es/strings.xml, i18n/app-strings.json, i18n/app-strings.es.json, app/src/test/kotlin/com/kenai/android/LicencesTest.kt, app/src/test/kotlin/com/kenai/android/AssetsTest.kt, odd/tasks/kn-25-licencias.md

## Open questions for the human (neutral Spanish)
- La tabla «Biblioteca · licencia» (S1): ¿la escribimos a mano y una prueba avisa cuando el archivo crece, o se genera en cada compilación desde `NOTICES.txt`? La segunda no puede inventar identificadores SPDX que el archivo no diga.
- Para cada biblioteca hacen falta el identificador SPDX y la versión real. ZXing está (3.5.3, Apache-2.0); de AndroidX, Compose, CameraX y Kotlin habría que fijar la versión que exporta Gradle. ¿Lo damos por bueno desde el archivo de dependencias o prefieres revisarlo tú?
- La sección «Código abierto» pide «cómo contribuir». ¿Escribes esa frase o la dejamos como el enlace al repositorio con una línea sobre los issues?
- El aviso MIT con su titular: ¿el titular es el que ya dice `NOTICES.txt` (los autores de Coucou) o quieres nombrar también al proyecto Kenai?

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Stories started in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34.
