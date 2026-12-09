// The visual system of design/kenai-consola: Kenai's REAL dark tokens (core/Tokens.kt, character/KodaModel.kt)
// shaped with the isla-consola language (design/isla-consola, Koda). Every artboard is generated from here,
// so a token cannot drift between two boards. Output is one self-contained HTML per artboard: no URL, no CDN.

export const CSS = `
:root{
  /* Kenai dark theme, verbatim from core/Tokens.kt (Tokens.DARK, IslandSurface, StatusPalette). */
  --bg:#000000; --panel:#141518; --panel2:#1D1F23; --line:#26282D;
  --ink:#F5F6F8; --dim:#9398A1; --faint:#6E737C;
  --pri:#F5F6F8; --on-pri:#0B0C0E; --sec:#292A2D; --danger:#FF8D97; --online:#34D399;
  --hero:#0E0F12; --btn-dark:#2A2B2E;
  --st-online:#0D8F62; --st-busy:#B45309; --st-offline:#6B7280;
  /* Role colours (character/KodaModel.kt KodaRole): state only, never an agent's identity. */
  --go:#B8FF2E; --sun:#FFE100; --live:#2EB4FF; --red:#FF5C75; --role-faint:#6F6D66; --on-role:#0B0C0E;
  /* Radii, spacing and type from core/Tokens.kt. */
  --r-panel:20px; --r-sheet:28px; --r-island:22px; --r-island-sm:14px; --r-hero:30px;
  --font:ui-sans-serif,system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;
  --mono:"Cascadia Mono","Roboto Mono",Consolas,ui-monospace,monospace;
  /* Canvas furniture (not product). */
  --canvas:#07080A; --canvas-line:#1a1c20;
}
*{box-sizing:border-box}
html,body{margin:0}
body{background:var(--canvas);color:var(--ink);font:400 13px/1.45 var(--font);-webkit-font-smoothing:antialiased}
:focus-visible{outline:2px solid var(--go);outline-offset:2px}
.top{padding:24px 24px 6px;max-width:1180px}
.kick{margin:0 0 6px;font:700 11px/1.4 var(--font);letter-spacing:.08em;text-transform:uppercase;color:var(--dim)}
h1{margin:0;font:700 20px/26px var(--font)}
.trade{margin:8px 0 0;color:var(--dim);max-width:980px}
.grid{display:grid;gap:26px 24px;padding:18px 24px 40px;align-items:start}
figure{margin:0}
figcaption{display:flex;gap:8px;align-items:baseline;margin:0 0 8px}
.ftl{font:600 13px/1.3 var(--font);color:var(--ink)}
.tag{font:400 12px/1.3 var(--font);color:var(--dim)}
.fn{margin:8px 2px 0;max-width:340px;font:400 12px/1.45 var(--font);color:var(--dim)}
/* ---------- the phone ---------- */
.ph{position:relative;width:360px;height:800px;border-radius:34px;background:var(--bg);color:var(--ink);
  display:flex;flex-direction:column;overflow:hidden;border:1px solid var(--canvas-line);font:400 15px/22px var(--font)}
.ph.dim{opacity:1}
.sb{display:flex;justify-content:space-between;align-items:center;flex:none;padding:8px 20px 2px;font:400 11px/16px var(--font);color:var(--dim)}
.sbi{letter-spacing:.14em;font-size:9px}
.hd{display:flex;align-items:center;gap:10px;flex:none;min-height:56px;padding:4px 16px}
.hd .t{font:600 16px/22px var(--font);color:var(--ink);flex:1;min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.hd .t.big{font:700 20px/26px var(--font)}
.ic{width:40px;height:40px;border-radius:999px;display:grid;place-items:center;color:var(--ink);background:none;border:0;flex:none}
.ic.ghost{box-shadow:inset 0 0 0 1px var(--line)}
.body{flex:1;min-height:0;display:flex;flex-direction:column;gap:12px;padding:0 16px 12px;overflow:hidden}
.body.tight{gap:8px}
.body.flush{padding:0}
.stack{display:flex;flex-direction:column;gap:8px}
.spread{display:flex;align-items:center;gap:8px}
.grow{flex:1;min-width:0}
.mono{font-family:var(--mono)}
.mut{color:var(--dim)}
.faint{color:var(--faint)}
.xs{font:400 12px/16px var(--font)}
.sm{font:400 13px/18px var(--font)}
.hl{font:700 16px/22px var(--font)}
.ell{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
/* ---------- surfaces ---------- */
.panel{background:var(--panel);border:1px solid var(--line);border-radius:var(--r-panel);overflow:hidden}
.panel.flat{background:var(--panel2);border-color:transparent}
.row{display:flex;align-items:center;gap:12px;padding:12px 16px;min-height:56px}
.row.tap{cursor:pointer}
.row.two{padding:12px 16px;display:flex;flex-direction:column;gap:2px;align-items:stretch;min-height:56px;justify-content:center}
.sep{height:1px;background:var(--line);flex:none}
.sec{font:600 12px/16px var(--font);color:var(--dim);padding:8px 4px 0}
.pad{padding:16px}
/* hero: black in both themes, hanging from the top edge, glow in the role colour of the state */
.hero{position:relative;flex:none;background:var(--hero);border-bottom:1px solid rgba(255,255,255,.06);
  border-radius:0 0 var(--r-hero) var(--r-hero);padding:10px 16px 16px;display:flex;flex-direction:column;gap:10px;overflow:hidden}
.hero .wash{position:absolute;inset:0;pointer-events:none;background:radial-gradient(120% 80% at 50% 118%,var(--c,transparent) 0%,transparent 62%);opacity:.5}
.hero>*{position:relative}
/* ---------- pills, chips, buttons ---------- */
.pill{display:inline-flex;align-items:center;justify-content:center;gap:8px;min-height:48px;padding:0 22px;border-radius:999px;
  font:600 15px/22px var(--font);white-space:nowrap}
.pill.pri{background:var(--pri);color:var(--on-pri)}
.pill.sec{background:var(--sec);color:var(--ink)}
.pill.go{background:var(--go);color:var(--on-role)}
.pill.danger{background:var(--sec);color:var(--danger)}
.pill.ghost{background:transparent;color:var(--ink);box-shadow:inset 0 0 0 1px var(--line)}
.pill.wide{width:100%}
.pill.pressed{transform:translateY(.5px)}
.bi{width:48px;height:48px;border-radius:999px;display:grid;place-items:center;background:var(--sec);color:var(--ink);flex:none}
.bi.ghost{background:transparent;box-shadow:inset 0 0 0 1px var(--line)}
.chip{display:inline-flex;align-items:center;gap:5px;min-height:26px;padding:0 10px;border-radius:999px;background:var(--panel2);
  font:600 12px/16px var(--font);color:var(--dim);white-space:nowrap}
.chip.sun{color:var(--sun)} .chip.go{color:var(--go)} .chip.live{color:var(--live)} .chip.red{color:var(--red)}
.chip.ink{color:var(--ink)}
.chip.prop{background:transparent;box-shadow:inset 0 0 0 1px color-mix(in srgb,var(--sun) 55%,transparent);color:var(--sun)}
.badge{min-width:18px;height:18px;padding:0 5px;border-radius:9px;background:var(--sun);color:var(--on-role);
  font:700 11px/18px var(--font);text-align:center;box-shadow:0 0 0 2px var(--panel)}
.badge.go{background:var(--go)} .badge.red{background:var(--red)} .badge.live{background:var(--live)}
.dot{width:8px;height:8px;border-radius:50%;background:var(--c,var(--dim));flex:none}
.dot.big{width:10px;height:10px}
/* Koda and the agent mark */
.koda{position:relative;flex:none;display:grid;place-items:center}
.disc{width:var(--s,40px);height:var(--s,40px);border-radius:50%;display:grid;place-items:center;flex:none;
  background:var(--c,var(--panel2));color:#0B0C0E;font:700 15px/1 var(--font);position:relative}
.disc[data-ring]::after{content:"";position:absolute;inset:-4px;border-radius:50%;border:2px solid var(--ring)}
.disc[data-ring=sun]{--ring:var(--sun)} .disc[data-ring=go]{--ring:var(--go)}
.disc[data-ring=live]{--ring:var(--live)} .disc[data-ring=red]{--ring:var(--red)}
.disc.mark{background:var(--panel2);color:var(--ink);box-shadow:inset 0 0 0 1px var(--line);font-size:12px}
/* ---------- decisions: green allows, red denies, always at the same height at the edge ---------- */
.dec{display:flex;gap:8px}
.dec .b{flex:1;min-height:48px;border-radius:999px;display:flex;align-items:center;justify-content:center;gap:7px;
  font:600 15px/22px var(--font);white-space:nowrap}
.dec .no{background:color-mix(in srgb,var(--danger) 12%,transparent);color:var(--danger);
  box-shadow:inset 0 0 0 1.5px color-mix(in srgb,var(--danger) 50%,transparent)}
.dec .yes{background:var(--go);color:var(--on-role);box-shadow:inset 0 0 0 1.5px color-mix(in srgb,var(--go) 84%,#fff)}
.dec.compact .b{min-height:44px;font-size:14px}
.cmd{display:block;padding:10px 12px;border-radius:12px;background:var(--hero);border:1px solid var(--line);
  font:400 12px/18px var(--mono);color:var(--ink);overflow-wrap:anywhere;white-space:pre-wrap}
/* ---------- questions: a list with the CLI's mark ---------- */
.qopt{display:flex;gap:10px;align-items:flex-start;padding:10px 12px;border-radius:14px;background:var(--panel2);
  box-shadow:inset 0 0 0 1px var(--line)}
.qopt.on{background:color-mix(in srgb,var(--go) 12%,transparent);box-shadow:inset 0 0 0 1px color-mix(in srgb,var(--go) 45%,transparent)}
.qk{width:22px;height:22px;border-radius:6px;display:grid;place-items:center;flex:none;background:var(--sec);
  font:600 11px/1 var(--mono);color:var(--dim)}
.qopt.on .qk{background:color-mix(in srgb,var(--go) 20%,transparent);color:var(--go)}
.ck{width:18px;height:18px;border-radius:5px;flex:none;box-shadow:inset 0 0 0 1.5px var(--dim);display:grid;place-items:center}
.ck.round{border-radius:50%}
.qopt.on .ck{background:var(--go);box-shadow:none;color:var(--on-role)}
.qb{font:600 15px/22px var(--font);color:var(--ink)}
.qd{font:400 13px/18px var(--font);color:var(--dim)}
.segs{display:flex;gap:6px}
.seg{height:4px;flex:1;border-radius:2px;background:var(--panel2)}
.seg.on{background:var(--sun)}
.clock{font:600 12px/16px var(--mono);color:var(--sun);font-variant-numeric:tabular-nums}
/* ---------- chat ---------- */
.chat{display:flex;flex-direction:column;gap:10px;min-height:0}
.msg{max-width:88%;padding:10px 12px;border-radius:16px 16px 16px 4px;background:var(--panel2);font:400 15px/22px var(--font)}
.msg.me{align-self:flex-end;border-radius:16px 16px 4px 16px;background:var(--sec)}
.msg .who{font:600 11px/16px var(--font);color:var(--dim);margin-bottom:2px}
.code{background:var(--hero);border:1px solid var(--line);border-radius:12px;padding:10px 12px;font:400 12px/18px var(--mono);
  overflow-wrap:anywhere;white-space:pre-wrap}
.acts{display:flex;gap:6px;margin-top:4px}
.acts .a{width:36px;height:36px;border-radius:999px;display:grid;place-items:center;color:var(--dim);background:none}
.att{display:flex;align-items:center;gap:10px;padding:8px;border-radius:14px;background:var(--panel2);border:1px solid var(--line)}
.att-ic{width:34px;height:42px;border-radius:8px;background:var(--ink);color:var(--on-role);display:flex;flex-direction:column;
  justify-content:flex-end;overflow:hidden;flex:none}
.att-ic i{display:block;height:14px;margin:6px 5px 3px;border-radius:2px;
  background:repeating-linear-gradient(180deg,rgba(0,0,0,.22) 0 1.5px,transparent 1.5px 5px)}
.att-ic b{font:700 8px/1 var(--font);background:var(--red);color:var(--on-role);text-align:center;padding:2.5px 0;letter-spacing:.04em}
.att-tx b{display:block;font:600 13px/18px var(--font);color:var(--ink);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.att-tx span{display:block;font:400 11px/16px var(--font);color:var(--dim)}
.prog{height:3px;border-radius:2px;background:var(--panel2);overflow:hidden;margin-top:4px}
.prog i{display:block;height:100%;background:var(--live)}
.compose{background:var(--panel2);border:1px solid var(--line);border-radius:22px;padding:8px;flex:none}
.compose .field{min-height:44px;padding:4px 8px;font:400 15px/22px var(--font);color:var(--dim)}
.compose .field b{color:var(--ink);font-weight:400}
.compose .bar{display:flex;align-items:center;gap:8px}
.compose .bar .sp{flex:1}
.plus{width:48px;height:48px;border-radius:50%;display:grid;place-items:center;background:var(--go);color:var(--on-role);flex:none}
.plus.off{background:var(--sec);color:var(--dim)}
.send{width:48px;height:48px;border-radius:50%;display:grid;place-items:center;background:var(--go);color:var(--on-role);flex:none}
.send.off{background:var(--sec);color:var(--dim)}
.pop{background:var(--panel);border:1px solid var(--line);border-radius:16px;padding:6px;display:flex;flex-direction:column;gap:1px}
.pop .hd2{display:flex;align-items:center;gap:6px;padding:6px 10px 4px;font:700 10.5px/14px var(--font);
  letter-spacing:.07em;text-transform:uppercase;color:var(--dim)}
.pop .hd2::after{content:"";flex:1;height:1px;background:var(--line)}
.pop .it{display:flex;align-items:center;gap:9px;padding:8px 10px;border-radius:10px;min-height:44px}
.pop .it.on{background:var(--panel2)}
.pop .it .l{flex:1;min-width:0}
.pop .it b{display:block;font:600 13px/18px var(--font);color:var(--ink)}
.pop .it span{display:block;font:400 11px/15px var(--font);color:var(--dim)}
/* ---------- navigation, direction A: today's bar, restyled flat ---------- */
.navA{display:flex;gap:4px;margin:6px 12px 12px;padding:6px;border-radius:999px;background:var(--panel);border:1px solid var(--line);flex:none}
.navA .tab{flex:1;min-height:56px;border-radius:999px;display:flex;flex-direction:column;align-items:center;justify-content:center;
  gap:2px;position:relative;color:var(--dim);font:600 12px/16px var(--font)}
.navA .tab.on{background:var(--panel2);color:var(--ink)}
.navA .tab .badge{position:absolute;top:2px;left:calc(50% + 4px)}
/* direction B: a dock glued to the bottom edge, and a drawer for the places */
.navB{display:flex;gap:4px;padding:6px 8px 10px;background:var(--panel);border-top:1px solid var(--line);flex:none}
.navB .tab{flex:1;min-height:56px;border-radius:14px;display:flex;flex-direction:column;align-items:center;justify-content:center;
  gap:2px;position:relative;color:var(--dim);font:600 11px/14px var(--font)}
.navB .tab.on{background:var(--panel2);color:var(--ink)}
.navB .tab .badge{position:absolute;top:3px;left:calc(50% + 3px)}
.drawer{position:absolute;inset:0;background:rgba(0,0,0,.55);z-index:5;display:flex}
.drawer .sheet{width:280px;height:100%;background:var(--panel);border-right:1px solid var(--line);
  border-radius:0 var(--r-sheet) var(--r-sheet) 0;padding:12px 10px;display:flex;flex-direction:column;gap:2px}
.drawer .sh{font:700 10.5px/14px var(--font);letter-spacing:.07em;text-transform:uppercase;color:var(--dim);padding:10px 8px 4px}
.drawer .it{display:flex;align-items:center;gap:10px;min-height:48px;padding:0 10px;border-radius:12px;color:var(--ink);font:600 14px/20px var(--font)}
.drawer .it.on{background:var(--panel2)}
.drawer .it .badge{margin-left:auto;box-shadow:none}
/* the action bar, direction B: the decision always in the thumb's reach */
.actionbar{margin:0 12px 8px;padding:8px;border-radius:var(--r-island);background:var(--panel);border:1px solid var(--line);flex:none}
/* A pending request is one card, and the edge bar decides exactly one: the marked one. With two or more
   pending, the mark is never colour alone: an outline plus the word «Marcada» on the card itself. */
.pend.on{box-shadow:inset 0 0 0 2px var(--ink)}
.row.pend.on{border-radius:14px}
/* The bar names its target before deciding: the title of the marked card, truncated, never invented. */
.tgt{display:flex;align-items:center;gap:6px;min-width:0;padding:2px 4px 8px;color:var(--dim);font:600 12px/16px var(--font)}
.tgt .v{color:var(--ink);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
/* ---------- the circle over other apps ---------- */
.wall{position:absolute;inset:0;background:linear-gradient(160deg,#1a1f2b,#0b0d12 60%,#141a16);display:flex;flex-direction:column}
.circle{position:absolute;right:10px;top:290px;width:60px;height:60px;border-radius:50%;background:var(--hero);
  border:1px solid var(--line);display:grid;place-items:center;box-shadow:0 6px 18px rgba(0,0,0,.6)}
.circle .badge{position:absolute;right:-2px;top:-2px;box-shadow:0 0 0 2px #000}
.notif{margin:0 12px;padding:12px;border-radius:24px;background:#171A1F;border:1px solid var(--line)}
.notif .sh{display:flex;align-items:center;gap:8px;font:600 11px/16px var(--font);color:var(--dim)}
.notif .ttl{font:600 15px/20px var(--font);color:var(--ink);margin-top:4px}
.notif .bd{font:400 13px/18px var(--font);color:var(--dim)}
.notif .ac{display:flex;gap:8px;margin-top:10px}
.notif .ac span{flex:1;text-align:center;font:600 13px/18px var(--font);color:var(--ink);padding:8px 0;
  border-radius:999px;box-shadow:inset 0 0 0 1px var(--line)}
.notif .ac span.go{background:var(--go);color:var(--on-role);box-shadow:none}
.notif .ac span.no{color:var(--danger);box-shadow:inset 0 0 0 1px color-mix(in srgb,var(--danger) 45%,transparent)}
/* ---------- misc ---------- */
.sw{width:44px;height:26px;border-radius:999px;background:var(--go);position:relative;flex:none}
.sw::after{content:"";position:absolute;top:3px;right:3px;width:20px;height:20px;border-radius:50%;background:var(--on-role)}
.sw.off{background:var(--sec)}
.sw.off::after{right:auto;left:3px;background:var(--dim)}
.slider{height:4px;border-radius:2px;background:var(--sec);position:relative;margin:18px 4px 8px}
.slider i{position:absolute;left:0;top:0;height:4px;border-radius:2px;background:var(--ink)}
.slider b{position:absolute;top:-8px;width:20px;height:20px;border-radius:50%;background:var(--ink);left:52%}
.field2{min-height:48px;border-radius:14px;background:var(--panel2);border:1px solid var(--line);padding:12px;
  font:400 15px/22px var(--font);color:var(--dim)}
.field2 .dots{letter-spacing:.22em;color:var(--ink)}
.sk{height:14px;border-radius:7px;background:var(--panel2);position:relative;overflow:hidden}
.sk::after{content:"";position:absolute;inset:0;background:linear-gradient(90deg,transparent,rgba(255,255,255,.07),transparent);
  animation:sh 1.6s infinite}
@keyframes sh{from{transform:translateX(-100%)}to{transform:translateX(100%)}}
.legend{display:flex;flex-wrap:wrap;gap:6px;margin:0 0 10px}
@media (prefers-reduced-motion:reduce){*,*::after{animation:none!important;transition:none!important}}
`;

