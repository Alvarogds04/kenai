# KN-45 · Kenai stops asking for the fingerprint (and the PIN) to approve
Release: 0.2.3. Story: `~/Apps/koda/vault/📋 Backlog/Historias/KN-45.md` (approved by the human on 8 Dec). The unlocked phone is the whole gate: Allow, and sending an answer, take one tap on a card that shows the exact command. Deny never needed anything. **Risk: item 2** (a protection is removed), which is why the unit gets its native review and an independent verifier.

## Specs (the story's own words, quoted VERBATIM; this document adds no requirement of its own)
- Context (the request, not a spec): «que tampoco me este pidiendo la huella en kenai para cada desicion». The choice recorded with it: «Nunca» (con el teléfono desbloqueado alcanza).
- S1: «Dada una aprobación (permiso de Pi, pregunta, tarjeta de un Abitobot), entonces Aprobar y Rechazar funcionan sin pedir huella ni PIN.»
- S2: «Lo que hoy solo se aprueba en la computadora («Apruébalo en la computadora», ejecutar sin confinar) sigue igual.»
- S3: «Con el teléfono bloqueado no se puede aprobar nada desde la pantalla de bloqueo (hay que desbloquearlo).»
- S4: «Probado en el teléfono real.»

## Tasks
- **T1** (S1–S4) — route: bounded writer `gentle-ai-worker`, test-first RED/GREEN; `Commit:` —; **Risk: item 2**. One unit: the pure rule (`core/AllowGate.kt`), `MainActivity.approve()` and `sendAnswer()` reading the keyguard instead of `BiometricGate`, `BiometricGate.kt` deleted with its `USE_BIOMETRIC` permission, the two hints reworded (no fingerprint), the hero's Allow icon no longer a fingerprint, and the tests that pinned the prompt now pin the unlocked-phone rule plus a guard that nothing can be approved from the lock screen. Budget ~400 authored lines with tests.

## What the code does today (verified by exploration before any write)
- The only biometric gate is `app/BiometricGate.kt`: `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`, no `CryptoObject`, no Keystore key — a pure UI gate, called from `MainActivity.approve()` (Allow) and from `sendAnswer()` (sending an answer). Deny is never gated: `ActionReceiver` sends `model.decide(fp, allow = false)` from the shade with no prompt.
- The desktop checks no signature or presence for a decision (`docs/ANDROID_LINK.md` ~l.342-357: the decision is a plain frame), so removing the prompt changes no key and no engine rule.
- **The real risk, and why S3 is not free:** nothing in the app uses `setShowWhenLocked`, `FLAG_SHOW_WHEN_LOCKED` or `setFullScreenIntent` (grep over `app/src/main/`, manifest included), so the activity does not draw over the keyguard. But a tap on the notification's «Permitir» goes `Notifications.kt` ~l.169-171 → `LaunchActivity` → `MainActivity.handle()` → `approve(request)`, and that runs **behind** the keyguard today; what stops it is the prompt, not the keyguard. Removing the prompt without reading the keyguard would let a shade tap allow from the lock screen.
- `execute` and any cut command never reach Allow from the phone (`ApprovalSheetPlan.canAllowHere`), the Abitobot card (KN-43) only previews and sends nothing, and `Notifications.kt` never sends an allow.

## Decision
- One pure rule, `core/AllowGate.mayDecide(allow, keyguardLocked)`: Allow needs the phone unlocked, Deny never does. Read once, at the moment of the tap, through `KeyguardManager.isKeyguardLocked`; when the keyguard is unknown the phone is treated as locked (refuse, stay open, say «Desbloquea el teléfono para permitir.»).
- The same rule gates sending an answer to a question: a locked phone answers nothing.
- No prompt replaces the prompt; what replaced it is what the user READS. The exact command is always on the approval card (the «Ver el comando exacto» toggle is gone) and the «Permitir» door of the shade, the island or the widget decides nothing: it lands on that request's own card and the user taps Allow there (native review R1-001 on `7cf96c2`). S2 is untouched — the desktop-only card, the wire format, `AppModel.decide` and the notification action wiring stay exactly as they are. **No path decides an Allow without the exact command drawn**: `approve()` is reached only from a card's own Allow tap (the sheet and Home's hero) and `model.decide(fp, allow = true)` only from `approve()` behind `AllowGate`; `wantAllow` (a door used while the app was closed) is kept and now defers the CARD, never a decision.
- When the Abitobot card (KN-43) sends a real `hoyApprove`, it adds **no** second gate: the unlocked phone is the rule for every approval in the app, and S3 is the only floor.
- The two hints say what happens now («Para permitir, el teléfono tiene que estar desbloqueado.») and `msg_need_lock` («Configura un bloqueo de pantalla…») is gone with the prompt it belonged to.
- Leftovers named on purpose: `confirm_title`, `confirm_answer`, `confirm_command` and `confirm_action` are no longer drawn by any code, but `confirm_title` and `confirm_answer` are still referenced by tests, so the parent's rule (remove a key only when no code or test references it) keeps them. `IconKind.FINGERPRINT` keeps its artwork in `core/IconSpec.kt`, which is outside this unit's edit surface: no screen draws it any more.

## Unverified
- **UNVERIFIED on a phone (S4):** nothing here was run on a device. What is proven in the JVM is the rule (`AllowGateTest`), the wiring (`LockScreenApprovalTest` reads the sources) and the whole suite; the feel of the tap, the shade → unlock → allow path and the lock-screen refusal need the real phone.
- **UNVERIFIED, the keyguard's own edge:** `isKeyguardLocked` is a public API, but how it reads while a notification shade is open over a locked phone, with the app in the background, on Android 14/15 is not something a JVM test can observe. The code fails closed (unknown → locked).
- Not touched, by scope: `Notifications.kt`, `LinkClient`, the wire format, `AppModel.decide`, the Abitobot card.

## Log
- L1 (the request, 8 Dec 2026; the story's own words): «que tampoco me este pidiendo la huella en kenai para cada desicion». The choice made with it: «Nunca» (con el teléfono desbloqueado alcanza).
- L2 (8 Dec 2026, the human's decision as El Controlador relayed it): «Kenai NO pide huella ni PIN para aprobar/rechazar nunca (teléfono desbloqueado alcanza); lo de «Apruébalo en la computadora» sigue igual; nada aprobable desde la pantalla de bloqueo; probar en teléfono».
- L3 (8 Dec 2026, native review R1-001 on `7cf96c2`, BLOCKER, corrected in this unit): dropping the fingerprint had also dropped command review — the sheet kept the command behind «Ver el comando exacto», and the shade's, the island's and the widget's «Permitir» reached `approve()` with no card and no command ever drawn. Corrected: the exact command is always on the card (no toggle) and every «Permitir» door opens that request's own card instead of deciding. The one extra tap is the price of dropping the fingerprint without approving blind.
