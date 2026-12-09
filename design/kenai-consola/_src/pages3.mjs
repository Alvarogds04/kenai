// Artboards 09-12: Agents and a session, the rest of Ajustes, connecting, and the widgets plus Koda's circle.
// Direction B is the design: the bar glued to the bottom edge, the drawer in the header for the other places,
// the decision in the action bar at the edge, and the bubble that can still deny.
import { icon, sb, hd, koda, seal, chip, dot, pill, sec, sep, panel, dec, navB, fig, artboard, marcadaMark, tgt } from './ui.mjs';

/* ------------------------------------------------------------------ artboard 09 */

const agentsRow = ({ mark, who, project, pct, state, role }) => `
<div class="row">${mark}<div class="grow">
  <div class="spread" style="gap:6px"><span style="font:600 15px/22px">${who}</span>${dot(role)}</div>
  <div class="xs mut ell">${project}</div>
  <div class="spread" style="gap:8px;margin-top:4px"><div class="prog" style="height:5px;flex:1"><i style="width:${pct}%;background:${role}"></i></div><span class="xs faint mono">${state}</span></div>
</div>${icon.chev(18)}</div>`;

const diffBlock = () => `
<div class="code" style="padding:0;overflow:hidden">
  <div style="display:flex;align-items:center;gap:8px;padding:8px 12px;border-bottom:1px solid var(--line)">
    ${icon.doc(16)}<span class="grow mono" style="font-size:12px">app/src/main/ui/ChatScreen.kt</span>
    <span class="mono" style="font-size:11px;color:var(--online)">+12</span><span class="mono" style="font-size:11px;color:var(--danger)">−3</span>
  </div>
  <div style="font-size:12px;line-height:18px">
    <div style="padding:0 12px;color:var(--dim)">@@ -1040,7 +1040,7 @@ fun Composer(</div>
    <div style="padding:0 12px;background:repeating-linear-gradient(180deg,transparent 0 9px,transparent 9px 20px)"><span style="color:var(--dim)">  val field = </span>rememberTextField()</div>
    <div style="padding:0 12px;background:color-mix(in srgb,var(--danger) 12%,transparent);color:var(--danger)">−  state.cursor</div>
    <div style="padding:0 12px;background:color-mix(in srgb,var(--online) 12%,transparent);color:var(--online)">+  state.cursorOrEnd()</div>
  </div>
  <div style="padding:6px 12px;border-top:1px solid var(--line);color:var(--dim);font-size:11px">Solo se muestran las primeras 200 líneas.</div>
</div>`;

