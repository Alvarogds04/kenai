# kn-28-circulo-burbuja
Release: 0.2. Story KN-28 (`📋 Backlog/Historias/KN-28.md`, still ❓ propuesta). Branch `feat/kn-28-circulo-burbuja` off `release/0.2`, own worktree. Mode full-delegation, Kenai only, no wire change. Spec: `design/kenai-pantallas/README.md` («Una sola burbuja en el círculo») and artboards 33, 33b, 33c. Plan: `odd/tasks/kenai-parallel-plan.md`, wave A (parallel with KN-22 and KN-34; its files are untouched by both). Sizing: ~540 authored lines, 2 work units. Replaces the KN-12 panel (already merged), which classified what goes to Kenai.

## Specs
- S1: «Dado que hay pedidos pendientes, entonces se ve **una** burbuja redonda en el borde con la insignia ámbar del total, sin pilas apiladas (artboard 33).»
- S2: «Dado que toco la burbuja, entonces se abre **un solo** listado con todos los pendientes y elegir uno abre su tarjeta (artboard 33).»
- S3: «Dado un permiso, entonces su tarjeta muestra el pedido completo con ✕ y ✓; ✕ deniega en la burbuja sin abrir Kenai y ✓ lleva a Kenai para la huella (artboards 33 y 33b).»
- S4: «Dado una pregunta larga, entonces la tarjeta crece con el enunciado, lo que se desplaza son las opciones, y la cabecera vuelve al listado con «1 de 3» y flechas arriba y abajo (artboard 33c).»
- S5: «Dado el icono «Ver en Kenai», entonces abre esa sesión en la app (artboard 33c).»
- S6: «Dado que no hay permiso de superposición, entonces los pedidos llegan como notificaciones normales y no se dibuja burbuja.»

## Tasks
- T1 (S1, S2, S4) `core/CirclePlan.kt` rewritten as a pure plan for one bubble: the total badge (amber, the whole total — no stack of per-request bubbles), the single list of pendings in a defined order, the position line «1 de 3» with the step to the next and the previous, and the content of one card (the full request, the option list that scrolls while the statement grows). Deny still resolves in the overlay for an approval the phone holds (`canDeny` today) and every other action is a handoff; the `Handoff` set keeps its shape, so no decision path is added (risk: none). Unit test `CirclePlanTest` rewritten: one bubble and its total, the list, «1 de 3» at the ends, the card content, reduced motion still honoured, and nothing that decides Allow or a question here.
- T2 (S1, S2) `ui/IslandOverlay.kt` — `CircleOverlay` (line ~476) draws the one round bubble on the edge, draggable, with the badge; tapping opens the single list; choosing a row opens its card (no stacked panels). Keep the existing plumbing: the island window, geometry, tap guard, permission policy and `safely {}`.
- T3 (S3) The approval card: the complete request with ✕ and ✓, ✕ through the existing `decide(fp, false)`, ✓ through the existing handoff (`onAllow`). No new decision code, no new frame.
- T4 (S4, S5) The question card: the statement grows and only the options scroll; the header goes back to the list, carries «1 de 3» and the up/down arrows, and the terminal icon («Ver en Kenai») opens that session through the app's deep link (`onOpen`/`onAnswer` wiring in `app/AppModel.kt`, wiring only).
- T5 (S6) Without the overlay permission nothing is drawn: the pendings keep arriving as normal notifications (`core/OverlayPolicy.kt` is not changed; the test asserts the bubble layer is never composed without the permission).
- T6 Device check: the draggable bubble over another app and «1 de 3» with three real pendings — NOT for the child, UNVERIFIED on a device until then.

## Allowed edit surfaces
app/src/main/kotlin/com/kenai/android/core/CirclePlan.kt, app/src/main/kotlin/com/kenai/android/ui/IslandOverlay.kt, app/src/main/kotlin/com/kenai/android/core/PendingPlan.kt (read only, unless the card needs a field it already has), app/src/main/kotlin/com/kenai/android/app/AppModel.kt (wiring only), app/src/main/res/values/strings.xml, app/src/main/res/values-es/strings.xml, i18n/app-strings.json, i18n/app-strings.es.json, app/src/test/kotlin/com/kenai/android/CirclePlanTest.kt, app/src/test/kotlin/com/kenai/android/IslandOverlayTest.kt, app/src/test/kotlin/com/kenai/android/IslandLookTest.kt, odd/tasks/kn-28-circulo-burbuja.md

## Open questions for the human (neutral Spanish)
- El listado de pendientes (S2): ¿se ordena por sesión o por antigüedad del pedido? El artboard 33 no lo dice y el plan de KN-12 los mostraba en el orden en que llegan.
- La burbuja es arrastrable en la app pero fija en el artboard. ¿Recuerda el borde y la altura donde la dejaste al cerrar Kenai, o vuelve siempre a su sitio?
- Confirmas que esta historia no permite ni responde nada dentro de la burbuja: ✕ deniega, ✓ abre Kenai para la huella, y responder una pregunta abre Kenai (KN-29 queda fuera).
- ¿Los permisos de Pi que solo llevan permitir o denegar se dibujan igual con ✕ y ✓, aunque no exista «permitir siempre»?

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Stories started in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34.
- L2 (child, implementation): T1–T5 done; T6 stays for the phone. `CirclePlan` is now one bubble (whole total), one list in arrival order and one card per pending; `CircleOverlay` draws the bubble (draggable, no memory of the drag, comes back to today's edge), the single list and the two cards — approval: safe request label with ✕/✓, ✕ through `decide(fp, false)`, ✓ through `notifier.openAllow`; question: whole statement, only the options scroll, every option and «Ver en Kenai» open that question (`onAnswer`). Header: back to the list, «1 de 3» and wrapping up/down. Nothing is drawn without the overlay permission (S6); the notices are untouched. `decide()` and the fingerprint path are untouched: Risk none holds.
  - Deviation (forced by existing guards): the approval card shows `SafeText.requestLabel` (action, and for a shell the program), not the raw command, because `SafeTextTest.noSurfaceThatIsSeenWithoutATapPrintsTheCommand` and `SheetsTest.homeDrawsTheCommandOnlyInsideTheRequestHero` forbid `.command` in `ui/IslandOverlay.kt`; the exact command stays behind the app's own «Show exact command» tap.
  - Deviation (layout): the card header is two rows so every icon keeps the project's 48 dp `Spacing.MIN_TOUCH`; the list and the cards keep today's 300 dp panel width, and the question's statement grows without any line cap.
  - Strings: `circle_title`, `circle_open` and `circle_allow` were dead and are gone; `circle_pending`, `circle_position`, `circle_back`, `circle_previous`, `circle_next`, `circle_view` and `circle_foot` are new (EN/ES, generated with the script).
  - Validation: `./gradlew --offline testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL, 1178 tests, 0 failed, 3 skipped; `node scripts/gen-strings.mjs --check` → OK.
  - **UNVERIFIED on device**: dragging the bubble over another app, «1 de 3» with three real pendings, and the height of a card with a long question.
