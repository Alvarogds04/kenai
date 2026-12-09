package com.kenai.android

import com.kenai.android.core.AllowGate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-45 (S1, S3): the unlocked phone is the whole gate. Allow — a Pi permission, a question, an Abitobot's card — needs the
 * phone unlocked and nothing else; Deny never waits for anything. This is the pure rule the activity reads at the moment of
 * the tap, so the four cases below are the whole specification of «sin huella ni PIN» (S1) with «con el teléfono bloqueado no
 * se puede aprobar nada» (S3).
 */
class AllowGateTest {
    @Test fun allowNeedsThePhoneUnlockedAndNothingElse() {
        assertFalse("a locked phone allows nothing (S3)", AllowGate.mayDecide(allow = true, keyguardLocked = true))
        assertTrue("an unlocked phone is the tap itself, with no prompt (S1)", AllowGate.mayDecide(allow = true, keyguardLocked = false))
    }

    @Test fun denyNeverWaitsForTheLock() {
        assertTrue("refusing is always possible", AllowGate.mayDecide(allow = false, keyguardLocked = true))
        assertTrue(AllowGate.mayDecide(allow = false, keyguardLocked = false))
    }
}
