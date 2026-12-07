package com.kenai.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T4b (S3, S6): the wiring that only `MainActivity.kt` can carry, read as a source as `ScreenLayoutTest` reads the screens —
 * the family's rows exist behind the gate only, the gate's second input is the system's own debuggable flag (main uses no
 * `BuildConfig`), and the open sheet is an input of the one security decision. Split out of `AbitobotsScreensTest` so the fixture
 * screens, the sheet and their data can be committed and verified WITHOUT the activity's wiring.
 */
class AbitobotsWiringTest {
    private val src by lazy { java.io.File("src/main/kotlin/com/kenai/android/MainActivity.kt").readText() }

    @Test fun theGalleryOpensTheFamilyOnlyBehindTheGateAndTheSheetRaisesTheFlag() {
        assertTrue("the gate decides, with the capability never negotiated in layer 1", src.contains("AbitobotsGate.visible(emptySet(), debugFixturePreview = fixturePreviewBuild)"))
        assertTrue("the preview flag is the system's own", src.contains("applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0"))
        assertTrue("the open sheet reaches FLAG_SECURE through the pure rule", src.contains("abitobotsApproval = abitobotsApprovalOpen(abitobotsSheetRow"))
        assertFalse("main does not introduce BuildConfig", src.contains("BuildConfig."))
    }

    /**
     * R1-001/R3-001 (S3), the real one: the flag and the sheet must be ONE state. The activity owns the row, hands that same value
     * down, and no effect bridges the two — a `LaunchedEffect` bridge leaves the first visible frame of the card unsecured.
     */
    @Test fun theSheetAndTheSecureFlagReadTheSameStateWithNoEffectInBetween() {
        assertTrue("the sheet draws the activity's own row", src.contains("sheetRow = abitobotsSheetRow"))
        assertTrue("a tap hands the row up instead of opening the sheet locally", src.contains("onOpenSheet = "))
        assertFalse("no effect may bridge the sheet's state into the security rule", src.contains("LaunchedEffect(sheetRow)"))
        assertFalse("and no boolean copy of its open state survives", src.contains("onAbitobotsSheet"))
        assertTrue("leaving the Gallery still clears it", src.contains("if (screen != Screen.GALLERY) abitobotsSheetRow = null"))
    }
}
