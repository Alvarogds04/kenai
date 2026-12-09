# Kenai Consola · diseño de todas las pantallas de Kenai (KN-48)

**Qué es:** doce láminas de diseño (gentle-design) con **todas** las pantallas de Kenai vestidas con el
lenguaje de la isla Consola de Koda (`design/isla-consola/`), adaptado a un teléfono Android.
**Qué no es:** implementación. Este cambio no toca ni una línea de Kotlin, recursos, manifiesto, build,
pruebas ni `i18n/`; el diseño va commiteado en la rama `feat/kn-48-diseno-consola` y el canvas lo abre el
coordinador. La implementación es una historia aparte (KN-48 S6).

- Canvas: `kenai-consola`, abierto por el coordinador con `/gentle:design open kenai-consola`.
- Regenerar las láminas: `node design/kenai-consola/_gen.mjs`
- Validar: `node design/kenai-consola/_check.cjs` (y `--sizes` para resincronizar `design.json`, `--shots`
  para dejar capturas en `.review/`, que no forma parte del manifiesto).

## El orden de las láminas

| # | Archivo | Qué muestra |
| --- | --- | --- |
| 01 | `01-las-dos-direcciones.html` | **Las dos direcciones, A y B**, solo para las dos dudas reales |
| 02 | `02-inicio.html` | Inicio: permiso, espera, calma, sin conexión |
| 03 | `03-hoy.html` | Hoy: la lista de lo que espera, el bloqueo, vacío, no dibujable, cargando |
| 04 | `04-preguntas-y-permisos.html` | Pregunta (una, varias, sin respuestas), permiso (hero y hoja), notificación, resultado y lo que no se puede permitir |
| 05 | `05-chat.html` | Chat: vacío, conversación, «+», conversaciones, turno fallido, sin conexión |
| 06 | `06-abitobots.html` | Abitobots: raíl de discos, lista, bot, tarjeta del permiso |
| 07 | `07-finanzas.html` | Finanzas: conectar, las cinco páginas y sus estados |
| 08 | `08-ajustes.html` | Ajustes entero, en tres pantallas |
| 09 | `09-agents-y-sesion.html` | Agents, una sesión, el diff, sin detalle y el terminal provisional |
| 10 | `10-actividad-y-el-resto.html` | Actividad y su detalle, «¿No se conecta?», Licencias, Galería |
| 11 | `11-conectar.html` | Emparejar, escanear y sus cortes, pegar y confirmar, computadora que no aparece |
| 12 | `12-widgets-y-circulo.html` | Los widgets y la burbuja de Koda |

## Qué se toma de Consola y cómo se adapta a un teléfono

| Pieza de `design/isla-consola` | Qué se copia | Cómo se adapta aquí |
| --- | --- | --- |
| Aprobar verde / denegar rojo, compactos y **pegados a lo que deciden** (D3 de la lámina 04 de Koda) | El par de botones con su orden, su icono y su color de rol | Un par a lo ancho, 48 dp de alto (el mínimo táctil de Kenai), **dentro** de la tarjeta que decide: bajo el comando, o al pie de la pregunta. Permitir es `--go` con tinta oscura; Denegar es rojo al 12 % con borde rojo y texto rojo. No hay un tercer botón de decisión |
| Preguntas en **lista con el icono del CLI** (D7) | La fila con la marca de quien pregunta, la tecla, el nombre y la descripción, más el reloj de lo que queda | La pantalla de pregunta de Kenai ya era una lista: se le añade la marca del CLI, el chip con la cuenta atrás y los segmentos de «pregunta 1 de 2». La selección múltiple usa casilla; la única, círculo |
| Chat **como Claude con «+»** (D1, D2) | El «+» redondo, el compositor en caja redondeada y el menú del «+» en tres grupos | El «+» abre **Adjuntar · A quién le hablas · Modelo** (y Voz), en una hoja anclada al compositor. En la dirección A el «+» vive en la fila del compositor; en la B, dentro del campo |
| **Contadores con globito** (D4) | La insignia pequeña con la tinta oscura y su anillo del color del fondo | Igual en la barra (Inicio), en Hoy, en cada lista y en la burbuja. Encima de un disco o de un icono, nunca suelto |
| **Adjuntos en tarjeta** (tarjeta de archivo con su tipo, su peso y su acción) | La tarjeta con su icono de documento, el nombre en una línea y su dato al lado | Se usa para el adjunto del chat (marcado **propuesta**: no hay marco de adjuntos) y para los archivos de una sesión con sus conteos `+n −n` |
| Superficies planas, líneas finas, **sin sombras**; el color de rol solo dice estado; el color de un agente nunca dice estado | Los tokens de rol y la regla de identidad | Se mantiene tal cual, pero con los **tokens reales de Kenai** (`core/Tokens.kt`, `KodaModel.KodaRole`), no con los de Koda |
| Encabezados de sección en mayúsculas de 12/600 | — | **No se copia:** Kenai usa `SectionHeading` en caja de frase, 12/600 y `textDim`. Se conserva lo de Kenai para no cambiar la voz de la app |
| Barra lateral, plegado, `[` `]`, isla de tres columnas | Nada | Es un teléfono: una columna, sin isla flotante (KN-46) y con la burbuja de Koda aparte |

