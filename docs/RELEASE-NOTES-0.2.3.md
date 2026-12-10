# Kenai 0.2.3 — release notes (DRAFT, not published, not tagged)

Source: release/0.2 at b8e0dbc (versionName 0.2.3, versionCode 3). Facts from the ODD documents in `odd/tasks/` and from
the phone checks of 9-10 Dec 2026 (phone 2942c0e4, debug build of this code tree).

## Status of this document

DRAFT notes for the maintainer. Not published, not tagged. They describe versionName 0.2.3 / versionCode 3.

## Build and signing

This release is kept as a DEBUG build: the project owner uses the debug-signed build for personal use, so **no keystore is
created now**. A release-signed build is deferred until Kenai is published to other people, and no statement below is a claim
about one: none exists yet.

When signing does move to a release key, a device cannot be updated in place from the debug-signed install to a release-signed
one: it needs an uninstall, and **the app data is lost**.

## Highlights

- Approve and answer with ONE tap (no fingerprint, no PIN), on a card that always shows the exact command (KN-45).
- Kenai no longer draws a pill over other apps: requests arrive as normal notifications; Koda's bubble stays (KN-46).
- Finanzas inside Ajustes: connect once, then five read-only pages (KN-37, KN-38).
- A fourth tab, Agents; neutral Spanish everywhere; a history detail screen; a licences screen; one bubble for all pendings.
- Six old widgets are retired. THIS IS IRREVERSIBLE for any placed instance (KN-26).

## By story

### KN-45 — No fingerprint to decide

Allow / answer with one tap on a card that shows the exact command. Removed: the biometric gate, the USE_BIOMETRIC permission,
the «Ver el comando exacto» toggle (the command is always drawn). A locked phone can decide nothing. Every «Permitir» door
(shade, bubble, widget) now only opens that request's card.

Verified: the answer route (9 Dec 2026, on the phone). UNVERIFIED: the approval route (the engine produced no reachable
approval), and the edge of the notification shade over a locked phone. The phone under test has no screen lock by the owner's
choice, so the locked-phone behaviour is N/A there, not PASS.

### KN-46 — The island pill is gone

