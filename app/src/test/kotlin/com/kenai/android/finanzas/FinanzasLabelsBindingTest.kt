package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasDashboardLabels
import com.kenai.android.core.FinanzasLabels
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
 * No Android type is instantiated here: the adapters take a `Resources` and the surface is read as source, exactly as the rest of
 * this suite reads `MainActivity.kt`.
 */
class FinanzasLabelsBindingTest {
    /** One member and the keys of its row, as `FinanzasLabelsTableTest` declares them. */
    private data class Row(val member: String, val keys: List<String>)

    /** One interface, the source block of the table that covers it, and the adapter that has to copy it. */
    private data class Binding(val type: Class<*>, val block: String, val adapter: String)

    private val bindings: List<Binding> = listOf(
        Binding(FinanzasLabels::class.java, "labels", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasLabels.kt"),
        Binding(FinanzasPlanLabels::class.java, "planLabels", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasPlanLabels.kt"),
        Binding(FinanzasDashboardLabels::class.java, "dashboardLabels", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasDashboardLabels.kt"),
        Binding(FinanzasWords::class.java, "words", "src/main/kotlin/com/kenai/android/app/ResourcesFinanzasWords.kt"),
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
    private val i18n: Map<String, Set<String>> = mapOf(
        "app-strings.json" to keysOf("../i18n/app-strings.json"),
        "app-strings.es.json" to keysOf("../i18n/app-strings.es.json"),
    )

    private fun keysOf(path: String): Set<String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().toSet()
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
}
