package com.kenai.android

import com.kenai.android.core.Licences
import com.kenai.android.core.Nav
import com.kenai.android.core.Screen
import com.kenai.android.core.Tab
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings > About > Licences: the texts that ship are the real ones, every library in the build is covered, and the screen is reachable. */
class LicencesTest {
    private fun asset(name: String) = File("src/main/assets/licenses/$name").readText()
    private fun src(name: String) = File("src/main/kotlin/com/kenai/android/$name").readText()

    @Test fun theMitTextIsTheRepositorysLicenceFileWord_for_word() {
        assertEquals(File("../LICENSE").readText(), asset("MIT.txt"))
        assertTrue(asset("MIT.txt").contains("Copyright (c) 2026 Rhytam Biswas"))
        assertTrue(asset("MIT.txt").contains("Permission is hereby granted, free of charge"))
        assertTrue(asset("MIT.txt").contains("THE SOFTWARE IS PROVIDED \"AS IS\""))
    }

    @Test fun theApacheTextIsTheWholeLicence() {
        val a = asset("Apache-2.0.txt")
        for (part in listOf(
            "Apache License", "Version 2.0, January 2004", "TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION", "1. Definitions.",
            "Grant of Copyright License", "Grant of Patent License", "Redistribution.", "Disclaimer of Warranty", "Limitation of Liability",
            "END OF TERMS AND CONDITIONS", "APPENDIX: How to apply the Apache License to your work.",
        )) assertTrue("missing: $part", a.contains(part))
    }

    @Test fun theNoticesNameWhoOwnsWhatAndTheArtworkIsNotMit() {
        val n = asset("NOTICES.txt")
        assertTrue(n.contains("comes from Coucou for Android (https://github.com/Louis-CFM/coucou)"))
        assertTrue(n.contains("Kenai does not use them"))
        assertTrue(n.contains("released under the MIT License"))
        assertTrue(n.contains("NOT covered by the MIT License"))
        assertTrue(n.contains("LICENSE-ASSETS.md"))
        assertTrue(n.contains("ZXing Core 3.5.3") && n.contains("Apache License, Version 2.0"))
        assertTrue(n.contains("Android Open Source Project") && n.contains("JetBrains"))
    }

    @Test fun theZxingVersionInTheNoticeIsTheOneInTheBuild() {
        val v = Regex("""com\.google\.zxing:core:([0-9.]+)""").find(File("build.gradle.kts").readText())!!.groupValues[1]
        assertTrue("NOTICES.txt names ZXing Core $v", asset("NOTICES.txt").contains("ZXing Core $v"))
    }

    @Test fun everyLibraryInTheBuildIsCoveredByANotice() {
        val groups = Regex("""implementation\("([^":]+):""").findAll(File("build.gradle.kts").readText()).map { it.groupValues[1] }.toSet()
        val covered = setOf("androidx.activity", "androidx.lifecycle", "androidx.compose.material3", "androidx.compose.ui", "androidx.camera", "com.google.zxing")
        assertEquals("a new dependency needs a line in NOTICES.txt and in this list", covered, groups)
    }

    /**
     * S1, S5, T3: the table is data in core/Licences.kt and NOTICES.txt is what ships, so both name the same libraries, versions
     * and identifiers. NOTICES.txt wins: when it grows a row, the table has to grow it too, or this fails instead of drifting.
     */
    @Test fun theTableAndTheNoticeNameTheSameLibraries() {
        assertEquals("NOTICES.txt wins: fix the table, never the file", emptyList<String>(), Licences.differences(asset("NOTICES.txt")))
        assertEquals(Licences.listed(asset("NOTICES.txt")), Licences.table(asset("NOTICES.txt")))
        assertTrue("the table has rows", Licences.LIBRARIES.size >= 7)
    }

    /** S2: every row carries an SPDX identifier (or says unknown) and the full text it points at really ships in the app. */
    @Test fun everyRowHasAnSpdxIdentifierAndTheTextItPointsAtShips() {
        for (row in Licences.LIBRARIES) {
            assertTrue(row.coordinate, row.coordinate.contains(':'))
            assertTrue(row.coordinate, Regex("""\d+\.\d+""").containsMatchIn(row.version))
            assertTrue(row.coordinate, row.spdx == Licences.UNKNOWN || Regex("""^[A-Za-z0-9.+-]+$""").matches(row.spdx))
            val text = row.text
            if (row.spdx == Licences.UNKNOWN) assertNull("${row.coordinate}: unknown has nothing to open", text)
            else assertTrue("${row.coordinate} has no full text to open", text != null && Licences.FILES.contains(text))
        }
    }