Removed the pill and its code; four sentences that named it were reworded. Kept: Koda's bubble, the SYSTEM_ALERT_WINDOW
permission, the switch in Ajustes. Verified on the phone (9 Dec 2026): update in place over the island build, no pill, bubble
whole. UNVERIFIED: the notification's «Permitir» opening that request's card (blocked by KN-45's unreachable approval route).

Known finding, not fixed: the bubble prints a pending's age as raw epoch seconds («1796749860 s») — proposed KN-50 for 0.2.4.

### KN-28 — One bubble, one list

One round bubble on the edge with the amber total badge, one list of pendings, one card per pending, «1 de 3» position.
Verified on the phone (10 Dec 2026): drag over another app (moves where dropped, comes back to the edge), a long question card
(statement wraps, options below, header «1 de 1» with arrows). UNVERIFIED: «1 de 3» with three real pendings (the engine
serialises prompts; only one existed at a time).

### KN-22 — Four tabs

Inicio · Agents · Chat · Ajustes, badge only on Inicio; Back returns to the tab you came from. Agents says what is missing when
the computer sends no details («Todavía no hay agentes»). Verified on the phone: Back Chat→Agents→Inicio and
Licencias→Ajustes→Inicio. UNVERIFIED: the back GESTURE and the physical back button as separate inputs.

### KN-20 — Chat shell

One chat screen with a left drawer («Conversaciones»: «Nuevo chat», search, four date groups; long-press a row for
«Renombrar»/«Borrar»), icon message actions, and Ajustes › «Tamaño del texto del chat» (Pequeño · Normal · Grande). CHANGED: the
default chat text is smaller than in 0.2.2 (body 15→14 sp). The conversations sheet is replaced by the drawer.

Limits: the drawer closes on rotation and drops the search; the «+» attach button is not drawn.
UNVERIFIED on a device: the header pill fit, drawer width/insets/keyboard, scrim vs tab bar, long-press and rename field,
TalkBack wording.

### KN-47 — The Chat says the real cause

With the link up but the chat off or no model allowed, the Chat says so instead of «Tu motor no responde» (now only with the
link down). UNVERIFIED on the phone: the failing state was never reached (banner pixels, wrapping of the long title).

### KN-24 — History detail

Tapping a history row opens a detail: agent, hour, outcome and the request text; missing fields say «Desconocido». The detail
hides from screenshots (FLAG_SECURE). Verified on the phone (10 Dec 2026): open, back keeps the list's place, survives rotation.
UNVERIFIED: a LONG request in the detail (no stored row has one); that rows written by the previous version are read after the
update.

WARNING: the stored history row gained a field; an OLDER build reading it drops and then deletes the whole history (accepted,
versionCode 2→3). Observation: answers to questions are not logged in Actividad.

### KN-25 — Licences screen

Structured screen: MIT notice with holder, «Código abierto», a «Bibliotecas · licencia» table (SPDX id + version), tap a row for
the full text, legal notices below. Verified on the phone (10 Dec 2026): notice, 7-row table (long names wrap; one breaks
mid-word «materi/al3», nothing is clipped), notices. UNVERIFIED: tapping into a full text (sheet height/scroll).

### KN-26 / KN-34 — Six widgets retired

Retired: Solo (2×2), StatusPill (4×1), List, Alert, Today, Mood. Remaining: «Sesiones y actividad», «Estado grande»,
«Uso del plan». Ajustes › Widgets says where each went (verified on the phone). Placed instances of the retired widgets
disappear, irreversibly. UNVERIFIED: what an already-placed instance does when its receiver goes away (none was placed on the
test phone). KN-34 is the cleanup behind it: no visible change.

### KN-21 — Agent brand marks

Agent rows, session header, approval sheet and the widget carry the agent's own mark (Claude, Codex, Gemini), bundled, no
network. CHANGED: the mark replaces Koda as the agent avatar there; 23 of the 26 catalogue pills draw no avatar at all.

Accepted visually: the project owner looked at the logos on the phone on 9 Dec 2026 and said «los logos los veo bien». That is
visual acceptance, and nothing more.

PENDING, NOT done: the written review of the brand guidelines of Anthropic, OpenAI and Google (KN-21 S3) — allowed use, minimum
size, colour and stroke kept unaltered, no endorsement suggested. It must be done BEFORE publishing to third parties; the
shipped licences text records it the same way (`app/src/main/assets/licenses/NOTICES.txt`, section 5).

UNVERIFIED on a device: the thin stroke inside a real widget cell; the marks on a device with Claude/Codex/Gemini rows (the test
engine only has «Pi»).

### KN-19 — Neutral Spanish

The whole app speaks neutral Spanish (no voseo), one language per screen, chosen by the phone's language; the chat's API-key
notice is gone. Fixed late: the quiet-hours steppers' accessibility labels were hard-coded English; now
«Desde, 30 minutos antes/después» (checked in the phone's UI tree on 10 Dec 2026, not heard with a real TalkBack run).
Engine/agent texts (e.g. a Pi reply) are the engine's and are not translated. UNVERIFIED: the full copy read-through of every
screen (only the main ones were read).

### KN-37 + KN-38 — Finanzas

Ajustes › Finanzas: paste the Cloudflare Access client id + secret and a device token (sealed in the Android Keystore, never
shown again); fixed address finanzas.abitog.com (no address field); «Desconectar» / «Borrar la clave guardada». Then five
READ-ONLY pages: Movimientos, Meses, Categorías, Plan, Panel (euros, sign said with a word, «desconocido» for null, «sin
movimientos este mes»). All figure pages hide from screenshots/recents; nothing is written to the phone.

Verified: the five pages draw with real data on the phone; the project owner looked at them on 9 Dec 2026 and accepted KN-38
(«para mi si cuadran»). UNVERIFIED: the case of a saving line with a null detail (fix a6c0ca7) on its own; timeouts and odd
server answers against the real host; the Keystore failure/reset paths; a restored phone with a lost key (the long lists are in
`odd/tasks/kn-37-finanzas-conexion.md` and `odd/tasks/kn-38-finanzas-lectura.md`).

### KN-36 — Review advisories closed

No visible change: the pending native-review advisories were closed one by one. DECIDED: the same-millisecond history ordinal is
left as it is, closed as option (c) «left explained» — a technical decision taken on 10 Dec 2026, not an open question for the
release. UNVERIFIED: the agent seal's pixels on a device (KN-21 T6).

### KN-48 — Design only

Twelve artboards in `design/kenai-consola/` (Koda's Consola style, direction B). Nothing of it is in the app; implementation is
0.2.4.

## Permissions

Removed: USE_BIOMETRIC. Kept: SYSTEM_ALERT_WINDOW (Koda's bubble). No new permission. `allowBackup` stays false.

## What 0.2.2 users will notice

- No fingerprint prompt; no pill; a fourth tab; a smaller default chat text; six widgets gone; the chat's drawer; history rows
  are tappable; the agent's mark instead of Koda's cat on agent rows; the history stored by an older build is lost if an OLDER
  build reads the new one.

## Checks behind this document

- Unit suite on release/0.2 b8e0dbc: 1851 tests, 0 failures, 3 skipped — the three desktop-comparison tests below, skipped
  there only because the desktop sources were not configured.
- Desktop comparison against Koda's sources (read-only checkout, main da13e2d), 10 Dec 2026: `ProtocolServicesTest`,
  `PillsTest` and `PlanTextTest` pass — 15 tests, 0 skipped, 0 failures — after b97dad2
  («test(pills): document agent_pi as a Kenai-only pill in the desktop comparison»). Those three tests
  (`ProtocolServicesTest.theKnownIdsAreThoseOfTheCatalog`, `PillsTest.catalogMatchesDesktopExceptKenaiOnlyPills`,
  `PlanTextTest.theLevelsAreTheOnesInThePCsSource`) skip when `ABITO_DESKTOP_ROOT` is not set, which is why they were skipped
  in the suite run above.
- The installed build on the test phone is a DEBUG build (see «Build and signing»).

## Open before publishing to others

- KN-21 S3: the written review of the brand guidelines of Anthropic, OpenAI and Google. PENDING, NOT done; it must be done
  before publishing to third parties.
- A release-signed build: deferred until Kenai is published to other people. No keystore exists yet; when it is created, the
  same key must sign every future update, and moving a debug-signed install to it needs an uninstall (app data is lost).
- The UNVERIFIED items listed per story above.
- History store: a row written by 0.2.3 carries a new field; an OLDER build reading it drops and then deletes the whole
  history. Accepted, because versionCode goes 2→3.
