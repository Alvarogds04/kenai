package com.kenai.android.finanzas

import com.kenai.android.app.ResourcesFinanzasDashboardLabels
import com.kenai.android.app.ResourcesFinanzasLabels
import com.kenai.android.app.ResourcesFinanzasPlanLabels
import com.kenai.android.app.ResourcesFinanzasWords
import com.kenai.android.core.FinanzasDashboardLabels
import com.kenai.android.core.FinanzasLabels
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlanLabels
import com.kenai.android.core.FinanzasWords
import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5/C3a: the three Android adapters that back [FinanzasLabels], [FinanzasPlanLabels] and [FinanzasDashboardLabels], plus
 * T4's [FinanzasWords], read the generated catalogue and nothing else. This file is the binding between the MEMBER and the KEY,
 * and it deliberately does not hold a second list of either: the table it checks is the one
 * `FinanzasLabelsTableTest.kt` already declares, parsed from that test's own source, so a key is named in exactly one place in
 * this repository and this test only asks whether the adapters copy it faithfully.
 *
 * What fails here, and why it has to:
 *
 * - an interface member with no adapter mapping (the mapping is read as a SPAN of the adapter's own lines, so a member whose
 *   lines name no key fails like a member that names the wrong one);
 * - a member whose span names its NEIGHBOUR's key, or any set of keys that is not exactly the row's — a copy-paste of
 *   `finanzas_column_concept` onto `columnDate` is the defect this file exists for;
 * - an adapter that names a `finanzas_` key the table does not know (a second list sneaking in through the back door);
 * - an adapter that names a key the generated `strings.xml` does not define, which would not compile at all in a real build —
 *   but a key missing from the catalogue is a missing sentence, and the report has to say so rather than a build error.
 *
 * **Two layers, and the second one is why the belt is not enough on its own.** The checks above read the adapters' SOURCE: they
 * see which keys a member mentions, not which branch uses which key nor whether the sentence's one slot is filled. Swapping two
 * page-title branches, or dropping the month a month sentence is given, leaves those sets untouched. So the adapters are also
 * EXERCISED here, built on a fake lookup instead of a `Resources`: every member must return the value of its own row's key, the
 * five pages must each draw their own title, the three month sentences must carry the month they were given and the two pages
 * without one must fall back to their plain title, and a member must fill its slot exactly when its sentence has one. The fake
 * encodes the id it was asked for (and the argument it was handed), so a value says which key was read and what was passed.
 *
 * No Android type is instantiated here: the adapters' primary constructor takes two lookups (`(Int) -> String` and
 * `(Int, Any) -> String`) and the one `Resources` of each file is reached only by its `from(...)` factory, which this test never
 * calls — a JVM test cannot format a real resource, and does not pretend to.
 */
class FinanzasLabelsBindingTest {
    /** One member and the keys of its row, as `FinanzasLabelsTableTest` declares them. */
    private data class Row(val member: String, val keys: List<String>)

    /**
     * One interface, the source block of the table that covers it, the adapter that has to copy it, and how to build that
     * adapter on a fake lookup — the seam that makes the behavioural checks below possible without a phone.
     */
    private data class Binding(val type: Class<*>, val block: String, val adapter: String, val build: (Catalogue) -> Any)

    private val bindings: List<Binding> = listOf(
        Binding(
            FinanzasLabels::class.java, "labels", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasLabels.kt",
            { catalogue -> ResourcesFinanzasLabels(catalogue::text, catalogue::textWith) },
        ),
        Binding(
            FinanzasPlanLabels::class.java, "planLabels", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasPlanLabels.kt",
            { catalogue -> ResourcesFinanzasPlanLabels(catalogue::text, catalogue::textWith) },
        ),
        Binding(
            FinanzasDashboardLabels::class.java, "dashboardLabels", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasDashboardLabels.kt",
            { catalogue -> ResourcesFinanzasDashboardLabels(catalogue::text, catalogue::textWith) },
        ),
        Binding(
            FinanzasWords::class.java, "words", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasWords.kt",
            { catalogue -> ResourcesFinanzasWords(catalogue::text) },
        ),
    )

    private fun source(path: String): String {
        val file = File(path)
        assertTrue("$path is missing: the adapter that backs these labels does not exist", file.isFile)
        return file.readText()
    }

