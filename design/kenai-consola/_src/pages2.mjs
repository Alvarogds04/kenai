// Artboards 05-08: the chat, Abitobots, finanzas and Ajustes.
import { icon, sb, hd, koda, seal, chip, dot, pill, sec, sep, panel, cmd, navA, fig, artboard } from './ui.mjs';

/* ------------------------------------------------------------------ artboard 05 */

const headerChat = () => hd('Chat', { right: `<span class="ic ghost">${icon.list(18)}</span><span class="model">${icon.bot(14)} Claude Sonnet 4.5 ${icon.down(14)}</span>` });

const composeA = (text = 'Pregúntame lo que quieras…', { send = true } = {}) => `
<div class="compose">
  <div class="field">${text}</div>
  <div class="bar">
    <span class="plus">${icon.plus(22)}</span>
    <span class="sp"></span>
    <span class="model">${icon.bot(14)} Claude Sonnet 4.5 ${icon.down(14)}</span>
    <span class="send${send ? '' : ' off'}">${icon.send(20)}</span>
  </div>
</div>`;

const plusMenu = () => `
<div class="pop" role="menu" aria-label="Más">
  <div class="hd2">Adjuntar</div>
  <div class="it">${icon.doc(18)}<div class="l"><b>Archivo o captura</b><span>Va con el mensaje</span></div>${chip('propuesta', 'prop')}</div>
  <div class="hd2">Hablar con</div>
  <div class="it on">${seal('K', { size: 22, label: 'Koda' })}<div class="l"><b>Koda</b><span>El chat de siempre</span></div>${icon.check(16)}</div>
  <div class="it">${seal('F', { size: 22, label: 'Finanzas' })}<div class="l"><b>Finanzas</b><span>Abitobot · capa 1 no manda mensajes</span></div>${chip('propuesta', 'prop')}</div>
  <div class="hd2">Modelo</div>
  <div class="it on">${icon.bot(18)}<div class="l"><b>Claude Sonnet 4.5</b><span>El que permite tu computadora</span></div>${icon.check(16)}</div>
  <div class="it">${icon.bot(18)}<div class="l"><b>Codex</b><span>gpt-5 · semana 41%</span></div></div>
  <div class="hd2">Voz</div>
  <div class="it">${icon.mic(18)}<div class="l"><b>Dictar</b><span>Se transcribe en tu computadora</span></div>${chip('provisional', 'prop')}</div>
</div>`;

const drawerChats = () => `
<div class="drawer"><div class="sheet" style="width:300px" role="dialog" aria-label="Chats">
  <div class="spread" style="padding:6px 6px 10px">${pill('Nuevo chat', 'go')}</div>
  <div class="field2" style="min-height:44px;padding:10px 12px;display:flex;gap:8px;align-items:center">${icon.search(16)}<span class="grow xs mut">Buscar conversaciones</span></div>
  <div class="sh">Hoy</div>
  <div class="it on">Compilar la web</div>
  <div class="sh">Ayer</div>
  <div class="it">Por qué falla el build</div>
  <div class="it">Resumen del mes</div>
  <div class="sh">7 días</div>
  <div class="it">Migraciones del esquema</div>
  <div class="it" style="color:var(--dim)">Renombrar · Borrar</div>
</div></div>`;

