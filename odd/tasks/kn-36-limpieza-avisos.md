# KN-36 · Close the non-blocking advisories of KN-20, KN-21, KN-24, KN-25 and KN-26
Release: 0.2.3. Story: `~/Apps/koda/vault/📋 Backlog/Historias/KN-36.md` (approved by the human on 3 Dec). Risk: none unless a fix would change visible behaviour or a stored format (then stop and ask).

## Specs
- S1: «Dado el aviso R3-001 de KN-21, entonces hay una prueba de pintado de un sello de marca que falla si el sello cambia.» Source: the Log of `odd/tasks/kn-21-marcas-agente.md` (review advisory R3-001).
- S2: «Dado KN-25, entonces la sección 1 de la tabla de licencias se quita por posición y no por igualdad de texto, la guardia de fuente no depende del formato del archivo y la hoja de licencias tiene una prueba de interacción.» Source: the Log of `odd/tasks/kn-25-licencias.md` (L4 and the WU2 review advisories).
- S3: «Dado KN-24, entonces dos entradas del historial con el mismo milisegundo no se reordenan al anteponer, y la posición de la lista también se conserva al volver desde Ajustes.» Source: the Log of `odd/tasks/kn-24-historial-detalle.md`.
- S4: «Dado KN-20, entonces un nombre de más de 60 caracteres tiene su comportamiento fijado, `current()` queda documentada y renombrar y el tamaño del texto tienen pruebas de comportamiento.» Source: `odd/tasks/kn-20-chat-shell.md` Log lines 94, 95 and 105 (`ChatTitles.kt:51-52`, `LinkEpoch.kt:18-19`, the text-size setting covered only by source guards).
- S5: «Dado KN-26, entonces los comentarios de `core/WidgetData.kt` y `core/Words.kt` que nombran «Aprobaciones pendientes» dejan de hablar de un widget que ya no existe.» (`WidgetData.kt` ~79, ~199, ~319; `Words.kt` ~78.)
- S6: «Dado que cada aviso se cierra, entonces la suite queda verde, ninguna prueba se desactiva y los avisos que se decidan no hacer quedan explicados uno a uno.»

## Tasks
- T1 (S1) seal render test — one writer, one unit with T2-T5 (all small, no visible change), **DONE** in `828cb13`, plus `b10dfd6` for the review fix (R3-001, the side comes from the measured canvas); the on-device pixels stay UNVERIFIED (KN-21 T6)
- T2 (S2) licences advisories — **DONE** in `828cb13`; the tap and the sheet's paint stay EXPLAINED (they need the Compose rule, no dependency added)
- T3 (S3) history advisories (if the ordinal fix would change the stored format or visible order, STOP and ask) — **DONE** in `828cb13`: the list keeps its place; the same-millisecond ordinal is left explained as option (c)
- T4 (S4) chat advisories — **DONE** in `828cb13`; the drawn text size stays EXPLAINED (it needs the Compose rule)
- T5 (S5) stale comments — **DONE** in `828cb13`

