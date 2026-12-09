// Writes design/kenai-consola/*.html and design.json from _src/. Every artboard is one self-contained file.
// Run from the worktree root: node design/kenai-consola/_gen.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';
import { AB01, AB02, AB03, AB04 } from './_src/pages1.mjs';
import { AB05, AB06, AB07, AB08 } from './_src/pages2.mjs';
import { AB09, AB10, AB11, AB12 } from './_src/pages3.mjs';

const DIR = dirname(fileURLToPath(import.meta.url));

// file, title, tradeoff, page, columns, rows
const SHEETS = [
  ['01-las-dos-direcciones.html', 'Las dos direcciones, y la que se eligió', 'A · la barra de cuatro pestañas de hoy, con el «+» en la fila del compositor y las decisiones pegadas a lo que deciden: DESCARTADA por el humano el 9-dic. B · barra pegada al borde con cajón para los demás sitios, el «+» dentro del campo con el modelo en su menú «Modelo ›» y la decisión en la barra de acción al borde: ELEGIDA el 9-dic y seguida por todas las demás láminas. Todo lo demás es común: tema oscuro real de Kenai, una columna, aprobar verde / denegar rojo, preguntas en lista, contadores con globito.', AB01, 3, 2],
  ['02-inicio.html', 'Inicio', 'Nada de lo que Inicio hace hoy se pierde: hero con su estado, franja, una sola lista de pendientes, En curso, Recientes, uso del plan y servicios. Lo que frena va primero, con la decisión en la barra de acción del borde y el cajón de la cabecera. Con dos pedidos esperando, la tarjeta marcada es la que la barra decide, y la barra dice el título del marcado antes de los botones.', AB02, 4, 2],
  ['03-hoy.html', 'Hoy', 'Hoy es pestaña del borde: el estante de los Abitobots con una tarjeta por pedido y la decisión en la barra de acción. Con dos pedidos esperando, exactamente una tarjeta está marcada —anillo y palabra «Marcada», no solo color—, la barra dice el título de la marcada antes de decidir y se marca tocando la tarjeta; la figura 7 repite la pantalla con la otra tarjeta marcada y el título de la barra cambiado. Lo que no se puede aprobar desde el teléfono se dice; lo que la versión no sabe dibujar, también; y sin motor que lo sirva, «Conecta un motor que tenga Hoy». Estados: lista, bloqueo, vacío, sin motor, no dibujable, cargando y sin conexión.', AB03, 3, 3],
  ['04-preguntas-y-permisos.html', 'Preguntas y permisos', 'Preguntas en lista con la marca del CLI y el reloj; permisos con el comando entero y Permitir verde / Denegar rojo en la barra de acción, también en la hoja; «Permitir» en la notificación abre la tarjeta y no decide (KN-45); el resultado de decidir y lo que no se puede permitir.', AB04, 4, 2],
  ['05-chat.html', 'Chat', 'Lo que el chat ya hace, más el «+» de Consola dentro del campo: a quién le hablas, «Modelo ›» y voz. El modelo no está en la cabecera ni en el compositor; «Adjuntar» solo se dibuja en el estado en que el motor lo soporta (capacidad). Vacío, conversación, menú, adjuntar condicional, conversaciones, turno fallido y sin conexión.', AB05, 3, 3],
  ['06-abitobots.html', 'Abitobots', 'Variante B con el tema real: raíl de discos con el estado en el anillo, lista de bots, la cabecera del bot (la capa 1 no manda mensajes), la tarjeta del permiso con la decisión en el borde y el estado vacío sin motor («Conecta un motor que tenga Abitobots»).', AB06, 3, 2],
  ['07-finanzas.html', 'Finanzas', 'Conectar con las tres credenciales y las cinco páginas de solo lectura, con los estados: cargando, sin clave, mes inválido, ocupado, sin filas y respuesta que no cuadra. Ninguna cifra se recalcula y lo que no llega se escribe «desconocido».', AB07, 3, 2],
  ['08-ajustes.html', 'Ajustes', 'Los siete grupos de hoy en tres pantallas: computadora y pantalla, sonido y avisos, y los widgets con los seis retirados, cada uno con dónde vive ahora su función. No se pierde ningún interruptor ni el interruptor de la burbuja.', AB08, 3, 1],
  ['09-agents-y-sesion.html', 'Agents y una sesión', 'Agents vive en el cajón: la pestaña vacía que existe hoy, la lista de sesiones como propuesta KN-23, el detalle con archivos y diff, el detalle que la computadora no manda y el terminal provisional del spike de KN-07.', AB09, 2, 3],
  ['10-actividad-y-el-resto.html', 'Actividad y lo que cuelga de Ajustes', 'Actividad, uno de los cinco sitios del cajón, con su detalle; las cinco pruebas de «¿No se conecta?», licencias y galería. Nada de lo que hoy vive debajo de Ajustes se pierde.', AB10, 3, 2],
  ['11-conectar.html', 'Conectar', 'Emparejar, escanear con sus tres cortes, pegar el enlace con la confirmación de a quién te conectas y la computadora que no aparece.', AB11, 3, 2],
  ['12-widgets-y-circulo.html', 'Widgets y la burbuja de Koda', 'Los tres widgets con el tema de Kenai —cada fila con su estado en palabra y en color— y la burbuja de Koda que se conserva: una sola, con el total, su lista y una tarjeta donde denegar resuelve y permitir abre la app.', AB12, 3, 2],
];