    /** The table of `FinanzasLabelsTableTest.kt`, block by block: the single list of member → keys this repository has. */
    private val table: Map<String, List<Row>> = run {
        val text = source("src/test/kotlin/com/kenai/android/finanzas/FinanzasLabelsTableTest.kt")
        val blocks = Regex("""private val (labels|planLabels|dashboardLabels|words): List<Row> = listOf\(([\s\S]*?)\n    \)""")
            .findAll(text)
            .associate { it.groupValues[1] to it.groupValues[2] }
        assertEquals("the table of the label interfaces is not readable: ${blocks.keys}", 4, blocks.size)
        blocks.mapValues { (block, body) ->
            val multi = Regex("""Row\("(\w+)", listOf\(([^)]*)\)\)""").findAll(body).map {
                Row(it.groupValues[1], Regex("\"(\\w+)\"").findAll(it.groupValues[2]).map { key -> key.groupValues[1] }.toList())
            }
            val single = Regex("""row\("(\w+)", "(\w+)"\)""").findAll(body).map {
                Row(it.groupValues[1], listOf(it.groupValues[2]))
            }
            (multi + single).toList()
        }
    }

    /** The keys `strings.xml` really defines, as `gen-strings.mjs` wrote them. */
    private val catalogue: Set<String> = Regex("""<string name="(\w+)">""")
        .findAll(source("src/main/res/values/strings.xml"))
        .map { it.groupValues[1] }
        .toSet()

    /** Both i18n catalogues: a key is a sentence in the two languages, and the generated XML is only its copy. */
    private val sentences: Map<String, Map<String, String>> = mapOf(
        "app-strings.json" to sentencesOf("../i18n/app-strings.json"),
        "app-strings.es.json" to sentencesOf("../i18n/app-strings.es.json"),
    )

    private val i18n: Map<String, Set<String>> = sentences.mapValues { (_, text) -> text.keys }

    private fun sentencesOf(path: String): Map<String, String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    /**
     * The fake lookup the four adapters are built on: an id is answered with the NAME of the key the table gave that id, and a
     * formatted request answers with the name and, in parentheses, the argument it was handed. A member that reads its
     * neighbour's key therefore answers a value the table does not expect, and a member that drops its argument answers one
     * without the parentheses. An id no row of the table has is a failure, never an empty sentence.
     */
    private class Catalogue(private val names: Map<Int, String>) {
        fun text(id: Int): String = name(id)

        fun textWith(id: Int, argument: Any): String = "${name(id)}($argument)"

        private fun name(id: Int): String =
            names[id] ?: throw AssertionError("an adapter asked for resource «$id», which is no key of the table")
    }

    /** The id the generated `R.string` gives each key of the table, so the fake answers exactly the keys the table names. */
    private val catalogueIds: Map<Int, String> = run {
        val strings = Class.forName("com.kenai.android.R\$string")
        val keys = table.values.flatten().flatMap { it.keys }.toSet()
        val ids = keys.associate { key -> strings.getField(key).getInt(null) to key }
        assertEquals("two keys of the table share one resource id: $ids", keys.size, ids.size)
        ids
    }

    /** The interface's own method for one table member, so an adapter is exercised through the interface it implements. */
    private fun methodOf(type: Class<*>, name: String): Method = type.declaredMethods.single {
        !it.isSynthetic && !it.isBridge && !Modifier.isStatic(it.modifiers) && member(it) == name
    }

    /**
     * A representative value for the ONE slot of a sentence: a distinct long for `%1$d`, a distinct text for `%1$s`. It is
     * different for every member, so two members exchanging their arguments is a failure and not a coincidence.
     */
    private fun probe(type: Class<*>, index: Int): Any = when (type) {
        Long::class.javaPrimitiveType, java.lang.Long::class.java -> 4242L + index
        String::class.java -> "dato-$index"
        else -> throw AssertionError("a member takes a ${type.name} this fake has no value for")
    }

    /**
     * The Kotlin member a Java method declares: `getColumnDate()` is the property `columnDate`, and a function keeps its name.
     * Kotlin reflection is not on this classpath, so the compiled interface is read through Java's, exactly as the table test
     * reads it.
     */
    private fun member(method: Method): String {
        val name = method.name
        return if (method.parameterCount == 0 && name.startsWith("get") && name.length > 3) {
            name.substring(3).replaceFirstChar { it.lowercase() }
        } else {
            name
        }
    }

