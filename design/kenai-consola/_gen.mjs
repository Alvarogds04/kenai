// Writes design/kenai-consola/*.html and design.json from _src/. Every artboard is one self-contained file.
// Run from the worktree root: node design/kenai-consola/_gen.mjs
import { writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';
import { AB01, AB02, AB03, AB04 } from './_src/pages1.mjs';
import { AB05, AB06, AB07, AB08 } from './_src/pages2.mjs';
import { AB09, AB10, AB11, AB12 } from './_src/pages3.mjs';

const DIR = dirname(fileURLToPath(import.meta.url));

// file, title, tradeoff, page, columns, rows
const SHEETS = [
  ['01-las-dos-direcciones.html', 'Las dos direcciones', 'A · la barra de cuatro pestañas de hoy, con el «+» en la fila del compositor y las decisiones pegadas a lo que deciden. B · barra pegada al borde con cajón para los demás sitios, el «+» dentro del campo con el modelo en su menú y una barra de decisión al borde. Todo lo demás es común: tema oscuro real de Kenai, una columna, aprobar verde / denegar rojo, preguntas en lista, contadores con globito.', AB01, 3, 2],
  ['02-inicio.html', 'Inicio', 'Nada de lo que Inicio hace hoy se pierde: hero con su estado, franja, Pendientes, En curso, Recientes, uso del plan y servicios. Lo que frena va primero, con la decisión pegada al comando.', AB02, 4, 1],
  ['03-hoy.html', 'Hoy', 'El estante de los Abitobots con una tarjeta por pedido y su decisión. Lo que no se puede aprobar desde el teléfono se dice; lo que la versión no sabe dibujar, también. Estados: lista, bloqueo, vacío, no dibujable, cargando y sin conexión.', AB03, 3, 2],
  ['04-preguntas-y-permisos.html', 'Preguntas y permisos', 'Preguntas en lista con la marca del CLI y el reloj; permisos con el comando entero y aprobar verde / denegar rojo debajo; «Permitir» en la notificación abre la tarjeta y no decide (KN-45); el resultado de decidir y lo que no se puede permitir.', AB04, 4, 2],
  ['05-chat.html', 'Chat', 'Lo que el chat ya hace, más el «+» de Consola: adjuntos, a quién le hablas y qué modelo. Vacío, conversación con adjunto en tarjeta, menú del «+», conversaciones, turno fallido y sin conexión.', AB05, 3, 2],
  ['06-abitobots.html', 'Abitobots', 'Variante B con el tema real: raíl de discos con el estado en el anillo, lista de bots, la cabecera del bot (la capa 1 no manda mensajes) y la tarjeta del permiso.', AB06, 3, 1],
  ['07-finanzas.html', 'Finanzas', 'Conectar con las tres credenciales y las cinco páginas de solo lectura, con los estados: cargando, sin clave, mes inválido, ocupado, sin filas y respuesta que no cuadra. Ninguna cifra se recalcula y lo que no llega se escribe «desconocido».', AB07, 3, 2],
  ['08-ajustes.html', 'Ajustes', 'Los siete grupos de hoy en tres pantallas: computadora y pantalla, sonido y avisos, widgets y acerca de. No se pierde ningún interruptor ni el interruptor de la burbuja.', AB08, 3, 1],
  ['09-agents-y-sesion.html', 'Agents y una sesión', 'La pestaña vacía que existe hoy, la lista de sesiones como propuesta KN-23, el detalle con archivos y diff, el detalle que la computadora no manda y el terminal provisional del spike de KN-07.', AB09, 2, 3],
  ['10-actividad-y-el-resto.html', 'Actividad y lo que cuelga de Ajustes', 'Actividad con su detalle, las cinco pruebas de «¿No se conecta?», licencias y galería. Nada de lo que hoy vive debajo de Ajustes se pierde.', AB10, 3, 2],
  ['11-conectar.html', 'Conectar', 'Emparejar, escanear con sus tres cortes, pegar el enlace con la confirmación de a quién te conectas y la computadora que no aparece.', AB11, 3, 2],
  ['12-widgets-y-circulo.html', 'Widgets y la burbuja de Koda', 'Los tres widgets con el tema de Kenai y la burbuja de Koda que se conserva: una sola, con el total, su lista y una tarjeta donde denegar resuelve y permitir abre la app.', AB12, 3, 2],
];

const pages = [AB01, AB02, AB03, AB04, AB05, AB06, AB07, AB08, AB09, AB10, AB11, AB12];
if (pages.some((p) => typeof p !== 'string' || !p.startsWith('<!doctype html>'))) throw new Error('an artboard did not render');

for (const [file, , , html] of SHEETS) writeFileSync(join(DIR, file), html);

// The manifest: width/height are the viewport each artboard is meant to be read at.
const artboards = SHEETS.map(([file, title, tradeoff, , cols, rows]) => ({
  file,
  title,
  tradeoff,
  width: 360 * cols + 24 * (cols - 1) + 48,
  height: 190 + (800 + 30 + rows * 0) * rows + 26 * (rows - 1) + rows * 70,
}));

const manifest = {
  title: 'Kenai Consola · todas las pantallas de Kenai con el lenguaje de la isla Consola (KN-48)',
  brief: 'Diseño (no implementación) de TODAS las pantallas de Kenai —Inicio, Hoy, preguntas y permisos, chat, Abitobots, Finanzas, Ajustes y conectar— más Agents, sesión, Actividad, diagnóstico, escaneo, galería, licencias, widgets y la burbuja de Koda, con el lenguaje visual de design/isla-consola de Koda adaptado a un teléfono: una columna, pulgar, tema oscuro real de Kenai (core/Tokens.kt), aprobar verde / denegar rojo pegados a lo que deciden, preguntas en lista con la marca del CLI, chat con «+», contadores con globito y adjuntos en tarjeta. Inventario completo en README.md. Dos direcciones (A y B) solo para dos dudas: la navegación y dónde viven el «+» y los botones que deciden.',
  feature: 'odd/tasks/kn-48-diseno-consola.md',
  artboards,
};

writeFileSync(join(DIR, 'design.json'), JSON.stringify(manifest, null, 2) + '\n');
console.log(`wrote ${SHEETS.length} artboards and design.json in ${DIR}`);
for (const a of artboards) console.log(`  ${a.file}  ${a.width}x${a.height}`);
