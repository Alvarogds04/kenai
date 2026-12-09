package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-45 (S1, S3): the unlocked phone is the whole gate, and the lock screen is the floor. A JVM test cannot render Compose or
 * ask Android about the keyguard, so these read the sources and the catalogue: nothing in the app draws over the keyguard, the
 * one Allow is decided only after the keyguard was read in the same function, sending an answer obeys the same rule, Deny obeys
 * none, and no biometric prompt or permission is left to ask again.
 */
class LockScreenApprovalTest {
    private val root = File("src/main")
    private fun src(name: String) = File(root, "kotlin/com/kenai/android/$name").readText()
    private val main get() = src("MainActivity.kt")

    /** `approve()`, from its declaration to the companion object that closes the activity. */
    private val approve get() = main.substringAfter("private fun approve(").substringBefore("private companion object")

    /** `sendAnswer()`, from its declaration to the KDoc of `approve`. */
    private val send get() = main.substringAfter("private fun sendAnswer").substringBefore("/** Allow:")

    private fun everySource(): String = root.walkTopDown().filter { it.isFile }.joinToString("\n") { it.readText() }

    @Test fun nothingInTheAppIsApprovedFromTheLockScreen() {
        // S3 has an implementation and it is an absence: no window of this app draws over the keyguard, so every surface that can
        // approve — Home's hero, the sheet, the question screen, the island — is behind it. Drawing over the keyguard is the way to
        // break it, and it fails here as well as on the phone.
        val all = everySource()
        for (word in listOf("showWhenLocked", "setShowWhenLocked", "FLAG_SHOW_WHEN_LOCKED", "setFullScreenIntent", "fullScreenIntent")) {
            assertFalse("«$word» would put an approval over the lock screen (S3)", all.contains(word))
        }
    }

    @Test fun theOnlyAllowIsDecidedAfterTheKeyguardIsReadInTheSameFunction() {
        assertEquals("one place sends an allow", 1, Regex("""decide\(r\.fingerprint, allow = true\)""").findAll(main).count())
        assertTrue(
            "the rule reads the keyguard once, at the moment of the tap",
            approve.contains("AllowGate.mayDecide(allow = true, keyguardLocked = keyguardLocked())"),
        )
        assertTrue(
            "and runs before the decision, in the same function",
            approve.indexOf("AllowGate.mayDecide(") in 0 until approve.indexOf("model.decide(r.fingerprint, allow = true)"),
        )
        assertTrue("a locked phone keeps the request open and says why", approve.contains("R.string.allow_needs_unlock"))
        assertTrue("the keyguard is asked through the platform", main.contains("KeyguardManager") && main.contains(".isKeyguardLocked"))
        assertTrue("with no prompt between the tap and the decision (S1)", !approve.contains("BiometricGate"))
        assertTrue("and no fingerprint icon on the way", !src("ui/RequestHero.kt").contains("FINGERPRINT"))
    }

    @Test fun theAllowDoorOfANotificationLandsOnTheCardAndNeverDecides() {
        // R1-001: «Permitir» in the shade, the island or the widget carries allow = true through LaunchActivity into handle(). It must not
        // decide: it lands on that request's own card, which draws the exact command, and the user taps Allow there.
        val handle = main.substringAfter("private fun handle(").substringBefore("private fun openQuestion(")
        assertFalse("no intent decides by itself", handle.contains("approve("))
        assertTrue("it lands on that request's own card, where the command is drawn", handle.contains("openRequestCard(fp)"))
        assertTrue("and a request that is not here decides nothing", handle.contains("R.string.msg_not_pending"))
        // The only way into a decision is a card's own Allow tap: the sheet's and Home's hero.
        assertEquals("both wirings are a card's Allow", 2, Regex("::approve").findAll(main).count())
        val deferred = main.substringAfter("val fp = model.wantAllow ?: return@LaunchedEffect").substringBefore("// Inicio,")
        assertTrue("a door used while the app was closed opens the card", deferred.contains("onReview(it.fingerprint)"))
        assertFalse("and never a decision", deferred.contains("onApprove("))
    }