    /** Every member the interface declares, as Java sees it, with nothing the compiler added on its own. */
    private fun declared(type: Class<*>): Set<String> = type.declaredMethods
        .filter { !it.isSynthetic && !it.isBridge && !Modifier.isStatic(it.modifiers) }
        .map(::member)
        .toSet()

    /**
     * What an adapter's source maps: one member per `override` declaration, and the `R.string` keys written between that
     * declaration and the next one. Reading a SPAN instead of a line lets the two page titles keep their `when` (one sentence per
     * page) while every other member stays a single line, and it is what makes a member that names its neighbour's key fail: the
     * set compared below is the row's set, not a membership of one key in the whole file.
     */
    private fun mappings(adapter: String): Map<String, Set<String>> {
        val lines = source(adapter).lines()
        val starts = lines.indices.filter { lines[it].startsWith("    override ") }
        assertTrue("$adapter declares no member at all", starts.isNotEmpty())
        val mapped = sortedMapOf<String, Set<String>>()
        for ((at, start) in starts.withIndex()) {
            val end = starts.getOrNull(at + 1) ?: lines.size
            val span = lines.subList(start, end).joinToString("\n")
            val name = Regex("""override (?:val|fun) (\w+)""").find(span)?.groupValues?.get(1)
            assertTrue("$adapter: an `override` with no readable member name:\n$span", name != null)
            val keys = Regex("""R\.string\.(\w+)""").findAll(span).map { it.groupValues[1] }.toSet()
            assertTrue("$adapter.$name is declared twice", mapped.put(name!!, keys) == null)
        }
        return mapped
    }

    /**
     * One member, one row, one key: the adapter names exactly the keys the table names. The table is checked against the
     * interface in the same test, so a member added without a key cannot slip through by being absent from both lists.
     */
    @Test fun everyMemberOfEveryInterfaceIsBackedByItsRowAndNoOther() {
        val adapters = bindings.associate { it.block to mappings(it.adapter) }
        for (binding in bindings) {
            val rows = table[binding.block]
            assertTrue("${binding.block}: the table has no rows", rows != null && rows.isNotEmpty())
            val listed = rows!!.associate { it.member to it.keys.toSet() }
            // The table itself covers the interface: a member with no row fails here, and so does a row with no member.
            assertEquals("$binding.type: the table and the interface disagree", declared(binding.type), listed.keys)
            val mapped = adapters.getValue(binding.block)
            assertEquals("$binding.type: the adapter and the table disagree", listed.keys, mapped.keys)
            for ((member, keys) in listed) {
                assertEquals("${binding.adapter}: $member does not read its own key", keys, mapped[member])
            }
        }
    }

    /** No adapter invents a key: every `R.string` of the four is one the table names, so the table stays the only list. */
    @Test fun noAdapterNamesAKeyTheTableDoesNot() {
        val known = table.values.flatten().flatMap { it.keys }.toSet()
        for (binding in bindings) {
            for ((member, keys) in mappings(binding.adapter)) {
                for (key in keys) {
                    assertTrue("${binding.adapter}: $member names «$key», which the table does not", key in known)
                }
            }
        }
    }

    /** Every key an adapter reads is a sentence the catalogue really has, in the generated XML and in both i18n sources. */
    @Test fun everyKeyAnAdapterReadsExistsInTheCatalogue() {
        for (binding in bindings) {
            for ((member, keys) in mappings(binding.adapter)) {
                assertTrue("${binding.adapter}: $member maps to no key at all", keys.isNotEmpty())
                for (key in keys) {
                    assertTrue("${binding.adapter}: $member reads «$key», missing from strings.xml", key in catalogue)
                    for ((name, keysOfCatalogue) in i18n) {
                        assertTrue("${binding.adapter}: $member reads «$key», missing from $name", key in keysOfCatalogue)
                    }
                }
            }
        }
    }

