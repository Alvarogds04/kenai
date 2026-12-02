package com.kenai.android

import com.kenai.android.character.StateColors
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetsTest {
    private val raw = File("src/main/res/raw")
    private val res = File("src/main/res")

    @Test fun everySoundTheAppPlaysIsBundled() {
        val code = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        val played = Regex("""\.play\("(\w+)"\)""").findAll(code).map { it.groupValues[1] }.toSet() + StateColors.STATE_SOUND.values
        assertTrue(played.isNotEmpty())
        // Kenai ships no sounds yet (HU-049 T3): the player's table is empty, so every name is silently ignored.
        // Once sounds are added, every name played must be bundled.
        if (raw.exists()) played.forEach { assertTrue("$it.wav", File(raw, "$it.wav").exists()) }
    }

    @Test fun noBundledSoundIsLeftUnused() {
        val code = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" && it.name != "SoundPlayer.kt" }.joinToString("\n") { it.readText() }
        val played = Regex("""\.play\("(\w+)"\)""").findAll(code).map { it.groupValues[1] }.toSet() + StateColors.STATE_SOUND.values
        val bundled = raw.listFiles()?.map { it.nameWithoutExtension }?.toSet() ?: return
        assertEquals(bundled, played)
    }


    @Test fun rawNamesAreValidAndroidResourceNames() {
        raw.listFiles()?.forEach { assertTrue(it.name, Regex("""[a-z][a-z0-9_]*\.wav""").matches(it.name)) }
    }

    @Test fun soundTableCoversEveryBundledSound() {
        val src = File("src/main/kotlin/com/kenai/android/sound/SoundPlayer.kt").readText()
        val mapped = Regex("\"(\\w+)\" to R\\.raw\\.(\\w+)").findAll(src).map { assertEquals(it.groupValues[1], it.groupValues[2]); it.groupValues[1] }.toSet()
        assertEquals(raw.listFiles()?.map { it.nameWithoutExtension }?.toSet() ?: emptySet<String>(), mapped)
    }

    /**
     * KN-21 S2: the three paths travel inside the app, as data in core/BrandMarks.kt. No file of the app's code names the
     * CDN the paths were copied from, so nothing can start downloading an icon at runtime. The notice that names Simple
     * Icons lives in assets/licenses (provenance, not a request) and is checked by KN-21 T4.
     */
    @Test fun noScreenFetchesAMarkFromTheNetwork() {
        val code = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.toList()
        for (word in listOf("jsdelivr", "cdn.", "simple-icons", "unpkg")) {
            assertEquals("«$word» in the app's code", emptyList<String>(), code.filter { it.readText().contains(word) }.map { it.name }.sorted())
        }
        val brand = File("src/main/kotlin/com/kenai/android/core/BrandMarks.kt").readText()
        for (word in listOf("http", "URL", "Socket", "assets.open", "BitmapFactory", "ImageRequest")) {
            assertFalse("BrandMarks.kt reaches the network with «$word»", brand.contains(word))
        }
    }

    /**
     * KN-21 S2, in everything the app ships and not only in its code: no file names a CDN or Simple Icons' site. The one
     * exception is assets/licenses/NOTICES.txt, which names them as provenance for the reader (KN-21 T4), never as a
     * request; it is the file the Licences screen shows, so it is text and not code.
     */
    @Test fun noFileOfTheAppFetchesAMarkExceptTheNoticeThatNamesItsSource() {
        val path = "src/main/assets/licenses/NOTICES.txt"
        val files = File("src/main").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "xml", "txt", "json", "pro", "properties") }
        val named = listOf("jsdelivr", "simpleicons.org", "unpkg")
        val offenders = files.filter { it.path.replace(File.separatorChar, '/') != path }
            .filter { f -> named.any { f.readText().contains(it, ignoreCase = true) } }
        assertEquals("a file of the app names a CDN", emptyList<String>(), offenders.map { it.path.replace(File.separatorChar, '/') }.toList().sorted())
        // The notice does name one, as the place the drawings did NOT come from at runtime, and it is a text the app shows.
        assertTrue(File(path).readText().contains("cdn.jsdelivr.net"))
        assertTrue(com.kenai.android.core.Licences.FILES.contains("NOTICES.txt"))
    }

    /**
     * KN-21 T4 (S3): where the app keeps its notices, the three marks say where they come from — Simple Icons, its repository
     * and the version — under CC0 1.0, that they are their owners' trademarks shown only to identify each agent, and that the
     * review of the brand guidelines has NOT been done. S3 stays open until the human does it; nothing here may claim it is done.
     */
    @Test fun theNoticesCarryTheProvenanceAndRecordTheBrandReviewAsOpen() {
        val notices = File("src/main/assets/licenses/NOTICES.txt").readText()
        for (line in listOf("CC0 1.0", "https://github.com/simple-icons/simple-icons", "16.39.0", "trademark", "Anthropic", "OpenAI", "Google")) {
            assertTrue("NOTICES says «$line»", notices.contains(line))
        }
        assertTrue("the marks travel inside the app", notices.contains("bundle"))
        assertTrue("the review is recorded as open", notices.contains("NOT been done", ignoreCase = true))
        assertTrue("and it is pending before publishing", notices.contains("before publishing"))
        for (word in listOf("reviewed and approved", "review is complete", "guidelines reviewed", "endorsed by", "sponsors Kenai")) {
            assertFalse("NOTICES claims «$word»", notices.contains(word, ignoreCase = true))
        }
        // The Licences screen cuts the file at blank lines: the new blocks stay readable there, each one its own block.
        val blocks = com.kenai.android.core.Licences.paragraphs(notices)
        assertTrue("the notice still parses", blocks.size >= 8)
        assertTrue(blocks.all { it.isNotBlank() })
        for (word in listOf("CC0 1.0", "16.39.0", "NOT been done")) assertTrue("«$word» in its own block", blocks.any { it.contains(word) })
    }

    @Test fun notificationIconIsMonochromeVector() {
        assertTrue(File(res, "drawable/ic_stat_kenai.xml").readText().contains("#FFFFFFFF"))
    }

    @Test fun launcherIconIsPresent() {
        assertTrue(File(res, "mipmap-anydpi-v26/ic_launcher.xml").readText().contains("@drawable/ic_launcher_fg"))
        assertTrue(File(res, "drawable/ic_launcher_fg.xml").exists())
    }
}
