// Validation for design/kenai-consola (gentle-design: one self-contained HTML per artboard, no URL, opens alone).
// Run from the worktree root: node design/kenai-consola/_check.cjs [--shots]
//   1. static: doctype, one html/body/style, balanced tags, no external resource of any kind;
//   2. browser (playwright + chromium): no console error, no network request that is not the file itself,
//      the artboard fits the manifest viewport, and no phone's content escapes its own frame;
//   3. D15: in any phone that shows two or more pending cards together with a decision, exactly one card is
//      marked and the bar names it with its own title — the mark is never colour alone.
const { chromium } = require(`${process.env.HOME}/.local/lib/node_modules/playwright`);
const fs = require("node:fs");
const path = require("node:path");

const DIR = __dirname;
const manifest = JSON.parse(fs.readFileSync(path.join(DIR, "design.json"), "utf8"));
const VOID = new Set(["area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr", "path", "circle", "rect", "stop", "use"]);
const problems = [];
const report = [];

function staticCheck(file) {
  const html = fs.readFileSync(path.join(DIR, file), "utf8");
  const add = (m) => problems.push(`${file}: ${m}`);
  if (!/^<!doctype html>/i.test(html)) add("no doctype");
  if ((html.match(/<html[\s>]/gi) || []).length !== 1) add("not exactly one <html>");
  if ((html.match(/<body[\s>]/gi) || []).length !== 1) add("not exactly one <body>");
  if (!html.includes("<style>")) add("no inline <style>");
  if (/https?:\/\//i.test(html)) add("contains an http(s) string");
  if (/@import/i.test(html)) add("contains @import");
  if (/url\(/i.test(html)) add("contains url(...)");
  if (/<link\b/i.test(html)) add("contains <link>");
  if (/<script\b/i.test(html)) add("contains <script>");
  if (/\ssrc=/i.test(html)) add("contains src=");
  // balanced tags
  const stack = [];
  const re = /<(\/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>/g;
  for (let m = re.exec(html); m; m = re.exec(html)) {
    const [, close, rawTag, attrs] = m;
    const tag = rawTag.toLowerCase();
    if (tag === "svg" && !close) { stack.push({ tag, svg: true }); continue; }
    if (stack.length && stack[stack.length - 1].svg && tag !== "svg") continue; // svg children are not HTML
    if (close) {
      const top = stack.pop();
      if (!top || top.tag !== tag) { add(`unbalanced </${tag}>`); return; }
    } else if (!VOID.has(tag) && !/\/\s*$/.test(attrs)) {
      stack.push({ tag });
    }
  }
  if (stack.length) add(`unclosed <${stack.map((s) => s.tag).join(",")}>`);
  return html.length;
}

(async () => {
  for (const a of manifest.artboards) {
    const bytes = staticCheck(a.file);
    report.push({ file: a.file, bytes });
  }

  const browser = await chromium.launch();
  for (const a of manifest.artboards) {
    const page = await browser.newPage({ viewport: { width: a.width, height: a.height } });
    const errors = [];
    const remote = [];
    page.on("pageerror", (e) => errors.push(`page: ${e.message}`));
    page.on("console", (m) => m.type() === "error" && errors.push(`console: ${m.text()}`));
    await page.route("**/*", (route) => {
      const url = route.request().url();
      if (url.startsWith("file://")) return route.continue();
      remote.push(url);
      return route.abort();
    });
    await page.goto(`file://${path.join(DIR, a.file)}`);
    await page.waitForTimeout(150);
    const r = await page.evaluate(() => {
      const out = { doc: [document.documentElement.scrollWidth, document.documentElement.scrollHeight], phones: [], pending: [] };
      for (const ph of document.querySelectorAll(".ph")) {
        const box = ph.getBoundingClientRect();
        const bad = [];
        const walk = (el) => {
          for (const c of el.children) {
            const cs = getComputedStyle(c);
            if (cs.display === "none" || cs.visibility === "hidden") continue;
            const b = c.getBoundingClientRect();
            if (b.width === 0 && b.height === 0) continue;
            if (b.right > box.right + 1 || b.bottom > box.bottom + 1 || b.left < box.left - 1 || b.top < box.top - 1) {
              const kind = typeof c.className === "string" && c.className ? `.${c.className.trim().split(/\s+/).join(".")}` : "";
              bad.push(`${c.tagName.toLowerCase()}${kind}`);
            }
            walk(c);
          }
        };
        walk(ph);
        out.phones.push({ bad });
        // D15: two or more pending cards and a decision means exactly one marked card, and the decision
        // must say which one it is about with that card's own title.
        const pends = Array.from(ph.querySelectorAll(".pend"));
        if (ph.querySelector(".dec") && pends.length > 1) {
          const on = pends.filter((el) => el.classList.contains("on"));
          const line = ph.querySelector(".tgt");
          if (on.length !== 1) out.pending.push(`${pends.length} pending cards and a decision, but ${on.length} marked`);
          if (!line) out.pending.push(`${pends.length} pending cards and a decision, but no target line naming the marked one`);
          else {
            const text = line.textContent;
            const title = text.replace(/^\s*Marcada\s*/, "").replace(/^\s*·\s*/, "").trim();
            if (!/Marcada/.test(text)) out.pending.push("the target line does not say which card is marked");
            if (!title) out.pending.push("the target line is empty");
            else if (on.length === 1 && !on[0].textContent.replace(/\s+/g, " ").includes(title)) {
              out.pending.push(`the target line names «${title}», which is not the marked card's title`);
            }
          }
        }
      }
      return out;
    });
    const notes = [];
    if (r.pending.length) notes.push(...r.pending);
    if (errors.length) notes.push(...errors);
    if (remote.length) notes.push(`remote request: ${remote.join(", ")}`);
    if (r.doc[0] > a.width + 1 || r.doc[1] > a.height + 1) notes.push(`artboard is ${r.doc[0]}x${r.doc[1]}, manifest says ${a.width}x${a.height}`);
    const overflowing = r.phones.map((p, i) => [i + 1, p.bad]).filter(([, bad]) => bad.length);
    for (const [i, bad] of overflowing) notes.push(`phone ${i} overflows its frame: ${bad.slice(0, 4).join(", ")}`);
    if (notes.length) problems.push(`${a.file}:\n    ${notes.join("\n    ")}`);
    report.find((x) => x.file === a.file).measured = `${r.doc[0]}x${r.doc[1]}`;
    if (process.argv.includes("--sizes")) {
      a.width = r.doc[0];
      a.height = r.doc[1];
      fs.writeFileSync(path.join(DIR, "design.json"), `${JSON.stringify(manifest, null, 2)}\n`);
    }
    if (process.argv.includes("--shots")) {
      fs.mkdirSync(path.join(DIR, ".review"), { recursive: true });
      await page.screenshot({ path: path.join(DIR, ".review", a.file.replace(/\.html$/, ".png")), fullPage: true });
    }
    await page.close();
  }
  await browser.close();

  console.log("artboard                              bytes     measured");
  for (const r of report) console.log(`${r.file.padEnd(36)} ${String(r.bytes).padStart(7)}  ${r.measured}`);
  if (problems.length) {
    console.log("\nPROBLEMS");
    for (const p of problems) console.log(`  - ${p}`);
    process.exit(1);
  }
  console.log(`\nOK: ${report.length} artboards, no external resource, no console error, every phone fits its frame, every marked pending card is named by its decision.`);
})();