    /** S2: the versions are the ones this checkout builds, read from Gradle's files, not numbers written from memory. */
    @Test fun theTableCarriesTheVersionsTheBuildResolves() {
        val app = File("build.gradle.kts").readText()
        val root = File("../build.gradle.kts").readText()
        val declared = mapOf(
            "androidx.activity:activity-compose" to "1.9.3",
            "androidx.lifecycle:lifecycle-runtime-compose" to "2.8.7",
            "com.google.zxing:core" to "3.5.3",
        )
        for ((coordinate, version) in declared) {
            assertTrue("build.gradle.kts declares $coordinate:$version", app.contains("$coordinate:$version"))
            assertEquals(coordinate, version, Licences.LIBRARIES.single { it.coordinate == coordinate }.version)
        }
        // CameraX is one value used by the four camera artifacts, so the version is not spelled out after the coordinate.
        assertTrue("the camera version is 1.3.4", app.contains("val cameraX = \"1.3.4\""))
        assertTrue("the camera version reaches camera-core", app.contains("androidx.camera:camera-core:\$cameraX"))
        assertEquals("1.3.4", Licences.LIBRARIES.single { it.coordinate == "androidx.camera:camera-core" }.version)
        // Kotlin comes from the plugin version; Compose (material3, ui) from the BOM, which this build resolves to what it ships.
        assertTrue("the Kotlin plugin is 2.0.21", root.contains("version \"2.0.21\""))
        assertEquals("2.0.21", Licences.LIBRARIES.single { it.coordinate == "org.jetbrains.kotlin:kotlin-stdlib" }.version)
        assertTrue("Compose is pinned by a BOM", app.contains("compose-bom:2024.10.01"))
    }

    /** S5: when the notice and the table disagree, the file wins and the difference is named, not dropped. */
    @Test fun theNoticeWinsAndTheDisagreementIsNamed() {
        val onlyOne = "- androidx.activity:activity-compose 9.9.9, Apache-2.0"
        val file = listOf(Licences.Library("androidx.activity:activity-compose", "9.9.9", "Apache-2.0"))
        assertEquals("the notice is the table", file, Licences.table(onlyOne))
        val said = Licences.differences(onlyOne)
        assertTrue(said.toString(), said.contains("androidx.activity:activity-compose is 1.9.3 in the table and 9.9.9 in NOTICES.txt"))
        assertTrue(said.toString(), said.contains("the table lists androidx.camera:camera-core and NOTICES.txt does not"))
        // and the other way round: a library the file grows is reported too, never silently dropped
        val grown = Licences.differences(onlyOne + "\n- com.example:new 2.0, Apache-2.0")
        assertTrue(grown.toString(), grown.contains("NOTICES.txt names com.example:new and the table does not"))
    }

    /**
     * S5, the advisory of WU1's review: a coordinate listed twice would let the later row hide an earlier disagreement, because
     * the comparison collapses both rows into one. The duplicate is named before anything is compared, so it fails either way.
     */
    @Test fun aDuplicateCoordinateIsNamedEvenWhenItsLastRowAgrees() {
        val agrees = asset("NOTICES.txt") + "\n- androidx.activity:activity-compose 1.9.3, Apache-2.0"
        assertEquals(
            "a duplicate coordinate is named, not collapsed away",
            listOf("NOTICES.txt lists androidx.activity:activity-compose more than once"), Licences.differences(agrees),
        )
        // an earlier conflicting row followed by a matching one is the case that used to pass silently
        val hidden = asset("NOTICES.txt") +
            "\n- androidx.activity:activity-compose 9.9.9, Apache-2.0\n- androidx.activity:activity-compose 1.9.3, Apache-2.0"
        val said = Licences.differences(hidden)
        assertTrue(said.toString(), said.contains("NOTICES.txt lists androidx.activity:activity-compose more than once"))
    }

    /** S2: a library that declares no licence says so; no identifier is invented and there is no text to open. */
    @Test fun aLibraryThatDeclaresNoLicenceIsUnknownNotAGuess() {
        val row = Licences.listed("- com.example:undisclosed 1.0, unknown").single()
        assertEquals(Licences.UNKNOWN, row.spdx)
        assertNull("unknown points at no licence text", row.text)
    }

    /**
     * S4 (KN-25 T2): the machine-readable library list of NOTICES.txt is not shown as raw text, because the «Bibliotecas · licencia»
     * table is that list as data. Only its rows go; the sentence that introduces them and every other block of the notice stay.
     */
    @Test fun theLibraryListIsTheOnlyThingTheReadableTextLeavesOut() {
        val notice = asset("NOTICES.txt")
        assertTrue("the file still carries the list", Licences.paragraphs(notice).any { it.contains("- androidx.activity:activity-compose 1.9.3, Apache-2.0") })
        val shown = Licences.readable(notice)
        for (row in Licences.listed(notice)) assertFalse("${row.coordinate} is the table's, not raw text", shown.any { it.contains(row.coordinate) })
        assertTrue("the sentence that introduces the list stays", shown.any { it.contains("The libraries this build depends on") })
        assertTrue("the brand notice stays (KN-21)", shown.any { it.contains("NOT been done") })
        assertTrue("nothing else is lost", Licences.paragraphs(notice).all { shown.any { s -> s.contains(it.lines().first()) } })
    }