## Log
- L1 (human, 3 Dec, through Koda-Coord): «que terminen todo y que solo queden pruebas que se harán luego». The human approved KN-36 on 3 Dec when asked: «Aprobada».
- L2 (KN-36, rama `fix/kn-36-limpieza-avisos`, sin commit): los cinco avisos, uno a uno. Nada de lo hecho cambia lo que se ve
  —pruebas, comentarios y la menor corrección que una prueba demuestra necesaria—, y ninguna prueba se desactiva.
  - **S1 (KN-21, aviso R3-001) — HECHO, salvo el píxel.** Lo que un sello pinta es ahora un dato: `core/SealFrame.kt` (nuevo) da
    `SealPaint.of(mark, side, ringWidth, plate, tint)` → `SealFrame` (la loseta, su hairline, la tinta, el cuadro del glifo y su
    esquina, todo en las unidades del asiento), y `AgentSeal` (`ui/BrandMark.kt`) pinta ese frame y no calcula ningún número propio
    (ya no quedan `MARK_RATIO`, `plateOf`/`ringOf`/`inkOf` ni `/ 2` en la ui). `SealPaintTest` (nuevo, 4 pruebas) fija la loseta, el
    hairline y la tinta de las tres marcas, el 58 % del glifo y su margen centrado, los dos asientos grandes (40 → 23 y 84 → 49, con
    sus esquinas 8,4 y 17,6), el hero de la petición (sin loseta, sin hairline, el glifo con todo el asiento y el tinte en vez de la
    tinta) y una guarda de que el asiento dibuja el frame y no calcula nada. Cualquier cambio del sello —color, hairline, proporción,
    esquina o trazo (`BrandMarksTest`)— cambia el frame y falla. **Lo que no puede ser es un render de píxeles**: un render Compose
    necesita `androidx.compose.ui:ui-test-junit4` (y Robolectric), que el proyecto no lleva y que las superficies de esta unidad no
    autorizan, así que no se añadió ninguna dependencia; los píxeles de la pantalla siguen **UNVERIFIED on a device** (KN-21 T6).
  - **S2 (KN-25) — HECHO salvo la interacción táctil.** (1) Por posición: `Licences.withoutSection(notice, number)` corta el archivo
    por dónde está cada bloque bajo un encabezado numerado, y `section()` comparte ese mismo recorrido (`numbered()`); la pantalla
    enseña `readable(withoutSection(notice, 1))` en vez de `readable(notice).filterNot { it in holder }`, que borraba **todo** bloque
    que dijera lo mismo que uno de los de arriba, estuviera donde estuviera. (2) La guarda ya no depende del formato: `LicencesScreenTest`
    anclaba el panel de la tabla en la cadena exacta `"item {\n            Panel {\n                val rows"`, y ahora lee una ventana
    alrededor de `Licences.table(notice)` (`around()`); la aserción del resto del archivo fija `rest + apache` y no el nombre de una
    variable. (3) La hoja: lo que un toque **abre** sí está probado —`everyRowOfTheTableOpensATextThatShipsInTheApp`: cada fila declara
    un identificador o dice `unknown`, `text` es nulo exactamente cuando es `unknown`, el archivo viaja en el bundle con más de 500
    bytes y sus bloques no están vacíos—, pero el toque y el pintado de la hoja necesitan la regla de Compose: **EXPLAINED**, mismo
    motivo que S1.
  - **S3 (KN-24) — la mitad de la lista HECHA; el ordinal queda para el coordinador.**
    - La posición de la lista: `HistoryPlace.of(row, rows)` devolvía 0 cuando la lista aún no había medido ninguna fila, así que el
      efecto de recorte mandaba la lista a la fila 0 en el primer frame de **cada** vuelta y tiraba el sitio que se le había confiado
      (volviendo del detalle y volviendo desde Ajustes: las dos salidas dejan la pantalla fuera de composición). Ahora devuelve `null`
      («todavía no hay sitio al que volver») y la pantalla no toca la lista (`?: return@collect`). RED observado (`expected null, but
      was 0`), GREEN después. El L6 daba por hecho que la posición se conservaba; con ese efecto no se conservaba en ninguna vuelta, y
      Ajustes no estaba contemplado.
    - El ordinal al anteponer: **no se toca, y se explica** (pregunta abierta al humano más abajo). Hoy `sameMs` cuenta las filas de
      ese milisegundo que están **por encima**; el registro solo crece por arriba (`DecisionLog.add` antepone) y solo suelta por el
      final (`take(MAX)`, borrar), así que el sitio aguanta todo menos una decisión escrita en el **mismo milisegundo** con el detalle
      abierto, que lo desplazaría uno y abriría la vecina. El arreglo barato —contar desde el extremo viejo y resolver desde el final—
      se implementó y **rompió una guarda que sigue valiendo**: `aSelectionWhoseRowLeftShowsNothingRatherThanItsNeighbour` (una fila
      que ya no está enseña la lista, nunca su vecina), porque con el ordinal del final la fila caída resuelve a la vieja superviviente.
      Se revirtió el arreglo en vez de debilitar la guarda: con un solo entero guardado las dos cosas no caben a la vez.
  - **S4 (KN-20) — el nombre y `current()` HECHOS; las pruebas de comportamiento, en parte.**
    - `ChatTitles.renamed` comparaba el borrador ya limpiado y recortado con `shown.trim()`, así que un título del motor de más de 60
      caracteres no coincidía nunca (el campo abre con el borrador recortado, `ChatDrawer.State.renamingFrom`) y confirmar sin editar
      congelaba un nombre recortado de este teléfono. Ahora los dos lados pasan por `clean`. RED observado (`expected
      ChatTitles(byPairing={}) but was {…c0=La ent…}`), GREEN después: `confirmingAnEngineTitleLongerThanTheCapStoresNothing`.
    - `LinkEpoch.current()` documenta lo que es: la generación en vigor (0 antes del primer enlace, un número nuevo cada vez que uno se
      crea **o se cierra**, así que un enlace cerrado deja un número distinto de cero); responde «cuál está en vigor», no «hay enlace»
      (eso lo contesta `accepts`). Solo el comentario: no cambia ninguna línea de comportamiento.
    - Renombrar: `theRenameFlowKeepsWhatWasTypedAndNothingWhenTheFieldWasNotEdited` recorre los estados reales del cajón en el orden
      que usa la pantalla (`menuOn → renamingFrom → drafted → renamed(shown) → doneRenaming`): el campo abre con el título que se leía,
      ✓ sin escribir no guarda nada, el nombre escrito es el que se dibuja y uno en blanco devuelve el del motor. El toque y el pintado
      del campo siguen necesitando la regla de Compose (es exactamente el R3-001 de WU3b-2): **EXPLAINED**, sin añadir dependencias.
    - Tamaño del texto: **EXPLAINED**. La regla, sus tres pasos, el respaldo de un identificador desconocido y la ida y vuelta por
      `UserSettings` ya tienen pruebas de comportamiento; lo único que no puede una prueba JVM es pulsar un segmento y observar el
      tamaño dibujado, que necesita la regla de Compose. No se debilitó nada.
  - **S5 (KN-26) — HECHO.** Los cuatro comentarios dejan de nombrar el widget retirado: `core/WidgetData.kt` (79, 199, 319) hablan de
    «la lista pendiente de «Sesiones y actividad»» y `core/Words.kt` (78) de la fila de un agente que espera en ella. Solo comentarios;
    `core/RetiredWidgets.kt` lo sigue nombrando a propósito, que es su trabajo.
  - Evidencia: `node scripts/gen-strings.mjs --check` → 0 (ninguna cadena nueva). `./gradlew --offline -q :app:testDebugUnitTest
    --rerun` → 0, **1388 pruebas, 0 fallos, 3 omitidas** (la base eran 1380; +8: 4 de `SealPaintTest`, 2 de `LicencesTest`, 2 de
    `ChatTitlesTest`; ninguna desactivada). `./gradlew --offline -q :app:assembleDebug` → 0. RED observado en S2 (la guarda falló con
    la retirada por igualdad de texto puesta), S3 (la posición) y S4 (el título largo); en S1 y en el núcleo de S2 el RED fue el de
    compilación del API nuevo que la prueba pide.
  - Tamaño: 172 líneas añadidas y 33 quitadas en archivos existentes, más 132 en los dos nuevos (`core/SealFrame.kt` 52,
    `SealPaintTest.kt` 80) = **304 añadidas / 33 quitadas**. El peso está en las pruebas (189) y en el frame (52), no en el código de
    la app (63, de ellas 22 en `Licences.kt` y el resto comentarios y el cableado del asiento).
  - **Pregunta (S3, el ordinal) — la unidad cierra el aviso como (c); el humano no ha respondido**: el aviso no se podía cerrar sin
    elegir entre tres cosas, porque con un solo entero guardado no caben la inmunidad al anteponer y la detección de la fila caída.
    Esta unidad cierra el aviso con (c), dejándolo explicado y sin tocar el ordinal; el humano **no ha respondido ni vetado** esa
    elección en este documento, así que sigue abierta a su veto. Opciones: (a) que `DecisionLog.add` coloque
    una decisión del **mismo milisegundo debajo** de sus iguales (el formato del registro no cambia; el orden de dos filas del mismo
    milisegundo sí, y las dos se dibujan en la misma hora); (b) guardar en el estado de la actividad una **huella del contenido** de la
    fila (el valor guardado cambia de forma y un estado viejo se leería mal hasta que se descarte); (c) dejarlo explicado como está,
    que es lo que hace esta unidad, porque dos decisiones en el mismo milisegundo son una ventana que ningún toque alcanza.
- L3 (KN-36, 9 Dec): ODD reconciled with git after the merge (`b5246d1`); the on-device pixels of the agent seal remain UNVERIFIED
  (KN-21 T6).
