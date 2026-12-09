// Artboards 01-04: the decision between the two directions, Inicio, Hoy, and questions and permissions.
// Direction B is THE design (human, 9 Dec): the bar glued to the bottom edge with Inicio · Hoy · Chat · Ajustes,
// the drawer in the header, the «+» inside the chat field with the model inside its menu, and the deciding
// buttons in the action bar at the edge, always at the same height.
import { icon, sb, hd, koda, seal, wash, chip, dot, pill, sec, sep, panel, cmd, dec, actionbar, marcada, tgt, navA, navB, drawer, composer, empty, fig, artboard } from './ui.mjs';

/* ------------------------------------------------------------------ shared pieces */

const strip = (title, sub, role = 'var(--sun)', clock = '') => `
<div class="spread">
  ${dot(role)}
  <span class="xs mut grow ell">${title}${sub ? ` · <span style="color:var(--ink)">${sub}</span>` : ''}</span>
  ${clock ? `<span class="clock">${clock}</span>` : ''}
</div>`;

const heroRequest = () => `
<div class="hero">${wash('var(--sun)')}
  ${strip('Koda', 'tu computadora espera', 'var(--sun)', '1:12')}
  <div class="spread" style="gap:14px">
    ${koda(84, 'var(--sun)')}
    <div class="grow">
      <div style="font:700 20px/26px var(--font)">Claude Code</div>
      <div class="sm mut">Quiere ejecutar un comando en kenai</div>
    </div>
  </div>
  ${cmd('npm run build --workspace web')}
  <div class="xs" style="color:var(--sun)">Permítelo solo si lo pediste tú.</div>
</div>`;

const heroWaiting = () => `
<div class="hero">${wash('var(--live)')}
  ${strip('Koda', 'enlace activo', 'var(--online)', '')}
  <div class="spread" style="gap:14px">
    ${koda(76, 'var(--live)')}
    <div class="grow">
      <div style="font:700 20px/26px var(--font)">Gemini CLI</div>
      <div class="sm mut">Trabajando en «kenai» · hace 2 min</div>
    </div>
    ${chip('en curso', 'live')}
  </div>
</div>`;

const heroCalm = () => `
<div class="hero">${wash('var(--go)')}
  ${strip('Koda', 'enlace activo', 'var(--online)', '')}
  <div class="stack" style="align-items:center;gap:4px;padding:6px 0 2px;text-align:center">
    ${koda(112, 'var(--go)')}
    <div style="font:700 20px/26px var(--font)">Nada te espera</div>
    <div class="sm mut">Puedes seguir con lo tuyo.</div>
  </div>
</div>`;

/* One list, not two: «Pendientes · n» and «También te espera» showed the same things by two criteria and are
   now a single list with a single counter (human, decision 2). The badge of the bar carries the same number. */
/* One list where exactly one card can be the marked one, and the mark is not colour alone (D15). */
const pendingPanel = ({ marked = null } = {}) => `
${sec('Pendientes · 2')}
${panel(`
  <div class="row pend${marked === 0 ? ' on' : ''}">${seal('CC', { size: 32, label: 'Claude Code' })}<div class="grow"><div class="spread" style="gap:6px"><span class="grow ell" style="font:600 15px/22px">Permiso · Claude Code</span>${marked === 0 ? marcada() : ''}</div><div class="xs mut">Quiere ejecutar un comando</div></div>${chip('1:12', 'sun')}</div>
  ${sep()}
  <div class="row pend${marked === 1 ? ' on' : ''}">${seal('G', { size: 32, label: 'Gemini CLI' })}<div class="grow"><div class="spread" style="gap:6px"><span class="grow ell" style="font:600 15px/22px">Pregunta · Gemini CLI</span>${marked === 1 ? marcada() : ''}</div><div class="xs mut">¿Qué carpeta miro primero?</div></div>${icon.chev(18)}</div>
`)}`;

const runningPanel = () => `
${sec('En curso · 1')}
${panel(`<div class="row">${seal('G', { size: 32, label: 'Gemini CLI' })}<div class="grow"><div style="font:600 15px/22px">Gemini CLI</div><div class="xs mut">kenai · buscando en el repo</div></div>${dot('var(--live)')}</div>`)}`;

const recentPanel = () => `
${sec('Recientes')}
${panel(`
  <div class="row">${dot('var(--online)')}<div class="grow"><div class="sm">Permitiste a Claude Code ejecutar un comando</div><div class="xs faint">15:12</div></div></div>
  ${sep()}
  <div class="row">${dot('var(--danger)')}<div class="grow"><div class="sm">Denegaste a Codex escribir en src/</div><div class="xs faint">14:48</div></div>${icon.chev(18)}</div>
`)}`;

