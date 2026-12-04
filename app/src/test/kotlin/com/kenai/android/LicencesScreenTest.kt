package com.kenai.android

import com.kenai.android.core.Licences
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-25 T2 (S1, S3, S4): Settings > About > Licences is artboard 31 — the MIT notice with its holder, «Código abierto» with the
 * repository, and the «Bibliotecas · licencia» table as an index over the texts that still ship. Compose cannot be rendered in a
 * JVM test, so these read the screen's source: the data comes from core/Licences.kt, a library that declares no licence opens
 * nothing, the machine-readable list is not shown twice, and the screen neither reaches the network nor invents an identifier.
 */
class LicencesScreenTest {
    private val main = "src/main/kotlin/com/kenai/android/"
    private val ui by lazy { File(main + "ui/LicencesScreen.kt").readText() }
    private val english by lazy { File("src/main/res/values/strings.xml").readText() }
    private val spanish by lazy { File("src/main/res/values-es/strings.xml").readText() }

    /** The body of a composable of this file, from its signature to the next one's annotation. */
    private fun body(signature: String): String {
        assertTrue("$signature is gone", ui.contains(signature))
        return ui.substringAfter(signature).substringBefore("@Composable")
    }

    /**
     * The source around a rule, so a guard reads what the code says and not how the file happens to be laid out (KN-36 S2): an
     * indentation or a line break is not a behaviour, and a guard pinned to one fails when the file is merely reformatted.
     */
    private fun around(needle: String, before: Int = 160, after: Int = 260): String {
        val at = ui.indexOf(needle)
        assertTrue("$needle is gone", at >= 0)
        return ui.substring((at - before).coerceAtLeast(0), (at + after).coerceAtMost(ui.length))
    }

    /** S1: the table is the core's data — the notice's rows, which the file wins — never rows typed in the screen. */
    @Test fun theTableIsTheCoreRulesAndNotARowTypedInTheScreen() {
        assertTrue("the rows come from Licences.table", ui.contains("Licences.table(notice)"))
        for (row in Licences.LIBRARIES) assertFalse("${row.coordinate} is typed in the screen", ui.contains(row.coordinate))
        // one panel, one row per library of that table, a divider between them and never one more row than the data
        val table = around("Licences.table(notice)")
        assertTrue(table, table.contains("withIndex()"))
        assertTrue(table, table.contains("RowDivider()"))
    }

    /** S2, artboard 31: a row shows the identifier it declares, and one that declares none says so through i18n. */
    @Test fun aLibraryThatDeclaresNoLicenceSaysSoAndOpensNothing() {
        val row = body("private fun LibraryRow(")
        assertTrue("nothing to open when the library declares no licence", row.contains("onClick = open?.let"))
        assertTrue("the unknown wording is the catalogue's", row.contains("R.string.licences_unknown"))
        assertTrue("the identifier is the row's own, never a guess", row.contains("else row.spdx"))
        assertTrue("the version comes from the table", row.contains("R.string.licences_version, row.version"))
        assertTrue("English has the wording", english.contains("name=\"licences_unknown\""))
        assertTrue("Spanish has it too", spanish.contains("name=\"licences_unknown\""))
        assertTrue(spanish.contains(">Sin licencia declarada<"))
    }

    /** S1, S3: tapping a row opens the text it points at, and that text is read from the bundle (never fetched). */
    @Test fun aRowOpensTheTextItPointsAtAndNothingLeavesTheDevice() {
        assertTrue("the row opens the library's own file", body("private fun LibraryRow(").contains("onOpen(row)"))
        val sheet = body("private fun LicenceTextSheet(")
        assertTrue("the sheet reads the bundled file", sheet.contains("paragraphs("))
        assertTrue("and closes back", sheet.contains("onClose"))
        // the only address in the screen is the one the reader chooses to open in their browser
        assertTrue("the repository is Attribution's", ui.contains("Attribution.REPO_URL"))
        assertTrue("and it is opened by the reader's browser, not fetched", ui.contains("uri.openUri(Attribution.REPO_URL)"))
        for (word in listOf("http://", "https://", "HttpURLConnection", "openConnection", "okhttp", "java.net.", "ImageRequest", "Socket(", "URL(")) {
            assertFalse("the screen reaches the network with «$word»", ui.contains(word))
        }
    }

    /** S4: the whole file stays readable; only the machine-readable list is left out, because the table is that list. */
    @Test fun theRawLibraryListIsSkippedAndTheWholeFileStaysReadable() {
        // KN-36 S2: section 1 goes by its position in the file, not by comparing its blocks with the ones shown above.
        assertTrue("the notice is shown through the readable rule", ui.contains("Licences.readable(Licences.withoutSection(notice, 1))"))
        assertTrue("its library list's rows are the table's", ui.contains("Licences.table(notice)"))
        assertFalse("the old dump of the three files in mono is gone", ui.contains("joinToString"))
        assertFalse("no licence text is still drawn as code", ui.contains("FontFamily.Monospace"))
        assertTrue("the MIT text still ships in the app", ui.contains("\"MIT.txt\""))
        assertTrue("the Apache text still ships in the app", ui.contains("\"Apache-2.0.txt\""))
        assertTrue("the rest of the notice is still shown", body("fun LicencesScreen(").contains("rest + apache"))
    }

    /** S1: the MIT notice carries the holder NOTICES.txt names, and both texts are read from the assets. */
    @Test fun theMitNoticeIsShownWithTheHolderTheFileNames() {
        val screen = body("fun LicencesScreen(")
        assertTrue("the holder is NOTICES.txt's section 1", screen.contains("Licences.section(notice, 1)"))
        assertTrue("the files are read from the bundle", screen.contains("licenses/\$name"))
        assertTrue("the MIT notice has its own line", ui.contains("R.string.licences_mit_title"))
        assertTrue("and the open-source line", ui.contains("R.string.licences_section_open"))
        assertTrue("and the table's heading", ui.contains("R.string.licences_section_libraries"))
        assertTrue("and the contribution line", ui.contains("R.string.licences_contribute"))
    }

    /** The existing navigation stays: one tap back to Settings, and every row is a full-size target like the rest of the app. */
    @Test fun backStaysAndEveryRowIsAFullTouchTarget() {
        assertTrue(ui.contains("ScreenTitle(stringResource(R.string.licences_title), onBack)"))
        assertTrue("rows are the app's ListRow (56 dp, never under the 48 a finger needs)", ui.contains("ListRow("))
        assertTrue("the sheet's close is a pill", ui.contains("PillButton("))
    }
}