    /**
     * The five pages, each with its OWN sentence: the adapter is exercised, and the five values must be exactly the five keys the
     * table gives `pageTitle`, one per page — so two swapped branches of the `when` (the same set of keys, the wrong sentence on
     * the page) fail here even though the belt above still passes.
     */
    @Test fun everyPageDrawsItsOwnTitleAndNoneOfItsNeighbours() {
        val catalogue = Catalogue(catalogueIds)
        val adapter = ResourcesFinanzasLabels(catalogue::text, catalogue::textWith)
        val titles = table.getValue("labels").single { it.member == "pageTitle" }.keys
        val drawn = FinanzasPage.entries.associateWith { page ->
            val key = "finanzas_page_${page.name.lowercase()}"
            assertTrue("the table gives $page no title key «$key»", key in titles)
            invoke(adapter, FinanzasLabels::class.java, "pageTitle", page)
        }
        assertEquals("a page draws a sentence that is not a page title", titles.toSet(), drawn.values.toSet())
        assertEquals("two pages share one sentence", titles.size, drawn.values.toSet().size)
        for ((page, text) in drawn) assertEquals("$page draws another page's title", "finanzas_page_${page.name.lowercase()}", text)
    }

    /**
     * A month page's sentence carries the month it was handed (S11), and a page without one falls back to its plain title.
     * Which pages are which is read from the table, never listed here: `finanzas_page_<page>_month` absent from its row means the
     * page has no month sentence, exactly as the adapter's KDoc says. Dropping the month argument answers the bare key and fails.
     */
    @Test fun aMonthSentenceCarriesItsMonthAndAPageWithoutOneKeepsItsTitle() {
        val catalogue = Catalogue(catalogueIds)
        val adapter = ResourcesFinanzasLabels(catalogue::text, catalogue::textWith)
        val withMonth = table.getValue("labels").single { it.member == "pageTitleWithMonth" }.keys.toSet()
        val month = "2026-03"
        for (page in FinanzasPage.entries) {
            val drawn = invoke(adapter, FinanzasLabels::class.java, "pageTitleWithMonth", page, month)
            val key = "finanzas_page_${page.name.lowercase()}_month"
            if (key in withMonth) {
                assertEquals("$page must carry the month it was given", "$key($month)", drawn)
            } else {
                val title = invoke(adapter, FinanzasLabels::class.java, "pageTitle", page)
                assertEquals("$page has no month sentence: it keeps its own title, with no argument", title, drawn)
            }
        }
    }

    /**
     * Every other member, exercised: the key it reads is its row's one key, and it fills that sentence's one slot when it has
     * one. A member pointed at a neighbour's key answers a value the row does not name; a `%1$d`/`%1$s` member that drops its
     * argument answers a value without it; two members exchanging their arguments answer the wrong parenthesis.
     */
    @Test fun everyOtherMemberDrawsItsRowKeyAndFillsItsSlot() {
        var index = 0
        for (binding in bindings) {
            val catalogue = Catalogue(catalogueIds)
            val adapter = binding.build(catalogue)
            for (row in table.getValue(binding.block)) {
                if (row.member == "pageTitle" || row.member == "pageTitleWithMonth") continue
                val key = row.keys.single()
                val arguments = methodOf(binding.type, row.member).parameterTypes.map { probe(it, index++) }
                val expected = if (arguments.isEmpty()) key else "$key(${arguments.single()})"
                val drawn = invoke(adapter, binding.type, row.member, *arguments.toTypedArray())
                assertEquals("${binding.adapter}: ${row.member} does not draw «$key»", expected, drawn)
            }
        }
    }

    /**
     * The slot and the member that fills it are one decision: a member takes an argument exactly when its sentence has one, so a
     * sentence that gained `%1$s` without its member passing it (or the reverse: a member formatting a sentence with no slot)
     * fails here. The two page titles fill a slot with the page or the month rather than the sentence's own vacancy, and their own
     * tests above cover them.
     */
    @Test fun aMemberTakesAnArgumentExactlyWhenItsSentenceHasOneSlot() {
        for (binding in bindings) {
            for (row in table.getValue(binding.block)) {
                if (row.member == "pageTitle" || row.member == "pageTitleWithMonth") continue
                val key = row.keys.single()
                val takes = methodOf(binding.type, row.member).parameterCount
                for ((name, text) in sentences) {
                    val slots = Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(text.getValue(key)).count()
                    assertEquals("${binding.adapter}.${row.member}: «$key» has $slots slot(s) in $name and the member takes $takes", slots, takes)
                }
            }
        }
    }

    /** One member invocation on an adapter, through the interface it implements. */
    private fun invoke(adapter: Any, type: Class<*>, name: String, vararg arguments: Any?): String =
        methodOf(type, name).invoke(adapter, *arguments) as String
}