export const AB05 = artboard({
  title: 'Chat · como Claude, con el «+» y lo que ya hace',
  kicker: 'KN-48 · dir. A · chat: vacío, con respuesta, menú del «+», conversaciones, fallo y sin conexión',
  trade: 'El chat de hoy ya tiene: una cabecera, la píldora del modelo, el cajón de conversaciones con buscador y grupos, Markdown con código y tablas, copiar / copiar el código / compartir, preguntar de nuevo y editar como mensaje nuevo, borrador guardado y estados sin conexión. Se le añade el lenguaje de Consola: el «+» redondo, el menú de adjuntos / modelo / Abitobot y la tarjeta de adjunto. Lo que no tiene marco en el cable va marcado <b>propuesta</b> o <b>provisional</b>, nunca como si existiera.',
  cols: 3,
  figures: [
    fig('1 · Vacío', 'cabecera única y compositor compartido',
      `<div class="ph">${sb()}${headerChat()}
        <div class="body">
          <div class="stack" style="align-items:center;gap:6px;padding:56px 24px;text-align:center">
            ${koda(96, 'var(--live)')}
            <div class="hl">Pregunta lo que quieras</div>
            <div class="sm mut">Tu mensaje va al modelo que elijas arriba del cuadro.</div>
          </div>
        </div>
        <div style="padding:0 16px 8px">${composeA()}</div>${navA('Chat', 0)}</div>`,
      'Es el mismo compositor en todos los estados del chat: el del vacío, el de la conversación, el de sin conexión y el de motor caído. El modelo se elige arriba del cuadro.'),

    fig('2 · Conversación', 'Markdown, código, acciones y un adjunto en tarjeta',
      `<div class="ph">${sb()}${headerChat()}
        <div class="body">
          <div class="chat">
            <div class="msg me">¿Por qué falla la compilación de la web?</div>
            <div class="msg"><div class="who">Claude Code</div>El alias de <span class="mono">vite</span> apunta a <span class="mono">src/</span> y la carpeta se llama <span class="mono">app/</span>.
              <div class="code">- alias: { '@': './src' }
+ alias: { '@': './app' }</div>
              <div class="xs mut" style="margin-top:6px">Corregido en 1 archivo.</div>
            </div>
            <div class="acts"><span class="a">${icon.copy(17)}</span><span class="a">${icon.code(17)}</span><span class="a">${icon.share(17)}</span><span class="a">${icon.refresh(17)}</span></div>
            <div class="msg me" style="max-width:80%"><div class="att"><div class="att-ic"><i></i><b>TS</b></div><div class="att-tx grow"><b>vite.config.ts</b><span>2,4 KB</span></div>${icon.chev(16)}</div></div>
            <div class="xs faint" style="text-align:center">Preguntar de nuevo · Editar como mensaje nuevo</div>
          </div>
        </div>
        <div style="padding:0 16px 8px">${composeA('¿Y el build de la app?')}</div>${navA('Chat', 0)}</div>`,
      'Las acciones son iconos con su nombre para TalkBack, como ya las dibuja la app. El adjunto va en tarjeta con su tipo, su nombre y su peso; el botón de la derecha lo abre.'),

    fig('3 · El menú del «+»', 'adjuntos, a quién le hablas y qué modelo',
      `<div class="ph">${sb()}${headerChat()}
        <div class="body"><div class="chat"><div class="msg me">Revisá el resumen del mes</div></div></div>
        <div style="padding:0 16px 8px;display:flex;flex-direction:column;gap:8px">
          ${plusMenu()}
          <div class="compose"><div class="field">Revisá el resumen del mes</div>
            <div class="bar"><span class="plus" style="background:var(--ink)">${icon.plus(22)}</span><span class="sp"></span><span class="model">${icon.bot(14)} Claude ${icon.down(14)}</span><span class="send">${icon.send(20)}</span></div>
          </div>
        </div>${navA('Chat', 0)}</div>`,
      'Tres grupos y nada más: qué adjuntas, a quién le hablas (Koda o un Abitobot) y con qué modelo. Adjuntar y hablar con un Abitobot son <b>propuesta</b>: no hay marco de adjuntos y la capa 1 de Abitobots no manda mensajes. Dictar es <b>provisional</b> (KN-18).'),

    fig('4 · Conversaciones', 'el cajón que ya existe, con el lenguaje nuevo',
      `<div class="ph">${sb()}${headerChat()}
        <div class="body"><div class="chat"><div class="msg me">Compilar la web</div></div></div>
        <div style="padding:0 16px 8px">${composeA()}</div>${navA('Chat', 0)}${drawerChats()}</div>`,
      'Se conserva tal cual: entra desde la izquierda con «Nuevo chat», buscador, grupos por fecha, la activa resaltada y mantener pulsada una fila para renombrar o borrar. Solo cambia la forma de las filas: 48 dp y radio 12.'),

    fig('5 · Un turno que falló', 'el motivo en rojo y una salida',
      `<div class="ph">${sb()}${headerChat()}
        <div class="body"><div class="chat">
          <div class="msg me">Compilá la app</div>
          <div class="msg"><div class="who">Claude Code</div>Empiezo por el módulo de red…
            <div class="xs" style="color:var(--red);margin-top:6px">Se perdió la conexión con tu computadora.</div>
          </div>
          <div class="spread" style="gap:8px"><span class="chip sun">${icon.refresh(14)}Reintentar</span><span class="chip">Editar como mensaje nuevo</span></div>
        </div></div>
        <div style="padding:0 16px 8px">${composeA('Compilá la app')}</div>${navA('Chat', 0)}</div>`,
      'El turno cortado deja el texto que llegó, el motivo con las palabras de la app y dos acciones. Nunca borra lo que estabas escribiendo: lo deja debajo.'),

    fig('6 · Sin conexión y el motor caído', 'el borrador se queda y el envío se apaga',
      `<div class="ph">${sb()}${headerChat()}
        <div class="body">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:4px"><div style="font:600 15px/22px">Tu motor no responde</div><div class="sm mut">Puedes leer las conversaciones que ya abriste. Para escribir, espera a que el motor vuelva.</div></div>`, 'flat')}
          <div class="chat"><div class="msg me">¿Seguimos con el esquema?</div></div>
          <div class="xs" style="color:var(--red)">Sin conexión con tu computadora.</div>
        </div>
        <div style="padding:0 16px 8px">${composeA('¿Seguimos con el esqu<b>ema</b>?', { send: false })}</div>${navA('Chat', 0)}</div>`,
      'Con el envío apagado, el borrador sigue dentro del campo compartido y el motivo está a la vista. Reintentar no se hace solo: lo decide quien escribe.'),
  ],
});

/* ------------------------------------------------------------------ artboard 06 */

const rail = () => `
<div class="spread" style="gap:14px;padding:4px 0;overflow:hidden">
  <div style="text-align:center;width:56px">${seal('K', { size: 44, css: 'var(--panel2)', ink: 'var(--ink)', label: 'Koda' })}<div class="xs mut ell" style="margin-top:4px">Koda</div></div>
  <div style="text-align:center;width:56px">${seal('F', { size: 44, role: 'sun', label: 'Finanzas' })}<div class="xs mut ell" style="margin-top:4px">Finanzas</div></div>
  <div style="text-align:center;width:56px">${seal('N', { size: 44, role: 'go', label: 'Noticias' })}<div class="xs mut ell" style="margin-top:4px">Noticias</div></div>
  <div style="text-align:center;width:56px">${seal('C', { size: 44, label: 'Casa' })}<div class="xs mut ell" style="margin-top:4px">Casa</div></div>
  <div style="text-align:center;width:40px;margin-top:6px">${chip('+3')}</div>
</div>`;

const botRow = ({ mark, name, role, ring, model, perms, skills, open = false }) => `
<div class="row">${mark}<div class="grow"><div class="spread" style="gap:6px"><span style="font:600 15px/22px">${name}</span>${ring ? chip(ring.w, ring.k) : ''}</div>
<div class="xs mut ell">${role}</div>
<div class="xs faint ell">${model}</div>
<div class="spread" style="gap:4px;margin-top:4px">${perms.map((p) => chip(p)).join('')}${chip(skills)}</div></div>${open ? icon.chev(18) : ''}</div>`;

export const AB06 = artboard({
  title: 'Abitobots · bots como contactos, con el raíl de discos',
  kicker: 'KN-48 · dir. A · Abitobots: variante B (raíl), lista, chat y la tarjeta del permiso',
  trade: 'Se dibuja la variante <b>B</b> que el humano eligió para Kenai (<span class="mono">design/abitobots/04-kenai-b-raiz.html</span>), con el tema oscuro real de Kenai en vez del verde supuesto de aquella lámina. Lo que existe hoy es la capa 1 de KN-43, con datos de prueba y alcanzable desde Galería: lista, cabecera de chat y estante de Hoy. Grupos, instalación, modelos y «Sobre vos» no se dibujan porque no existen.',
  cols: 3,
  figures: [
    fig('1 · Los bots', 'el raíl dice el estado con su anillo',
      `<div class="ph">${sb()}${hd('Abitobots', { back: true, right: chip('propuesta · lugar', 'prop') })}
        <div class="body tight">
          ${rail()}
          ${sec('Tus bots')}
          ${panel(`
            ${botRow({ mark: seal('K', { size: 36, css: 'var(--panel2)', ink: 'var(--ink)', label: 'Koda' }), name: 'Koda', role: 'El de casa · te avisa y te pregunta', model: 'Claude Sonnet 4.5', perms: ['Leer', 'Escribir'], skills: 'Habilidades · 4', open: true })}
            ${sep()}
            ${botRow({ mark: seal('F', { size: 36, role: 'sun', label: 'Finanzas' }), name: 'Finanzas', role: 'Mirá tus cuentas', ring: { w: 'Esperando', k: 'sun' }, model: 'Qwen4 · en tu equipo', perms: ['Leer', 'Red'], skills: 'Habilidades · 3', open: true })}
            ${sep()}
            ${botRow({ mark: seal('N', { size: 36, role: 'go', label: 'Noticias' }), name: 'Noticias', role: 'El resumen de las 8', ring: { w: 'Listo', k: 'go' }, model: 'Qwen4 · en tu equipo', perms: ['Red'], skills: 'Habilidades · 2', open: true })}
          `)}
        </div>
        ${navA('Abitobots', 0)}</div>`,
      'El anillo del disco dice el estado: azul trabajando, amarillo espera tu sí, verde terminó, rojo error. El color de un bot nunca dice su estado y el estado nunca usa el color de un bot. Los nombres y los modelos son inventados.'),

    fig('2 · Un bot', 'hoy solo la cabecera: los mensajes llegan con el motor',
      `<div class="ph">${sb()}${hd('', { back: true, right: icon.terminal(18) })}
        <div class="body tight">
          ${rail()}
          ${panel(`<div class="pad" style="display:flex;gap:12px;align-items:center">
            ${seal('F', { size: 48, role: 'sun', label: 'Finanzas' })}
            <div class="grow"><div style="font:700 16px/22px">Finanzas</div><div class="xs mut">Mirá tus cuentas · Qwen4</div>
            <div class="spread" style="gap:4px;margin-top:4px">${chip('Leer')}${chip('Red')}${chip('Esperando', 'sun')}</div></div>
          </div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:6px">
            <div class="sm mut">Este bot todavía no puede recibir mensajes del teléfono.</div>
            <div class="xs faint">Lo que ya se ve es su lista, su estado y lo que pide en Hoy. La conversación llega con el motor (KN-43, capa 2).</div>
          </div>`)}
        </div>
        <div style="padding:0 16px 8px"><div class="compose"><div class="field">Escríbele a Finanzas…</div><div class="bar"><span class="plus off">${icon.plus(22)}</span><span class="sp"></span><span class="send off">${icon.send(20)}</span></div></div></div>
        ${navA('Abitobots', 0)}</div>`,
      'No se dibuja un chat vacío que parezca funcionar: el campo está y está apagado, y una línea dice por qué. El raíl se queda para cambiar de bot sin volver a la lista.'),

    fig('3 · La tarjeta del permiso', 'aprobar da un permiso, no ejecuta nada',
      `<div class="ph">${sb()}${hd('Hoy', { back: true, right: chip('Pendientes · 1', 'sun') })}
        <div class="body tight">
          <div class="panel flat" style="border-color:color-mix(in srgb,var(--sun) 55%,transparent)">
            <div class="pad" style="display:flex;flex-direction:column;gap:10px">
              <div class="spread">${seal('F', { size: 28, role: 'sun', label: 'Finanzas' })}<span class="grow" style="font:600 15px/22px">Un bot pide permiso</span>${chip('Red', 'sun')}</div>
              <div class="spread" style="gap:6px">${chip('Leer')}${chip('Host · api.coingecko.com')}</div>
              ${cmd('net_fetch · api.coingecko.com\n/cotizaciones?sym=ASML')}
              <div class="xs mut">Pedido por /cotizaciones. No está dentro de lo que le permitiste.</div>
              <div class="dec compact"><span class="b no">${icon.x(15)}Rechazar</span><span class="b yes">${icon.check(15)}Aprobar</span></div>
              <div class="xs faint">Aprobar concede el permiso; la llamada no se repite sola.</div>
            </div>
          </div>
          <div class="panel"><div class="pad xs mut">La tarjeta dibuja solo lo que la fila trae: la herramienta, la palabra del permiso y su host. El texto libre no se interpreta.</div></div>
        </div>
        ${navA('Hoy', 1)}</div>`,
      'Aprobar verde y rechazar rojo, pegados a lo que deciden. El host sale del permiso y no de analizar el texto. Si la fila no trae con qué decidir, ese permiso no se aprueba desde el teléfono.'),
  ],
});

/* ------------------------------------------------------------------ artboard 07 */

const finHeader = (title) => hd(title, { back: true, right: chip('Ajustes › Finanzas', '') });

export const AB07 = artboard({
  title: 'Finanzas · leer tu dinero, sin inventar una cifra',
  kicker: 'KN-48 · dir. A · Finanzas: conectar y las cinco páginas de solo lectura, con sus estados',
  trade: 'Lo que existe: Ajustes › Finanzas conecta con las tres credenciales y, ya conectado, abre cinco páginas de solo lectura (Movimientos, Meses, Categorías, Panel y Plan). Kenai no recalcula nada: un valor que no llega se escribe «desconocido» y nunca 0. Aquí solo se viste con el lenguaje nuevo: mes a la vista, columnas una vez, cada fila en un panel y una sola frase al pie. Las cifras son inventadas.',
  cols: 3,
  figures: [
    fig('1 · Conectar', 'las tres credenciales, una vez',
      `<div class="ph">${sb()}${finHeader('Finanzas')}
        <div class="body tight">
          ${panel(`<div class="pad spread">${dot('var(--online)')}<span class="grow sm">Conectado a finanzas.abitog.com</span></div>`)}
          ${sec('Tus credenciales')}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:10px">
            <div><div class="xs mut" style="margin-bottom:4px">Client-Id de Access</div><div class="field2"><span class="dots">••••••••••••</span></div></div>
            <div><div class="xs mut" style="margin-bottom:4px">Client-Secret de Access</div><div class="field2"><span class="dots">••••••••••••</span></div></div>
            <div><div class="xs mut" style="margin-bottom:4px">Token de dispositivo</div><div class="field2"><span class="dots">••••••••••••••••</span></div></div>
            <div class="spread" style="gap:8px">${pill('Conectar', 'pri', 'style="flex:1"')}${pill('Desconectar', 'danger', 'style="flex:1"')}</div>
            <div class="xs faint">Las tres se guardan cifradas. No se vuelven a mostrar y no salen en ningún aviso.</div>
          </div>`)}
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'No hay campo de dirección: la dirección es una constante de la app. Los campos se ven en puntos porque lo pegado es un secreto y se limpia en cuanto la conexión existe.'),

    fig('2 · Ya conectado', 'las cinco páginas, a un toque',
      `<div class="ph">${sb()}${finHeader('Finanzas')}
        <div class="body tight">
          ${panel(`<div class="pad spread">${dot('var(--online)')}<span class="grow sm">Conectado a finanzas.abitog.com</span>${chip('borrar la clave', '')}</div>`)}
          ${sec('Leer')}
          ${panel(`
            ${[['Movimientos', 'El mes que elijas'], ['Meses', 'Con ingresos y gastos'], ['Categorías', 'En qué se fue'], ['Panel', 'Cómo acaba el mes'], ['Plan', 'La meta y los recortes']].map(([n, h], i) =>
              `${i ? sep() : ''}<div class="row">${icon.wallet(20)}<div class="grow"><div style="font:600 15px/22px">${n}</div><div class="xs mut">${h}</div></div>${icon.chev(18)}</div>`).join('')}
          `)}
          <div class="xs faint" style="padding:0 4px">Con figuras a la vista, la pantalla no se puede capturar.</div>
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'El Plan no pregunta el mes: finanzas decide cuál. Las otras dos páginas que eligen mes lo piden con un campo, no con un selector escondido.'),

    fig('3 · Movimientos', 'el mes elegido y una fila por movimiento',
      `<div class="ph">${sb()}${finHeader('Movimientos · 2026-03')}
        <div class="body tight">
          <div class="field2" style="min-height:44px;padding:10px 12px;display:flex;align-items:center;gap:8px">${icon.clock(16)}<span class="grow mono sm">2026-03</span>${chip('Ver el mes')}</div>
          ${panel(`<div class="row" style="min-height:40px;padding:8px 16px"><span class="xs mut" style="flex:1.2">Fecha</span><span class="xs mut" style="flex:2">Concepto</span><span class="xs mut" style="text-align:right">Importe</span></div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="xs mut">2026-03-04 · Supermercado</span><span class="sm" style="color:var(--danger)">−74,20 €</span></div>
            <div class="spread"><span class="xs mut">2026-03-03 · Nómina</span><span class="sm" style="color:var(--online)">+2.500,00 €</span></div>
            <div class="spread"><span class="xs mut">2026-03-02 · Traspaso a ahorro</span><span class="sm">−500,00 €</span></div>
            <div class="spread"><span class="xs mut">2026-03-01 · Alquiler</span><span class="sm" style="color:var(--danger)">−950,00 €</span></div>
          </div>`)}
          <div class="xs faint" style="padding:0 4px">Movimientos mostrados: 7.</div>
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'El signo se dice con la palabra del gasto y con el signo del importe, no solo con color. El valor se dibuja entero: nunca se recorta con puntos suspensivos.'),

    fig('4 · Panel', 'lo que calcula finanzas, tal cual',
      `<div class="ph">${sb()}${finHeader('Panel · 2026-03')}
        <div class="body tight">
          <div class="field2" style="min-height:44px;padding:10px 12px;display:flex;align-items:center;gap:8px">${icon.clock(16)}<span class="grow mono sm">2026-03</span>${chip('Ver el mes')}</div>
          ${panel(`<div class="row" style="min-height:40px;padding:8px 16px"><span class="xs mut grow">Concepto</span><span class="xs mut">Importe</span></div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:6px">
            ${[['Disponible para gastar', '1.200,00 €'], ['Queda tras el gasto variable', '340,00 €'], ['Comprometido', '960,00 €'], ['Cómo acaba el mes', 'con margen']].map(([l, v], i) => `${i ? '<div class="sep"></div>' : ''}<div class="spread" style="padding:3px 0"><span class="xs mut">${l}</span><span class="sm">${v}</span></div>`).join('')}
          </div>`)}
          ${panel(`<div class="pad"><div class="spread"><span class="xs mut grow">El plan de ahora</span><span class="sm">2026-06</span></div><div class="xs faint" style="margin-top:4px">El plan es de 2026-06, no del mes que preguntaste.</div></div>`)}
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'El plan dentro del panel sigue el reloj de finanzas, no el mes pedido, y se dice. Ninguna cifra se recalcula ni se redondea en el teléfono.'),

    fig('5 · Plan', 'sin mes que elegir',
      `<div class="ph">${sb()}${finHeader('Plan · 2026-06')}
        <div class="body tight">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:6px">
            ${[['Meta de ahorro', '1.200,00 €'], ['Ahorro al mes', '200,00 €'], ['Margen del mes', '184,00 €'], ['Recorte necesario', '60,00 €'], ['Distancia a la meta', '920,00 €'], ['Ahorro posible', 'desconocido']].map(([l, v], i) => `${i ? '<div class="sep"></div>' : ''}<div class="spread" style="padding:3px 0"><span class="xs mut">${l}</span><span class="sm">${v}</span></div>`).join('')}
          </div>`)}
          <div class="xs faint" style="padding:0 4px">Finanzas dejó avisos que esta pantalla no muestra.</div>
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'Esta página no tiene campo de mes porque no se le manda ninguno. Lo que el servidor no manda se escribe «desconocido»: ni un cero ni una estimación del teléfono.'),

    fig('6 · Los estados', 'cargando, sin clave, rechazado y sin datos',
      `<div class="ph">${sb()}${finHeader('Movimientos')}
        <div class="body tight">
          ${panel(`<div class="pad spread">${dot('var(--dim)')}<span class="grow xs mut">Cargando…</span></div>`)}
          ${panel(`<div class="pad spread">${dot('var(--danger)')}<span class="grow xs mut">No hay clave guardada: ve a Ajustes › Finanzas y guarda la tuya.</span></div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:4px"><div class="xs mut">Ese mes no es válido.</div><div class="field2" style="min-height:44px;padding:10px 12px">2026-13</div></div>`)}
          ${panel(`<div class="pad spread">${dot('var(--st-busy)')}<span class="grow xs mut">Finanzas está ocupado. Reintenta en 60 s.</span></div>`)}
          ${panel(`<div class="pad xs mut">sin movimientos este mes</div>`)}
          ${panel(`<div class="pad xs mut">La respuesta no cuadra: dice menos movimientos de los que trae. No se muestra nada.</div>`)}
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'Cada estado tiene una frase propia y no se disfraza de lista vacía. Un error de finanzas y una lista sin filas son dos cosas distintas, y se ven distintas.'),
  ],
});