export const icon = {
  home: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M2.6 7.4L8 2.8l5.4 4.6V13a.8.8 0 0 1-.8.8H3.4a.8.8 0 0 1-.8-.8z"/><path d="M6.4 13.8V9.6h3.2v4.2"/></svg>`,
  agents: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="6" cy="6" r="2.2"/><path d="M2 13.4c0-2.2 1.8-3.6 4-3.6s4 1.4 4 3.6"/><path d="M11 4.6a2 2 0 1 1 0 3.6M12.4 10c1.2.5 1.8 1.5 1.8 3"/></svg>`,
  chat: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M13.4 8.6c0 2.6-2.4 4.6-5.4 4.6-.7 0-1.4-.1-2-.3L2.6 14l.9-2.6C2.6 10.7 2 9.4 2 8.2 2 5.6 4.6 3.6 8 3.6s5.4 2 5.4 5z"/></svg>`,
  sliders: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M2.5 4.5h11M2.5 11.5h11"/><circle cx="6" cy="4.5" r="1.6"/><circle cx="10.5" cy="11.5" r="1.6"/></svg>`,
  sun: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="8" cy="8" r="3.1"/><path d="M8 1.6v1.6M8 12.8v1.6M1.6 8h1.6M12.8 8h1.6M3.6 3.6l1.1 1.1M11.3 11.3l1.1 1.1M3.6 12.4l1.1-1.1M11.3 4.7l1.1-1.1"/></svg>`,
  plus: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M8 3.4v9.2M3.4 8h9.2"/></svg>`,
  send: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M8 12.8V3.6M4.4 7 8 3.4 11.6 7"/></svg>`,
  mic: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="6" y="2" width="4" height="7" rx="2"/><path d="M3.6 7.6a4.4 4.4 0 0 0 8.8 0M8 12.2V14"/></svg>`,
  check: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 8.4l3.2 3.2L13 4.6"/></svg>`,
  x: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 4l8 8M12 4l-8 8"/></svg>`,
  back: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M10 3L5 8l5 5"/></svg>`,
  chev: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3.5L10.5 8 6 12.5"/></svg>`,
  down: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 6l4 4 4-4"/></svg>`,
  doc: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 2.4h5l3 3v8.2H4z"/><path d="M9 2.4v3h3"/></svg>`,
  shield: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M8 2l5 2v4c0 3-2.2 5-5 6-2.8-1-5-3-5-6V4z"/></svg>`,
  clock: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="8" cy="8" r="5.6"/><path d="M8 4.8V8l2.2 1.4"/></svg>`,
  search: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="7.2" cy="7.2" r="4.4"/><path d="M10.6 10.6L14 14"/></svg>`,
  menu: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M2.6 4.4h10.8M2.6 8h10.8M2.6 11.6h10.8"/></svg>`,
  list: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M5.6 4.4h7.8M5.6 8h7.8M5.6 11.6h7.8M2.8 4.4h.01M2.8 8h.01M2.8 11.6h.01"/></svg>`,
  terminal: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="1.8" y="2.8" width="12.4" height="10.4" rx="2"/><path d="M4.6 6.4L6.8 8.3 4.6 10.2M8.4 10.4h3"/></svg>`,
  code: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M5.6 4.4L2.4 8l3.2 3.6M10.4 4.4L13.6 8l-3.2 3.6"/></svg>`,
  copy: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="5.4" y="5.4" width="8" height="8" rx="1.6"/><path d="M10.6 5.4V4a1.6 1.6 0 0 0-1.6-1.6H4A1.6 1.6 0 0 0 2.4 4v5a1.6 1.6 0 0 0 1.6 1.6h1.4"/></svg>`,
  share: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M8 10.6V2.4M5 5.2L8 2.2l3 3M3 9.4v3.4a.8.8 0 0 0 .8.8h8.4a.8.8 0 0 0 .8-.8V9.4"/></svg>`,
  refresh: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M13.4 8a5.4 5.4 0 1 1-1.6-3.8M13.6 2.6v3.2h-3.2"/></svg>`,
  camera: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M2.4 5.6h2.4l1.2-1.8h4l1.2 1.8h2.4v7.2H2.4z"/><circle cx="8" cy="9" r="2.2"/></svg>`,
  wallet: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="4" width="12" height="8.4" rx="2"/><path d="M2 6.4h12M10.6 9h1.6"/></svg>`,
  bot: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="3.2" y="5" width="9.6" height="7.4" rx="2.4"/><path d="M8 2.4V5M5.8 8.4h.01M10.2 8.4h.01M6.4 10.4h3.2"/></svg>`,
  grid: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="2.4" y="2.4" width="4.8" height="4.8" rx="1.2"/><rect x="8.8" y="2.4" width="4.8" height="4.8" rx="1.2"/><rect x="2.4" y="8.8" width="4.8" height="4.8" rx="1.2"/><rect x="8.8" y="8.8" width="4.8" height="4.8" rx="1.2"/></svg>`,
  licence: (s = 18) => `<svg aria-hidden="true" focusable="false" width="${s}" height="${s}" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 2.4h8v8.4l-2.6 2.8H4z"/><path d="M9.4 13.6v-2.6h2.6M6 5.4h4M6 7.6h4"/></svg>`,
};