export const AB09 = artboard({
  title: 'Agents y una sesión · con el terminal a la vista',
  kicker: 'KN-48 · dir. B elegida · Agents vive en el cajón: la lista, el detalle, el diff y el terminal (provisional)',
  trade: 'Hoy la pestaña Agents solo sabe decir que no hay nada: la lista de sesiones es la propuesta KN-23 y se dibuja marcada. El detalle sí existe y se dibuja entero (estado, último mensaje, archivos con sus conteos, el diff y los pasos). El terminal es <b>provisional</b>: es el spike de KN-07 por SSH y no hay nada de eso en la app ni en el protocolo. En la dirección elegida su sitio es el cajón de la cabecera (decisión 1) y la barra del borde sigue ahí con sus cuatro sitios diarios.',
  cols: 2,
  figures: [
    fig('1 · Agents vacío', 'lo que hay de verdad en este momento',
      `<div class="ph">${sb()}${hd('Agents', { menu: true })}
        <div class="body">
          <div class="stack" style="align-items:center;gap:6px;padding:56px 24px;text-align:center">
            ${koda(96, 'var(--role-faint)')}
            <div class="hl">Todavía no hay agentes</div>
            <div class="sm mut">Tu computadora todavía no manda los detalles de los agentes.</div>
          </div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'No se inventa una fila. Es el mismo estado que la app dibuja hoy, con la forma de Consola: Koda y una frase. Se llega por el cajón, así que ninguna pestaña del borde queda marcada.'),

    fig('2 · Agents con sesiones', 'propuesta · la lista llega con KN-23',
      `<div class="ph">${sb()}${hd('Agents', { menu: true, right: chip('propuesta', 'prop') })}
        <div class="body tight">
          ${sec('Esperando · 2')}
          ${panel(`
            ${agentsRow({ mark: seal('CC', { size: 34, label: 'Claude Code' }), who: 'Claude Code', project: 'kenai · web', pct: 62, state: '5/8', role: 'var(--sun)' })}
            ${sep()}
            ${agentsRow({ mark: seal('G', { size: 34, label: 'Gemini CLI' }), who: 'Gemini CLI', project: 'kenai · api', pct: 25, state: '2/8', role: 'var(--sun)' })}
          `)}
          ${sec('En curso · 1')}
          ${panel(agentsRow({ mark: seal('C', { size: 34, label: 'Codex' }), who: 'Codex', project: 'finanzas', pct: 78, state: '7/9', role: 'var(--live)' }))}
          ${sec('Otros')}
          ${panel(agentsRow({ mark: seal('N', { size: 34, label: 'Noticias' }), who: 'Noticias', project: 'resumen', pct: 100, state: '4/4', role: 'var(--go)' }))}
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'Un punto de color dice el estado y su palabra va en el nombre para TalkBack: el color nunca es la única señal. «Esperando» va primero porque es lo único que te frena.'),

    fig('3 · Una sesión', 'último mensaje, archivos y el diff en colores',
      `<div class="ph">${sb()}${hd('Claude Code', { back: true })}
        <div class="body tight">
          ${panel(`<div class="pad spread" style="gap:12px">${seal('CC', { size: 44, label: 'Claude Code' })}<div class="grow"><div style="font:600 15px/22px">Trabajando: reviso el compositor</div><div class="xs mut" style="margin-top:4px">${chip('Proyecto: web')}</div></div></div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:4px"><div class="xs mut">Último mensaje</div><div class="sm">El campo pierde el cursor al recomponer. Lo arreglo en el compositor compartido.</div></div>`)}
          ${sec('Archivos cambiados')}
          ${panel(`
            <div class="row">${icon.doc(18)}<span class="grow mono sm">ChatScreen.kt</span><span class="mono xs" style="color:var(--dim)">+12 −3</span></div>
            ${sep()}
            <div class="row">${icon.doc(18)}<span class="grow mono sm">Composer.kt</span><span class="chip">Archivo nuevo</span></div>
          `)}
          ${diffBlock()}
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'Los archivos son tarjetas con su conteo en verde y rojo, y el diff es el que manda la computadora: contexto, quitadas y añadidas, con la cola «truncado» cuando llegan menos líneas de las que hay.'),

    fig('4 · Sin detalle', 'la computadora no los manda',
      `<div class="ph">${sb()}${hd('Gemini CLI', { back: true })}
        <div class="body tight">
          ${panel(`<div class="pad spread" style="gap:12px">${seal('G', { size: 44, label: 'Gemini CLI' })}<div class="grow"><div style="font:600 15px/22px">Trabajando</div><div class="xs mut">kenai · hace 2 min</div></div></div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:6px"><div class="sm">Activa «Mostrar los detalles de la sesión en el teléfono» en los Ajustes de tu computadora para ver aquí los pasos y el último mensaje.</div></div>`)}
          <div class="xs faint" style="padding:0 4px">No se dibujan pasos, archivos ni diff de mentira: lo que no llegó no se simula.</div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'El estado vacío de una sesión que sí existe dice dónde se activa. Es la diferencia entre «no hay nada» y «no me lo mandaron».'),

    fig('5 · El terminal', 'provisional · spike de KN-07 por SSH',
      `<div class="ph">${sb()}${hd('Terminal', { back: true, right: chip('Solo lectura', '') })}
        <div class="body flush" style="padding:0">
          <div style="flex:1;min-height:0;background:#000;padding:12px 16px;font:400 12px/20px var(--mono);color:var(--dim);overflow:hidden">
            <div><span style="color:var(--online)">➜</span> <span style="color:var(--ink)">~/Apps/kenai/repo</span> git status</div>
            <div style="color:var(--ink)">On branch feat/kn-48</div>
            <div>Changes not staged for commit:</div>
            <div style="color:var(--ink)">  modified:   design/kenai-consola/README.md</div>
            <div>  modified:   design/kenai-consola/design.json</div>
            <div style="margin-top:8px"><span style="color:var(--online)">➜</span> <span style="color:var(--ink)">~/Apps/kenai/repo</span> <span style="background:var(--ink);color:#000"> </span></div>
          </div>
          <div style="border-top:1px solid var(--line);padding:8px;display:flex;gap:6px;flex-wrap:wrap;background:var(--panel)">
            ${['Teclado', 'Intro', 'Borrar', 'Pegar', 'Ctrl', 'Atajos', 'Historial'].map((k) => chip(k, 'ink')).join('')}
          </div>
          ${panel(`<div class="pad xs mut">Escribir exige autorizar este teléfono. El recuadro de la huella es del sistema, no de Kenai.</div>`, 'flat')}
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'PROVISIONAL: no hay terminal en la app ni frame en el protocolo. Se dibuja para que el spike tenga una forma que confirmar o tirar, con la capa de teclas de Moshi y la escritura cerrada por defecto.'),
  ],
});

/* ------------------------------------------------------------------ artboard 10 */

export const AB10 = artboard({
  title: 'Actividad, diagnóstico, licencias y galería',
  kicker: 'KN-48 · dir. B elegida · lo que cuelga de Ajustes y no se puede perder',
  trade: 'Las cuatro pantallas que viven debajo de Ajustes y que hoy existen enteras: Actividad con su detalle, las pruebas de «¿No se conecta?», la página de licencias y la galería de estados de Koda. Se visten con el mismo panel, la misma fila y el mismo lenguaje de decisión; ninguna pierde nada. Actividad es uno de los cinco sitios del cajón (decisión 1).',
  cols: 3,
  figures: [
    fig('1 · Actividad', 'qué permitiste y qué denegaste',
      `<div class="ph">${sb()}${hd('Actividad', { menu: true })}
        <div class="body tight">
          ${sec('Hoy')}
          ${panel(`
            <div class="row">${dot('var(--online)')}<div class="grow"><div class="sm">Permitiste a Claude Code ejecutar un comando</div></div><span class="xs faint mono">15:12</span>${icon.chev(18)}</div>
            ${sep()}
            <div class="row">${dot('var(--danger)')}<div class="grow"><div class="sm">Denegaste a Codex escribir en src/</div></div><span class="xs faint mono">14:48</span>${icon.chev(18)}</div>
          `)}
          ${sec('Ayer')}
          ${panel(`
            <div class="row">${dot('var(--faint)')}<div class="grow"><div class="sm">Permitiste a Gemini CLI ejecutar un comando</div></div><span class="xs faint mono">22:03</span>${icon.chev(18)}</div>
          `)}
          <div style="margin-top:auto">${pill('Borrar el historial', 'danger wide')}</div>
          <div class="xs faint" style="padding:0 4px">Se guarda solo en este teléfono y nunca se envía a ningún lado.</div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'La frase nunca lleva el comando ni una ruta. El color del punto dice el resultado y la frase lo repite en palabras: el vencido se pinta gris porque no es una decisión. Se llega por el cajón, así que la barra queda sin pestaña marcada.'),

    fig('2 · Actividad · detalle', 'quién pidió, cuándo y qué elegiste',
      `<div class="ph">${sb()}${hd('Detalle', { back: true })}
        <div class="body tight">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:6px">
            <div class="xs mut">Qué te pidió</div><div class="sm">Ejecutar un comando en kenai</div>
            <div class="spread" style="margin-top:4px"><span class="xs mut">Quién</span><span class="sm">Claude Code</span></div>
            <div class="spread"><span class="xs mut">Proyecto</span><span class="sm">web</span></div>
            <div class="spread"><span class="xs mut">Cuándo</span><span class="sm mono">15:12</span></div>
            <div class="spread"><span class="xs mut">Qué elegiste</span><span class="chip go">Permitido</span></div>
          </div>`)}
          ${panel(`<div class="pad xs mut">Lo que el teléfono ya no guarda se escribe «desconocido»: no se deja un hueco ni se rellena con una suposición.</div>`, 'flat')}
          <div class="xs faint" style="padding:0 4px">Esta pantalla enseña el pedido, así que no se puede capturar.</div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'Todo sale de lo que el teléfono guardó. Cada campo ausente dice «desconocido», y una decisión vencida se ve vencida, nunca como un permiso.'),

    fig('3 · ¿No se conecta?', 'cinco pruebas con su palabra y su arreglo',
      `<div class="ph">${sb()}${hd('¿No se conecta?', { back: true })}
        <div class="body tight">
          <div class="xs mut" style="padding:0 4px">Estas pruebas encuentran dónde se corta la conexión. El informe oculta el código, la huella y la dirección completa.</div>
          ${panel(`
            ${[['Wi-Fi', 'OK', 'Misma red que la computadora', 'var(--st-online)'], ['Dirección', 'OK', '192.168.1.**', 'var(--st-online)'], ['Descubrimiento', 'Problema', 'No llegó respuesta en 3 s', 'var(--danger)'], ['Certificado', 'Sin probar', 'Depende de la anterior', 'var(--faint)'], ['Código', 'OK', 'Aceptado', 'var(--st-online)']].map(([n, w, d, c], i) => `${i ? sep() : ''}<div class="row" style="align-items:flex-start;gap:12px"><span style="margin-top:6px">${dot(c)}</span><div class="grow"><div class="sm">${n} · ${w}</div><div class="xs mut">${d}</div></div></div>`).join('')}
          `)}
          <div style="display:flex;gap:8px">${pill('Volver a probar', 'sec', 'style="flex:1"')}${pill('Copiar informe', 'pri', 'style="flex:1"')}</div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'La palabra dice lo que el color dice (OK, Problema, Sin probar) y cada prueba que falla explica qué probar. El informe que se copia no lleva secretos.'),

    fig('4 · Licencias', 'un proyecto abierto, contado como tal',
      `<div class="ph">${sb()}${hd('Licencias', { back: true })}
        <div class="body tight">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:6px"><div style="font:600 15px/22px">Kenai para Android es software libre</div><div class="xs mut">MIT · © Rhytam Biswas y colaboradores.</div></div>`)}
          ${sec('Código abierto')}
          ${panel(`<div class="row"><span class="grow sm">github.com/Alvarogds04/kenai</span>${icon.chev(18)}</div>${sep()}<div class="row"><span class="grow sm">Cómo contribuir y cómo informar un problema</span>${icon.chev(18)}</div>`)}
          ${sec('Bibliotecas · licencia')}
          ${panel(`
            ${[['Kotlin', 'Apache-2.0'], ['Compose', 'Apache-2.0'], ['Coucou for Android', 'MIT'], ['ZXing', 'Apache-2.0']].map(([n, l], i) => `${i ? sep() : ''}<div class="row" style="min-height:48px"><span class="grow sm mono">${n}</span><span class="xs mut">${l}</span></div>`).join('')}
          `)}
          <div class="xs faint" style="padding:0 4px">Sin anuncios y sin analíticas.</div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'Cada biblioteca con su identificador SPDX y el texto completo detrás de su fila. La tabla es una lista de paneles de una línea, no un volcado en mono.'),

    fig('5 · Galería', 'cada estado y cada cara de Koda',
      `<div class="ph">${sb()}${hd('Galería de Kenai', { back: true })}
        <div class="body tight">
          ${panel(`<div class="row"><span class="grow sm">Abitobots</span>${icon.chev(18)}</div>${sep()}<div class="row"><span class="grow sm">Hoy</span>${icon.chev(18)}</div>`)}
          <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px">
            ${['Listo', 'Trabajando', 'Espera tu sí', 'Terminó', 'Error', 'Durmiendo'].map((n, i) => `<div class="panel" style="padding:6px;display:flex;flex-direction:column;align-items:center;gap:4px">${koda(56, ['var(--role-faint)', 'var(--live)', 'var(--sun)', 'var(--go)', 'var(--red)', 'var(--role-faint)'][i])}<span class="xs mut">${n}</span></div>`).join('')}
          </div>
          <div class="xs faint" style="padding:0 4px">Las dos filas de Abitobots solo existen en una compilación de prueba: es donde hoy se llega a esas pantallas.</div>
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'No se pierde: sigue siendo la pantalla de comprobación por ojo, y la puerta por la que hoy se alcanzan los Abitobots. El diseño les da su sitio (Hoy en el borde, Abitobots en el cajón), pero no los esconde.'),
  ],
});

/* ------------------------------------------------------------------ artboard 11 */

const pairPhone = () => `
<div class="ph">${sb()}
  <div class="body" style="justify-content:center;align-items:center;gap:14px;text-align:center;padding:0 32px">
    ${koda(132, 'var(--role-faint)')}
    <div style="font:700 20px/26px">Conecta con tu computadora</div>
    <div class="sm mut">Pega el enlace o escanea el código que aparece en Koda, en Ajustes → Teléfono Android.</div>
    ${pill(`${icon.camera(18)}Escanear código QR`, 'pri wide')}
    ${pill('Pegar el enlace', 'sec wide')}
    <div class="xs faint">Kenai para Android.</div>
  </div>
  ${navB('Ninguna', 0)}</div>`;

export const AB11 = artboard({
  title: 'Conectar · emparejar, escanear y cuando no aparece',
  kicker: 'KN-48 · dir. B elegida · emparejar, pegar el enlace, QR y sus tres estados, y la computadora que no se encuentra',
  trade: 'La primera pantalla de un teléfono nuevo y todo lo que la rodea: pegar el enlace, escanear, la confirmación de a quién te estás conectando y qué hacer cuando la computadora no aparece. Nada de esto cambia de sitio con la dirección elegida; lo único que cambia es la barra: pegada al borde, sin pestaña marcada mientras no hay computadora.',
  cols: 3,
  figures: [
    fig('1 · Emparejar', 'una sola acción principal',
      pairPhone(),
      'Koda dormido, una frase, una acción principal y una secundaria. La información de versión y el «Acerca de» quedan al pie, como hoy.'),

    fig('2 · Escanear', 'la cámara, solo aquí',
      `<div class="ph" style="background:#000">${sb()}${hd('Escanear código QR', { back: true })}
        <div class="body" style="align-items:center;justify-content:center;gap:14px">
          <div style="width:260px;height:260px;border-radius:24px;border:2px solid var(--line);background:linear-gradient(160deg,#181c22,#0d1014)"></div>
          <div class="sm mut" style="text-align:center">Apunta la cámara al código que aparece en Ajustes → Teléfono Android de tu computadora.</div>
          ${pill('Mejor pegar el enlace', 'sec')}
        </div>
        <div class="xs faint" style="text-align:center;padding:0 24px 12px">Kenai usa la cámara solo en esta pantalla. No se guarda ni se envía nada.</div>
      </div>`,
      'El visor es un hueco neutro: el código lo pone la computadora y aquí no se finge. Debajo, la frase de la cámara y la salida sin cámara.'),

    fig('3 · Los tres cortes del escaneo', 'permiso, cámara y código ajeno',
      `<div class="ph">${sb()}${hd('Escanear código QR', { back: true })}
        <div class="body" style="justify-content:center;gap:10px">
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px"><div class="sm">Permite la cámara para leer el código, o pega el enlace.</div>${pill('Permitir la cámara', 'pri wide')}${pill('Mejor pegar el enlace', 'sec wide')}</div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px"><div class="sm">La cámara está desactivada para Kenai. Actívala en los ajustes de Android, o pega el enlace.</div>${pill('Abrir ajustes', 'sec wide')}</div>`)}
          ${panel(`<div class="pad" style="display:flex;flex-direction:column;gap:8px"><div class="sm" style="color:var(--danger)">Ese no es un código de emparejamiento de Kenai</div>${pill('Mejor pegar el enlace', 'sec wide')}</div>`)}
        </div>
      </div>`,
      'Los tres se dicen con su propia frase y todos dejan una salida. Ninguno se queda en negro esperando: un error de cámara también ofrece pegar.'),

    fig('4 · Pegar y confirmar', 'primero se dice con quién te emparejas',
      `<div class="ph">${sb()}${hd('Conectar', { back: true })}
        <div class="body" style="opacity:.45">${panel(`<div class="pad sm">Pega el enlace de emparejamiento de Koda.</div>`)}</div>
        <div style="position:absolute;left:0;right:0;bottom:0;background:var(--panel);border-top:1px solid var(--line);border-radius:var(--r-sheet) var(--r-sheet) 0 0;padding:16px;display:flex;flex-direction:column;gap:10px">
          <div style="width:36px;height:4px;border-radius:2px;background:var(--sec);margin:0 auto 2px"></div>
          <div style="font:600 16px/22px">¿Emparejar con kenai.local?</div>
          <div class="sm mut">192.168.1.20:47821 en tu red. Empareja solo con una computadora que sea tuya.</div>
          <div class="xs" style="color:var(--sun)">Esto reemplaza la computadora a la que estás conectado ahora.</div>
          ${dec('Emparejar', 'Cancelar')}
        </div>
        ${navB('Ninguna', 0)}</div>`,
      'El enlace se pega en una hoja, no en un campo sobre la pantalla. Antes de emparejar se ve el nombre y la dirección, y se avisa si reemplaza a otra computadora. La decisión vive en el pie de la hoja: el mismo sitio, a la misma altura, que en el resto.'),

    fig('5 · No se encuentra', 'el diagnóstico empieza aquí',
      `<div class="ph">${sb()}${hd('Inicio', { menu: true })}
        <div class="body">
          <div class="stack" style="align-items:center;gap:8px;padding:24px 8px;text-align:center">
            ${koda(96, 'var(--red)')}
            <div style="font:700 20px/26px">No se encuentra tu computadora</div>
            <div class="sm mut">¿El teléfono está en el mismo Wi-Fi que la computadora? ¿La computadora está despierta, con Koda abierto y el enlace activado?</div>
            ${pill('Volver a emparejar', 'pri wide')}
            ${pill('Ingresar la dirección a mano', 'sec wide')}
          </div>
          ${panel(`<div class="row"><span class="grow sm">¿No se conecta?</span>${icon.chev(18)}</div>`)}
        </div>
        ${navB('Inicio', 0)}</div>`,
      'Los dos caminos de siempre (volver a emparejar, escribir la dirección) y el diagnóstico a un toque. Se dice qué comprobar en la computadora sin mandar a nadie a otro menú.'),
  ],
});

