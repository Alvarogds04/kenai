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
    @Test fun theGalleryOpensTheFamilyOnlyBehindTheGateAndTheSheetRaisesTheFlag() {
        val src = java.io.File("src/main/kotlin/com/kenai/android/MainActivity.kt").readText()
        assertTrue("the gate decides, with the capability never negotiated in layer 1", src.contains("AbitobotsGate.visible(emptySet(), debugFixturePreview = fixturePreviewBuild)"))
        assertTrue("the preview flag is the system's own", src.contains("applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0"))
        assertTrue("the open sheet reaches FLAG_SECURE", src.contains("abitobotsApproval = "))
        assertFalse("main does not introduce BuildConfig", src.contains("BuildConfig."))
    }
}
