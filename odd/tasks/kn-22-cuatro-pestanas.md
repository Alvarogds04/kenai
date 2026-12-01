# kn-22-cuatro-pestanas
Release: 0.2. Story KN-22 (`📋 Backlog/Historias/KN-22.md`, still ❓ propuesta). Branch `feat/kn-22-cuatro-pestanas` off `release/0.2`, own worktree. Mode full-delegation, Kenai only, no wire change. Spec: `design/kenai-pantallas/35-navegacion-4-pestanas.html` (plus 20 for the counter and 44 for the no-detail state). Plan: `odd/tasks/kenai-parallel-plan.md`, wave A (parallel with KN-28 and KN-34; it goes before KN-24, which needs these navigation rules). Sizing: ~450 authored lines, 2 work units.

## Specs
- S1: «Dado cualquier pantalla, entonces la barra inferior tiene cuatro pestañas en el mismo orden y la misma forma: Inicio · Agents · Chat · Ajustes (artboard 35).»
- S2: «Dado que hay pedidos pendientes, entonces el contador aparece en Inicio y en ninguna otra pestaña (artboard 35; el contador se ve también en 20).»
- S3: «Dado que navego entre pestañas y entro en una pantalla hija, entonces la barra conserva forma y posición (artboard 35).»
- S4: «Dado que Agents todavía no tiene datos del motor, entonces la pestaña existe y dice qué falta, en vez de esconderse (artboard 35, y 44 para el estado sin detalle).»
- S5: «Dado el botón atrás del sistema, entonces vuelve a la pestaña de la que salí y no siempre a Inicio.»

## Tasks
- T1 (S1, S2, S5) `core/Navigation.kt` rewritten around the four tabs: `Tab` gains `AGENTS`, `Nav.tabs()` returns the fixed order Inicio · Agents · Chat · Ajustes, `tabOf` maps the new tab, `barVisible` keeps the same rule for the four roots and hides on the pages below, and `back` stops being a single parent pointer: it becomes per-tab, so the system Back returns to the tab the user came from (S5) and a child page returns to its own root. `BackHandler` in `MainActivity.kt` follows the new signature. Unit tests in `NavigationTest`: order, `tabOf`, bar visibility, the back path between tabs and from a child, and the restore rule for a saved screen. Continue: `core/ChatTab.kt` (`BarFit`) gains the four-item fit rule.
- T2 (S1) `ui/BottomBar.kt`: four items, no tab dropped when a badge exists, labels in one line at the largest font (`BarFit.itemWidthDp(screenWidthDp, 4)`), the count badge only on Home (S2). The bar keeps its form and position because it is the same composable on every root (S3) — no screen draws its own bar: check `ui/SessionScreen.kt`, `ui/QuestionScreen.kt`, `ui/DiagnosticsScreen.kt`, `ui/ScanScreen.kt` do not duplicate it, and report any that does instead of editing it here.
- T3 (S1) The Agents icon: `core/IconSpec.kt` gains `IconKind.AGENTS` (geometry on the 24 grid, drawn by `ui/DesignIcons.kt`), `BottomBar.icon()` maps it. `IconSpecTest` covers the new shape.
- T4 (S4) A minimal Agents tab: `Screen.AGENTS` in `Navigation.kt`, a new `ui/AgentsScreen.kt` that says what is missing — the engine does not send the `details`/`diffs` capabilities yet — instead of hiding the tab (artboards 35 and 44). The real list is KN-23; this screen must not invent data and must not read `sessions` fields the phone does not have. Copy in EN/ES through i18n.
- T5 (S3) `ui/SystemBars.kt` and `ScreenLayoutTest`: the status/navigation icon colours stay right for the new root screen and for the bar over it.
- T6 Device check: back gesture and the physical back button — NOT for the child, UNVERIFIED on a device until then.

## Allowed edit surfaces
app/src/main/kotlin/com/kenai/android/core/Navigation.kt, app/src/main/kotlin/com/kenai/android/core/ChatTab.kt, app/src/main/kotlin/com/kenai/android/core/IconSpec.kt, app/src/main/kotlin/com/kenai/android/ui/BottomBar.kt, app/src/main/kotlin/com/kenai/android/ui/DesignIcons.kt, app/src/main/kotlin/com/kenai/android/ui/AgentsScreen.kt (new), app/src/main/kotlin/com/kenai/android/ui/SystemBars.kt, app/src/main/kotlin/com/kenai/android/MainActivity.kt, app/src/main/res/values/strings.xml, app/src/main/res/values-es/strings.xml, i18n/app-strings.json, i18n/app-strings.es.json, app/src/test/kotlin/com/kenai/android/NavigationTest.kt, app/src/test/kotlin/com/kenai/android/IconSpecTest.kt, app/src/test/kotlin/com/kenai/android/ChatTabTest.kt, app/src/test/kotlin/com/kenai/android/ScreenLayoutTest.kt, app/src/test/kotlin/com/kenai/android/BottomBarOverSheetsTest.kt, odd/tasks/kn-22-cuatro-pestanas.md

## Open questions for the human (neutral Spanish)
- La pestaña Agents existe sin datos del motor (S4). ¿Qué frase quieres mientras tanto? La historia dice «dice qué falta» y el artboard 44 es el del detalle que la computadora no manda, no el de una pestaña vacía.
- «Vuelve a la pestaña de la que salí» (S5): ¿la pestaña recuerda también la pantalla hija en la que estaba (por ejemplo, el detalle de una sesión), o basta con volver a la raíz de esa pestaña?
- ¿La pestaña Agents va antes o después de tener datos reales del motor (KN-23)? La historia la pide ya.

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Stories started in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34.
