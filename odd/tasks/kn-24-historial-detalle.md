# kn-24-historial-detalle
Release: 0.2. Story KN-24 (`📋 Backlog/Historias/KN-24.md`, still ❓ propuesta). Branch `feat/kn-24-historial-detalle` off `release/0.2`, own worktree. Mode full-delegation, Kenai only, no wire change. Spec: `design/kenai-pantallas/27-historial.html` and `27b-historial-detalle.html`. Plan: `odd/tasks/kenai-parallel-plan.md`, wave D (parallel with KN-25; it needs KN-22's navigation rules merged first). Sizing: ~790 authored lines, 3 work units.

## Specs
- S1: «Dado una fila del historial, cuando la toco, entonces se abre el detalle con el pedido, la sesión y lo que elegí (artboard 27, que hoy no es un botón, hacia 27b).»
- S2: «Dado el detalle, entonces muestra agente, hora, resultado (permitido, denegado, elegido o vencido) y el mismo texto que se vio en el pedido (artboard 27b).»
- S3: «Dado una decisión cuyo pedido ya no está en el teléfono, entonces el detalle escribe «desconocido» en lo que falta y no inventa lo que se decidió (artboard 27b).»
- S4: «Dado que vuelvo del detalle, entonces la lista conserva la posición y el filtro.»
- S5: «Dado un historial vacío, entonces la pantalla lo dice con una frase, sin una lista en blanco.»

## Tasks
- T1 (S2, S3) Pure plan first: `core/HistoryDetail.kt` (new) turns one stored decision into what the detail shows — agent, hour, the outcome word, the request text, and a field that is `unknown` when the phone no longer holds it — with no guessing allowed (S3). Outcome words come from the existing `OutcomeKind` vocabulary of `core/DecisionOutcome.kt` (permitido / denegado / elegido / vencido) and every unmapped or missing value becomes `unknown`, never a default that looks like a decision. Unit test `HistoryDetailTest`: each outcome, a truncated command, a decision with no text, a decision with no agent, and no field ever invented.
- T2 (S2) The stored row grows what the detail needs: `Decision` in `core/UserSettings.kt` (line 115) gains the outcome kind and keeps the request text it already stores (`command`, capped at 120), and `DecisionLog` migrates the rows already on the phone (the format is `\u001E`-separated fields; an old row without the new field must still load, with `unknown` as its outcome — S3). `app/AppModel.kt:785` records the outcome it actually has when it writes the decision, and a question answered on the phone records `elegido` if the human approves that (open questions). Tests: `UserSettingsTest` (old row, new row, cap of 50), plus the recording path.
- T3 (S1, S4, S5) UI: move `HistoryScreen` out of `ui/SettingsScreens.kt` (line 272) into its own `ui/HistoryScreen.kt` without changing its behaviour first, then make every row a tappable target (`HistoryDays` grouping stays), add the detail and its route, and keep the list's position and grouping when coming back (S4). Empty history keeps saying it with one sentence (S5, the `history_empty` copy already exists). The detail route is `Screen.HISTORY_DETAIL` in `core/Navigation.kt` once KN-22's per-tab back rules are in, wired in `MainActivity.kt`; if the human prefers a sheet, the same detail composable is drawn by the sheet layer instead and `Navigation.kt` is not touched.
- T4 (S4) The list keeps its place: remember the last visible row and the day grouping across the trip to the detail (a `LazyListState` restore, plus the selected decision when the user returns), and say plainly if the list has no filter yet (see the open questions — there is none today).
- T5 Device check: a long request in the detail and coming back to the list — NOT for the child, UNVERIFIED on a device until then.

## Allowed edit surfaces
app/src/main/kotlin/com/kenai/android/core/HistoryDetail.kt (new), app/src/main/kotlin/com/kenai/android/core/UserSettings.kt, app/src/main/kotlin/com/kenai/android/core/DecisionOutcome.kt, app/src/main/kotlin/com/kenai/android/core/Navigation.kt, app/src/main/kotlin/com/kenai/android/ui/HistoryScreen.kt (new), app/src/main/kotlin/com/kenai/android/ui/SettingsScreens.kt, app/src/main/kotlin/com/kenai/android/ui/HomePanel.kt (the «Reciente» row only, if the shared row composable moves), app/src/main/kotlin/com/kenai/android/app/AppModel.kt (recording only), app/src/main/kotlin/com/kenai/android/MainActivity.kt, app/src/main/res/values/strings.xml, app/src/main/res/values-es/strings.xml, i18n/app-strings.json, i18n/app-strings.es.json, app/src/test/kotlin/com/kenai/android/HistoryDetailTest.kt (new), app/src/test/kotlin/com/kenai/android/UserSettingsTest.kt, app/src/test/kotlin/com/kenai/android/NavigationTest.kt, app/src/test/kotlin/com/kenai/android/HomePanelTest.kt, app/src/test/kotlin/com/kenai/android/ScreenLayoutTest.kt, odd/tasks/kn-24-historial-detalle.md

## Open questions for the human (neutral Spanish)
- Hoy solo se guardan las aprobaciones: responder una pregunta no deja fila en Actividad. El detalle dibuja «elegido», así que hay que decidir si esta historia empieza a guardar también las respuestas a preguntas, o si «elegido» queda sin usar por ahora.
- El detalle necesita el texto del pedido. El teléfono guarda hoy solo 120 caracteres del comando y nunca el enunciado de una pregunta: cuando falte, el detalle dirá «desconocido» (S3). ¿Te sirve así, o quieres que se guarde más texto (ocupa espacio en el teléfono y puede llevar algo privado)?
- ¿El detalle es una pantalla propia (vuelve con el botón atrás del sistema) o una hoja que sube sobre la lista? El artboard 27b no lo dice.
- «La lista conserva la posición y el filtro» (S4): hoy Actividad no tiene ningún filtro, solo grupos por día. ¿Añadimos un filtro en esta historia (permitido / denegado) o se entiende como «los mismos grupos de siempre»?

## Log
- L1 (human): «vamos en paralelo todo lo que necesites». Stories started in parallel on `release/0.2`: KN-19, KN-20, KN-21, KN-22, KN-24, KN-25, KN-26, KN-28, KN-34.
- L2 (coordinador): decisiones de las cuatro preguntas abiertas, tomadas con un criterio conservador y **abiertas al veto del humano**:
  1. Responder una pregunta **no** deja fila en Actividad en esta historia: solo se guardan las aprobaciones, como hoy. El tipo de
     resultado puede reservar el caso «elegido» por si el detalle ya lo dibuja, pero no se guarda nada nuevo para él.
  2. El texto guardado del pedido mantiene el tope de hoy, 120 caracteres, y no se guarda nada más (privacidad y espacio en el
     teléfono); cuando falte, el detalle escribe «desconocido» (S3).
  3. El detalle será una pantalla propia, que vuelve con el botón atrás del sistema (T3, unidad siguiente).
  4. No hay filtro nuevo en esta historia: «la lista conserva la posición y el filtro» (S4) son los mismos grupos por día de
     siempre (T4, unidad siguiente).
- L3 (WU1, T1 y T2; S2 y S3): el núcleo puro, sin UI, sin ruta y sin posición de lista (T3 y T4 no se tocaron).
  - `core/HistoryDetail.kt` (nuevo): `DetailOutcome` (allowed / denied / chosen / expired / unknown, con `stored` como palabra
    estable en disco, no el ordinal) y `HistoryDetail.of(Decision, zona)` → `HistoryDetailPlan` (agente, hora «14:41», resultado y
    el texto del pedido). Lo que falta sale `null` o `UNKNOWN`; la hora sin tiempo (`atMs <= 0`) también, para no decir «01:00».
    Nada se rellena: S3 se cumple en el único punto donde se decide qué se muestra.
  - `Decision` gana `outcome: DetailOutcome = DetailOutcome.UNKNOWN` al final (aditivo: las construcciones posicionales existentes
    siguen compilando) y `DecisionLog` escribe una sexta palabra al final de la fila y la lee.
  - Migración (riesgo alto, ítem 1), en una sola función `decode`, tolerante en ambos sentidos: **cinco** campos es la fila que
    escribió la versión anterior y se lee entera, con `outcome = UNKNOWN` (nunca `allowed`/`denied`: el teléfono no adivina);
    **seis** campos lee la palabra con `DetailOutcome.of`, y cualquier palabra que no sea exactamente una de las cuatro —vacía,
    `sending`, `failed`, con espacio de más, de otro idioma— es `UNKNOWN`. Cualquier otro número de campos, o un tiempo que no es un
    número, es una fila corrupta o a medio escribir: se descarta **esa** fila y las demás se leen igual. `add` sigue reescribiendo la
    lista como hoy (necesario para anteponer), y las filas viejas se reescriben con sus cinco campos intactos más la palabra vacía:
    no se pierde ni se cambia ningún dato, y al releer siguen en `UNKNOWN`.
  - `app/AppModel.kt`: al guardar la fila escribe `DetailOutcome.sent(allow)`, el resultado que esa decisión sí tiene (permitido o
    denegado según lo que se envió); nunca escribe `UNKNOWN` en una fila nueva. `CHOSEN` queda reservado y sin escritor (L2.1).
  - Textos: la copy no va en esta unidad. La palabra que lee la persona («permitido», «denegado», «elegido», «vencido»,
    «desconocido») se añade a `i18n/` en T3, cuando exista la pantalla que la dibuja; aquí solo el vocabulario, ya en español neutro
    en el KDoc. `node scripts/gen-strings.mjs --check` pasa sin cambios.
  - Pruebas: `HistoryDetailTest` (nuevo, 10) cubre cada palabra, la palabra inventada, texto y agente ausentes, el texto largo, la
    hora sin tiempo, la fila vacía y la zona horaria. `UserSettingsTest` (+93 líneas) usa como fixture **la serialización exacta de
    la versión anterior** copiada del `add` viejo (cinco campos, `1`/`0`, `\u001F` y `\u001E`): fila vieja leída entera con
    `UNKNOWN`, fila vieja intacta tras añadir una nueva, ida y vuelta de las cinco palabras, fila corrupta / corta / con campos de
    más / separador final, y el modelo escribiendo `DetailOutcome.sent(allow)`. 1349 pruebas, 0 fallos, 3 omitidas.
  - Verificación: `node scripts/gen-strings.mjs --check` → 0; `./gradlew --offline -q :app:testDebugUnitTest` → 0 (1349/0/3);
    `./gradlew --offline -q :app:assembleDebug` → 0. RED: la tarea de pruebas no compilaba (no existían `DetailOutcome` ni
    `Decision.outcome`), que es el fallo esperado del API nuevo; GREEN: todo verde. Diff: 349 líneas en total (193 en archivos
    existentes, de ellas 38 de este documento, y 156 en los dos nuevos), de las que 186 son pruebas.
  - UNVERIFIED on a device: que una fila escrita por la versión anterior de verdad esté en el teléfono y se lea al actualizar; en
    JVM solo se prueba con la cadena exacta que esa versión escribía.
- L4 (coordinador, decisión registrada): **el formato guardado baja de versión sin migración de vuelta**. El verificador independiente
  encontró que un build **sin** KN-24 (el lector anterior acepta exactamente cinco campos) oculta el historial guardado por este build
  —la fila de seis campos se descarta entera— y ese build lo borraría en su siguiente escritura. Se acepta: la app no está publicada,
  `versionCode` sigue en 2, y la unidad de release que nombre la versión 0.2.3 sube `versionCode` a 3, de modo que Android se niega a
  instalar un build viejo encima de uno nuevo. Esta unidad **no** cambia el formato guardado ni `versionCode`.
- L5 (WU2, T3; S1, S4, S5): la lista y su detalle.
  - `ui/SettingsScreens.kt` pierde `HistoryScreen` y `ui/HistoryScreen.kt` (nuevo) la recibe **sin cambiar su comportamiento ni su
    copy**: mismo nombre, misma firma más `onOpen: (Decision) -> Unit`, mismo `HistoryDays.group`, mismo `history_empty`, misma
    «Borrar el historial». La fila se factoriza en `HistoryRow` (privada) y pasa a ser un objetivo: el alto entero de la fila (56 dp,
    por encima de `Spacing.MIN_TOUCH`) es `clickable(role = Role.Button)` y abre su decisión, con el chevron de 18 dp del artboard 27.
    La fila «Reciente» de Inicio no se tocó: es otro composable (`RecentPanel`).
  - `HistoryDetailScreen` (en el mismo archivo nuevo, artboard 27b): se dibuja **solo** desde `HistoryDetail.of`, con el panel de
    quien/cuándo y la palabra del resultado en un chip, y «Qué te pidió» con el texto guardado del pedido. Lo que el teléfono ya no
    tiene sale `null` en el plan y la pantalla escribe «desconocido» en su lugar (S3): no hay caja vacía, no hay `?: ""`, y el color
    del resultado —verde permitido, rojo denegado, tinta tenue para lo que no se puede colocar— tampoco adivina. Nada se deriva de
    `allowed`.
  - `core/Navigation.kt`: `Screen.HISTORY_DETAIL` (hija de la lista, pestaña Ajustes, sin barra). `Nav.back` la sube **a la lista**,
    no a Ajustes, y la lista conserva su propia vuelta. `Nav.detailOrList(screen, decisionPresent)` es la regla pura de que el detalle
    solo existe mientras la decisión siga en el registro.
  - `MainActivity`: `historyAtMs` recuerda **cuándo** fue la decisión abierta (nunca su texto), se guarda en el bundle y se **vuelve
    a buscar en el registro** (`selectedDecision()`); si ya no está —historial borrado, fila empujada fuera— se dibuja la lista, nunca
    una tarjeta de nada. `Nav.restore` no cambió: la llamada que `ConfigChangeTest` fija se dejó intacta y la regla nueva entra por la
    línea siguiente.
  - **Lista de seguridad (cambio deliberado, solo estrecha)**: `core/SecureScreens.kt` añade `Screen.HISTORY_DETAIL`, porque el
    detalle muestra el texto del pedido; la lista del historial sigue **visible** en capturas (dibuja frases, no el comando). Con su
    prueba en `SecureScreensTest`.
  - Copy en español neutro por `i18n/`: `history_detail_title` («Detalle»), `history_detail_request` («Qué te pidió»),
    `history_unknown` («Desconocido») y las cuatro palabras `history_outcome_allowed/denied/chosen/expired`
    («Permitido/Denegado/Elegido/Vencido»); `node scripts/gen-strings.mjs` regeneró los dos `strings.xml`, sin editar a mano.
  - Pruebas: `HistoryScreenTest` (nuevo, 7) fija el archivo propio, la fila tocable, el plan de core como única fuente, que ningún
    campo se dibuja vacío y las cinco palabras; `NavigationTest` (+2, y `HISTORY_DETAIL` en las listas de pantallas hijas),
    `SecureScreensTest` (+1, el detalle se oculta y la lista no). 1359 pruebas, 0 fallos, 3 omitidas.
  - Verificación: `node scripts/gen-strings.mjs --check` → 0; `./gradlew --offline -q :app:testDebugUnitTest` → 0 (1359/0/3);
    `./gradlew --offline -q :app:assembleDebug` → 0. RED: la tarea de pruebas no compilaba (`Screen.HISTORY_DETAIL`, la firma nueva de
    `HistoryScreen` y las claves `history_*` no existían); GREEN: todo verde. Diff: 510 líneas (258 en archivos existentes, de las
    que 120 son el movimiento íntegro de `HistoryScreen`, y 252 en los dos nuevos, 96 de ellas de pruebas) más estas líneas del
    registro: el peso está en mover la pantalla (120) y en el archivo nuevo con la lista y el detalle (156), no en lógica nueva.
  - UNVERIFIED on a device: un pedido largo en el detalle y la vuelta a la lista (T5).
- L6 (WU3, T4; S4, más la advertencia de las revisiones nativas R1-001 / R2-001 / R3-001): la vuelta del detalle deja la lista donde
  estaba, y el detalle deja de poder abrir la decisión de al lado.
  - **La lista conserva el sitio.** `HistoryScreen` deja de recordar su propio `LazyListState` y lo **recibe** (`state: LazyListState`):
    el estado vive en `setContent`, por encima del `when (screen)` cuya rama desaparece al abrir el detalle, y por dentro es un
    `rememberSaveable`, así que también sobrevive a un cambio de configuración. Se conserva la fila **y** su desplazamiento dentro de
    ella porque no se toca el `LazyColumn` mientras quepa; solo se recoloca cuando el registro cambió por debajo.
  - **Si el registro cambió mientras tanto** (una decisión nueva, o el historial borrado) la lista nunca pide una fila que ya no está:
    `HistoryPlace.of(fila, filas)` (core, pura) recorta el sitio a lo que existe y un `snapshotFlow` sobre `layoutInfo` lo aplica solo
    cuando hace falta. El `LazyColumn` ya no puede quedar fuera de rango, y no se mueve cuando no hay nada que recortar.
  - **No hay filtro** en esta historia (decisión L2.4): «la lista conserva la posición y el filtro» son los mismos grupos por día de
    siempre (`HistoryDays.group`, sin tocar), no se añadió ningún filtro ni copy nueva.
  - **La identidad de la decisión abierta** (advertencia, riesgo de atribución): `atMs` no es único y dos decisiones del mismo
    milisegundo abrían las dos la primera —el detalle podía enseñar el pedido y el resultado de la otra—. `core/HistoryDetail.kt` gana
    `DecisionSlot(atMs, sameMs)`: el milisegundo **más** cuál de las filas de ese milisegundo es, contada en el orden del registro
    (más nueva primero, que es como `DecisionLog.add` antepone). `DecisionSlot.of(decisions, d)` la calcula al tocar la fila y
    `HistoryDetail.select(decisions, slot)` la busca otra vez en el registro, como antes: si la fila ya no está —borrada, empujada
    fuera— devuelve `null` y sale la lista, nunca la vecina. El ordinal es estable porque las filas del mismo milisegundo son
    contiguas y lo que se cae es siempre el final del registro.
  - **El formato guardado no se toca** (L4): ni `DecisionLog`, ni `Decision`, ni `versionCode`. Lo único que cambia de forma es el
    **estado guardado de la actividad**: `KEY_HISTORY` lleva `historiaSlot?.stored()` (`«atMs:sameMs»`) en vez del tiempo solo. Ante
    cualquier otra cosa —la cadena del build anterior, vacía, negativa, de tres partes— `DecisionSlot.read` devuelve `null` y se ve la
    lista. La línea `Nav.restore(...)` que fija `ConfigChangeTest` quedó **verbatim**; `Nav` no se tocó.
  - Pruebas: `HistoryDetailTest` +5 (dos decisiones del mismo milisegundo abren cada una lo suyo, una selección cuya fila se fue no
    cae en la vecina, una decisión que no está en el registro no tiene sitio, ida y vuelta del sitio guardado y las cadenas rotas, y
    el recorte del sitio de la lista); `HistoryScreenTest` +1 (el sitio se recibe, se recuerda por encima de la rama que desaparece, se
    recorta y se guarda y restaura en la misma clave) y una guarda **actualizada, no debilitada**: la que fijaba `firstOrNull { it.atMs
    == at }` ahora fija `HistoryDetail.select(model.decisions, historySlot)` *y* que la búsqueda por el tiempo solo ya no existe. 1365
    pruebas, 0 fallos, 3 omitidas.
  - Verificación: `node scripts/gen-strings.mjs --check` → 0; `./gradlew --offline -q :app:testDebugUnitTest` → 0 (1365/0/3);
    `./gradlew --offline -q :app:assembleDebug` → 0. RED: la tarea de pruebas no compilaba (`DecisionSlot`, `HistoryPlace` y
    `HistoryDetail.select` no existían); GREEN: todo verde. Diff: 180 líneas (165 añadidas, 15 quitadas) más estas del registro; el
    peso está repartido: 52 en el núcleo (sitio e identidad), 34 en la actividad, 19 en la pantalla y 75 en las pruebas.
  - UNVERIFIED on a device (T5): desplazar la lista, abrir una fila, volver y girar el teléfono; en JVM solo se prueba la regla pura,
    el estado guardado y que el código está cableado así.
