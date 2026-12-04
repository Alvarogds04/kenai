# KN-37 · Connect Kenai to finanzas with one token per device
Release: 0.2.3. Story: `~/Apps/koda/vault/📋 Backlog/Historias/KN-37.md` (approved by the human through Koda-Coord, 3 Dec). Risk: item 2 (a credential that reads the owner's finances, stored on the phone and sent over the network). KN-38, KN-39 and KN-40 build on this client afterwards.

## Specs
- S1: «Dado que pego el token que creé en la web de finanzas, entonces se guarda cifrado con el Keystore de Android, no se vuelve a mostrar y no sale en ningún log, copia de seguridad ni mensaje de error.»
- S2: «Dado que se conecta, entonces la app pide `GET /api/v1/version` y solo sigue si `contract` es `"1"`; si es otra, lo dice sin intentar nada más.»
- S3: «Dado un token desconocido, revocado o mal formado (`401` genérico), entonces la app dice una sola frase («finanzas no te reconoce») sin distinguir la causa y ofrece pegar otro.»
- S4: «Dado que no hay red o finanzas no responde, entonces el estado es «sin conexión», el token no se pierde y nada se reintenta en bucle.»
- S5: «Dado cualquier llamada, entonces el token viaja solo en `Authorization: Bearer`, nunca en la URL, y un `401` que no es JSON (texto plano del borde) no rompe la app.»

## Contract facts (finanzas `feat/finanzas-core` @ ca2b8c7, AS BUILT; copied from finanzas' own extraction, field names and messages literal, example values illustrative; nothing was run)
- Header: `Authorization: Bearer <token>` and nothing else. No token in the query string, no cookie, no custom header. No CORS (native clients).
- Token the owner pastes: `fnz_` + 43 chars of `[A-Za-z0-9_-]`, 47 total. Validate on the phone with `/^fnz_[A-Za-z0-9_-]{43}$/` and NEVER send a value that fails it. The 8-char display prefix cannot authenticate.
- `GET /api/v1/version` (scope `read`): `{"ok":true,"data":{"contract":"1","app":"0.1.0","schema":17}}`. `contract` is the literal string `"1"`. `app` and `schema` are informative: DO NOT hardcode `"0.2.3"` or a schema number. Any other method: `405 {"ok":false,"error":"POST is not allowed here"}`.
- Success envelope `{"ok":true,"data":…}`. 4xx envelope `{"ok":false,"error":"<string>"}`; the chat/proposals family uses `{"ok":false,"error":{"code","message"}}`. 5xx is always `{"ok":false,"error":"internal error"}`. Branch on `ok` and the HTTP status, never on the message (Spanish prose).
- Uniform 401 (unknown, revoked, expired, malformed or forged token, wrong scheme, a path outside the allowlist): exactly `{"ok":false,"error":"unauthorized"}` + `WWW-Authenticate: Bearer`, content-type JSON. It is a STRING error, not `{code,message}`. A boundary refusal in other modes can be PLAIN TEXT (`Unauthorized`, `Forbidden`, `Service Unavailable`, content-type text/plain): the client must not crash on a non-JSON body.
- 429: `{"ok":false,"error":"rate_limited"}` + `Retry-After: 60` (always the literal 60). Budgets: 120 requests/minute per token; failed Bearers are throttled per socket address, a valid token is never throttled by the failure buckets.
- 503: `{"ok":false,"error":{"code":"tokens_busy"|"database_busy","message":…}}` (retryable, Spanish message) or plain-text `Service Unavailable`. Server-side wait is 2 s. Retry with a bound, never in a tight loop.
- A request with no `Authorization` header keeps the mode's own behaviour (in loopback mode that can be a plain 200): Kenai ALWAYS sends the header.
- Scopes: `read` (all GET), `read+propose` (adds only `POST /api/v1/proposals`). There is no scope that applies, discards or undoes.
- Never in a response: the database path, the token or its hash. The secret is shown once to the owner, in the web.
- Unknown fields in a response must be ignored (additive contract). Timestamps are `YYYY-MM-DD HH:MM:SS` UTC (not ISO). Money is integer cents. Unknown is `null`, never 0.
- Where the base URL comes from: the owner types it. Today finanzas is reached on the current network or tunnel; the Cloudflare Access service token is NOT approved and must not be assumed.

## Tasks
- T1 (S1, S2, S3, S4, S5) WU1, no UI: the finanzas client in `core` (a transport interface so the JVM tests use a fake; the real transport uses what the project already uses for HTTP, NO new dependency), the typed result model (Connected(contract), NotRecognised, RateLimited(retryAfterSeconds), Busy, Offline, WrongContract(contract), BadToken(format), Unreadable), the token format check, the token store behind an interface (the real one on the Android Keystore with AES-GCM and no dependency; a fake for tests), redaction so the token can never reach a log, `toString` or an exception message, backup exclusion of the token file, and tests for every branch — `pending`
- T2 (S1, S3, S4) WU2, the UI: Ajustes entry «Finanzas»: base URL field, paste the token, connect, status line, disconnect (deletes the token), the one sentence for 401, no value of the token ever shown after saving; strings through `i18n/app-strings.json` + `.es.json` and `node scripts/gen-strings.mjs`, neutral Spanish — `pending`

## Log
- L1 (human, 3 Dec, through Koda-Coord): «que terminen todo y que solo queden pruebas que se harán luego». KN-37..KN-41 approved as written (Kenai = read-only + create proposals, no simulation editing, no apply button).
- L2 (coordinator, decisions open to the human's veto): (1) https only for the base URL; a cleartext `http://` LAN address needs a human decision and a network-security config change that is NOT part of this unit; (2) the token store uses the Android Keystore directly (no new dependency); (3) the app never hardcodes finanzas' app version.
