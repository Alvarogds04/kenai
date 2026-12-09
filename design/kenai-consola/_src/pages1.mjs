// Artboards 01-04: the two directions, Inicio, Hoy, and questions and permissions.
import { icon, sb, hd, koda, seal, wash, chip, dot, pill, sec, sep, panel, cmd, dec, actionbar, navA, navB, drawer, fig, artboard } from './ui.mjs';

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
  ${dec('Permitir', 'Denegar')}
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

const pendingPanel = () => `
${sec('Pendientes · 2')}
${panel(`
  <div class="row">${seal('CC', { size: 32, label: 'Claude Code' })}<div class="grow"><div style="font:600 15px/22px">Permiso · Claude Code</div><div class="xs mut">Quiere ejecutar un comando</div></div>${chip('1:12', 'sun')}</div>
  ${sep()}
  <div class="row">${seal('G', { size: 32, label: 'Gemini CLI' })}<div class="grow"><div style="font:600 15px/22px">Pregunta · Gemini CLI</div><div class="xs mut">¿Qué carpeta miro primero?</div></div>${icon.chev(18)}</div>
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
  <div class="msg" style="max-width:70%">
    <div class="who">Vos</div>
    <div class="att">
      <div class="att-ic"><i></i><b>TS</b></div>
      <div class="att-tx grow"><b>vite.config.ts</b><span>2,4 KB · adjunto</span></div>
      ${chip('propuesta', 'prop')}
    </div>
  </div>
</div>`;

const composeA = (text = 'Pregúntame lo que quieras…') => `
<div class="compose">
  <div class="field">${text}</div>
  <div class="bar">
    <span class="plus">${icon.plus(22)}</span>
    <span class="sp"></span>
    <span class="model">${icon.bot(14)} Claude Sonnet 4.5 ${icon.down(14)}</span>
    <span class="send">${icon.send(20)}</span>
  </div>
