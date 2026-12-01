package com.kenai.android

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-19 (S1-S5): the Spanish the app ships is neutral Spanish, the one the design's artboards use (10-14 and 26), never
 * the Rioplatense voseo of the first catalogue. The forms in [notNeutral] are the whole specification of «neutral» here:
 * the verb forms that address the user as «vos», the pronoun itself, and the two regional place adverbs whose neutral
 * words are «aquí» and «allí». Product names are outside it: they are never translated (S4).
 *
 * The catalogue in i18n/ is the source of truth and res/values-es/strings.xml is generated from it, so this guard reads
 * the source: the ES catalogue, the ES table of [com.kenai.android.core.Words] and the ES table of
 * [com.kenai.android.core.RetiredWidgets]. One screen, one language (S2) is the same check plus the read of the screens.
 */
class NeutralSpanishTest {
    private fun read(path: String) = File(path).readText()

    /** The keys and texts of a catalogue in i18n/, the source both resource files are generated from. */
    private fun catalogue(path: String): Map<String, String> {
        val strings = JSONObject(read(path)).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    private val spanish by lazy { catalogue("../i18n/app-strings.es.json") }
    private val english by lazy { catalogue("../i18n/app-strings.json") }

    /** The ES table of Words.kt: from `private object Spanish` to the end of the file. */
    private val wordsSpanish by lazy {
        read("src/main/kotlin/com/kenai/android/core/Words.kt").substringAfter("private object Spanish")
    }

    /** The ES table of RetiredWidgets.kt: from `private val ES` to the `of` that picks it. */
    private val retiredSpanish by lazy {
        read("src/main/kotlin/com/kenai/android/core/RetiredWidgets.kt")
            .substringAfter("private val ES").substringBefore("fun of(")
    }

    /**
     * The Rioplatense forms neutral Spanish does not use: the voseo present ("podés", "tenés", "querés", "sabés"), the
     * pronoun and «sos», and every voseo imperative the artboards replaced ("abrí" → «abre», "probá" → «prueba»,
     * "escaneá" → «escanea»). «acá» and «allá» are the regional adverbs of place (S1: their neutral words are «aquí» and
     * «allí»); «computadora» stays, it is not voseo.
     */
    private val notNeutral = listOf(
        // The pronoun and the voseo present.
        "vos", "sos", "tenés", "querés", "podés", "sabés",
        // The voseo imperative, with its attached pronouns.
        "abrí", "escaneá", "probá", "volvé", "tocá", "elegí", "escribí", "activá", "marcá", "pegá", "revisá", "dejá",
        "iniciá", "respondé", "permití", "copiá", "copialo", "actualizá", "hacé", "andá", "vení", "decí", "buscá",
        "intentá", "esperá", "configurá", "seleccioná", "borrá", "guardá", "cerrá", "compartí", "instalá", "conectá",
        "conectate", "desactivá", "deslizá", "mantené", "confirmá", "explicá", "fijate", "agregala", "activala",
        "activalo", "respondela", "permitilo", "apuntá", "desbloqueá", "emparejá", "preguntá", "preguntame", "detené",
        "poné", "tené", "mandá", "avisá", "pasame", "dejame", "decime", "mostrame", "contame",
        // The regional adverbs of place.
        "acá", "allá",
    )

    /**
     * The same rule for a form nobody listed: a pronoun attached to a stressed stem is voseo (neutral would be
     * «deténla», «pregúntame»), so a new sentence cannot bring the old register back unnoticed.
     */
    private val voseoWithPronoun = Regex("[\\p{L}]+[áí](me|te|se|lo|la|le|les|los|las|nos)\\b", RegexOption.IGNORE_CASE)

    /** The forms of [notNeutral] and of [voseoWithPronoun] that [text] uses. */
    private fun forms(text: String): List<String> =
        notNeutral.filter { Regex("(?<![\\p{L}])$it(?![\\p{L}])", RegexOption.IGNORE_CASE).containsMatchIn(text) } +
            voseoWithPronoun.findAll(text).map { it.value }

    @Test fun theSpanishCatalogueIsNeutral() {
        val found = spanish.flatMap { (key, text) -> forms(text).map { "$key: «$it»" } }
        assertTrue("voseo or regional forms in i18n/app-strings.es.json (${found.size}): $found", found.isEmpty())
    }

    @Test fun theWordsSpanishTableIsNeutral() {
        val found = forms(wordsSpanish)
        assertTrue("voseo or regional forms in Words.kt's ES table (${found.size}): $found", found.isEmpty())
    }

    @Test fun theRetiredWidgetsSpanishTableIsNeutral() {
        val found = forms(retiredSpanish)
        assertTrue("voseo or regional forms in RetiredWidgets.kt's ES table (${found.size}): $found", found.isEmpty())
    }

    /** S1's replacements, watched from the other side: the neutral word is what ships, not just an absence of voseo. */
    @Test fun theNeutralWordsReplaceTheRegionalOnes() {
        assertTrue("«aquí» is the place adverb now", spanish.getValue("history_empty").startsWith("Aquí"))
        assertTrue("«abre» is the imperative now", spanish.getValue("pairing_help").contains("abre Koda"))
        assertTrue("«escanea» keeps its direct object attached", spanish.getValue("pairing_help").contains("escanea el código"))
        assertTrue("«prueba» is the imperative now", wordsSpanish.contains("Prueba de nuevo."))
        assertTrue("no «vos»: the pronoun is «tú»", spanish.getValue("confirm_title") == "Confirma que eres tú")
    }

    /** S4: a product name keeps its spelling in Spanish, in the catalogue, in the generated resources and in Words. */
    @Test fun productNamesAreNotTranslated() {
        for (name in listOf("Kenai", "Koda", "Claude Code", "Codex", "Gemini CLI")) {
            val keys = english.filterValues { it.contains(name) }.keys
            assertTrue("nothing in English names $name", keys.isNotEmpty())
            for (key in keys) assertTrue("$key lost «$name» in Spanish: ${spanish[key]}", spanish[key].orEmpty().contains(name))
        }
        val wordsEnglish = read("src/main/kotlin/com/kenai/android/core/Words.kt").substringAfter("private object English")
            .substringBefore("private object Spanish")
        for (name in listOf("Kenai", "Koda", "Claude Code", "Codex", "Gemini CLI")) {
            if (wordsEnglish.contains(name)) assertTrue("Words.kt's ES table lost «$name»", wordsSpanish.contains(name))
        }
        val xml = read("src/main/res/values-es/strings.xml")
        for (name in listOf("Kenai", "Koda", "Claude Code", "Codex", "Gemini CLI")) assertTrue("values-es lost «$name»", xml.contains(name))
    }
}
