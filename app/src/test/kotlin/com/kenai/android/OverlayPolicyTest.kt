package com.kenai.android

import com.kenai.android.core.OverlayChoice
import com.kenai.android.core.OverlayPolicy
import com.kenai.android.core.WishStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayPolicyTest {
    @Test fun theReasonItStaysAwayIsNamed() {
        assertEquals("switch is off", OverlayPolicy.blocker(false, true, false))
        assertTrue(OverlayPolicy.blocker(true, false, false)!!.contains("not allowed"))
        assertEquals("the app is on screen", OverlayPolicy.blocker(true, true, true))
        assertEquals(null, OverlayPolicy.blocker(true, true, false))
    }

    private class Memory : WishStore {
        var saved = false
        var writes = 0
        override fun read() = saved
        override fun write(on: Boolean) { saved = on; writes++ }
    }

    @Test fun theWishIsSavedAtTheTapEvenIfThePermissionIsNotThereYet() {
        val disk = Memory()
        OverlayChoice(disk).choose(true) // tap; Android now opens its settings screen
        assertTrue(disk.saved)
        // Android killed and restarted the app while the user was in Settings: a new object, same disk.
        val afterRestart = OverlayChoice(disk)
        assertTrue(afterRestart.wished)
        assertFalse(afterRestart.active(permitted = false)) // still waiting for the system permission
        assertTrue(afterRestart.active(permitted = true)) // granted: works without another tap
    }

    @Test fun grantingThePermissionLaterFromAndroidSettingsIsEnough() {
        val choice = OverlayChoice(Memory().apply { saved = true })
        var permitted = false
        assertFalse(choice.active(permitted))
        permitted = true // the user allowed it in Android's own settings
        assertTrue(choice.active(permitted))
    }

    @Test fun switchingOffIsRememberedAndNeverShowsAgain() {
        val disk = Memory().apply { saved = true }
        val choice = OverlayChoice(disk)
        choice.choose(false)
        assertFalse(OverlayChoice(disk).active(permitted = true))
    }

    @Test fun theQuietSlotStaysAndOnlyAskingForItReachesIt() {
        // KN-46 T4: the pill whose card used to quiet the notice is gone, so nothing on screen asks for QUIET any more — the
        // bubble carries a count, never the request's text. The slot stays anyway (O1, and deleting it would change a channel
        // the user can see in Android's own settings); what this pins is that passing pillShown = true is the only way to reach
        // it, and that AppModel never does (NotificationOnlyTest pins that constant).
        assertEquals(OverlayPolicy.ApprovalAlert.QUIET, OverlayPolicy.approvalAlert(pillShown = true))
        assertEquals(OverlayPolicy.ApprovalAlert.HEADS_UP, OverlayPolicy.approvalAlert(pillShown = false))
    }

    @Test fun theBlockerNamesEveryReasonTheBubbleStaysAway() {
        // The bubble's gate on its own: a reason for each way it may not show, and nothing at all when it may.
        for ((enabled, permitted, foreground) in listOf(
            Triple(false, true, false), Triple(true, false, false), Triple(true, true, true),
        )) {
            assertNotNull("$enabled/$permitted/$foreground says why", OverlayPolicy.blocker(enabled, permitted, foreground))
        }
        assertEquals("and nothing when it may show", null, OverlayPolicy.blocker(true, true, false))
    }

    @Test fun theNoticeIsLoudAndThatIsNotTheBlockersDecision() {
        // The alert does not read the blocker: AppModel always passes the constant false (KN-46 O1, option a; pinned in
        // NotificationOnlyTest), so a bubble that stays away cannot silence the notice — and it is not the blocker that makes it
        // loud either. The two checks are independent, and this says only what is asserted.
        assertEquals(OverlayPolicy.ApprovalAlert.HEADS_UP, OverlayPolicy.approvalAlert(pillShown = false))
        val policy = File("src/main/kotlin/com/kenai/android/core/OverlayPolicy.kt").readText()
        val alert = policy.substringAfter("fun approvalAlert(").substringBefore("\n")
        assertFalse("the alert reads one flag and never the blocker: $alert", alert.contains("blocker"))
        assertFalse("nor whether the app is on screen: $alert", alert.contains("foreground"))
    }

    @Test fun aTapInTheFirstMomentsIsIgnored() {
        // Regression: a tap meant for the app underneath, while the pill slides in, hit Allow / open.
        assertFalse(OverlayPolicy.tapAccepted(shownAtMs = 1_000.0, nowMs = 1_050.0))
        assertFalse(OverlayPolicy.tapAccepted(shownAtMs = 1_000.0, nowMs = 1_599.0))
        assertTrue(OverlayPolicy.tapAccepted(shownAtMs = 1_000.0, nowMs = 1_600.0))
        assertTrue(OverlayPolicy.tapAccepted(shownAtMs = 1_000.0, nowMs = 9_000.0))
    }
}
