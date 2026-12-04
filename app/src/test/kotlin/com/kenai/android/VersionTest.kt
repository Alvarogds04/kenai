package com.kenai.android

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * This branch is Kenai 0.2.3: the name the phone shows and the code it compares to accept an update.
 * 0.1.0 shipped from release/0.1; 0.2.0 was the first 0.2 build, published with versionCode 2.
 */
class VersionTest {
    private val gradle = File("build.gradle.kts").readText()

    @Test fun kenaiIsVersion0_2_3() {
        assertTrue("versionName is 0.2.3", Regex("""versionName\s*=\s*"0\.2\.3"""").containsMatchIn(gradle))
    }

    @Test fun versionCodeGoesUpWithEveryBuildAndNeverDown() {
        // The phone installs an update only when its versionCode is higher than the installed one, so the code must go up with every
        // build the phone has to accept, and it must never go down: 0.2.0 published 2, so 0.2.3 publishes 3. The downgrade hole of
        // KN-24 is this one.
        val code = Regex("""versionCode\s*=\s*(\d+)""").find(gradle)?.groupValues?.get(1)?.toIntOrNull()
        assertTrue("build.gradle.kts declares a versionCode", code != null)
        assertTrue(
            "versionCode is 3: it goes up with every build the phone has to accept and never goes down (found $code)",
            code == 3,
        )
    }
}