## Tokens (los reales de Kenai, no los de Koda)

Todo sale de `app/src/main/kotlin/com/kenai/android/core/Tokens.kt` y de `character/KodaModel.kt`; el CSS de
`_src/ui.mjs` los declara con el mismo nombre y el mismo valor.

| Grupo | Valores |
| --- | --- |
| Superficies | `bg #000000` · `panel #141518` · `panel2 #1D1F23` · `line #26282D` · hero `#0E0F12` · botón oscuro `#2A2B2E` |
| Tinta | `text #F5F6F8` · `textDim #9398A1` · `textFaint #6E737C` |
| Botones | `primary #F5F6F8` con `onPrimary #0B0C0E` · `secondary #292A2D` · `danger #FF8D97` · `online #34D399` |
| Roles (solo estado) | `go #B8FF2E` · `sun #FFE100` · `live #2EB4FF` · `red #FF5C75` · `faint #6F6D66` · `onRole #0B0C0E` |
| Enlace | conectado `#0D8F62` · ocupado `#B45309` · sin conexión `#6B7280` |
| Radios | panel 20 · hoja 28 · isla 22 · isla compacta 14 · hero 30 · píldoras y chips, redondos |
| Espaciado | 4 · 8 · 12 · 16 · 24 · 32; calle 16, hueco 12, dentro 16; objetivo táctil mínimo 48 |
| Tipografía | display 28/34/700 · title 20/26/700 · headline 16/22/600 · body 15/22/400 · secondary 13/18/400 · label 12/16/600 · mono 12/18/400 |
| Movimiento | 340 ms de repliegue; con «quitar animaciones», 120 ms de fundido. En las láminas: solo `opacity`/`transform`, y `prefers-reduced-motion` apaga todo |

Nota de canvas: las láminas usan la pila del sistema (`system-ui`, `Segoe UI`, Roboto…). En el teléfono la
app dibuja Roboto; el tamaño en `sp` respeta el ajuste de letra del usuario, y aquí se dibuja a 1 dp = 1 px
sobre un lienzo de 360 × 800.

## Inventario: cada pantalla y cada función de hoy, y dónde está

58 filas. «Lámina» es el archivo donde vive; entre paréntesis, la figura. **Ninguna se pierde.** Cinco se
conservan **sin redibujar** y se dice por qué.