/* ------------------------------------------------------------------ artboard 08 */

const setting = (title, hint, on) => `
<div class="row"><div class="grow"><div style="font:600 15px/22px">${title}</div>${hint ? `<div class="xs mut">${hint}</div>` : ''}</div><span class="sw ${on ? '' : 'off'}"></span></div>`;

const linkRow = (ic, title, right = '') => `<div class="row">${ic}<span class="grow" style="font:600 15px/22px">${title}</span>${right}${icon.chev(18)}</div>`;

export const AB08 = artboard({
  title: 'Ajustes · todo lo que se puede cambiar hoy',
  kicker: 'KN-48 · dir. A · Ajustes: computadora, pantalla, texto del chat, sonido, avisos, widgets, más y acerca de',
  trade: 'Los Ajustes de hoy son siete grupos y no se pierde ninguno: la computadora con su desconectar, el interruptor del círculo, el tamaño del texto del chat, el sonido con su volumen, los avisos con sus horas de silencio, la sección de widgets retirados, Actividad y Galería, y el aviso de licencia con el repositorio y Finanzas. Se ordenan como en Consola: grupo, panel y una fila por cosa.',
  cols: 3,
  figures: [
    fig('1 · Computadora y pantalla', 'lo que conecta y lo que se dibuja encima',
      `<div class="ph">${sb()}${hd('Ajustes', { right: chip('propuesta · orden', 'prop') })}
        <div class="body tight">
          ${sec('Computadora')}
          ${panel(`<div class="row">${dot('var(--online)')}<span class="grow sm">Conectado a kenai.local</span></div>${sep()}${linkRow(icon.terminal(20), '¿No se conecta?')}${sep()}${pill('Desconectar esta computadora', "danger wide", "style=\"margin:12px 16px;width:calc(100% - 32px)\"")}`)}
          ${sec('Pantalla')}
          ${panel(setting('Mostrar Kenai sobre otras apps', 'El círculo de Koda mientras algo te espera.', true))}
          ${sec('Tamaño del texto del chat')}
          ${panel(`<div class="row" style="gap:6px">${['Pequeño', 'Normal', 'Grande'].map((n) => `<span class="chip ${n === 'Normal' ? 'ink' : ''}" style="flex:1;justify-content:center;min-height:44px;border-radius:999px">${n}</span>`).join('')}</div>`)}
          <div class="xs faint" style="padding:0 4px">El interruptor de arriba es el de la burbuja: la isla ya no existe (KN-46).</div>
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'La burbuja de Koda se conserva y su interruptor sigue aquí: es el único permiso que la app pide para dibujar encima de otras apps.'),

    fig('2 · Sonido y avisos', 'un interruptor por cosa, con su porqué',
      `<div class="ph">${sb()}${hd('Ajustes', {})}
        <div class="body tight">
          ${sec('Sonido')}
          ${panel(`${setting('Sonidos de Kenai', '', true)}${sep()}
            <div class="row" style="display:block"><div class="spread"><span class="sm">Volumen</span><span class="xs mut">68%</span></div><div class="slider"><i style="width:68%"></i><b style="left:calc(68% - 10px)"></b></div></div>
            ${sep()}${setting('Vibrar', 'Una vibración corta cuando llega un pedido o una pregunta.', true)}`)}
          ${sec('Avisos')}
          ${panel(`${setting('Cuando un agente termina o falla', 'Un aviso discreto. Los pedidos y las preguntas siempre avisan.', true)}${sep()}
            ${setting('Horas de silencio', 'Sin sonido cuando algo termina o falla.', true)}${sep()}
            <div class="row"><span class="grow sm">Desde</span><span class="sm mono">23:00</span>${icon.chev(18)}</div>${sep()}
            <div class="row"><span class="grow sm">Hasta</span><span class="sm mono">07:00</span>${icon.chev(18)}</div>`)}
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'Cada interruptor explica qué hace y qué no apaga: en horas de silencio los pedidos y las preguntas siguen llegando, y la fila lo dice.'),

    fig('3 · Widgets, más y acerca de', 'dónde vive ahora cada widget y qué es Kenai',
      `<div class="ph">${sb()}${hd('Ajustes', {})}
        <div class="body tight">
          ${sec('Widgets')}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="sm">Los widgets que puedes añadir ahora son «Sesiones y actividad», «Estado grande» y «Uso del plan».</div>
            <div class="xs mut">En esta versión se retiraron seis widgets. Aquí está dónde vive ahora cada uno:</div>
            <div><div class="sm">Solo</div><div class="xs mut">Ahora es el círculo de Koda.</div></div>
            <div><div class="sm">Estado en una línea</div><div class="xs mut">Ahora es el widget «Sesiones y actividad».</div></div>
          </div>`)}
          ${sec('Más')}
          ${panel(`${linkRow(icon.list(20), 'Actividad')}${sep()}${linkRow(icon.grid(20), 'Galería de Kenai')}`)}
          ${sec('Acerca de')}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px">
            <div class="sm">Kenai para Android. Parte de su código viene de Coucou for Android, de Rhytam Biswas (MIT License).</div>
            <div class="sm" style="text-decoration:underline">github.com/Alvarogds04/kenai</div>
          </div>${sep()}${linkRow(icon.licence(20), 'Licencias')}${sep()}${linkRow(icon.wallet(20), 'Finanzas')}`)}
        </div>
        ${navA('Ajustes', 0)}</div>`,
      'La sección de widgets es la que existe y siempre está: dice cuáles hay y dónde acabó cada uno de los retirados, sin nombres de widgets que ya no existen. Finanzas cuelga de Acerca de, como hoy.'),
  ],
});
