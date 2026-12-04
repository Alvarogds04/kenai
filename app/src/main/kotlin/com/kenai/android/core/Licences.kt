package com.kenai.android.core

/**
 * The licence texts the app shows (Settings > About > Licences). They are files under assets/licenses so the exact words ship in the app:
 * NOTICES (who owns what, and the libraries), then the MIT text of Kenai's code, then the Apache 2.0 text.
 */
object Licences {
    /** In the order they are shown. */
    val FILES = listOf("NOTICES.txt", "MIT.txt", "Apache-2.0.txt")

    /** The text cut into blocks at blank lines, so a long licence is a list the screen can scroll without laying it all out at once. */
    fun paragraphs(text: String): List<String> =
        text.replace("\r\n", "\n").split(Regex("\n\\s*\n")).map { it.trim('\n') }.filter { it.isNotBlank() }

    /** S2: what a library that declares no licence says. It is never replaced by a guessed identifier. */
    const val UNKNOWN = "unknown"

    /**
     * One row of the «Biblioteca · licencia» table (S1): what the app depends on, the version it ships, and the SPDX identifier of
     * the licence it declares.
     */
    data class Library(val coordinate: String, val version: String, val spdx: String) {
        /** The bundled file with the full text of this licence, or null when the library declares none to open. */
        val text: String? get() = if (spdx == UNKNOWN) null else "$spdx.txt"
    }

    /**
     * The table, typed by hand as data (T3): NOTICES.txt is what the licences oblige us to keep true, so the file wins and the
     * unit test compares both. The versions are the ones this checkout resolves.
     */
    val LIBRARIES = listOf(
        Library("androidx.activity:activity-compose", "1.9.3", "Apache-2.0"),
        Library("androidx.lifecycle:lifecycle-runtime-compose", "2.8.7", "Apache-2.0"),
        Library("androidx.compose.material3:material3", "1.3.1", "Apache-2.0"),
        Library("androidx.compose.ui:ui", "1.7.5", "Apache-2.0"),
        Library("androidx.camera:camera-core", "1.3.4", "Apache-2.0"),
        Library("com.google.zxing:core", "3.5.3", "Apache-2.0"),
        Library("org.jetbrains.kotlin:kotlin-stdlib", "2.0.21", "Apache-2.0"),
    )

    /** The shape of a row of the notice's library list: "- coordinate version, SPDX id". */
    private val ROW = Regex("""^- (\S+:\S+) (\S+), (\S+)$""")

    /** The blocks of a licence text as it is shown: [paragraphs], with the library list's own rows taken out of it (S4). */
    fun readable(text: String): List<String> = paragraphs(text)
        .map { block -> block.lines().filterNot { ROW.matches(it.trim()) }.joinToString("\n").trim() }
        .filter { it.isNotBlank() }

    /** A numbered heading of NOTICES.txt ("1. The code"): the shape its sections are cut at. */
    private val HEADING = Regex("""^\d+\.\s+""")

    /**
     * Every block of [notice] with the number of the section its heading names, and 0 for the text before the first heading. The
     * section is decided by the block's **position** under a heading, never by comparing its words with anything else.
     */
    private fun numbered(notice: String): List<Pair<Int, String>> {
        var current = 0
        return paragraphs(notice).map { block ->
            val head = block.lineSequence().first()
            if (HEADING.containsMatchIn(head)) current = head.substringBefore('.').toIntOrNull() ?: current
            current to block
        }
    }

    /** The blocks of NOTICES.txt that belong to section [number], its heading included; empty when it has no such section. */
    fun section(notice: String, number: Int): List<String> =
        if (number <= 0) emptyList() else numbered(notice).filter { it.first == number }.map { it.second }

    /**
     * NOTICES.txt without section [number], cut by position (KN-36 S2): the screen shows the rest of the file, and no word of it
     * decides what goes. Removing the section by comparing its blocks with the ones shown elsewhere dropped every block that
     * happened to say the same thing twice, wherever it stood.
     */
    fun withoutSection(notice: String, number: Int): String =
        if (number <= 0) notice else numbered(notice).filterNot { it.first == number }.joinToString("\n\n") { it.second }

    /** The library rows NOTICES.txt carries, in the order it lists them. */
    fun listed(notice: String): List<Library> = notice.lines().mapNotNull { line ->
        ROW.find(line.trim())?.let { Library(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
    }

    /** The rows the screen shows: the notice is the source of truth, so it wins when it and the table disagree (S5). */
    fun table(notice: String): List<Library> = listed(notice).ifEmpty { LIBRARIES }

    /** Every way the table and the notice disagree, in the words a failing test prints; empty when they agree (S5, T3). */
    fun differences(notice: String): List<String> {
        val rows = listed(notice)
        val fromFile = rows.associateBy { it.coordinate }
        val typed = LIBRARIES.associateBy { it.coordinate }
        return buildList {
            // A coordinate listed twice collapses into one row when the maps are built, so an earlier conflicting row would hide
            // behind a matching one. The duplicates are named before anything is compared, whatever the rest says.
            rows.groupBy { it.coordinate }.filterValues { it.size > 1 }.keys.sorted()
                .forEach { add("NOTICES.txt lists $it more than once") }
            LIBRARIES.groupBy { it.coordinate }.filterValues { it.size > 1 }.keys.sorted()
                .forEach { add("the table lists $it more than once") }
            (fromFile.keys - typed.keys).sorted().forEach { add("NOTICES.txt names $it and the table does not") }
            (typed.keys - fromFile.keys).sorted().forEach { add("the table lists $it and NOTICES.txt does not") }
            for ((coordinate, row) in typed) {
                val inFile = fromFile[coordinate] ?: continue
                if (inFile.version != row.version) add("$coordinate is ${row.version} in the table and ${inFile.version} in NOTICES.txt")
                if (inFile.spdx != row.spdx) add("$coordinate is ${row.spdx} in the table and ${inFile.spdx} in NOTICES.txt")
            }
        }
    }
}