</div>`;

const composeB = (text = 'Pregúntame lo que quieras…') => `
<div class="compose">
  <div class="bar" style="gap:10px">
    <span class="plus" style="width:40px;height:40px;flex:none">${icon.plus(18)}</span>
    <span class="grow" style="color:var(--dim);padding:0 2px">${text}</span>
    <span class="send" style="width:40px;height:40px">${icon.send(18)}</span>
  </div>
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
  title: 'Kenai Consola · las dos direcciones',
  kicker: 'KN-48 · dos dudas reales, dos direcciones · el resto es común',
  trade: 'Las dos dudas que el humano tiene que elegir: <b>a</b> por dónde se navega y <b>b</b> dónde viven el «+» del chat y los botones que deciden. A y B comparten todo lo demás: tema oscuro real de Kenai, una columna, aprobar verde / denegar rojo, preguntas en lista, contadores con globito y adjuntos en tarjeta. Ninguna de las dos dibuja la isla flotante: la que se quitó en KN-46 no aparece; la burbuja de Koda se conserva y vive en la lámina 12.',
  cols: 3,
  legend: `${chip('A · la barra de hoy', 'ink')}${chip('B · la barra al borde', 'ink')}${chip('lo demás es idéntico', '')}`,
  figures: [
    fig('A1 · Inicio', 'la barra de cuatro pestañas de hoy',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body">${heroRequest()}${pendingPanel()}</div>
        ${navA('Inicio', 2)}</div>`,
      'La barra que Kenai ya tiene (Inicio · Agents · Chat · Ajustes), con el globito de pedidos en Inicio, como hoy. Solo se aplana: superficies planas, sin sombra, y el seleccionado en <span class="mono">panel2</span>. Hoy y Abitobots se abren desde Inicio y desde Agents, porque no tienen pestaña.'),

    fig('A2 · Chat', 'el «+» en la fila del compositor, el modelo en la cabecera',
      `<div class="ph">${sb()}${hd('Chat', { right: `<span class="ic ghost">${icon.list(18)}</span><span class="model">Claude Sonnet 4.5 ${icon.down(14)}</span>` })}
        <div class="body">${messageThread()}</div>
        <div style="padding:0 16px 8px">${composeA()}</div>
        ${navA('Chat', 0)}</div>`,
      'Una sola fila de acciones a la derecha del campo: «+», modelo y enviar. El modelo sigue en la cabecera, como decidió KN-20; el «+» no lo repite.'),

    fig('A3 · Pregunta', 'los botones de decidir pegados a lo que deciden',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">${questionCore()}
          <div style="margin-top:auto;display:flex;gap:8px">
            ${pill('Atrás', 'sec', 'style="flex:1"')}${pill('Siguiente', 'pri', 'style="flex:1"')}
          </div></div>
        ${navA('Ninguna', 0)}</div>`,
      'La decisión va dentro de la tarjeta de la pregunta, sin barra propia: lo que se decide y lo que se toca están en el mismo sitio.'),

    fig('B1 · Inicio', 'barra al borde y cajón para los demás sitios',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.menu(18)}</span>` })}
        <div class="body">${heroWaiting()}${pendingPanel()}</div>
        ${navB('Inicio', 2)}${drawer()}</div>`,
      'La barra se pega al borde inferior (sin flotar, con una línea arriba) y la cabecera abre un cajón con los sitios que no caben: Hoy, Abitobots, Finanzas, Agents, Actividad. Los cuatro del borde son los de uso diario.'),

    fig('B2 · Chat', 'el «+» dentro del campo, el modelo dentro del «+»',
      `<div class="ph">${sb()}${hd('Chat', { right: `<span class="ic ghost">${icon.list(18)}</span>` })}
        <div class="body">${messageThread()}</div>
        <div style="padding:0 16px 8px">${composeB()}</div>
        ${navB('Chat', 0)}</div>`,
      'El «+» entra al campo como icono de la izquierda y la elección de modelo se muda al menú del «+»: una sola pastilla en el campo y la cabecera limpia. Cambia lo que KN-20 dejó en la cabecera.'),

    fig('B3 · Pregunta', 'barra de decisión al borde, al alcance del pulgar',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">${questionCore()}</div>
        ${actionbar(`<div style="display:flex;gap:8px">${pill('Atrás', 'sec', 'style="flex:1"')}${pill('Siguiente', 'pri', 'style="flex:1"')}</div>`)}
        ${navB('Ninguna', 0)}</div>`,
      'La barra de acción vive al borde, siempre a la misma altura, aunque la pregunta sea larga. La decisión se separa de lo que se decide y gana alcance; pierde el vínculo visual.'),
  ],
});

/* ------------------------------------------------------------------ artboard 02 */

export const AB02 = artboard({
  title: 'Inicio · todo lo que hace hoy, con el lenguaje de Consola',
  kicker: 'KN-48 · dir. A · Inicio: hero, franja, pendientes, en curso, recientes, uso del plan, servicios',
  trade: 'Nada de lo que Inicio hace hoy se pierde: el hero negro con su resplandor y su estado (permiso, espera, calma, sin conexión, resultado), la franja de estado con el contador, «Pendientes · n», «En curso · n», «Recientes», el uso del plan y los servicios. Cambia el orden de lectura: lo que te frena va primero y con el botón que decide pegado al comando. Los textos son los de <span class="mono">i18n/app-strings.es.json</span>; los nombres y cifras son inventados.',
  cols: 4,
  figures: [
    fig('1 · Permiso en el hero', 'decidir sin salir de Inicio',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body">${heroRequest()}${pendingPanel()}${runningPanel()}</div>
        ${navA('Inicio', 2)}</div>`,
      'El comando exacto, entero y sin truncar, y debajo Permitir (verde) / Denegar (rojo). Permitir pide el teléfono desbloqueado; Denegar no. Un comando que la computadora cortó no ofrece Permitir.'),

    fig('2 · Espera y trabajo', 'la franja dice qué pasa; las listas, qué toca',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body tight">${heroWaiting()}${pendingPanel()}${recentPanel()}</div>
        ${navA('Inicio', 2)}</div>`,
      'La franja de estado es lo único que cambia de color con el estado (sol espera, verde terminó, azul en curso, rojo error); el resto de la pantalla no se pinta.'),

    fig('3 · Calma y el resto', 'servicios, uso del plan y el aviso del círculo',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body tight">${heroCalm()}
          ${panel(`<div class="row"><span class="grow sm">Permite «Mostrar sobre otras apps» para que aparezca el círculo de Koda.</span><span class="chip ink">Permitir</span></div>`)}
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
        ${navA('Inicio', 0)}</div>`,
      'El aviso del círculo es el que ya existe cuando falta el permiso. «Uso del plan» y «Servicios» solo aparecen si la computadora los manda; no se inventan cifras.'),

    fig('4 · Sin conexión', 'lo último que llegó, marcado como no confirmado',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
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
        ${navA('Inicio', 0)}</div>`,
      'Nada se borra al perder la conexión: lo que había queda atenuado y con su edad, y se dice que no está confirmado. Los pedidos siguen llegando por la notificación normal.'),
  ],
});

/* ------------------------------------------------------------------ artboard 03 */

const hoyRow = ({ mark, who, title, chipT = '', chipK = '', body = '', actions = '', block = false }) => `
<div class="panel ${block ? 'flat' : ''}" style="${block ? 'border-color:color-mix(in srgb,var(--sun) 55%,transparent)' : ''}">
  <div class="pad" style="display:flex;flex-direction:column;gap:8px">
    <div class="spread">${mark}<span class="grow" style="font:600 15px/22px">${who}</span>${chipT ? chip(chipT, chipK) : ''}</div>
    <div class="sm mut">${title}</div>${body}${actions}
  </div>
</div>`;

export const AB03 = artboard({
  title: 'Hoy · lo que pide tu sí, en una lista',
  kicker: 'KN-48 · dir. A · Hoy: el estante de los Abitobots, con sus cuatro estados y el bloqueo',
  trade: 'Hoy es la pantalla que existe hoy como estante de Abitobots (<span class="mono">AbitobotsHoyScreen</span>), alcanzable desde Galería en una compilación de prueba. El diseño la convierte en el sitio donde se decide y le da el lenguaje de Consola: una tarjeta por pedido, el permiso con su palabra y su host, y aprobar verde / rechazar rojo pegados a la tarjeta. Lo que la computadora no puede dibujar se dice, nunca se rellena.',
  cols: 3,
  figures: [
    fig('1 · Hoy con pedidos', 'una tarjeta por fila, con su decisión',
      `<div class="ph">${sb()}${hd('Hoy', { back: true, right: chip('Pendientes · 3', 'sun') })}
        <div class="body tight">
          ${hoyRow({ mark: seal('F', { size: 28, role: 'sun', label: 'Finanzas' }), who: 'Finanzas', title: 'Quiere leer api.coingecko.com', chipT: 'Red', chipK: 'sun',
            body: `<div class="spread" style="gap:6px">${chip('Leer', '')}${chip('Host · api.coingecko.com', '')}</div>`,
            actions: `<div class="dec compact"><span class="b no">${icon.x(15)}Rechazar</span><span class="b yes">${icon.check(15)}Aprobar</span></div>`, block: true })}
          ${hoyRow({ mark: seal('N', { size: 28, label: 'Noticias' }), who: 'Noticias', title: 'Propone cambiar el resumen de las 8', chipT: 'Esperando', chipK: 'sun',
            actions: `${dec('Aprobar', 'Rechazar', 'compact')}` })}
          ${hoyRow({ mark: seal('F', { size: 28, role: 'go', label: 'Finanzas' }), who: 'Finanzas', title: 'Terminó el resumen del mes', chipT: 'Listo', chipK: 'go' })}
          ${hoyRow({ mark: seal('K', { size: 28, role: 'red', label: 'Koda' }), who: 'Koda', title: 'No pudo llegar a la carpeta del proyecto', chipT: 'Error', chipK: 'red' })}
        </div>
        ${navA('Hoy', 3)}</div>`,
      'El permiso lleva su palabra y, cuando la trae, su host, tomados del <span class="mono">grant</span> y nunca del texto libre. Los contadores son globitos como el de Inicio.'),

    fig('2 · Lo que no se aprueba desde el teléfono', 'ejecutar se queda en la computadora',
      `<div class="ph">${sb()}${hd('Hoy', { back: true, right: chip('Pendientes · 1', 'sun') })}
        <div class="body tight">
          ${hoyRow({ mark: seal('F', { size: 28, role: 'sun', label: 'Finanzas' }), who: 'Finanzas', title: 'Quiere ejecutar un comando', chipT: 'Ejecutar', chipK: 'red', block: true,
            body: `${cmd('bash -lc "curl -s api.coingecko.com/v1/quotes"')}
              <div class="xs" style="color:var(--red)">Apruébalo en la computadora.</div>`,
            actions: `<div class="dec compact"><span class="b no" style="flex:1">${icon.x(15)}Rechazar</span></div>` })}
          <div class="panel"><div class="pad xs mut">Rechazar sí se puede desde el teléfono: no le da nada nuevo al bot. Aprobar no se ofrece porque el motor lo rechazaría igual.</div></div>
        </div>
        ${navA('Hoy', 1)}</div>`,
      'Copiado de KN-43: el permiso <span class="mono">execute</span> se aprueba solo en la computadora. El teléfono lo dice con todas las letras y ofrece únicamente el botón que sí puede.'),

    fig('3 · Vacío', 'no hay nada pendiente, y no se inventa nada',
      `<div class="ph">${sb()}${hd('Hoy', { back: true, right: chip('Pendientes · 0', '') })}
        <div class="body">
          <div class="stack" style="align-items:center;gap:6px;padding:48px 24px;text-align:center">
            ${koda(104, 'var(--go)')}
            <div class="hl">No tienes nada pendiente.</div>
            <div class="sm mut">Cuando un Abitobot necesite algo, aparece aquí y te llega la notificación.</div>
          </div>
        </div>
        ${navA('Hoy', 0)}</div>`,
      'El vacío dice qué va a aparecer ahí, no una lista fingida. Es el mismo texto que ya existe: <span class="mono">abitobots_hoy_empty</span>.'),

    fig('4 · Lo que esta versión no sabe dibujar', 'se dice, y se sigue viendo el resto',
      `<div class="ph">${sb()}${hd('Hoy', { back: true, right: chip('Pendientes · 2', 'sun') })}
        <div class="body tight">
          ${panel(`<div class="row">${icon.shield(20)}<span class="grow xs mut">Hay pedidos que esta versión no puede mostrar.</span></div>`, 'flat')}
          ${hoyRow({ mark: seal('N', { size: 28, label: 'Noticias' }), who: 'Noticias', title: 'Propone cambiar el resumen de las 8', chipT: 'Esperando', chipK: 'sun', actions: dec('Aprobar', 'Rechazar', 'compact') })}
        </div>
        ${navA('Hoy', 2)}</div>`,
      'Se salta la fila, nunca el marco: un pedido cuyo tipo o permiso no conocemos no se dibuja, y se avisa que faltan. El resto sí se ve y sí se decide.'),

    fig('5 · Cargando y sin conexión', 'lo viejo se lee, no se toca',
      `<div class="ph">${sb()}${hd('Hoy', { back: true, right: chip('Pendientes · ?', '') })}
        <div class="body tight">
          <div class="panel"><div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div class="sk" style="width:60%"></div><div class="sk" style="height:12px;width:90%"></div><div class="sk" style="height:12px;width:70%"></div>
          </div></div>
          <div class="panel"><div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div class="sk" style="width:45%"></div><div class="sk" style="height:12px;width:80%"></div>
          </div></div>
          <div class="xs faint" style="padding:0 4px">Actualizando…</div>
          <div class="panel"><div class="pad spread">${dot('var(--danger)')}<span class="grow xs mut">Sin conexión con tu computadora. Lo que ves es de hace 12 min.</span>${pill('Reintentar', 'sec')}</div></div>
        </div>
        ${navA('Hoy', 0)}</div>`,
      'Cargar no es un vacío: se ven los huecos donde va a llegar cada fila. Si la conexión se corta, la lista queda con su edad y un reintento que solo vuelve a pedirla.'),
  ],
});

/* ------------------------------------------------------------------ artboard 04 */

export const AB04 = artboard({
  title: 'Preguntas y permisos · decidir sin dudar',
  kicker: 'KN-48 · dir. A · pregunta, permiso, notificación y lo que queda después de decidir',
  trade: 'Las preguntas van en lista, con la marca del CLI que pregunta y el reloj de lo que queda. Los permisos llevan el comando exacto y su decisión pegada debajo: Permitir verde, Denegar rojo. «Permitir» en la notificación <b>no decide</b>: abre esta tarjeta, y la tarjeta es la que decide (KN-45). Todos los textos son los de la app.',
  cols: 4,
  figures: [
    fig('1 · Pregunta · una opción', 'la lista con la marca del CLI',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">${questionCore()}
          <div style="margin-top:auto;display:flex;gap:8px">${pill('Atrás', 'sec', 'style="flex:1"')}${pill('Siguiente', 'pri', 'style="flex:1"')}</div>
        </div>${navA('Ninguna', 0)}</div>`,
      'Cada opción es una fila con su tecla, su nombre y su descripción, como la lista de Consola. Los segmentos dicen en qué pregunta vas y el chip del reloj, cuánto queda antes de que caduque.'),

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
          <div style="margin-top:auto">${pill('Enviar respuesta', 'pri wide')}</div>
        </div>${navA('Ninguna', 0)}</div>`,
      'La selección múltiple usa casillas, la única usa círculo: la forma dice si puedes elegir una o varias. Nada se envía hasta tocar Enviar.'),

    fig('3 · Pregunta sin respuestas activadas', 'se dice dónde se responde',
      `<div class="ph">${sb()}${hd('Pregunta', { back: true })}
        <div class="body">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div class="spread">${seal('CC', { size: 28, label: 'Claude Code' })}<span class="grow" style="font:600 15px/22px">Claude Code tiene una pregunta</span></div>
            <div class="sm mut">Respóndela en tu computadora. Para responder aquí, activa «Dejar que el teléfono responda las preguntas de Claude Code» en Koda, en tu computadora.</div>
            ${pill('Aceptar', 'sec wide')}
          </div>`)}
          <div class="xs faint" style="padding:0 4px">Esa pregunta ya no está esperando.</div>
        </div>${navA('Ninguna', 0)}</div>`,
      'Cuando la computadora no deja responder al teléfono, no se dibujan opciones que no van a llegar a ningún lado: se explica dónde se responde, con el texto que existe.'),

    fig('4 · Permiso · el hero de Inicio', 'el comando entero y la decisión debajo',
      `<div class="ph">${sb()}
        <div class="body flush">${heroRequest()}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="xs mut grow">Para permitir, el teléfono tiene que estar desbloqueado. Denegar no.</span></div>
            <div class="spread"><span class="xs mut grow">Si ya lo pediste en la computadora, el pedido se cierra solo aquí.</span>${chip('Claude Code')}</div>
          </div>`)}
        </div>
        ${navA('Inicio', 1)}</div>`,
      'El permiso vive en el hero porque es lo más urgente de Inicio. Permitir es un solo toque con el teléfono desbloqueado; no hay huella que el teléfono no pueda mostrar.'),

    fig('5 · Permiso · la hoja', 'la misma decisión, sin salir de donde estabas',
      `<div class="ph">${sb()}${hd('Inicio', {})}
        <div class="body" style="opacity:.4">${pendingPanel()}</div>
        <div style="position:absolute;left:0;right:0;bottom:0;background:var(--panel);border-top:1px solid var(--line);border-radius:var(--r-sheet) var(--r-sheet) 0 0;padding:16px 16px 22px;display:flex;flex-direction:column;gap:10px">
          <div style="width:36px;height:4px;border-radius:2px;background:var(--sec);margin:0 auto 2px"></div>
          <div class="spread">${seal('CC', { size: 32, label: 'Claude Code' })}<span class="grow" style="font:600 16px/22px">Necesita tu aprobación</span><span class="chip sun">1:12</span></div>
          <div class="sm mut">Claude Code quiere ejecutar un comando en kenai.</div>
          ${cmd('npm run build --workspace web')}
          <div class="xs" style="color:var(--sun)">Permítelo solo si lo pediste tú.</div>
          ${dec('Permitir', 'Denegar')}
        </div></div>`,
      'La hoja repite la tarjeta sobre lo que estabas mirando. Mismo par de botones, misma posición: aprender una vez sirve en los dos sitios.'),

    fig('6 · La notificación', '«Permitir» aquí no decide: abre la tarjeta',
      `<div class="ph">${sb()}
        <div class="body" style="padding-top:8px">
          <div class="notif">
            <div class="sh">${koda(20, 'var(--sun)')}<span>Kenai · ahora</span></div>
            <div class="ttl">Claude Code espera tu sí</div>
            <div class="bd">Quiere ejecutar un comando en kenai.</div>
            <div class="ac"><span>Denegar</span><span>Revisar</span><span class="go">Permitir</span></div>
          </div>
          <div class="panel flat"><div class="pad xs mut">Permitir abre la tarjeta de la app: la decisión se toma donde el comando se lee entero y el teléfono puede estar desbloqueado.</div></div>
          <div class="spread" style="padding:0 4px">${icon.chev(18)}<span class="xs mut grow">Esa tarjeta es la lámina 4 o 5.</span></div>
        </div>
        ${navA('Ninguna', 0)}</div>`,
      'Es la única superficie que queda para avisar (KN-46 quitó la isla): un pedido llega por la notificación normal y la notificación no decide nada. La franja de la sombra la dibuja Android y aquí se aproxima.'),

    fig('7 · Después de decidir', 'lo que la computadora recibió',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body tight">
          <div class="hero">${wash('var(--go)')}
            ${strip('Permitido', 'tu computadora lo recibió', 'var(--go)', '')}
            <div class="spread" style="gap:14px">${koda(76, 'var(--go)')}<div class="grow"><div style="font:700 20px/26px var(--font)">Permitiste a Claude Code</div><div class="sm mut">ejecutar un comando en kenai</div></div></div>
            <div class="xs mut">15:26 · guardado en Actividad</div>
          </div>
          ${sec('Lo siguiente')}
          ${panel(`<div class="row">${seal('G', { size: 32, label: 'Gemini CLI' })}<div class="grow"><div style="font:600 15px/22px">Gemini CLI tiene una pregunta</div><div class="xs mut">¿Qué carpeta miro primero?</div></div><span class="chip ink">Responder</span></div>`)}
        </div>
        ${navA('Inicio', 0)}</div>`,
      'El resultado dice qué recibió la computadora, no qué crees que hiciste. Si el envío falla, el hero se pinta de rojo y ofrece «Volver a intentar».'),

    fig('8 · Lo que no se puede permitir', 'comando cortado y envío que no llegó',
      `<div class="ph">${sb()}${hd('Inicio', { right: `<span class="ic ghost">${icon.sun(18)}</span>` })}
        <div class="body tight">
          <div class="hero">${wash('var(--red)')}
            ${strip('Tu decisión no llegó', 'el pedido sigue esperando', 'var(--danger)', '')}
            <div class="sm mut">Se cortó la conexión mientras se enviaba. Nada se perdió: puedes intentarlo otra vez.</div>
            ${pill('Volver a intentar', 'pri wide')}
          </div>
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="xs mut grow">Este comando llegó cortado al teléfono: no se puede permitir.</span>${chip('Cortado', 'red')}</div>
            <div class="dec compact"><span class="b no" style="flex:1">${icon.x(15)}Denegar</span></div>
            <div class="xs faint">Todavía puedes denegarlo.</div>
          </div>`)}
        </div>
        ${navA('Inicio', 1)}</div>`,
      'Los dos casos en que Permitir desaparece: el comando no se puede mostrar entero, o el permiso se cortó. Denegar siempre queda, porque denegar no concede nada.'),
  ],
});