export const sb = (time = '9:41') => `<div class="sb"><span>${time}</span><span class="sbi">▮▮▮ ᯤ ▰</span></div>`;

/** The screen header: back, title, optional trailing HTML, and the drawer's door (direction B). */
export const hd = (title, { back = false, menu = false, right = '', big = false } = {}) =>
  `<div class="hd">${back ? `<span class="ic">${icon.back()}</span>` : ''}<span class="t${big ? ' big' : ''}">${title}</span>${right}${menu ? `<span class="ic ghost" role="button" aria-label="Abrir el cajón de los sitios">${icon.menu(18)}</span>` : ''}</div>`;

/** Koda, drawn as the app draws it: a small blocky cat face in the state's colour. */
export const koda = (size = 44, role = 'var(--sun)') => `
<svg width="${size}" height="${Math.round(size * 0.84)}" viewBox="0 0 12 10" shape-rendering="crispEdges" aria-label="Koda" role="img">
  <path fill="#F5F6F8" d="M2 1h1v1h1v1h4V2h1V1h1v2h1v6H1V3h1Z"/>
  <path fill="${role}" d="M3 5h2v2H3Zm4 0h2v2H7Z"/>
  <path fill="#0B0C0E" d="M4 5h1v1H4Zm4 0h1v1H8Z"/>
  <path fill="rgba(255,255,255,.55)" d="M5 7h2v1H5Z"/>
</svg>`;