const pages = [AB01, AB02, AB03, AB04, AB05, AB06, AB07, AB08, AB09, AB10, AB11, AB12];
if (pages.some((p) => typeof p !== 'string' || !p.startsWith('<!doctype html>'))) throw new Error('an artboard did not render');

for (const [file, , , html] of SHEETS) writeFileSync(join(DIR, file), html);

// The manifest: width/height are the viewport each artboard is meant to be read at. An artboard that already
// exists keeps the size `_check.cjs --sizes` measured, so `_gen.mjs` alone never leaves the manifest behind the
// sheet; the formula is the first estimate of a new sheet, and a changed layout is re-measured with `--sizes`.
let sized = new Map();
try {
  sized = new Map((JSON.parse(readFileSync(join(DIR, 'design.json'), 'utf8')).artboards || []).map((a) => [a.file, a]));
} catch {
  sized = new Map();
}
const artboards = SHEETS.map(([file, title, tradeoff, , cols, rows]) => {
  const known = sized.get(file);
  return {
    file,
    title,
    tradeoff,
    width: known ? known.width : 360 * cols + 24 * (cols - 1) + 48,
    height: known ? known.height : 190 + (800 + 30 + rows * 0) * rows + 26 * (rows - 1) + rows * 70,
  };
});

const manifest = {
  title: 'Kenai Consola · todas las pantallas de Kenai con el lenguaje de la isla Consola (KN-48)',
  brief: 'Diseño (no implementación) de TODAS las pantallas de Kenai —Inicio, Hoy, preguntas y permisos, chat, Abitobots, Finanzas, Ajustes y conectar— más Agents, sesión, Actividad, diagnóstico, escaneo, galería, licencias, widgets y la burbuja de Koda, con el lenguaje visual de design/isla-consola de Koda adaptado a un teléfono: una columna, pulgar, tema oscuro real de Kenai (core/Tokens.kt), aprobar verde / denegar rojo en la barra de acción del borde, preguntas en lista con la marca del CLI, chat con el «+» dentro del campo y el modelo en su menú, contadores con globito y adjuntos en tarjeta. Dirección elegida: B (el humano, 9-dic), con su barra pegada al borde y el cajón de la cabecera; la lámina 01 conserva A, gris y descartada, como registro de la decisión. Inventario completo en README.md.',
  feature: 'odd/tasks/kn-48-diseno-consola.md',
  artboards,
};

writeFileSync(join(DIR, 'design.json'), JSON.stringify(manifest, null, 2) + '\n');
console.log(`wrote ${SHEETS.length} artboards and design.json in ${DIR}`);
for (const a of artboards) console.log(`  ${a.file}  ${a.width}x${a.height}`);