| # | Lo que Kenai hace hoy (código) | Lámina |
| --- | --- | --- |
| 1 | Inicio · hero de permiso con el comando exacto (`RequestHero`) | 02 (1) · 04 (4) |
| 2 | Inicio · hero de resultado y «Lo siguiente» (`ResultHero`, `HomePanel.next`) | 04 (7) |
| 3 | Inicio · hero de calma (`CalmHero`, `home_calm_title`) | 02 (3) |
| 4 | Inicio · hero sin conexión, «Volver a probar» y «¿No se conecta?» (`OfflineHero`) | 02 (4) |
| 5 | Inicio · hero de espera con el agente en curso (`HeroCard`) | 02 (2) · 01 (B1) |
| 6 | Franja de estado con el contador y el chevron (`StatusStrip`) | 02 (todas) · 04 (7) |
| 7 | «Pendientes · n», la lista de todo lo que espera (`PendingList`) | 02 (1,2) · 03 |
| 8 | «También te espera» (`AlsoWaiting`) | 02 (2) — **fusionada con Pendientes**: misma lista, un solo sitio (D7) |
| 9 | «En curso · n» (`AgentSection`) | 02 (1,2) |
| 10 | «Otros agentes» (`AgentSection`) | 02 (2) — mismo componente que la fila 9 |
| 11 | «Recientes» con «Ver todo» (`RecentPanel`) | 02 (2,4) |
| 12 | «Uso del plan», contraído y expandido (`UsagePanel`) | 02 (3) · 12 (2, widget) |
| 13 | «Servicios», solo lectura (`ServicesPanel`) | 02 (3) |
| 14 | Aviso de «Mostrar sobre otras apps» (`OverlayHint`) | 02 (3) · 08 (1) |
| 15 | Sugerencia de batería con sus dos botones (`BatteryCard`) | 08 — **sin redibujar**: es una sugerencia del sistema; conserva su forma, su texto y su sitio |
| 16 | Pregunta con opciones, segmentos y Atrás/Siguiente (`QuestionScreen`) | 04 (1) |
| 17 | Pregunta de selección múltiple y «Enviar respuesta» | 04 (2) |
| 18 | Pregunta con las respuestas desactivadas en la computadora (`question_body`) | 04 (3) |
| 19 | Hoja de aprobación con el comando siempre visible (`ApprovalSheet`) | 04 (5) |
| 20 | Notificación de un pedido: Denegar · Revisar · Permitir que abre la tarjeta | 04 (6) |
| 21 | Resultado de decidir: enviado, fallido, vencido, resuelto en la computadora (`ResultHero`, `Refusal`) | 04 (7,8) |
| 22 | Chat · cabecera única y píldora del modelo (`ChatTopBar`) | 05 (todas) |
| 23 | Chat · vacío y sus tres motivos (`ChatEmpty`) | 05 (1) |
| 24 | Chat · Markdown, tablas, código, enlaces que preguntan | 05 (2) |
| 25 | Chat · acciones del mensaje: copiar, copiar el código, compartir (`MessageActions`) | 05 (2) |
| 26 | Chat · preguntar de nuevo y editar como mensaje nuevo | 05 (2,5) |
| 27 | Chat · cajón de conversaciones con buscador, grupos, renombrar y borrar (`ConversationsDrawer`) | 05 (4) |
| 28 | Chat · turno fallido con su motivo y «Reintentar» | 05 (5) |
| 29 | Chat · borrador guardado, motor caído, sin conexión, sin modelo | 05 (6) |
| 30 | Chat · menú del «+»: adjuntos, a quién le hablas, modelo, voz | 05 (3) — adjuntos y Abitobot **propuesta**; voz **provisional** (KN-18) |
| 31 | Chat · dictado y transcripción (KN-18, sin marco en el cable) | 05 (3) — **provisional**, marcado |
| 32 | Chat · regenerar una respuesta (sin marco de reescritura) | 05 (2, nota) — el diseño deja «Preguntar de nuevo», que sí existe |
| 33 | Chat · tamaño del texto del chat (`ChatTextSizeRow`) | 08 (1) |
| 34 | Abitobots · lista de bots (`AbitobotsListScreen`) | 06 (1) |
| 35 | Abitobots · chat de un bot, hoy solo la cabecera (`AbitobotsChatScreen`) | 06 (2) |
| 36 | Abitobots · estante de Hoy (`AbitobotsHoyScreen`, `AbitobotsHoyShelf`) | 03 (1,2,4,5) |
| 37 | Tarjeta de permiso de una fila `tool_call`, con `execute` vetado en el teléfono (`AbitobotsApprovalSheet`) | 06 (3) · 03 (2) |
| 38 | Finanzas · conectar con las tres credenciales y desconectar (`FinanzasScreen`) | 07 (1) |
| 39 | Finanzas · las cinco páginas y sus entradas | 07 (2) |
| 40 | Finanzas · Movimientos, Meses y Categorías (`FinanzasListScreen`) | 07 (3) |
| 41 | Finanzas · Panel (`FinanzasDashboardScreen`) | 07 (4) |
| 42 | Finanzas · Plan, sin mes (`FinanzasPlanScreen`) | 07 (5) |
| 43 | Finanzas · cargando, sin clave, mes inválido, ocupado, sin filas, respuesta que no cuadra | 07 (6) |
| 44 | Ajustes · Computadora, diagnóstico y «Desconectar esta computadora» | 08 (1) |
| 45 | Ajustes · interruptor del círculo sobre otras apps | 08 (1) |
| 46 | Ajustes · Sonido, volumen y vibrar | 08 (2) |
| 47 | Ajustes · Avisos y horas de silencio | 08 (2) |
| 48 | Ajustes · Widgets retirados y dónde vive ahora cada uno | 08 (3) |
| 49 | Ajustes · Más (Actividad, Galería) y Acerca de (repo, licencias, Finanzas) | 08 (3) |
| 50 | Agents · la pestaña vacía que existe hoy (`AgentsScreen`) | 09 (1) |
| 51 | Agents · lista de sesiones (KN-23, **no existe todavía**) | 09 (2) — marcado **propuesta** |
| 52 | Sesión · estado, proyecto, último mensaje, archivos y pasos (`SessionScreen`) | 09 (3) |
| 53 | Diff de un archivo, con su cola «truncado» (`DiffSheet`) | 09 (3) |
| 54 | Sesión sin la capacidad de detalle (`session_hint`) | 09 (4) |
| 55 | Terminal por SSH (KN-07, **no existe**: ni app ni protocolo) | 09 (5) — marcado **provisional** |
| 56 | Actividad y su detalle (`HistoryScreen`, `HistoryDetailScreen`) | 10 (1,2) |
| 57 | «¿No se conecta?» con sus pruebas, reintento y copiar informe (`DiagnosticsScreen`) | 10 (3) |
| 58 | Licencias (`LicencesScreen`) | 10 (4) |