/** The agent's mark: today's brand seals, drawn as a coloured disc with the seal's letter. */
export const seal = (name, { size = 40, role = null, css = 'var(--panel2)', ink = 'var(--ink)', label = '' } = {}) =>
  `<span class="disc${role ? '' : ' mark'}" style="--s:${size}px;--c:${css};color:${ink}" ${role ? `data-ring="${role}"` : ''} role="img" aria-label="${label || name}">${name}</span>`;

export const wash = (c) => `<span class="wash" style="--c:${c}" aria-hidden="true"></span>`;

export const chip = (t, k = '') => `<span class="chip ${k}">${t}</span>`;
export const badge = (n, k = '') => `<span class="badge ${k}">${n}</span>`;
export const dot = (c, extra = '') => `<span class="dot ${extra}" style="--c:${c}" aria-hidden="true"></span>`;
export const pill = (t, k = '', extra = '') => `<span class="pill ${k}" ${extra}>${t}</span>`;
export const sec = (t) => `<div class="sec">${t}</div>`;
export const sep = () => `<div class="sep"></div>`;
export const panel = (inner, k = '') => `<div class="panel ${k}">${inner}</div>`;

export const row = (left, mid, right = '', k = '') =>
  `<div class="row ${k}">${left}${mid}${right}</div>`;