/* ------------------------------------------------------------------ artboard 12 */

/* The widget rows carry the state as a WORD, not only as a dot (R2-003): the same words the app uses
   (state_working, abitobots_ring_waiting, state_ready in i18n/app-strings.es.json). */
const widgetGlance = () => `
<div style="background:var(--hero);border-radius:26px;padding:14px;display:flex;flex-direction:column;gap:8px;border:1px solid var(--line)">
  <div class="spread">${koda(24, 'var(--live)')}<span class="grow xs mut">3/8</span><span class="badge">2</span></div>
  ${[['CC', 'Claude Code', 'var(--live)', 'Trabajando'], ['G', 'Gemini CLI', 'var(--sun)', 'Esperando'], ['CX', 'Codex', 'var(--go)', 'Listo']].map(([m, n, c, w], i) => `
    ${i ? '<div class="sep" style="background:rgba(255,255,255,.08)"></div>' : ''}
    <div class="spread" style="gap:8px">${seal(m, { size: 22, css: 'var(--sec)', label: n })}<span class="grow ell" style="font:600 12px/16px">${n}</span><span class="xs" style="color:${c}">${w}</span>${dot(c)}</div>`).join('')}
  <div class="spread"><span class="chip ink" style="min-height:32px">Revisar</span><span class="xs faint">3 hoy · aprox.</span></div>
</div>`;