const messageThread = () => `
<div class="chat">
  <div class="msg me">¿Por qué falla la compilación de la web?</div>
  <div class="msg">
    <div class="who">Claude Code</div>
    El problema está en <span class="mono">web/vite.config.ts</span>: el alias apunta a <span class="mono">src/</span> y la carpeta se llama <span class="mono">app/</span>.
    <div class="code">- alias: { '@': './src' }
+ alias: { '@': './app' }</div>
    <div class="xs mut" style="margin-top:6px">Corregido en 1 archivo · sin ejecutar nada.</div>
  </div>
</div>`;

/** Direction A's composer: the «+» lives in the row under the field. No model pill anywhere (decision 3). */
const composeA = (text = 'Pregúntame lo que quieras…') => `
<div class="compose">
  <div class="field">${text}</div>
  <div class="bar">
    <span class="plus">${icon.plus(22)}</span>
    <span class="sp"></span>
    <span class="send">${icon.send(20)}</span>
  </div>
</div>`;

/** Direction B's «+» menu, in short: who you talk to, and the model behind its own door (decision 3). */
const plusMini = () => `
<div class="pop" role="menu" aria-label="Más">
  <div class="hd2">Hablar con</div>
  <div class="it on">${seal('K', { size: 22, label: 'Koda' })}<div class="l"><b>Koda</b><span>El chat de siempre</span></div>${icon.check(16)}</div>
  <div class="it">${icon.bot(18)}<div class="l"><b>Modelo ›</b><span>Claude Sonnet 4.5</span></div>${icon.chev(16)}</div>
</div>`;