export const cmd = (text) => `<code class="cmd">${text}</code>`;

/** Approve green, deny red, glued under what they decide. Compact on a phone, never a stray pair. */
export const dec = (yes = 'Permitir', no = 'Denegar', k = '') => `
<div class="dec ${k}" role="group" aria-label="Decisión">
  <span class="b no">${icon.x(16)}<span>${no}</span></span>
  <span class="b yes">${icon.check(16)}<span>${yes}</span></span>
</div>`;

/** The word that says which pending card is marked. New copy, marked «propuesta» in the ODD. */
export const marcada = () => chip(`${icon.check(12)}Marcada`, 'ink');

/** The same marker where there is no room for the word: the check on screen, «Marcada» for TalkBack. */
export const marcadaMark = () => `<span class="chip ink" role="img" aria-label="Marcada">${icon.check(13)}</span>`;

/** The target line the edge bar and the approval sheet carry: the title of the marked request, truncated. */
export const tgt = (title) => `<div class="tgt">${icon.check(13)}<span>Marcada</span><span class="v">· ${title}</span></div>`;

export const actionbar = (inner, target = '') => `<div class="actionbar">${target ? tgt(target) : ''}${inner}</div>`;

/** Direction A: the bar Kenai has today (Inicio · Agents · Chat · Ajustes), restyled flat. */
export const navA = (active = 'Inicio', waiting = 0) => {
  const tabs = [
    ['Inicio', icon.home(22)],
    ['Agents', icon.agents(22)],
    ['Chat', icon.chat(22)],
    ['Ajustes', icon.sliders(22)],
  ];
  return `<div class="navA" role="tablist" aria-label="Navegación">
${tabs.map(([n, ic]) => `<span class="tab ${n === active ? 'on' : ''}" role="tab" ${n === active ? 'aria-selected="true"' : ''}>${ic}${n}${n === 'Inicio' && waiting ? badge(waiting) : ''}</span>`).join('\n')}
</div>`;
};