Siguen, dibujadas en la misma lámina que las anteriores:

| # | Lo que Kenai hace hoy | Lámina |
| --- | --- | --- |
| 59 | Galería de estados y caras, y su puerta a Abitobots y Hoy (`MainActivity.Gallery`) | 10 (5) |
| 60 | Emparejar y su hoja de pegar el enlace (`PairingScreen`, `PasteSheet`) | 11 (1,4) |
| 61 | Confirmación de a quién te emparejas (`PairConfirm`) | 11 (4) |
| 62 | Escanear QR y sus tres cortes (`ScanScreen`) | 11 (2,3) |
| 63 | «No se encuentra tu computadora» y la dirección a mano (`DiscoveryHint`, `ConnectionHelp`) | 11 (5) — la hoja de dirección conserva su forma |
| 64 | Burbuja de Koda, su lista y una tarjeta por pendiente (`CircleOverlay`) | 12 (3,4) |
| 65 | Widget «Sesiones y actividad» 4×3, lleno y vacío (`GlanceWidget`) | 12 (1) |
| 66 | Widget «Uso del plan» 2×2 y 4×4 (`UsageRingWidget`) | 12 (2) |
| 67 | Baldosa de ajustes rápidos (`GlanceTile`) | 12 (1, nota) — **sin redibujar**: la dibuja Android; solo la etiqueta y la segunda línea son de Kenai |
| 68 | «Estado grande» (`CharacterBigWidget`) | 12 (nota) — **sin cambios**: conserva carácter, uso y botones rápidos; el lenguaje nuevo no le toca nada |

Fuera de alcance, dicho para que no se lea como olvido: los widgets y las pantallas en **tema claro**
(`values-notnight`) —el pedido es el tema oscuro—, el **modo demo** (solo cambia textos y datos: mismas
pantallas) y la retirada de los receptores de los tres widgets viejos, que ya tiene su historia aparte.

## Las dos direcciones (solo para las dos dudas)

Todo lo demás es común a A y B: tema, tipografía, componentes, decisiones, estados y textos.

**Dirección A · la barra de hoy.** La navegación se queda como está: la barra de cuatro pestañas
(Inicio · Agents · Chat · Ajustes) con el globito de pedidos en Inicio, aplanada —superficies planas, sin
sombra y el seleccionado en `panel2`—. Hoy y Abitobots no tienen pestaña: se abren desde Inicio y desde
Agents, porque ya existen como páginas y no se inventa un quinto sitio. El «+» del chat vive en la fila del
compositor, junto al modelo y a enviar, y el modelo sigue en la cabecera como decidió KN-20. Los botones que
deciden van **pegados a lo que deciden**: bajo el comando dentro de la tarjeta del permiso, al pie de la
tarjeta de la pregunta y dentro de la tarjeta de Hoy. Gana: no se mueve nada de sitio, es lo que el usuario
ya aprendió y la decisión no se puede tocar sin ver qué se decide. Pierde: el par de botones queda a media
pantalla en un teléfono grande.

**Dirección B · la barra al borde.** La barra se pega al borde inferior (sin flotar, con una línea arriba) y
la cabecera abre un cajón con los sitios que no caben: Hoy, Abitobots, Finanzas, Agents y Actividad; en el
borde quedan los cuatro de uso diario (Inicio · Hoy · Chat · Ajustes). El «+» entra al campo como icono de la
izquierda, la elección de modelo se muda a su menú y la cabecera del chat queda limpia. Las decisiones se
mudan a una **barra de acción al borde**, siempre a la misma altura y al alcance del pulgar, también cuando
la pregunta es larga. Gana: el pulgar llega a todo y la pantalla gana un sitio de primer nivel para Hoy.
Pierde: la decisión se separa de lo que se decide y el modelo deja la cabecera que decidió KN-20.

