# kn-19-espanol-neutral
Release: 0.2. Story KN-19 (`📋 Backlog/Historias/KN-19.md`, still ❓ propuesta in the vault; the human asked for it in parallel, L1). Branch `feat/kn-19-espanol-neutral` off `release/0.2`, own worktree `~/Apps/kenai/worktrees/kn-19-espanol-neutral`. Mode full-delegation, Kenai only, no wire change. Spec: `design/kenai-pantallas/README.md` («De dónde sale cada valor», the copy passed to neutral Spanish) and artboards 10-14, 26, 40-45. Plan: `odd/tasks/kenai-parallel-plan.md`, wave B (alone: it rewrites the whole Spanish catalogue). Sizing: ~120 authored lines, 1 work unit.

## Specs
- S1: «Dado el texto de la app hoy, cuando se revisa, entonces `res/values-es/strings.xml`, `core/Words.kt` y `core/RetiredWidgets.kt` están en español neutral, sin voseo («querés», «mirá», «podés», «abrí», «escaneá», «probá», «volvé»), como en las pantallas del set (artboards 10-14 y 26).»
- S2: «Dado un texto con copia en español, cuando se muestra, entonces se usa la española y una misma pantalla no mezcla idiomas (artboards 10, 26).»
- S3: «Dado el aviso de la clave de API del chat (`chat_note`), cuando se recorre el chat, entonces ya no aparece en las cinco pantallas del chat ni en su hoja de conversaciones (artboards 10-14).»
- S4: «Dado un nombre de producto (Kenai, Koda, Claude Code, Codex, Gemini CLI), entonces no se traduce (artboards 40-45).»
- S5: «Dado que cambia un texto, entonces la prueba que fija el español sigue pasando y ninguna clave de cadena cambia de nombre.»

## Tasks
- T1 (S1) Guard test first, RED: one unit test that reads the Spanish sources and fails on any voseo or regional form — `i18n/app-strings.es.json` (the source of truth; `res/values-es/strings.xml` is generated from it by `scripts/gen-strings.mjs`), the ES table of `core/Words.kt` and the ES table of `core/RetiredWidgets.kt`. Today it must fail with the real count: 39 keys of `strings.xml` (`pairing_help`, `question_body`, `chat_off_hint`, `msg_overlay_permission`, `scan_blocked`, `file_failed`, `battery_body`, `history_empty` for «acá»…) and 6 lines of `Words.kt` (580, 630, 633, 658, 660, 668). Keep the form list in the test, so the test is the specification of «neutral». Route: `feat/kn-19-espanol-neutral`, WU1.
- T2 (S1, S2) Copy: replace every form in `i18n/app-strings.es.json` with the neutral one the artboards use («conecta», «abre», «escanea», «aquí», «puedes»…), then regenerate both resource files with `node scripts/gen-strings.mjs`; then the two ES tables in `Words.kt`. `RetiredWidgets.kt` has no voseo today (verified) — check it and leave it. Guard test from T1 goes green. Risk: none.
- T3 (S2) One language per screen: the ES table and the resources are the only sources (no literal Spanish in composables except `Words`), so the check is the guard test plus a read of the artboards' screens. Any literal copy found inside `ui/` is reported, not fixed here (out of the edit surfaces).
- T4 (S3) Remove `chat_note`: the two call sites in `ui/ChatScreen.kt` (around lines 219-221 and 383-386) and the key from **both** `i18n/app-strings.json` and `i18n/app-strings.es.json` (LocalesTest requires the same keys in every locale), then regenerate. The conversations sheet in the same file shows no copy of it.
- T5 (S4) Product names: the guard test asserts that Kenai, Koda, Claude Code, Codex and Gemini CLI keep their spelling in the ES table and the ES resources.
- T6 (S5) Tests that pin the Spanish move to the neutral form in the same unit: `HomeTextTest` (130, 134), `QuestionFlowTest` (129), `WordsTest` (319, 337), `IslandOverlayTest` (60, 63). No key changes name: `LocalesTest.everyLocaleSourceHasExactlyTheEnglishKeys` and `everyGeneratedFileHasExactlyItsSourceKeys` stay green, and `--check` proves the XML is not stale.
- T7 Device read-through: NOT for the child; UNVERIFIED on the phone until then.

## Allowed edit surfaces
app/src/main/kotlin/com/kenai/android/core/Words.kt, app/src/main/kotlin/com/kenai/android/core/RetiredWidgets.kt, app/src/main/kotlin/com/kenai/android/ui/ChatScreen.kt, app/src/main/res/values/strings.xml, app/src/main/res/values-es/strings.xml, i18n/app-strings.json, i18n/app-strings.es.json, app/src/test/kotlin/com/kenai/android/HomeTextTest.kt, app/src/test/kotlin/com/kenai/android/QuestionFlowTest.kt, app/src/test/kotlin/com/kenai/android/WordsTest.kt, app/src/test/kotlin/com/kenai/android/IslandOverlayTest.kt, app/src/test/kotlin/com/kenai/android/LocalesTest.kt, app/src/test/kotlin/com/kenai/android/ (new neutral-Spanish guard test), odd/tasks/kn-19-espanol-neutral.md

## Open questions for the human (neutral Spanish)
- El aviso de la clave de API (`chat_note`) desaparece del chat (S3). ¿Se borra del todo, o lo quieres conservar en otra pantalla, por ejemplo Diagnóstico?
- Además del voseo, ¿pasamos «acá» a «aquí» (aparece en cuatro textos) y dejamos «computadora» como está? Los artboards usan «aquí».
- ¿Confirmas que el registro neutral se aplica también a las etiquetas de los widgets en el lanzador (son las mismas cadenas de `strings.xml`)?
- Lectura en el teléfono: hay que recorrer las pantallas en español antes de cerrar la historia.

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Stories started in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34.
- L2 (KN-19 follow-up, S1, S2, S4, S5; child `fix/kn-19-etiquetas-horas-silencio`): on the phone TalkBack read «Desde, 30 minutes earlier»
  in Settings › quiet hours, because `TimeRow` built both stepper content descriptions in English while the row's own label came from
  the catalogue: one screen, two languages (S2). Fix: `quiet_step_earlier` («%1$s, %2$d minutes earlier» / «%1$s, %2$d minutos antes») and
  `quiet_step_later` (… «minutes later» / «minutos después»), added after `quiet_to` in both `i18n/app-strings*.json` and regenerated into
  both `strings.xml`; `TimeRow` now hands the steppers `stringResource(R.string.quiet_step_earlier, label, QuietHours.STEP)` and `_later` — no
  key renamed, no visible text changed (S5). Test first: `SettingsScreensTest.theQuietHoursSteppersSpeakTheCatalogueAndNotEnglish` was RED
  («hard-coded English 'minutes earlier' in the quiet-hours row») and is GREEN together with `LocalesTest` (3 + 8 tests, `gen-strings --check`
  clean); the rest of the screen has no other hard-coded accessibility text. UNVERIFIED on the phone: that TalkBack now reads «Desde, 30
  minutos antes» / «Hasta, 30 minutos después».