/** Direction B, the design: a dock glued to the bottom edge with the four daily places, and a drawer. */
export const navB = (active = 'Inicio', waiting = 0) => {
  const tabs = [
    ['Inicio', icon.home(21)],
    ['Hoy', icon.sun(21)],
    ['Chat', icon.chat(21)],
    ['Ajustes', icon.sliders(21)],
  ];
  return `<div class="navB" role="tablist" aria-label="Navegación">
${tabs.map(([n, ic]) => `<span class="tab ${n === active ? 'on' : ''}" role="tab" ${n === active ? 'aria-selected="true"' : ''}>${ic}${n}${n === 'Inicio' && waiting ? badge(waiting) : ''}</span>`).join('\n')}
</div>`;
};

/** The drawer the header opens: exactly the places the human named (Hoy, Abitobots, Finanzas, Agents, Actividad). */
export const drawer = ({ active = '', waiting = 0 } = {}) => {
  const items = [
    ['Hoy', icon.sun(20), icon.sun(20)],
    ['Abitobots', icon.bot(20), icon.bot(20)],
    ['Finanzas', icon.wallet(20), icon.wallet(20)],
    ['Agents', icon.agents(20), icon.agents(20)],
    ['Actividad', icon.list(20), icon.list(20)],
  ];
  return `
<div class="drawer"><div class="sheet" role="dialog" aria-label="Dónde ir">
  <div class="sh">Dónde ir</div>
${items.map(([n, , ic]) => `  <div class="it ${n === active ? 'on' : ''}">${ic}${n}${n === 'Hoy' && waiting ? badge(waiting) : ''}</div>`).join('\n')}
  <div class="sh">Quedan abajo</div>
  <div class="xs faint" style="padding:0 10px;line-height:1.5">Inicio · Hoy · Chat · Ajustes</div>
</div></div>`;
};

