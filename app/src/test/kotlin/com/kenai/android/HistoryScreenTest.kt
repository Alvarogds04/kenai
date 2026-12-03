package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-24 T3 (S1, S4, S5): the history list opens the detail of a decision, and the detail draws what the phone still holds of it
 * — who asked, at what time, what became of it, the request text — saying «desconocido» for whatever it no longer has (S3).
 * Compose cannot be rendered in a JVM test, so these read the sources the way [ScreenLayoutTest] and [SettingsScreensTest] do.
 * What only a device shows (a long request in the detail, and the list keeping its place on the way back) is not here.
 */
class HistoryScreenTest {
    private fun src(name: String) = File("src/main/kotlin/com/kenai/android/$name").readText()
    private val history get() = src("ui/HistoryScreen.kt")
    private val settings get() = src("ui/SettingsScreens.kt")
    private val main get() = src("MainActivity.kt")
    private val spanish get() = File("../i18n/app-strings.es.json").readText()
    private val english get() = File("../i18n/app-strings.json").readText()

    /** One row of the list, from its own declaration to the next composable, so no guard can match a neighbour's code. */
    private val row get() = history.substringAfter("private fun HistoryRow(").substringBefore("\n@Composable")
    private val detail get() = history.substringAfter("fun HistoryDetailScreen(")

    @Test fun theHistoryListLivesInItsOwnFileAndKeepsWhatItDid() {
        assertTrue("the screen is here", history.contains("fun HistoryScreen("))
        assertFalse("and it left Settings, where it used to share a file", settings.contains("fun HistoryScreen("))
        assertTrue("S5: an empty history says so in one sentence", history.contains("R.string.history_empty"))
        assertTrue("S4: the day grouping is the one it always had", history.contains("HistoryDays.group("))
        assertTrue("a row still says it in a sentence, never the command", history.contains("HomeText.decision("))
        assertFalse("the list itself never draws the stored command", history.contains("d.command") || history.contains("Monospace"))
    }

    /** S1: artboard 27's row is a button — the whole row, its hour and its chevron, not a few dp of it. */
    @Test fun everyHistoryRowIsATappableTarget() {
        assertTrue("the row opens its own decision", row.contains("clickable(role = Role.Button) { onOpen(d) }"))
        assertTrue("its whole height is the target", row.contains("heightIn(min = 56.dp)"))
        assertTrue("the chevron of the artboard says it opens", row.contains("IconKind.CHEVRON"))
        assertTrue("the hour the list already drew stays", row.contains("Text(time,"))
    }

    /** S2: the detail is drawn from the one pure rule, never from the row's fields by hand. */
    @Test fun theDetailIsDrawnFromThePlanOfCore() {
        assertTrue("core decides what it says", detail.contains("HistoryDetail.of("))
        for (field in listOf("plan.agent", "plan.hour", "plan.outcome", "plan.request")) {
            assertTrue("$field is drawn", detail.contains(field))
        }
        // The outcome word comes from the vocabulary of core, never from `allowed`: a row the phone cannot place says so.
        assertTrue("the word of the outcome", detail.contains("outcomeLabel(plan.outcome)"))
        assertFalse("nothing is derived from the decision's allow flag", detail.contains("d.allowed"))
    }

    /** S3: every field the phone no longer holds says «desconocido»; no field is ever drawn empty. */
    @Test fun nothingIsDrawnEmptyAndNoFieldIsAGuess() {
        assertFalse("a missing field is not an empty box", detail.contains("?: \"\""))
        assertFalse("nor a blank string", detail.contains("orEmpty()"))
        assertTrue("the word for what is missing is the catalogue's", detail.contains("R.string.history_unknown"))
        assertEquals("agent, hour and request each fall back to it", 3, Regex("""plan\.(agent|hour|request) \?: \w+""").findAll(detail).count())
    }

    @Test fun theFiveWordsOfAnOutcomeAreTheCatalogues() {
        val words = listOf(
            "history_outcome_allowed" to "Permitido", "history_outcome_denied" to "Denegado",
            "history_outcome_chosen" to "Elegido", "history_outcome_expired" to "Vencido",
            "history_unknown" to "Desconocido",
        )
        for ((key, word) in words) {
            assertTrue("$key says «$word» in Spanish", spanish.contains("\"$key\": \"$word\""))
            assertTrue("$key exists in English", english.contains("\"$key\":"))
            assertTrue("the detail draws $key", history.contains("R.string.$key"))
        }
        for (outcome in listOf("ALLOWED", "DENIED", "CHOSEN", "EXPIRED", "UNKNOWN")) {
            assertTrue("$outcome has its word", Regex("""DetailOutcome\.$outcome ->""").containsMatchIn(history))
        }
        assertTrue("the title of the detail", history.contains("R.string.history_detail_title"))
        assertTrue("and the heading of what the agent asked", history.contains("R.string.history_detail_request"))
    }

    /** The guard of this file stays whole: no log line, and nothing that could carry the request off the phone. */
    @Test fun theHistoryScreensLogNothingAndReachNothingRemote() {
        for (bad in listOf("Log.", "println(", "http", "Socket", "OkHttp", "URLConnection")) {
            assertFalse("HistoryScreen.kt must not carry $bad", history.contains(bad))
        }
    }

    /** S1 and the stale selection: the route exists, and a decision that is no longer in the log shows the list instead. */
    @Test fun theDetailHasItsRouteAndASelectionThatIsGoneShowsTheList() {
        assertTrue("the activity draws it", main.contains("Screen.HISTORY_DETAIL ->"))
        assertTrue("a row hands its decision over", main.contains("onOpen = {"))
        // KN-24 T4: by its own place in the log (time and which row of that time), looked up again, never taken on trust.
        assertTrue("the decision is looked up again", main.contains("HistoryDetail.select(model.decisions, historySlot)"))
        assertFalse("never by the time alone, which two decisions can share", main.contains("firstOrNull { it.atMs == at }"))
        assertTrue("and when it is gone the list is what shows", main.contains("screen = Screen.HISTORY }"))
        assertTrue("back from the detail goes to the list", main.contains("Screen.HISTORY_DETAIL") && main.contains("HistoryDetailScreen(d, onBack = { screen = Screen.HISTORY })"))
    }

    /**
     * S4: the list keeps its place across the trip to the detail. Today the screen leaves composition while the detail shows, so a
     * state remembered inside it is thrown away and the list comes back at the top (native review advisories R2-002, R3-002).
     */
    @Test fun thePlaceOfTheListOutlivesTheTripToTheDetail() {
        assertFalse("the screen must not own the state that the detail takes away", history.contains("rememberLazyListState("))
        assertTrue("the place is handed in", history.contains("state: LazyListState"))
        assertTrue("and the list draws with it", history.contains("LazyColumn(state = state"))
        assertTrue(
            "it lives above the branch that goes away, and comes back after a configuration change",
            main.indexOf("rememberLazyListState()") in 0 until main.indexOf("when (screen)"),
        )
        assertTrue("a log that changed meanwhile clamps the place to what exists", history.contains("HistoryPlace.of("))
        // Saved and restored like the rest of the app's state: the same bundle key, carrying the decision's own place.
        assertTrue("the place is saved", main.contains("outState.putString(KEY_HISTORY, historySlot?.stored())"))
        assertTrue("and read back", main.contains("historySlot = DecisionSlot.read(saved.getString(KEY_HISTORY))"))
    }
}