const widgetUsage = (big = false) => `
<div style="background:var(--hero);border-radius:26px;padding:14px;display:flex;flex-direction:column;gap:10px;border:1px solid var(--line);${big ? '' : 'width:210px'}">
  <div class="spread"><span class="xs mut">Uso del plan</span><span class="xs faint">hace 3 min</span></div>
  ${[['Claude', '5 h', 32, 'var(--ink)'], ['Claude', 'Semana', 59, 'var(--ink)'], ['Codex', 'Semana', 41, 'var(--ink)']].map(([p, w, left, c]) => `
    <div><div class="spread xs"><span class="grow">${p} · ${w}</span><span class="mut">${left}% queda</span></div>
    <div class="prog" style="height:6px;margin-top:4px"><i style="width:${left}%;background:${c}"></i></div></div>`).join('')}
  <div class="xs faint">Se reinicia en 2 h 10 min</div>
</div>`;

export const AB12 = artboard({
  title: 'Widgets y la burbuja de Koda',
  kicker: 'KN-48 · dir. B elegida · los tres widgets que hay y el círculo que se queda (KN-46)',
  trade: 'Los widgets no se tocan de sitio: siguen siendo superficies de Android y aquí solo se visten con el tema de Kenai y con el lenguaje nuevo (contador con globito, estado <b>en palabra</b> además de color, «desconocido» en vez de 0 %). La burbuja de Koda se conserva tal como quedó en KN-46: una sola burbuja con el total, su lista y una tarjeta por pendiente, y allí el botón verde no decide: abre la app. Denegar sí se puede desde la burbuja (decisión 8).',
  cols: 3,
  figures: [
    fig('1 · «Sesiones y actividad»', 'cada fila con su estado en palabra y su punto',
      `<div class="ph" style="background:linear-gradient(160deg,#20303c,#0b1116 60%);padding:24px;justify-content:flex-start;gap:14px">
        <div class="spread"><span class="xs" style="color:rgba(255,255,255,.6)">9:41</span><span class="xs" style="color:rgba(255,255,255,.45)">miércoles 9</span></div>
        ${widgetGlance()}
        <div class="xs" style="color:rgba(255,255,255,.45);text-align:center">El panel del lanzador es de Android: aquí se aproxima.</div>
      </div>`,
      'Conserva lo que el widget hace hoy: las filas de agentes con su estado, el contador de espera, «3/8» cuando la computadora lo manda y el botón «Revisar». El estado se dice con palabra («Trabajando», «Esperando», «Listo») y con el punto, no solo con el punto: así lo lee también quien no distingue el color (aviso R2-003).'),

    fig('2 · «Uso del plan»', 'porcentaje exacto, o «desconocido»',
      `<div class="ph" style="background:linear-gradient(160deg,#2a2431,#0b1116 60%);padding:24px;justify-content:flex-start;gap:14px">
        <div class="spread"><span class="xs" style="color:rgba(255,255,255,.6)">9:41</span><span class="xs" style="color:rgba(255,255,255,.45)">miércoles 9</span></div>
        ${widgetUsage(false)}
        <div class="spread" style="gap:10px;align-items:flex-start">${widgetUsage(true)}</div>
        <div class="xs" style="color:rgba(255,255,255,.45);text-align:center">2×2 y 4×4 con los mismos números.</div>
      </div>`,
      'El porcentaje se dibuja tal como llega, sin recalcular en el teléfono. Un plan que el marco no manda se escribe «desconocido»: nunca un 0 % para que la fila quede pareja.'),

    fig('3 · La burbuja sobre otra app', 'una sola, con el total',
      `<div class="ph" style="padding:0">
        <div class="wall">
          <div style="padding:16px 20px;display:flex;flex-direction:column;gap:10px">
            <div style="height:14px;width:60%;border-radius:7px;background:rgba(255,255,255,.10)"></div>
            <div style="height:120px;border-radius:18px;background:rgba(255,255,255,.06)"></div>
            <div style="height:14px;width:80%;border-radius:7px;background:rgba(255,255,255,.08)"></div>
            <div style="height:14px;width:45%;border-radius:7px;background:rgba(255,255,255,.08)"></div>
            <div style="height:64px;border-radius:18px;background:rgba(255,255,255,.05)"></div>
          </div>
          <div class="circle">${koda(34, 'var(--sun)')}<span class="badge">2</span></div>
        </div>
      </div>`,
      'El círculo sigue existiendo y sigue necesitando «Mostrar sobre otras apps»; sin el permiso no se dibuja y los pedidos llegan igual por la notificación. La isla que se quitó en KN-46 no vuelve.'),

    fig('4 · La tarjeta del círculo', 'denegar resuelve aquí; permitir abre la app',
      `<div class="ph" style="padding:0">
        <div class="wall">
          <div style="position:absolute;right:10px;top:120px;width:300px;background:var(--panel);border:1px solid var(--line);border-radius:var(--r-panel);padding:12px;display:flex;flex-direction:column;gap:8px">
            <div class="spread"><span class="sm grow">Pendientes</span><span class="chip sun">2</span></div>
            <div class="spread pend on" style="gap:6px;padding:4px 6px;border-radius:10px">${seal('CC', { size: 24, label: 'Claude Code' })}<span class="grow xs ell">Permiso · Claude Code</span>${marcadaMark()}<span class="clock">1:12</span></div>
            <div class="spread pend" style="gap:8px;padding:4px 6px;border-radius:10px">${seal('G', { size: 24, label: 'Gemini CLI' })}<span class="grow xs ell">Pregunta · Gemini CLI</span></div>
            <div class="sep"></div>
            <div class="xs mut">Claude Code quiere ejecutar un comando en kenai.</div>
            ${tgt('Permiso · Claude Code')}
            ${dec('Abrir', 'Denegar')}
            <div class="xs faint">Denegar resuelve aquí y no concede nada. Abrir lleva a la tarjeta de la app, que es la que decide.</div>
          </div>
          <div class="circle" style="top:76px">${koda(34, 'var(--sun)')}<span class="badge">2</span></div>
        </div>
      </div>`,
      'La burbuja deniega en el sitio (decisión 8: no concede nada, así que el overlay puede hacerlo) y para permitir abre la app: el overlay no puede mostrar la huella del sistema ni garantizar que viste el comando entero. Es KN-04 S10 y KN-45, y no se cambia aquí. Denegar sigue rojo y el botón que abre la app, verde. Con dos pedidos, la lista lleva <b>uno marcado</b> (anillo y marca, no solo color) y la tarjeta <b>dice su título</b> antes de los botones; se marca tocándolo en la lista (D15).'),
  ],
});