/** The composer, direction B: the «+» inside the field as its leading icon, no model anywhere near it. */
export const composer = ({ text = 'Pregúntame lo que quieras…', send = true, plus = true } = {}) => `
<div class="compose">
  <div class="bar" style="gap:10px">
    <span class="plus${plus ? '' : ' off'}" style="width:40px;height:40px;flex:none" role="button" aria-label="Más">${icon.plus(18)}</span>
    <span class="grow" style="color:var(--dim);padding:0 2px">${text}</span>
    <span class="send${send ? '' : ' off'}" style="width:40px;height:40px" role="button" aria-label="Enviar">${icon.send(18)}</span>
  </div>
</div>`;

/** The empty state of a place no engine serves yet: Koda, one sentence, nothing invented. */
export const empty = (role, title, body) => `
<div class="stack" style="align-items:center;gap:6px;padding:40px 24px;text-align:center">
  ${koda(104, role)}
  <div class="hl">${title}</div>
  <div class="sm mut">${body}</div>
</div>`;

/** A figure: one phone with its caption and a footnote. */
export const fig = (title, tag, body, note = '') =>
  `<figure><figcaption><span class="ftl">${title}</span>${tag ? `<span class="tag">${tag}</span>` : ''}</figcaption>${body}${note ? `<p class="fn">${note}</p>` : ''}</figure>`;

/** The whole artboard: self-contained, inline CSS only, no URL of any kind. */
export const artboard = ({ title, kicker, trade, cols = 3, figures, legend = '' }) => `<!doctype html>
<html lang="es">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title}</title>
<style>${CSS}</style>
</head>
<body>
<header class="top">
  <p class="kick">${kicker}</p>
  <h1>${title}</h1>
  <p class="trade">${trade}</p>
</header>
${legend ? `<div class="legend" style="padding:0 24px">${legend}</div>` : ''}
<main class="grid" style="grid-template-columns:repeat(${cols},360px)">
${figures.join('\n')}
</main>
</body>
</html>
`;

/** The width/height an artboard needs, so design.json and the file cannot disagree. */
export const sizeOf = (cols, rows) => ({ width: 360 * cols + 24 * (cols - 1) + 48, height: 800 * rows + 26 * (rows - 1) + 190 });