const questionCore = () => `
<div class="spread" style="padding:0 4px">
  <span class="xs mut">Pregunta 1 de 2</span>
  <span class="chip sun">${icon.clock(14)} 1:12</span>
</div>
<div class="hd" style="min-height:auto;padding:0 4px 4px">${seal('G', { size: 32, label: 'Gemini CLI' })}<span class="t" style="font:600 16px/22px var(--font)">Gemini CLI tiene una pregunta</span></div>
${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:10px">
  <div class="qb">¿Qué carpeta miro primero para el informe de gastos?</div>
  <div class="stack">
    <div class="qopt on"><span class="qk">1</span><div class="grow"><div class="qb" style="font-size:15px">finanzas/</div><div class="qd">Las hojas del mes en curso</div></div><span class="ck round" style="background:var(--go);box-shadow:none;color:var(--on-role)">${icon.check(12)}</span></div>
    <div class="qopt"><span class="qk">2</span><div class="grow"><div class="qb" style="font-size:15px">informes/2026</div><div class="qd">Los cierres ya presentados</div></div><span class="ck round"></span></div>
    <div class="qopt"><span class="qk">3</span><div class="grow"><div class="qb" style="font-size:15px">archivo/</div><div class="qd">Todo lo demás</div></div><span class="ck round"></span></div>
  </div>
  <div class="segs"><span class="seg on"></span><span class="seg"></span></div>
</div>`)}`;

/* ------------------------------------------------------------------ artboard 01 */

export const AB01 = artboard({
  title: 'Kenai Consola · las dos direcciones, y la que se eligió',
  kicker: 'KN-48 · el humano eligió B el 9-dic: esta lámina es el registro de la decisión',
  trade: 'Las dos dudas que el humano tenía que cerrar eran <b>a</b> por dónde se navega y <b>b</b> dónde viven el «+» del chat y los botones que deciden. Sigue todo lo que se dibujó el 8-dic: <b>A, descartada</b>, en gris; <b>B, elegida el 9-dic</b>, es el diseño y todas las demás láminas la siguen. Las dos comparten el resto: tema oscuro real de Kenai, una columna, aprobar verde / denegar rojo, preguntas en lista, contadores con globito y adjuntos en tarjeta. Ninguna dibuja la isla flotante que quitó KN-46; la burbuja de Koda se conserva y vive en la lámina 12.',
  cols: 3,
  legend: `${chip('A · descartada el 9-dic', 'ink')}${chip('B · elegida el 9-dic', 'go')}${chip('lo demás es idéntico en las dos', '')}`,
  figures: [
    fig('A1 · Inicio · descartada', 'la barra de cuatro pestañas de hoy',
      `<div style="opacity:.42">${`<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body">${heroRequest()}${pendingPanel()}</div>
        ${navA('Inicio', 2)}</div>`}</div>`,
      'La barra que Kenai ya tiene (Inicio · Agents · Chat · Ajustes), con el globito de pedidos en Inicio, aplanada. Hoy y Abitobots no tienen pestaña: se abren desde Inicio y desde Agents. No se mueve nada de sitio, pero el pulgar no llega a la decisión en un teléfono grande.'),

    fig('A2 · Chat · descartada', 'el «+» en la fila del compositor',
      `<div style="opacity:.42">${`<div class="ph">${sb()}${hd('Chat', { right: `<span class="ic ghost">${icon.list(18)}</span>` })}
        <div class="body">${messageThread()}</div>
        <div style="padding:0 16px 8px">${composeA()}</div>
        ${navA('Chat', 0)}</div>`}</div>`,
      'A deja el «+» en una fila de acciones debajo del campo. La píldora del modelo vivía en la cabecera y en esa fila, como decidió KN-20; no se dibuja ya porque la decisión 3 la movió al «+» en todas las láminas.'),

    fig('A3 · Pregunta · descartada', 'los botones pegados a lo que deciden',
      `<div style="opacity:.42">${`<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">${questionCore()}
          <div style="margin-top:auto;display:flex;gap:8px">
            ${pill('Atrás', 'sec', 'style="flex:1"')}${pill('Siguiente', 'pri', 'style="flex:1"')}
          </div></div>
        ${navA('Ninguna', 0)}</div>`}</div>`,
      'La decisión va dentro de la tarjeta, así que lo que se decide y lo que se toca están en el mismo sitio, pero se queda a media pantalla y el pulgar no la alcanza si la pregunta es larga.'),

    fig('B1 · Inicio · elegida (9-dic)', 'barra al borde y cajón para los demás sitios',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body">${heroWaiting()}${pendingPanel()}</div>
        ${navB('Inicio', 2)}${drawer({ waiting: 2 })}</div>`,
      'La barra se pega al borde inferior (sin flotar, con una línea arriba) y la cabecera abre el cajón con los mismos sitios que el humano nombró: Hoy, Abitobots, Finanzas, Agents, Actividad. Los cuatro del borde son los de uso diario (Inicio · Hoy · Chat · Ajustes).'),

    fig('B2 · Chat · elegida (9-dic)', 'el «+» dentro del campo, el modelo dentro del «+»',
      `<div class="ph">${sb()}${hd('Chat', { right: `<span class="ic ghost">${icon.list(18)}</span>`, menu: true })}
        <div class="body">${messageThread()}</div>
        <div style="padding:0 16px 8px;display:flex;flex-direction:column;gap:8px">${plusMini()}${composer()}</div>
        ${navB('Chat', 0)}</div>`,
      'El «+» entra al campo como icono de la izquierda y el modelo se muda a su menú («Modelo ›»): la cabecera no tiene selector de modelo y el compositor tampoco. Cambia lo que KN-20 dejó en la cabecera.'),

    fig('B3 · Pregunta · elegida (9-dic)', 'barra de decisión al borde, al alcance del pulgar',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">${questionCore()}</div>
        ${actionbar(`<div style="display:flex;gap:8px">${pill('Atrás', 'sec', 'style="flex:1"')}${pill('Siguiente', 'pri', 'style="flex:1"')}</div>`)}
        ${navB('Ninguna', 0)}</div>`,
      'La barra de acción vive al borde, siempre a la misma altura, aunque la pregunta sea larga: el pulgar llega a todo. La decisión se separa de lo que se decide y gana alcance; pierde el vínculo visual. Es lo que se eligió.'),
  ],
});

/* ------------------------------------------------------------------ artboard 02 */

export const AB02 = artboard({
  title: 'Inicio · todo lo que hace hoy, con el lenguaje de Consola',
  kicker: 'KN-48 · dir. B elegida · Inicio: hero, franja, una sola lista de pendientes, en curso, recientes, uso del plan, servicios y el cajón',
  trade: 'Nada de lo que Inicio hace hoy se pierde: el hero negro con su resplandor y su estado (permiso, espera, calma, sin conexión, resultado), la franja de estado con el contador, una sola lista de pendientes, «En curso · n», «Recientes», el uso del plan y los servicios. Lo que te frena va primero y el botón que decide vive en la barra de acción del borde, a la misma altura que en el resto de las pantallas. Los textos son los de <span class="mono">i18n/app-strings.es.json</span>; los nombres y cifras son inventados.',
  cols: 4,
  legend: `${chip('una sola lista de pendientes · decisión 2', 'ink')}${chip('Permitir verde · decisión 6', 'go')}${chip('el cajón de la cabecera · Hoy, Abitobots, Finanzas, Agents, Actividad', 'ink')}`,
  figures: [
    fig('1 · Permiso en el hero', 'decidir sin salir de Inicio',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body">${heroRequest()}${pendingPanel({ marked: 0 })}${runningPanel()}</div>
        ${actionbar(dec(), 'Permiso · Claude Code')}
        ${navB('Inicio', 2)}</div>`,
      'El comando exacto, entero y sin truncar, y la decisión en la barra del borde: Permitir verde, Denegar rojo, a la misma altura que en Hoy, en el chat y en la hoja. Permitir pide el teléfono desbloqueado; Denegar no. Un comando que la computadora cortó no ofrece Permitir. Con dos pedidos esperando, la barra <b>dice el título del marcado</b> antes de decidir, y se marca <b>tocando la tarjeta</b>: no hay un selector aparte (D15). La otra tarjeta marcada, con el título de la barra cambiado, está en 03 (7).'),

    fig('2 · Espera y trabajo', 'la franja dice qué pasa; la lista, qué toca',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body tight">${heroWaiting()}${pendingPanel()}${recentPanel()}</div>
        ${navB('Inicio', 2)}</div>`,
      '«Pendientes · n» y «También te espera» son ahora una sola lista (decisión 2): mismo contador, mismo globito en la barra y una tarjeta por pedido. La franja de estado es lo único que cambia de color con el estado; el resto de la pantalla no se pinta.'),

    fig('3 · Calma y el resto', 'servicios, uso del plan y el aviso del círculo',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body tight">${heroCalm()}
          ${panel(`<div class="row"><span class="grow sm">Permite «Mostrar sobre otras apps» para que aparezca el círculo de Koda.</span><span class="chip go">Permitir</span></div>`)}
          ${sec('Uso del plan')}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="sm">Claude · max</span><span class="xs mut">hace 3 min</span></div>
            <div><div class="spread xs mut"><span>5 horas</span><span>68%</span></div><div class="prog" style="height:6px;margin-top:4px"><i style="width:68%;background:var(--ink)"></i></div></div>
            <div><div class="spread xs mut"><span>Semana</span><span>41%</span></div><div class="prog" style="height:6px;margin-top:4px"><i style="width:41%;background:var(--ink)"></i></div></div>
            <div class="xs mut">Se reinicia en 2 h 10 min</div>
          </div>`)}
          ${sec('Servicios')}
          ${panel(`<div class="row"><div class="grow"><div style="font:600 15px/22px">Postgres</div><div class="xs mut">localhost:5432 · solo lectura</div></div>${dot('var(--online)')}</div>`)}
        </div>
        ${navB('Inicio', 0)}</div>`,
      'El aviso del círculo es el que ya existe cuando falta el permiso, y su «Permitir» es verde como todos los demás (decisión 6): el verde es siempre permitir. «Uso del plan» y «Servicios» solo aparecen si la computadora los manda; no se inventan cifras.'),

    fig('4 · Sin conexión', 'lo último que llegó, marcado como no confirmado',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body tight">
          <div class="hero">${wash('var(--red)')}
            ${strip('Sin conexión', 'hace 12 min', 'var(--danger)')}
            <div class="spread" style="gap:14px">${koda(76, 'var(--red)')}<div class="grow"><div style="font:700 20px/26px var(--font)">No se encuentra tu computadora</div><div class="sm mut">Mismo Wi-Fi, despierta, con Koda abierto.</div></div></div>
            <div class="stack" style="gap:8px">${pill('Volver a probar', 'pri wide')}${pill('¿No se conecta?', 'sec wide')}</div>
          </div>
          ${sec('En curso · 1 · Sin confirmar')}
          ${panel(`<div class="row" style="opacity:.6">${seal('G', { size: 32, label: 'Gemini CLI' })}<div class="grow"><div style="font:600 15px/22px">Gemini CLI</div><div class="xs mut">kenai · último paso hace 12 min</div></div>${chip('Sin confirmar')}</div>`)}
          ${sec('Recientes')}
          ${panel(`<div class="row" style="opacity:.6">${dot('var(--online)')}<div class="grow"><div class="sm">Permitiste a Claude Code ejecutar un comando</div><div class="xs faint">15:12</div></div></div>`)}
        </div>
        ${navB('Inicio', 0)}</div>`,
      'Nada se borra al perder la conexión: lo que había queda atenuado y con su edad, y se dice que no está confirmado. Los pedidos siguen llegando por la notificación normal.'),

    fig('5 · El cajón de la cabecera', 'los sitios que no caben en el borde',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body">${heroWaiting()}${pendingPanel()}</div>
        ${navB('Inicio', 2)}${drawer({ active: 'Hoy', waiting: 2 })}</div>`,
      'El cajón entra desde la izquierda y lleva exactamente los cinco sitios que el humano nombró (decisión 1): Hoy, Abitobots, Finanzas, Agents y Actividad. Hoy aparece también en la barra, y se dice: es el sitio de uso diario y también la primera puerta del cajón. El globito de Hoy es el mismo número que el de Inicio.'),
  ],
});

/* ------------------------------------------------------------------ artboard 03 */

const hoyRow = ({ mark, who, title, chipT = '', chipK = '', body = '', block = false, pending = false, on = false }) => `
<div class="panel ${pending ? 'pend' : ''}${on ? ' on' : ''}${block ? ' flat' : ''}" style="${block ? 'border-color:color-mix(in srgb,var(--sun) 55%,transparent)' : ''}">
  <div class="pad" style="display:flex;flex-direction:column;gap:8px">
    <div class="spread">${mark}<span class="grow" style="font:600 15px/22px">${who}</span>${chipT ? chip(chipT, chipK) : ''}${on ? marcada() : ''}</div>
    <div class="sm mut">${title}</div>${body}
  </div>
</div>`;

/* The two pending requests of Hoy, and which one the edge bar decides: tapping a card is the only way to
   mark it, and the bar announces the marked card's own title before deciding (D15). */
const hoyPending = (marked) => `
  ${hoyRow({ mark: seal('F', { size: 28, role: 'sun', label: 'Finanzas' }), who: 'Finanzas', title: 'Quiere leer api.coingecko.com', chipT: 'Red', chipK: 'sun',
    body: `<div class="spread" style="gap:6px">${chip('Leer', '')}${chip('Host · api.coingecko.com', '')}</div>`, block: true, pending: true, on: marked === 0 })}
  ${hoyRow({ mark: seal('N', { size: 28, label: 'Noticias' }), who: 'Noticias', title: 'Propone cambiar el resumen de las 8', chipT: 'Esperando', chipK: 'sun', pending: true, on: marked === 1 })}`;

export const AB03 = artboard({
  title: 'Hoy · lo que pide tu sí, en una lista',
  kicker: 'KN-48 · dir. B elegida · Hoy es pestaña del borde: el estante de los Abitobots con sus estados, el bloqueo y el vacío sin motor',
  trade: 'Hoy es la pantalla que existe hoy como estante de Abitobots (<span class="mono">AbitobotsHoyScreen</span>), alcanzable desde Galería en una compilación de prueba. En la dirección elegida es una pestaña del borde, y la decisión se toma en la barra de acción: una tarjeta por pedido, el permiso con su palabra y su host, aprobar verde / rechazar rojo siempre a la misma altura. Con dos pedidos esperando, <b>una tarjeta está marcada</b> (anillo y palabra, no solo color), la barra <b>dice su título</b> antes de decidir y se marca <b>tocando la tarjeta</b>; la figura 7 enseña el otro estado, con la otra tarjeta marcada y el título de la barra cambiado. Lo que la computadora no puede dibujar se dice, nunca se rellena, y sin motor que sirva a Hoy se dice con una frase en tú.',
  cols: 3,
  figures: [
    fig('1 · Hoy con pedidos', 'una tarjeta por pedido; la decisión, en la barra del borde',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('Pendientes · 2', 'sun') })}
        <div class="body tight">
          ${hoyPending(0)}
          ${hoyRow({ mark: seal('F', { size: 28, role: 'go', label: 'Finanzas' }), who: 'Finanzas', title: 'Terminó el resumen del mes', chipT: 'Listo', chipK: 'go' })}
          ${hoyRow({ mark: seal('K', { size: 28, role: 'red', label: 'Koda' }), who: 'Koda', title: 'No pudo llegar a la carpeta del proyecto', chipT: 'Error', chipK: 'red' })}
        </div>
        ${actionbar(dec('Aprobar', 'Rechazar'), 'Quiere leer api.coingecko.com')}
        ${navB('Hoy', 2)}</div>`,
      'Una tarjeta por pedido y una sola decisión a la vez, en la barra del borde: la tarjeta marcada es la que la barra decide. Con dos pedidos esperando hay exactamente una marcada, con anillo y con la palabra «Marcada»: no solo color. La barra <b>dice el título del marcado</b> antes de decidir, y se marca <b>tocando la tarjeta</b>: no hay un selector aparte (D15). El permiso lleva su palabra y, cuando la trae, su host, tomados del <span class="mono">grant</span> y nunca del texto libre. El globito de Inicio y el contador de la cabecera dicen el mismo número.'),

    fig('2 · Lo que no se aprueba desde el teléfono', 'ejecutar se queda en la computadora',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('Pendientes · 1', 'sun') })}
        <div class="body tight">
          ${hoyRow({ mark: seal('F', { size: 28, role: 'sun', label: 'Finanzas' }), who: 'Finanzas', title: 'Quiere ejecutar un comando', chipT: 'Ejecutar', chipK: 'red', block: true,
            body: `${cmd('bash -lc "curl -s api.coingecko.com/v1/quotes"')}
              <div class="xs" style="color:var(--red)">Apruébalo en la computadora.</div>` })}
          <div class="panel"><div class="pad xs mut">Rechazar sí se puede desde el teléfono: no le da nada nuevo al bot. Aprobar no se ofrece porque el motor lo rechazaría igual.</div></div>
        </div>
        ${actionbar(`<div class="dec"><span class="b no">${icon.x(16)}<span>Rechazar</span></span></div>`)}
        ${navB('Hoy', 1)}</div>`,
      'Copiado de KN-43: el permiso <span class="mono">execute</span> se aprueba solo en la computadora. El teléfono lo dice con todas las letras y la barra del borde ofrece únicamente el botón que sí puede.'),

    fig('3 · Vacío', 'no hay nada pendiente, y no se inventa nada',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('Pendientes · 0', '') })}
        <div class="body">
          ${empty('var(--go)', 'No tienes nada pendiente.', 'Cuando un Abitobot necesite algo, aparece aquí y te llega la notificación.')}
        </div>
        ${navB('Hoy', 0)}</div>`,
      'El vacío dice qué va a aparecer ahí, no una lista fingida. Es el mismo texto que ya existe: <span class="mono">abitobots_hoy_empty</span>.'),

    fig('4 · Sin motor que sirva a Hoy', 'el estado vacío que pide la decisión 5',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('propuesta · texto nuevo', 'prop') })}
        <div class="body">
          ${empty('var(--role-faint)', 'Hoy todavía no tiene de dónde leer.', 'Conecta un motor que tenga Hoy.')}
          ${panel(`<div class="row">${icon.bot(20)}<span class="grow sm">Abitobots</span>${icon.chev(18)}</div>`)}
        </div>
        ${navB('Hoy', 0)}</div>`,
      'Hoy tiene su sitio en la barra aunque todavía no haya motor que lo sirva: el estado vacío lo dice en tú, con una sola frase («Conecta un motor que tenga Hoy»), marcada <b>propuesta</b> porque es copia nueva. Debajo, el atajo a Abitobots, que es donde se eligen los bots.'),

    fig('5 · Lo que esta versión no sabe dibujar', 'se dice, y se sigue viendo el resto',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('Pendientes · 2', 'sun') })}
        <div class="body tight">
          ${panel(`<div class="row">${icon.shield(20)}<span class="grow xs mut">Hay pedidos que esta versión no puede mostrar.</span></div>`, 'flat')}
          ${hoyRow({ mark: seal('N', { size: 28, label: 'Noticias' }), who: 'Noticias', title: 'Propone cambiar el resumen de las 8', chipT: 'Esperando', chipK: 'sun', block: true, pending: true, on: true })}
        </div>
        ${actionbar(dec('Aprobar', 'Rechazar'), 'Propone cambiar el resumen de las 8')}
        ${navB('Hoy', 2)}</div>`,
      'Se salta la fila, nunca el marco: un pedido cuyo tipo o permiso no conocemos no se dibuja, y se avisa que faltan. El resto sí se ve y sí se decide.'),

    fig('6 · Cargando y sin conexión', 'lo viejo se lee, no se toca',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('Pendientes · ?', '') })}
        <div class="body tight">
          <div class="panel"><div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div class="sk" style="width:60%"></div><div class="sk" style="height:12px;width:90%"></div><div class="sk" style="height:12px;width:70%"></div>
          </div></div>
          <div class="xs faint" style="padding:0 4px">Actualizando…</div>
          <div class="panel"><div class="pad spread">${dot('var(--danger)')}<span class="grow xs mut">Sin conexión con tu computadora. Lo que ves es de hace 12 min.</span>${pill('Reintentar', 'sec')}</div></div>
        </div>
        ${navB('Hoy', 0)}</div>`,
      'Cargar no es un vacío: se ven los huecos donde va a llegar cada fila. Si la conexión se corta, la lista queda con su edad y un reintento que solo vuelve a pedirla.'),

    fig('7 · La otra marcada', 'tocar la tarjeta muda la marca; la barra muda su título',
      `<div class="ph">${sb()}${hd('Hoy', { menu: true, right: chip('Pendientes · 2', 'sun') })}
        <div class="body tight">
          ${hoyPending(1)}
          <div class="panel"><div class="pad xs mut">Se tocó la segunda tarjeta: el anillo y la palabra se mudaron, y la barra ya dice su título.</div></div>
        </div>
        ${actionbar(dec('Aprobar', 'Rechazar'), 'Propone cambiar el resumen de las 8')}
        ${navB('Hoy', 2)}</div>`,
      'El segundo estado, el mismo Hoy: la tarjeta marcada es ahora la de Noticias y la barra del borde anuncia <b>su</b> título, el de la tarjeta, sin inventar texto. Tocar la tarjeta es la única forma de marcarla: no hay un selector, ni un botón de «seleccionar», ni una marca que se ponga sola. Aprobar o rechazar decide sobre la marcada, una sola vez.'),
  ],
});

/* ------------------------------------------------------------------ artboard 04 */

export const AB04 = artboard({
  title: 'Preguntas y permisos · decidir sin dudar',
  kicker: 'KN-48 · dir. B elegida · pregunta, permiso, notificación y lo que queda después de decidir',
  trade: 'Las preguntas van en lista, con la marca del CLI que pregunta y el reloj de lo que queda. Los permisos llevan el comando exacto y su decisión en la barra de acción del borde, a la misma altura siempre: Permitir verde, Denegar rojo, también en la hoja de aprobación y en la notificación. «Permitir» en la notificación <b>no decide</b>: abre esta tarjeta, y la tarjeta es la que decide (KN-45). Todos los textos son los de la app.',
  cols: 4,
  figures: [
    fig('1 · Pregunta · una opción', 'la lista con la marca del CLI',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">${questionCore()}</div>
        ${actionbar(`<div style="display:flex;gap:8px">${pill('Atrás', 'sec', 'style="flex:1"')}${pill('Siguiente', 'pri', 'style="flex:1"')}</div>`)}
        ${navB('Ninguna', 0)}</div>`,
      'Cada opción es una fila con su tecla, su nombre y su descripción, como la lista de Consola. Los segmentos dicen en qué pregunta vas y el chip del reloj, cuánto queda antes de que caduque. Lo que avanza vive en el borde, donde llega el pulgar.'),

    fig('2 · Pregunta · varias', 'casillas, y una sola forma de enviar',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">
          <div class="xs mut" style="padding:0 4px">Pregunta 2 de 2 · Elige una o más</div>
          <div class="hd" style="min-height:auto;padding:0 4px 4px">${seal('C', { size: 32, label: 'Codex' })}<span class="t" style="font:600 16px/22px">Codex tiene una pregunta</span></div>
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div class="qb">¿Qué archivos reviso antes de tocar el esquema?</div>
            <div class="stack">
              <div class="qopt on"><span class="qk">1</span><div class="grow"><div class="qb" style="font-size:15px">migraciones/</div></div><span class="ck">${icon.check(12)}</span></div>
              <div class="qopt"><span class="qk">2</span><div class="grow"><div class="qb" style="font-size:15px">modelos/</div></div><span class="ck"></span></div>
              <div class="qopt on"><span class="qk">3</span><div class="grow"><div class="qb" style="font-size:15px">pruebas/esquema/</div></div><span class="ck">${icon.check(12)}</span></div>
            </div>
          </div>`)}
        </div>
        ${actionbar(pill('Enviar respuesta', 'pri wide'))}
        ${navB('Ninguna', 0)}</div>`,
      'La selección múltiple usa casillas, la única usa círculo: la forma dice si puedes elegir una o varias. Nada se envía hasta tocar Enviar, que también está en la barra del borde.'),

    fig('3 · Pregunta sin respuestas activadas', 'se dice dónde se responde',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div class="spread">${seal('CC', { size: 28, label: 'Claude Code' })}<span class="grow" style="font:600 15px/22px">Claude Code tiene una pregunta</span></div>
            <div class="sm mut">Respóndela en tu computadora. Para responder aquí, activa «Dejar que el teléfono responda las preguntas de Claude Code» en Koda, en tu computadora.</div>
          </div>`)}
          <div class="xs faint" style="padding:0 4px">Esa pregunta ya no está esperando.</div>
        </div>
        ${actionbar(pill('Aceptar', 'sec wide'))}
        ${navB('Ninguna', 0)}</div>`,
      'Cuando la computadora no deja responder al teléfono, no se dibujan opciones que no van a llegar a ningún lado: se explica dónde se responde, con el texto que existe.'),

    fig('4 · Permiso · el hero de Inicio', 'el comando entero y la decisión en el borde',
      `<div class="ph">${sb()}
        <div class="body flush">${heroRequest()}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="xs mut grow">Para permitir, el teléfono tiene que estar desbloqueado. Denegar no.</span></div>
            <div class="spread"><span class="xs mut grow">Si ya lo pediste en la computadora, el pedido se cierra solo aquí.</span>${chip('Claude Code')}</div>
          </div>`)}
        </div>
        ${actionbar(dec())}
        ${navB('Inicio', 1)}</div>`,
      'El permiso vive en el hero porque es lo más urgente de Inicio. Permitir es verde y Denegar rojo en la barra del borde, la misma que decide en Hoy y en el resto de las pantallas. Permitir es un solo toque con el teléfono desbloqueado.'),

    fig('5 · Permiso · la hoja', 'la misma decisión, sin salir de donde estabas',
      `<div class="ph">${sb()}${hd('Inicio', {})}
        <div class="body" style="opacity:.4">${pendingPanel({ marked: 0 })}</div>
        <div style="position:absolute;left:0;right:0;bottom:0;background:var(--panel);border-top:1px solid var(--line);border-radius:var(--r-sheet) var(--r-sheet) 0 0;padding:16px 16px 22px;display:flex;flex-direction:column;gap:10px">
          <div style="width:36px;height:4px;border-radius:2px;background:var(--sec);margin:0 auto 2px"></div>
          <div class="spread">${seal('CC', { size: 32, label: 'Claude Code' })}<span class="grow" style="font:600 16px/22px">Necesita tu aprobación</span><span class="chip sun">1:12</span></div>
          <div class="sm mut">Claude Code quiere ejecutar un comando en kenai.</div>
          ${cmd('npm run build --workspace web')}
          <div class="xs" style="color:var(--sun)">Permítelo solo si lo pediste tú.</div>
          ${tgt('Permiso · Claude Code')}
          ${dec()}
        </div>
        ${navB('Inicio', 1)}</div>`,
      'La hoja repite la tarjeta sobre lo que estabas mirando. Permitir es <b>verde también aquí</b> (decisión 6): antes la app pintaba esta hoja de blanco y el hero de verde, y ahora el verde dice permitir en todas las pantallas. Mismo par de botones, misma altura: aprender una vez sirve en los dos sitios. Y la hoja decide sobre la tarjeta marcada, así que dice su título igual que la barra del borde (D15).'),

    fig('6 · La notificación', '«Permitir» aquí no decide: abre la tarjeta',
      `<div class="ph">${sb()}
        <div class="body" style="padding-top:8px">
          <div class="notif">
            <div class="sh">${koda(20, 'var(--sun)')}<span>Kenai · ahora</span></div>
            <div class="ttl">Claude Code espera tu sí</div>
            <div class="bd">Quiere ejecutar un comando en kenai.</div>
            <div class="ac"><span class="no">Denegar</span><span>Revisar</span><span class="go">Permitir</span></div>
          </div>
          <div class="panel flat"><div class="pad xs mut">Permitir abre la tarjeta de la app: la decisión se toma donde el comando se lee entero y el teléfono puede estar desbloqueado.</div></div>
          <div class="spread" style="padding:0 4px">${icon.chev(18)}<span class="xs mut grow">Esa tarjeta es la que decide (KN-04 S10 y KN-45).</span></div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'Es la única superficie que queda para avisar (KN-46 quitó la isla): un pedido llega por la notificación normal y la notificación no decide nada. Su «Permitir» es verde y su «Denegar» rojo, como en la app, pero el verde abre la tarjeta: la etiqueta dice «Permitir» porque es la acción que va a ocurrir, no una decisión que se tome aquí.'),

    fig('7 · Después de decidir', 'lo que la computadora recibió',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body tight">
          <div class="hero">${wash('var(--go)')}
            ${strip('Permitido', 'tu computadora lo recibió', 'var(--go)', '')}
            <div class="spread" style="gap:14px">${koda(76, 'var(--go)')}<div class="grow"><div style="font:700 20px/26px var(--font)">Permitiste a Claude Code</div><div class="sm mut">ejecutar un comando en kenai</div></div></div>
            <div class="xs mut">15:26 · guardado en Actividad</div>
          </div>
          ${sec('Lo siguiente')}
          ${panel(`<div class="row">${seal('G', { size: 32, label: 'Gemini CLI' })}<div class="grow"><div style="font:600 15px/22px">Gemini CLI tiene una pregunta</div><div class="xs mut">¿Qué carpeta miro primero?</div></div><span class="chip go">Responder</span></div>`)}
        </div>
        ${navB('Inicio', 0)}</div>`,
      'El resultado dice qué recibió la computadora, no qué crees que hiciste. Si el envío falla, el hero se pinta de rojo y ofrece «Volver a intentar».'),

    fig('8 · Lo que no se puede permitir', 'comando cortado y envío que no llegó',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body tight">
          <div class="hero">${wash('var(--red)')}
            ${strip('Tu decisión no llegó', 'el pedido sigue esperando', 'var(--danger)', '')}
            <div class="sm mut">Se cortó la conexión mientras se enviaba. Nada se perdió: puedes intentarlo otra vez.</div>
            ${pill('Volver a intentar', 'pri wide')}
          </div>
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="xs mut grow">Este comando llegó cortado al teléfono: no se puede permitir.</span>${chip('Cortado', 'red')}</div>
            <div class="xs faint">Todavía puedes denegarlo.</div>
          </div>`)}
        </div>
        ${actionbar(`<div class="dec"><span class="b no">${icon.x(16)}<span>Denegar</span></span></div>`)}
        ${navB('Inicio', 1)}</div>`,
      'Los dos casos en que Permitir desaparece: el comando no se puede mostrar entero, o el permiso se cortó. Denegar siempre queda, porque denegar no concede nada, y sigue en la barra del borde.'),
  ],
});
