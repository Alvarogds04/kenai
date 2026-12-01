# kn-34-limpieza
Release: 0.2. Story KN-34 (`📋 Backlog/Historias/KN-34.md`, still ❓ propuesta). Branch `feat/kn-34-limpieza` off `release/0.2`, own worktree. Mode full-delegation, Kenai only, no wire change. Spec: the Logs of `odd/tasks/kn-11-pendientes.md`, `kn-12-circulo.md`, `kn-13-widgets.md`, `kn-15-chat-v2.md` (each criterion cites where it comes from). Plan: `odd/tasks/kenai-parallel-plan.md`, wave A (parallel with KN-22 and KN-28; it goes before KN-26 and before KN-19). Sizing: ~260 authored lines plus ~600 removed, 2 work units.

## Specs
- S1: «Dado KN-13 L7, cuando se hace la limpieza, entonces se borran `widget_list.xml`, `widget_alert.xml`, `widget_today.xml`, `widget_mood.xml` y `drawable/widget_stripe.xml` junto con las aserciones de `WidgetPreviewTest` y `WidgetButtonsTest` que todavía los leen.»
- S2: «Dado KN-13 L7, entonces `alertLook`, `alertMood`, `alertLine` y `alertSub` de `WidgetContent` se retiran por no tener uso en ningún widget, y con ellos las palabras de `Words.kt` que solo usaban esos textos.»
- S3: «Dado KN-13 L6, cuando la ventana de migración de los shells retirados termine, entonces sus receptores salen del manifiesto y del selector, coordinado con KN-26 (artboard 32 para la sección de Ajustes).»
- S4: «Dado que se borra algo, entonces la suite completa queda verde y el número de pruebas solo baja por las aserciones retiradas, nunca por pruebas desactivadas.»
- S5: «Dado el cierre, entonces cada punto de esta historia queda marcado como hecho o explicado, sin dejar la lista a medias.»

## Tasks
- T1 (S1) One commit that deletes and repairs together: `res/layout/widget_list.xml`, `widget_alert.xml`, `widget_today.xml`, `widget_mood.xml`, `res/drawable/widget_stripe.xml`, and every assertion that still reads them in `WidgetPreviewTest` (295) and `WidgetButtonsTest` (280). Do not touch the four receivers or their `*_widget_info.xml` — they leave in T3/KN-26. Route: `feat/kn-34-limpieza`, WU1.
- T2 (S2) Retire the four dead fields of `core/WidgetData.kt` (`alertLook` 208, `alertMood` 215, `alertLine` 247, `alertSub` 254) and the `Words.kt` entries only they used, with the assertions that pinned them updated in the same commit: `WidgetDataTest` (126-140), `WidgetSampleTest` (28-110) and `WordsTest` (92-109 keep what other screens still say; anything that is still read from a widget stays). Test-first: a test that fails while the fields still exist is not possible, so the unit starts with the assertion list and ends green — report RED as a justified exception (deletion-only change).
- T3 (S3) The receivers stay until KN-26; this story records that in its Log instead of doing it here (S5). Verify nothing else reads the deleted layouts (`grep` for `widget_list|widget_alert|widget_today|widget_mood|widget_stripe` must come back empty) and that the surviving widgets still compile and pass their tests.
- T4 (S4) The suite is green and the test count drops only by removed assertions: `./gradlew --offline -q :app:testDebugUnitTest` plus `node scripts/gen-strings.mjs --check` if any string key is removed. No test is disabled or `@Ignore`d (S4).
- T5 (S5) Every point of the story ends marked as done or explained in this document's Log, including the four items already closed in `789451c` and the KN-15 follow-up that the story says not to touch.

## Allowed edit surfaces
app/src/main/res/layout/widget_list.xml, app/src/main/res/layout/widget_alert.xml, app/src/main/res/layout/widget_today.xml, app/src/main/res/layout/widget_mood.xml, app/src/main/res/drawable/widget_stripe.xml, app/src/main/kotlin/com/kenai/android/core/WidgetData.kt, app/src/main/kotlin/com/kenai/android/core/Words.kt, app/src/main/res/values/strings.xml, app/src/main/res/values-es/strings.xml, i18n/app-strings.json, i18n/app-strings.es.json, app/src/test/kotlin/com/kenai/android/WidgetPreviewTest.kt, app/src/test/kotlin/com/kenai/android/WidgetButtonsTest.kt, app/src/test/kotlin/com/kenai/android/WidgetDataTest.kt, app/src/test/kotlin/com/kenai/android/WidgetSampleTest.kt, app/src/test/kotlin/com/kenai/android/WordsTest.kt, app/src/test/kotlin/com/kenai/android/WidgetResourcesCleanTest.kt, odd/tasks/kn-34-limpieza.md

## Open questions for the human (neutral Spanish)
- La historia sugiere cerrarse junto con KN-26 para no tocar los widgets dos veces. El plan las separa a propósito (KN-34 primero, sin cambio visible; KN-26 después, con el cambio visible e irreversible). ¿Te parece bien esa separación o quieres las dos en el mismo cambio?
- Borrar los layouts muertos no cambia nada visible. ¿Hay algo de esta limpieza que quieras ver antes en el teléfono, o basta con la suite y la revisión?
- S2 retira palabras de `Words.kt`. Algunas también las usa el aviso emergente de los widgets: si al borrar desaparece una frase que quieres conservar, dilo antes de cerrar la unidad.

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Stories started in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34.