    /** S1 (KN-25 T2): the notice's sections, so the screen can show the MIT notice in section 1 next to its full text. */
    @Test fun theNoticeIsCutIntoItsNumberedSections() {
        val notice = asset("NOTICES.txt")
        val first = Licences.section(notice, 1)
        assertEquals("1. The code", first.first())
        assertTrue(first.toString(), first.any { it.contains("released under the MIT License") })
        assertTrue("section 1 does not reach the next heading", first.none { it.startsWith("2.") })
        assertTrue("the MIT code's holder is named", first.any { it.contains("Copyright (c) 2026 Rhytam Biswas") })
        assertEquals("a heading of its own", "5. The agents' brand marks", Licences.section(notice, 5).first().substringBefore("\n"))
        assertEquals(emptyList<String>(), Licences.section(notice, 9))
        // the file's opening (its own title and the line under it) belongs to no numbered section
        assertEquals(emptyList<String>(), Licences.section(notice, 0))
    }

    /**
     * KN-36 S2: the rest of the file is the file **minus section 1 by position**, not minus every block that happens to read like
     * one of the blocks shown above. The same paragraph in two sections used to disappear from both places at once.
     */
    @Test fun sectionOneLeavesTheRestOfTheFileByItsPositionAndNotByItsWords() {
        val repeated = "The same sentence stands in two sections."
        val notice = listOf(
            "NOTICES", "1. The code", repeated, "2. The libraries", repeated, "3. The artwork", "- androidx.compose.ui:ui 1.7.5, Apache-2.0",
        ).joinToString("\n\n")
        assertEquals("section 1 by its heading", listOf("1. The code", repeated), Licences.section(notice, 1))
        // S2: the second copy is section 2's and stays there, in its own place in the file.
        val rest = Licences.readable(Licences.withoutSection(notice, 1))
        assertEquals(listOf("NOTICES", "2. The libraries", repeated, "3. The artwork"), rest)
        assertEquals("nothing to remove leaves the file alone", notice, Licences.withoutSection(notice, 9))
        // And the file that ships: the MIT notice is above the rest, and the rest still carries every other section.
        val shipped = asset("NOTICES.txt")
        val without = Licences.readable(Licences.withoutSection(shipped, 1))
        for (block in Licences.section(shipped, 1)) assertFalse("«${block.take(40)}» is shown twice", without.contains(block))
        for (number in 2..5) {
            for (block in Licences.section(shipped, number)) {
                assertTrue("section $number loses «${block.take(40)}»", without.any { it.lines().first() == block.lines().first() })
            }
        }
    }

    /**
     * KN-36 S2: what tapping a row of the table opens — the full text of the licence that row declares, read from the bundle. The
     * touch itself is a device matter, but the file behind it is not: a row that pointed at a text the app does not ship would open
     * an empty sheet, and this fails instead.
     */
    @Test fun everyRowOfTheTableOpensATextThatShipsInTheApp() {
        val rows = Licences.table(asset("NOTICES.txt"))
        assertTrue("the table is not empty", rows.size >= 6)
        for (row in rows) {
            assertEquals("a row declares a licence or says unknown", row.spdx == Licences.UNKNOWN, row.text == null)
            val name = row.text ?: continue
            val file = File("src/main/assets/licenses/$name")
            assertTrue("${row.coordinate} opens $name, which does not ship", file.exists() && file.length() > 500)
            assertTrue("${row.coordinate}: $name has a text to read", Licences.paragraphs(file.readText()).isNotEmpty())
        }
        // Every identifier of the table has its file among the three the screen reads: no row reaches outside them.
        for (row in rows) row.text?.let { assertTrue(it, Licences.FILES.contains(it) || File("src/main/assets/licenses/$it").exists()) }
    }

    @Test fun theScreenShowsTheThreeFilesInOrder() {        assertEquals(listOf("NOTICES.txt", "MIT.txt", "Apache-2.0.txt"), Licences.FILES)
        for (f in Licences.FILES) assertTrue("$f is bundled", File("src/main/assets/licenses/$f").length() > 500)
        val text = Licences.FILES.joinToString("\n\n") { asset(it) }
        val p = Licences.paragraphs(text)
        assertTrue(p.size > 50)
        assertTrue(p.none { it.isBlank() })
        // nothing is lost by cutting it into blocks
        assertEquals(text.filterNot { it.isWhitespace() }, p.joinToString("").filterNot { it.isWhitespace() })
    }

    @Test fun licencesIsOneTapFromAboutAndBackGoesToSettings() {
        assertEquals(Screen.SETTINGS, Nav.back(Screen.LICENCES))
        assertEquals(Tab.SETTINGS, Nav.tabOf(Screen.LICENCES))
        assertFalse(Nav.barVisible(Screen.LICENCES, false))
        val settings = src("ui/SettingsScreens.kt")
        assertTrue(settings.substringAfter("settings_section_about").contains("LinkRow(stringResource(R.string.licences_title), onLicences)"))
        assertTrue(src("MainActivity.kt").contains("Screen.LICENCES -> LicencesScreen("))
        // it reads the bundled files and says nothing of its own
        assertTrue(src("ui/LicencesScreen.kt").contains("licenses/\$name"))
    }
}