    @Test fun aSecondAllowForADecisionInFlightIsIgnoredBeforeTheLinkIsAsked() {
        // KN-45 L4 (verifier D1): the card stays up until the computer confirms, and a second Allow would claim a request the link no
        // longer offers — «nothing was sent» for an Allow that WAS sent. The guard is in the model and returns before anything happens.
        val model = src("app/AppModel.kt")
        val decide = model.substringAfter("fun decide(fingerprint").substringBefore("private fun dropApprovals")
        assertTrue("the model asks whether it is in flight, and does nothing", decide.contains("if (allow && outcomes.isInFlight(fingerprint)) return false"))
        assertTrue("before claiming it", decide.indexOf("isInFlight(") < decide.indexOf("link?.decide("))
    }

    @Test fun theKeyguardReadFailsClosed() {
        // The one platform read behind S3: a phone that cannot answer for the keyguard counts as locked. A `?: false` fallback would
        // allow a blind approval whenever the service is missing, so the fallback itself is pinned.
        assertTrue("a missing KeyguardManager counts as locked", main.contains("?.isKeyguardLocked ?: true"))
        assertTrue("read where the rule runs", approve.contains("keyguardLocked = keyguardLocked()"))
    }

    @Test fun sendingAnAnswerObeysTheSameRuleAndDenyObeysNone() {
        assertTrue(
            "a locked phone answers nothing",
            send.indexOf("AllowGate.mayDecide(allow = true, keyguardLocked = keyguardLocked())") in 0 until send.indexOf("model.answerQuestion"),
        )
        assertTrue("and says why", send.contains("R.string.allow_needs_unlock"))
        // Deny: the shade's receiver decides without asking anything, exactly as it always did.
        val receiver = src("app/Notifications.kt").substringAfter("class ActionReceiver")
        assertFalse("Deny never consults the allow rule", receiver.contains("AllowGate") || receiver.contains("Keyguard"))
    }

    @Test fun noBiometricPromptOrPermissionIsLeft() {
        assertFalse("the gate is gone", File(root, "kotlin/com/kenai/android/app/BiometricGate.kt").exists())
        val all = everySource()
        for (word in listOf("BiometricGate.", "BiometricPrompt", "USE_BIOMETRIC", "setAllowedAuthenticators")) {
            assertFalse("«$word» is the protection KN-45 removed", all.contains(word))
        }
        assertFalse("nothing calls it any more", main.contains("BiometricGate"))
        assertFalse("the app asks for no biometric permission", File(root, "AndroidManifest.xml").readText().contains("USE_BIOMETRIC"))
    }

    @Test fun theWordsThatAskForTheFingerprintAreGone() {
        // «la huella del certificado» of the diagnostics is not the fingerprint this story removes, so only the words around an
        // approval are checked, key by key. The text is read as it ships in the catalogue both resources are generated from.
        fun value(json: String, key: String): String? =
            Regex("\"$key\":\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1)
        for (path in listOf("../i18n/app-strings.json", "../i18n/app-strings.es.json")) {
            val json = File(path).readText()
            for (key in listOf("approval_hint", "request_hint")) {
                val text = value(json, key).orEmpty().lowercase()
                assertTrue("$path has no $key", text.isNotBlank())
                assertFalse("$key still asks for a fingerprint", text.contains("huella") || text.contains("fingerprint"))
                assertTrue("$key says what the rule is", text.contains("desbloqueado") || text.contains("unlocked"))
            }
            assertFalse("the «set a screen lock» note went with the prompt", json.contains("\"msg_need_lock\""))
            assertEquals(
                "one sentence, and it is the unlock",
                if (path.endsWith("es.json")) "Desbloquea el teléfono para permitir." else "Unlock the phone to allow.",
                value(json, "allow_needs_unlock"),
            )
        }
    }
}
