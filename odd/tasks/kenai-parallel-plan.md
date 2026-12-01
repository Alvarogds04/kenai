# kenai-parallel-plan
Release: 0.2. Planning document for the nine stories the human approved starting in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34 (L1). It maps the code each story touches in this worktree, builds the conflict matrix, proposes the waves, sizes the work in authored lines and lists what only the human can provide. Every story has its own `odd/tasks/kn-NN-<slug>.md` with its Specs, Tasks, Allowed edit surfaces and Log.

## Inputs read
- Stories: `/home/alvaro/Apps/koda/vault/📋 Backlog/Historias/KN-{19,20,21,22,24,25,26,28,34}.md` (read only; all nine are still ❓ propuesta in the vault, so each document's facts are the draft's, not an approved spec).
- Design: `/home/alvaro/Apps/kenai/repo/design/kenai-pantallas/README.md` and the artboards each story names (10-14, 19, 20, 26, 27, 27b, 31, 32, 33, 33b, 33c, 35, 01, 08, 40-45).
- Way of working: `/home/alvaro/Apps/kenai/AGENTS.md` — ODD, test-first, work-unit commits of ~400 lines, RDD native review per commit, no money.
- Code: this checkout (`~/Apps/kenai/worktrees/release-0.2`, clean tree, branch `release/0.2` at `a9faea2`) and the Logs of `odd/tasks/kn-11-pendientes.md`, `kn-12-circulo.md`, `kn-13-widgets.md`, `kn-15-chat-v2.md`.

## Story inventory

| Story | Branch (off `release/0.2`) | Wave | Authored lines | Units |
| --- | --- | --- | --- | --- |
| KN-19 español neutral | `feat/kn-19-espanol-neutral` | B | ~120 | 1 |
| KN-20 chat shell | `feat/kn-20-chat-shell` | C | ~950 | 3 |
| KN-21 marcas por agente | `feat/kn-21-marcas-agente` | C | ~570 | 3 |
| KN-22 cuatro pestañas | `feat/kn-22-cuatro-pestanas` | A | ~450 | 2 |
| KN-24 historial detalle | `feat/kn-24-historial-detalle` | D | ~790 | 3 |
| KN-25 licencias | `feat/kn-25-licencias` | D | ~430 | 2 |
| KN-26 retirar widgets | `feat/kn-26-retirar-widgets` | E | ~340 (+~1200 removed) | 3 |
| KN-28 círculo una burbuja | `feat/kn-28-circulo-burbuja` | A | ~540 | 2 |
| KN-34 limpieza de avisos | `feat/kn-34-limpieza` | A | ~260 (+~600 removed) | 2 |

