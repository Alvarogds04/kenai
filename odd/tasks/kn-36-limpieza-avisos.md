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
- T1 (S1) seal render test — one writer, one unit with T2-T5 (all small, no visible change), commit `pending`
- T2 (S2) licences advisories — `pending`
- T3 (S3) history advisories (if the ordinal fix would change the stored format or visible order, STOP and ask) — `pending`
- T4 (S4) chat advisories — `pending`
- T5 (S5) stale comments — `pending`

## Log
- L1 (human, 3 Dec, through Koda-Coord): «que terminen todo y que solo queden pruebas que se harán luego». The human approved KN-36 on 3 Dec when asked: «Aprobada».