## Decisiones (de este diseño, ninguna la dijo la historia)

- **D1 · Aprobar verde, denegar rojo, en todas partes.** Hoy la hoja de aprobación pinta Permitir de blanco
  (`PillKind.PRIMARY`) y el hero de Inicio de verde (`PillKind.GO`). Se unifica en verde `--go` con tinta
  oscura, como pide S2 y como hace Consola. Denegar es rojo con relleno suave, no la píldora gris de
  `PillKind.DANGER`: esa gris se queda para lo destructivo de Ajustes («Desconectar», «Borrar el historial»).
- **D2 · Ninguna isla flotante.** No se dibuja la píldora que quitó KN-46 en ningún estado. La burbuja de
  Koda se conserva y se dibuja en 12, con su interruptor y su permiso donde están hoy.
- **D3 · «Permitir» en la notificación no decide.** Abre la tarjeta de la app (KN-45) y la tarjeta es la que
  decide; se dice en la lámina 04 con la flecha a la tarjeta, no con una nota al pie.
- **D4 · Una sola lista de pendientes.** «Pendientes · n» y «También te espera» muestran lo mismo con dos
  criterios distintos; el diseño deja una lista y una tarjeta por pedido. Es la fusión que hay que aprobar
  (pregunta Q2).
- **D5 · Hoy y Abitobots son pantallas, no rincones de Galería.** Se dibujan enteras; su sitio depende de la
  dirección (A: desde Inicio y Agents; B: pestaña y cajón). La capa 1 de KN-43 sigue diciendo que no hay
  motor: la lámina 06 lo escribe en el bot.
- **D6 · Lo que no existe va marcado, no escondido.** Adjuntar en el chat, hablar con un Abitobot desde el
  chat, la lista de Agents, el terminal y el dictado aparecen con su chip `propuesta` o `provisional`. No se
  dibuja ningún motor, ningún cobro, ninguna compra ni ningún ajuste nuevo.
- **D7 · Se conserva la voz de Kenai.** Encabezados en caja de frase (no mayúsculas de Consola), «Ajustes»
  (no «Settings»), y todos los textos salen de `i18n/app-strings.es.json`. Las tres etiquetas nuevas
  —«Archivo o captura», «A quién le hablas», «Dictar»— van marcadas `propuesta` en la propia lámina.
- **D8 · El contador de la barra sigue en Inicio.** Es el único sitio donde hoy se cuenta la espera
  (`BottomBar`), y el globito nuevo es el mismo dato con la forma de Consola.

## Preguntas abiertas (solo el humano las puede cerrar)

1. **¿A o B?** Y si es B: ¿cabe «Hoy» en el borde, con Agents y Abitobots en el cajón?
2. **¿Se fusiona «También te espera» con «Pendientes»** (D4)? Si no, hay que decir en qué se diferencian hoy.
3. **¿El modelo se queda en la cabecera (KN-20) o se muda al «+»** (dirección B)? Es una decisión de KN-20
   que este diseño no puede tomar solo.
4. **¿El «+» del chat ofrece adjuntar** aunque no haya marco de adjuntos? Si sí, hace falta un frame nuevo y
   otra historia.
5. **¿Hoy y Abitobots se merecen un sitio propio** en la barra, o se quedan donde están hasta que el motor
   sirva algo?
6. **¿Permitir en verde también en la hoja de aprobación** (D1), aunque hoy sea blanca?
7. **¿Se implementa el lenguaje de Consola en una sola historia** (todas las pantallas, como se eligió) o se
   parte por pantallas? El diseño está listo para las dos cosas: son doce láminas independientes.
8. **¿La burbuja puede seguir denegando** desde el overlay (hoy lo hace) o también eso pasa a la app?

## Validación

`node design/kenai-consola/_check.cjs` comprueba, para las doce láminas: doctype, un solo `html`/`body`,
etiquetas equilibradas, **ningún recurso externo** (ni `http`, ni `@import`, ni `url()`, ni `<link>`,
ni `<script>`, ni `src=`), ningún error de consola, ninguna petición de red que no sea el propio archivo,
que la lámina cabe en el tamaño que declara `design.json` y que **ninguna figura se sale del marco del
teléfono**. Resultado observado: `OK: 12 artboards, no external resource, no console error, every phone
fits its frame.` El detalle está en el informe de la tarea.