Each story gets its own worktree, created under `~/Apps/kenai/worktrees/<slug>` from `release/0.2` (workspace rules: Herdr, sibling of the coordinator's workspace, never under `/tmp`; a worktree that uses CodeGraph needs its own `.codegraph/` index). No branch is pushed until the coordinator integrates it.

## Code map per story
Paths are repository-relative to `repo/`. Shared files are marked with `*`.

**KN-19 español neutral** — `i18n/app-strings.es.json`*, `i18n/app-strings.json`*, `app/src/main/res/values-es/strings.xml`*, `app/src/main/res/values/strings.xml`*, `core/Words.kt`*, `core/RetiredWidgets.kt`*, `ui/ChatScreen.kt`*, plus the tests that pin the Spanish copy (`HomeTextTest`, `QuestionFlowTest`, `WordsTest`, `IslandOverlayTest`) and a new neutral-Spanish guard test.

**KN-20 chat shell** — `ui/ChatScreen.kt`*, `ui/SettingsScreens.kt`*, `core/ChatTab.kt`* (`ChatHeader` and `BarFit`), `core/ChatConversations.kt`, `core/ChatSearch.kt`, `core/ChatComposerState.kt`, `core/ChatActions.kt`, `core/UserSettings.kt`*, `core/Tokens.kt`, new `core/ChatDrawer.kt`, new `core/ChatTextSize.kt`, `app/AppModel.kt` (wiring), strings*.

**KN-21 marcas por agente** — new `core/BrandMarks.kt`, `core/Pills.kt`, `core/IconSpec.kt`, `core/ActivityPlan.kt`*, `core/WidgetData.kt`*, new `ui/BrandMark.kt`, `ui/DesignIcons.kt`, `ui/HomePanel.kt`, `ui/SessionScreen.kt`, `ui/Sheets.kt`, `ui/RequestHero.kt`, `app/GlanceWidget.kt`, `res/layout/widget_glance.xml`*, `res/layout/widget_preview_glance.xml`*, `res/drawable/`, `assets/licenses/NOTICES.txt`*, strings*.

**KN-22 cuatro pestañas** — `core/Navigation.kt`*, `core/ChatTab.kt`* (`BarFit`), `core/IconSpec.kt`, `ui/BottomBar.kt`, `ui/DesignIcons.kt`, new `ui/AgentsScreen.kt`, `ui/SystemBars.kt`, `MainActivity.kt`*, strings*.

**KN-24 historial detalle** — new `core/HistoryDetail.kt`, `core/UserSettings.kt`* (`Decision`, `DecisionLog`), `core/DecisionOutcome.kt`, `core/Navigation.kt`*, new `ui/HistoryScreen.kt` (moved out of `SettingsScreens.kt`*), `ui/SettingsScreens.kt`*, `ui/HomePanel.kt` (the shared «Reciente» row, only if it moves), `app/AppModel.kt`* (recording), `MainActivity.kt`*, strings*.

**KN-25 licencias** — `core/Licences.kt`, `ui/LicencesScreen.kt`, `assets/licenses/NOTICES.txt`*, `Attribution.kt` (read), strings*.

**KN-26 retirar widgets** — `AndroidManifest.xml`*, `app/WidgetHub.kt`, `app/{Solo,StatusPill,List,WaitingAlert,Today,Mood}Widget.kt`, `app/RetiredWidgetCard.kt`, `res/xml/kenai_{solo,pill,list,alert,today,mood}_widget_info.xml`*, `res/layout/widget_{solo,pill,list,alert,today,mood,retired}.xml`* and their previews, `res/drawable/widget_preview_image_*`*, `core/RetiredWidgets.kt`*, `ui/SettingsScreens.kt`*, strings*.

**KN-28 círculo una burbuja** — `core/CirclePlan.kt`, `ui/IslandOverlay.kt` (`CircleOverlay`), `app/AppModel.kt`* (overlay wiring only), strings*.

**KN-34 limpieza** — `res/layout/widget_{list,alert,today,mood}.xml`*, `res/drawable/widget_stripe.xml`, `core/WidgetData.kt`*, `core/Words.kt`*, strings*, plus the widget tests.

## Conflict matrix
`✕` = the story edits that file; the right-hand column is the order that removes the conflict.

| Shared file | Stories | Who goes first |
| --- | --- | --- |
| `i18n/app-strings.json`, `i18n/app-strings.es.json`, `res/values/strings.xml`, `res/values-es/strings.xml` | all nine | Never two unmerged siblings. Inside a wave the merge order is the wave order and each branch rebases onto the merged `release/0.2` before its own merge. Keys are grouped by feature prefix (`tab_*`, `chat_*`, `circle_*`, `widget_*`), so the hunks rarely overlap; the generated XML is regenerated, never hand-merged. |
| `core/Words.kt` | KN-19, KN-34 | KN-34 (deletes dead entries) → KN-19 (translates the survivors). |
| `core/RetiredWidgets.kt` | KN-19, KN-26 | KN-19 (neutral copy) → KN-26 (rewrites or retires the table). |
| `core/ChatTab.kt` | KN-22 (`BarFit` for four items), KN-20 (`ChatHeader`) | KN-22 → KN-20. |
| `core/UserSettings.kt` | KN-20 (text-size choice), KN-24 (`Decision` outcome) | Different regions, same file: waves C then D. |
| `core/Navigation.kt` | KN-22 (four tabs, per-tab Back), KN-24 (`HISTORY_DETAIL`) | KN-22 → KN-24. |
| `MainActivity.kt` | KN-22 (`BackHandler`, tab wiring), KN-24 (detail route) | KN-22 → KN-24. |
| `ui/SettingsScreens.kt` | KN-20 (text-size row), KN-24 (`HistoryScreen` moves out), KN-26 (Widgets section) | Waves C → D → E, in that order. |
| `ui/ChatScreen.kt` | KN-19 (`chat_note`), KN-20 (rebuild of header/composer/drawer) | KN-19 → KN-20. |
| `core/WidgetData.kt` | KN-34 (four dead fields), KN-21 (brand id per row), KN-26 (only if a field dies with a widget — not in its scope) | KN-34 → KN-21 → KN-26. |
| `core/ActivityPlan.kt` | KN-21 (seal per row); KN-26 does not edit it | — |
| `res/layout/widget_*.xml`, `res/xml/*_widget_info.xml`, `AndroidManifest.xml` | KN-34 (dead layouts), KN-21 (`widget_glance`), KN-26 (receivers and picker) | KN-34 → KN-21 → KN-26. |
| `assets/licenses/NOTICES.txt` | KN-21 (CC0 notice), KN-25 (the table cannot contradict the file) | KN-21 → KN-25. |
| `app/AppModel.kt` | KN-28 (circle wiring), KN-24 (recording decisions) | Waves A and D — no overlap in time. |
| Tests: `WidgetPreviewTest`, `WidgetButtonsTest` | KN-21, KN-26, KN-34 | KN-34 → KN-21 → KN-26. |
| Tests: `WordsTest` | KN-19, KN-34 | KN-34 → KN-19. |
| Tests: `NavigationTest` | KN-22, KN-24 | KN-22 → KN-24. |
| Tests: `UserSettingsTest` | KN-20, KN-24 | Waves C → D. |

Surfaces that are genuinely private to one story (no other story in the nine touches them): `ui/IslandOverlay.kt` and `core/CirclePlan.kt` (KN-28), `ui/ChatScreen.kt` alone in wave C (KN-20), `core/BrandMarks.kt` + `ui/BrandMark.kt` + `app/GlanceWidget.kt` (KN-21), `ui/BottomBar.kt` + `core/IconSpec.kt` (KN-22), `core/HistoryDetail.kt` + `ui/HistoryScreen.kt` (KN-24), `core/Licences.kt` + `ui/LicencesScreen.kt` (KN-25), the widget classes and provider XMLs (KN-26), `ui/SystemBars.kt` (KN-22).

## Waves

**Wave A — three in parallel, no shared code file between them (only the string catalogue).**
1. KN-34 (`feat/kn-34-limpieza`) — dead widget layouts, `WidgetData` fields, dead words. Nothing visible changes.
2. KN-28 (`feat/kn-28-circulo-burbuja`) — `CirclePlan` + `IslandOverlay` + overlay wiring.
3. KN-22 (`feat/kn-22-cuatro-pestanas`) — `Navigation`, `BottomBar`, `IconSpec`, Agents stub, `MainActivity`.

Integration order inside the wave: KN-34 → KN-28 → KN-22, each rebased on the merged branch before its own merge. Why these three: KN-34 and KN-22 share no file; KN-28 touches only the overlay and the circle plan; the three string sets (`widget_*` deletions, `circle_*`, `tab_*`) sit in different regions of the JSON.

**Wave B — KN-19 alone (`feat/kn-19-espanol-neutral`).**
It rewrites the Spanish catalogue end to end (39 resource keys, 6 `Words` lines, one `chat_note` removal) and edits `Words.kt`, which KN-34 has just shrunk. Nothing else can run beside it without fighting over `app-strings.es.json`. It goes before KN-20 so the rebuilt chat never carries the voseo, and before KN-26 so the retired-widget copy is already neutral when it is rewritten.

**Wave C — two in parallel.**
4. KN-20 (`feat/kn-20-chat-shell`) — chat header/composer/drawer, chat text size, settings row.
5. KN-21 (`feat/kn-21-marcas-agente`) — brand marks in screens and in the widget, licence notice.

They share only strings: KN-20 works in `ui/ChatScreen.kt`, the chat core, `Tokens`, `UserSettings` and `SettingsScreens`; KN-21 in `Pills`, the new brand modules, the agent rows, `GlanceWidget` and `NOTICES.txt`. KN-21 must be merged before KN-26 (the widget still exists to carry the seal) and before KN-25 (the notice line).

**Wave D — two in parallel.**
6. KN-24 (`feat/kn-24-historial-detalle`) — history detail, decision outcome, route.
7. KN-25 (`feat/kn-25-licencias`) — licence table and screen.

They share only strings and they both need earlier waves: KN-24 needs KN-22's navigation rules (`HISTORY_DETAIL`) and KN-19's copy; KN-25 needs KN-21's notice line. KN-24 and KN-25 touch no common Kotlin file.

**Wave E — KN-26 alone (`feat/kn-26-retirar-widgets`).**
8. KN-26 — removes the six receivers from the manifest and the picker, rewrites `RetiredWidgets` and the Settings section, and deletes the widget classes. It is last on purpose: it needs KN-34's dead layouts gone, KN-21's seal already in the surviving widget, and KN-19's copy; it is the only irreversible change in the set (a placed widget disappears for good) and it deserves a wave of its own with nothing else in review.

Sequence summary: KN-34 → KN-19, KN-34 → KN-26, KN-19 → KN-20, KN-19 → KN-26, KN-22 → KN-20 (`ChatTab`), KN-22 → KN-24, KN-21 → KN-25, KN-21 → KN-26.

## Sizing in authored lines, and the units that may exceed 400
Authored lines are the lines a reviewer has to read as new behaviour (tests included), not deletions. A work unit is one commit with its own native review.

| Story | Unit | Content | Lines |
| --- | --- | --- | --- |
| KN-19 | WU1 | guard test + 39 keys + 6 `Words` lines + `chat_note` removal + the four pinned tests | ~120 |
| KN-20 | WU1 | `ChatDrawer` + `ChatTextSize` + `UserSettings` + `Tokens` + tests | ~340 |
| KN-20 | WU2 | shared header + composer across the five chat states | ~350-450 (**risk**) |
| KN-20 | WU3 | drawer UI + rename/delete + 5 s notice | ~285 |
| KN-21 | WU1 | `BrandMarks` + three paths + tests | ~240 |
| KN-21 | WU2 | `BrandMark` + the four agent rows | ~185 |
| KN-21 | WU3 | widget seal + licence notice + previews | ~140 |
| KN-22 | WU1 | `Navigation` + `IconSpec.AGENTS` + `BarFit` + tests | ~260 |
| KN-22 | WU2 | `BottomBar` + `AgentsScreen` + `MainActivity` + strings | ~190 |
| KN-24 | WU1 | `HistoryDetail` plan + tests | ~220 |
| KN-24 | WU2 | `Decision` outcome + migration + recording | ~240 |
| KN-24 | WU3 | move `HistoryScreen`, tappable rows, detail, route, position | ~330 (**risk** during the file move) |
| KN-25 | WU1 | `Licences` table + tests | ~180 |
| KN-25 | WU2 | the screen as artboard 31 + strings | ~270 |
| KN-26 | WU1 | remove Solo + StatusPill | ~120 (+~500 removed) |
| KN-26 | WU2 | remove the four shells + retired card + Settings copy | ~150 (+~700 removed) |
| KN-26 | WU3 | `RetiredWidgets` rewrite + picker section + tests | ~130 |
| KN-28 | WU1 | `CirclePlan` bubble/list/card + tests | ~260 |
| KN-28 | WU2 | `IslandOverlay` bubble + list + cards (**risk**) | ~280 |
| KN-34 | WU1 | delete four layouts + stripe, repair the widget tests | ~140 |
| KN-34 | WU2 | four `WidgetData` fields + `Words` + tests | ~120 |

How to split the three units that may pass 400:
- **KN-20 WU2** — split into (a) the shared header (model pill, «Conversaciones» icon, `contentDescription`) used by the five states and (b) the shared composer with its toast. Two commits, each with its own review; the header must land first because the composer sits under it.
- **KN-24 WU3** — split into (a) a pure move of `HistoryScreen` from `ui/SettingsScreens.kt` to `ui/HistoryScreen.kt` with no behaviour change (the diff is large only because the file moves) and (b) tappable rows + detail + route. Do not mix the move with the behaviour.
- **KN-28 WU2** — split into (a) the bubble and the single list, (b) the approval and question cards with the «1 de 3» header. `IslandOverlay.kt` is 639 lines today, so each half keeps the diff reviewable.
- **KN-21 WU1** — if the three path data sets are long, land the bundled assets first and the `core/BrandMarks.kt` mapping with its test second.

Deliberately not a unit: any commit that mixes a shared file's change with another story's. RDD applies to every unit (native review per commit, whatever the risk tier).

## Findings from the code that change scope (evidence, not decisions)
- **KN-20, rename:** the wire has `chatDelete` (`link/Protocol.kt:209`) and no rename frame. Rename needs an engine change or a phone-only name. Open question.
- **KN-20, text size:** today `TypeScale.BODY` is 15 sp and the story's «Pequeño» body is 14 px, so the factory value shrinks the chat copy. It is a visible change and the story asks for it explicitly.
- **KN-21, initials:** there are no initials anywhere in the UI today (no `take(1)`, no letter avatar); rows show a state dot and a name. The story's «replace the initials» is therefore an addition beside the dot. The state colour and Koda stay untouched.
- **KN-21, licence:** `NOTICES.txt` already lists ZXing 3.5.3 (Apache-2.0) and AndroidX/Compose/CameraX/Kotlin; the brand marks add a CC0 notice, not a new library.
- **KN-22, `BarFit`:** the bar's fit rule lives in `core/ChatTab.kt` (line 63) and is written for three items; four items need the rule plus its test.
- **KN-22, back:** `Nav.back` today is a single parent pointer (`HISTORY → SETTINGS`, everything else → `HOME`), so «vuelve a la pestaña de la que salí» is a real rewrite, not a parameter.
- **KN-24, history data:** `Decision` stores `agent`, `tool`, `command` (120 chars), `allowed` and `atMs` only (`core/UserSettings.kt:115`). There is no outcome kind, no question text, and no answered-question row at all — answers are not recorded today (`AppModel.kt` records only approvals, line 785). S2's «elegido» needs new recording; S3's «desconocido» covers the rest.
- **KN-24, filter:** `HistoryScreen` has no filter, only day groups (`HistoryDays`), so S4's «el filtro» has nothing to preserve yet.
- **KN-24, file:** the story names `ui/HistoryScreen.kt`, which does not exist — the screen lives inside `ui/SettingsScreens.kt` (line 272). Moving it is part of the story.
- **KN-25, table:** the licences data the app already ships is the three assets files; SPDX ids and versions per library are not written anywhere yet, so S2 needs data that does not exist in code today.
- **KN-26, usage widget:** the plan-usage widget today is the single ring (`UsageRingWidget`); the 2×2 and 4×4 arrive in KN-27. S3's «Uso del plan» therefore cannot mean the artboard 08/05 widget yet.
- **KN-26/34 overlap:** KN-13's Log left the dead layouts and the four `WidgetContent` fields for a follow-up, and the receivers for the retirement story. That is exactly KN-34 (T1, T2) then KN-26 (T1, T2), which is why they are in different waves.
- **Strings:** `i18n/*.json` is the source of truth and `res/values*/strings.xml` is generated by `scripts/gen-strings.mjs`; `LocalesTest` fails when a key exists in one locale and not the other or when the generated file is stale.

## What only the human can provide or decide
Neutral Spanish, one line per story; each story document repeats its own at length.

- **KN-19** — «¿El aviso de la clave de API se borra o se muda a Diagnóstico? ¿«acá» pasa a «aquí»? Lectura final en el teléfono.»
- **KN-20** — «¿El cajón reemplaza a la hoja de conversaciones? ¿Renombrar espera al motor o es un nombre solo del teléfono? ¿Aceptas que el texto por defecto sea más pequeño?»
- **KN-21** — «La revisión de las guías de marca de Anthropic, OpenAI y Google es tuya y hace falta antes de publicar. ¿Solo Claude, Codex y Gemini llevan sello? ¿Dónde va la nota CC0?»
- **KN-22** — «¿Qué frase dice la pestaña Agents mientras no hay datos? ¿La pestaña recuerda su pantalla hija al volver atrás? Prueba del gesto de atrás en el teléfono.»
- **KN-24** — «¿Guardamos también las respuestas a preguntas? ¿Más texto del pedido? ¿Detalle como pantalla o como hoja? ¿Hace falta un filtro nuevo?»
- **KN-25** — «¿Tabla a mano o generada? ¿Quién fija los identificadores SPDX y las versiones? ¿Quién escribe «cómo contribuir» y quién es el titular del aviso MIT?»
- **KN-26** — «¿Confirmas que la ventana de migración ya pasó y que la instancia colocada se pierde para siempre? ¿Junto con KN-34 o en la siguiente versión? ¿Se retira también el anillo único? Prueba en un lanzador real.»
- **KN-28** — «¿Orden por sesión o por antigüedad? ¿La burbuja recuerda dónde la dejaste? Confirmar que aquí no se decide nada fuera de Kenai. Prueba de arrastre en el teléfono.»
- **KN-34** — «¿KN-26 en la misma versión? ¿Alguna frase de `Words.kt` que quieras conservar antes de que se borre?»

Assets the human has to supply or approve: the three brand SVG paths and the Simple Icons version (KN-21), the brand-guideline review (KN-21), the SPDX/version list and the contribution line (KN-25), the Agents empty-state copy (KN-22), and the neutral-Spanish register decisions (KN-19).

## Validation per story (same for all, exact commands)
- `node scripts/gen-strings.mjs --check` — every story that edits `i18n/` (all nine except KN-22's icon-only change, which still adds strings; run it anyway).
- `./gradlew --offline -q :app:testDebugUnitTest` — the unit suite, which is how `odd/tasks/kn-13-widgets.md` verified its units. Focused classes run inside it; there is no per-class gradle filter documented in this repo.
- `./gradlew --offline -q :app:assembleDebug` — for the stories that change resources or the manifest (KN-21, KN-22, KN-25, KN-26).
- Device items stay **UNVERIFIED on a device** until the human reads them on the A065 / Nothing OS phone.

Merge gate per story: its acceptance criteria met, the touched suites green locally on Linux, every work unit's native review approved (RDD, always), and every device-only item named as UNVERIFIED. Nothing is pushed or merged by a child; the coordinator integrates into `release/0.2` in wave order.

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Starts the nine stories in parallel on `release/0.2` as `feat/kn-NN-<slug>` branches, one worktree each, with this matrix deciding the waves.
