package com.kenai.android

import com.kenai.android.core.Announce
import com.kenai.android.core.ChatTextSize
import com.kenai.android.core.ChatTitles
import com.kenai.android.core.Decision
import com.kenai.android.core.DecisionLog
import com.kenai.android.core.DetailOutcome
import com.kenai.android.core.HistoryDays
import com.kenai.android.core.KeyValueStore
import com.kenai.android.core.QuietHours
import com.kenai.android.core.StatusPolicy
import com.kenai.android.core.UserSettings
import com.kenai.android.character.BotState
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSettingsTest {
    private class Memory : KeyValueStore {
        val map = HashMap<String, Any>()
        override fun getBoolean(key: String, default: Boolean) = map[key] as? Boolean ?: default
        override fun getInt(key: String, default: Int) = map[key] as? Int ?: default
        override fun getFloat(key: String, default: Float) = map[key] as? Float ?: default
        override fun getString(key: String, default: String) = map[key] as? String ?: default
        override fun put(key: String, value: Any) { map[key] = value }
    }

    //
    // The exact row the previous app version wrote, copied from DecisionLog.add() as it was: five fields, the decision as 1 or 0,
    // and the time, joined by the column separator; rows are joined by the row separator. Fixtures below use this and nothing else,
    // so a format change has to keep reading what is already on the phone (KN-24 S3, high risk item 1).
    private val COL = "\u001F"
    private val ROW = "\u001E"

    private fun previousRow(agent: String, tool: String, command: String, allowed: Boolean, atMs: Long) =
        listOf(agent, tool, command, if (allowed) "1" else "0", atMs.toString()).joinToString(COL)

    private val noon = 12 * 60
    private val night = 23 * 60
    private val s = UserSettings()

    // ── settings ────────────────────────────────────────────────────────────

    @Test fun defaultsKeepTheAppAsItWas() {
        val loaded = UserSettings.load(Memory())
        assertTrue(loaded.soundOn)
        assertEquals(0.12f, loaded.volume, 0f)
        assertTrue(loaded.notifyDone)
        assertFalse(loaded.quiet.enabled)
        assertTrue(loaded.vibrate) // S2.7a: on by default
        assertEquals(ChatTextSize.SMALL, loaded.chatTextSize) // KN-20 S5: the size the artboards draw
    }

    @Test fun theChatTextSizeSurvivesARestartAndFallsBackToTheFactoryValue() {
        val disk = Memory()
        UserSettings.save(disk, UserSettings(chatTextSize = ChatTextSize.LARGE))
        assertEquals(ChatTextSize.LARGE, UserSettings.load(disk).chatTextSize)
        UserSettings.save(disk, UserSettings(chatTextSize = ChatTextSize.NORMAL))
        assertEquals(ChatTextSize.NORMAL, UserSettings.load(disk).chatTextSize)
        // Text the phone cannot read (an older build, a hand-edited file) is the factory value, never a crash in the chat.
        disk.put("chat_text_size", "enorme")
        assertEquals(ChatTextSize.SMALL, UserSettings.load(disk).chatTextSize)
    }

    @Test fun theTitlesThisPhoneGaveItsConversationsSurviveARestart() {
        // KN-20 S3: renaming is local, so this is the only place a new title can come back from — and the engine's own shows
        // wherever the user gave none. A title belongs to the computer it was given on (B1).
        val disk = Memory()
        val a = "a".repeat(64)
        val b = "b".repeat(64)
        UserSettings.save(disk, UserSettings(chatTitles = ChatTitles.NONE.renamed(a, "c0", "Mi entrega", shown = "motor")))
        assertEquals("Mi entrega", UserSettings.load(disk).chatTitles.of(a, "c0", "motor"))
        assertEquals("motor", UserSettings.load(disk).chatTitles.of(b, "c0", "motor"))
        assertEquals("and nothing renamed reads as nothing", ChatTitles.NONE, UserSettings.load(Memory()).chatTitles)
    }

    @Test fun aTitleBlobItCannotReadCostsNoOtherSetting() {
        // The store is one string next to the other choices: an unreadable one — or the shape an earlier build of this unit
        // wrote, which has no computer in it — loads as no titles at all and never takes the switches down with it.
        for (blob in listOf("basura", "c0\u001FMía", "\u001E\u001F")) {
            val disk = Memory()
            UserSettings.save(disk, UserSettings(soundOn = false, notifyDone = false, chatTextSize = ChatTextSize.LARGE))
            disk.put("chat_titles", blob)
            val back = UserSettings.load(disk)
            assertEquals("«$blob» is no title", ChatTitles.NONE, back.chatTitles)
            assertEquals("the other settings are still read", false, back.soundOn)
            assertEquals(false, back.notifyDone)
            assertEquals(ChatTextSize.LARGE, back.chatTextSize)
        }
    }

    @Test fun theVibrateSwitchSurvivesARestart() {
        val disk = Memory()
        UserSettings.save(disk, UserSettings(vibrate = false))
        assertFalse(UserSettings.load(disk).vibrate)
        UserSettings.save(disk, UserSettings(vibrate = true))
        assertTrue(UserSettings.load(disk).vibrate)
    }

    @Test fun settingsSurviveARestart() {
        val disk = Memory()
        UserSettings.save(disk, UserSettings(soundOn = false, volume = 0.05f, notifyDone = false, quiet = QuietHours(true, 21 * 60, 7 * 60 + 30)))
        val back = UserSettings.load(disk)
        assertFalse(back.soundOn)
        assertEquals(0.05f, back.volume, 0f)
        assertFalse(back.notifyDone)
        assertEquals(QuietHours(true, 21 * 60, 7 * 60 + 30), back.quiet)
    }

    @Test fun volumeNeverExceedsTheSpecMaximum() {
        val disk = Memory()
        UserSettings.save(disk, UserSettings(volume = 9f))
        assertEquals(0.2f, UserSettings.load(disk).volume, 0f)
    }

    @Test fun quietHoursCrossMidnight() {
        val q = QuietHours(true, 22 * 60, 8 * 60)
        assertTrue(q.isQuiet(23 * 60))
        assertTrue(q.isQuiet(3 * 60))
        assertFalse(q.isQuiet(8 * 60))
        assertFalse(q.isQuiet(noon))
        assertTrue(q.isQuiet(22 * 60))
    }

    @Test fun quietHoursWithinTheDayAndWhenOff() {
        assertTrue(QuietHours(true, 13 * 60, 14 * 60).isQuiet(13 * 60 + 30))
        assertFalse(QuietHours(true, 13 * 60, 14 * 60).isQuiet(noon))
        assertFalse(QuietHours(false, 22 * 60, 8 * 60).isQuiet(night))
        assertFalse(QuietHours(true, 9 * 60, 9 * 60).isQuiet(9 * 60)) // an empty window is never quiet
        assertEquals(23 * 60 + 30, QuietHours.wrap(-30))
        assertEquals(30, QuietHours.wrap(24 * 60 + 30))
    }

    // ── what to announce ────────────────────────────────────────────────────

    @Test fun finishingAnnouncesWhenYouAreElsewhere() {
        assertEquals(Announce(sound = true, notify = true, pill = true), StatusPolicy.announce(BotState.WORKING, BotState.FINISHED, s, noon, appInForeground = false))
        assertEquals(Announce(sound = true, notify = true, pill = true), StatusPolicy.announce(BotState.WORKING, BotState.ERROR, s, noon, false))
    }

    @Test fun theFirstPictureAfterConnectingIsQuiet() {
        for (st in listOf(BotState.FINISHED, BotState.ERROR, BotState.QUESTION, BotState.RATELIMIT)) {
            assertEquals(Announce.NONE, StatusPolicy.announce(null, st, s, noon, false))
        }
    }

    @Test fun ordinaryWorkIsNotNews() {
        assertEquals(Announce.NONE, StatusPolicy.announce(BotState.IDLE, BotState.WORKING, s, noon, false))
        assertEquals(Announce.NONE, StatusPolicy.announce(BotState.FINISHED, BotState.FINISHED, s, noon, false))
        assertEquals(Announce.NONE, StatusPolicy.announce(BotState.WORKING, BotState.APPROVAL, s, noon, false))
    }

    @Test fun insideTheAppNothingPopsUpButTheSoundStays() {
        assertEquals(Announce(sound = true, notify = false, pill = false), StatusPolicy.announce(BotState.WORKING, BotState.FINISHED, s, noon, appInForeground = true))
    }

    @Test fun theSwitchTurnsFinishedAndFailedOffButNotQuestions() {
        val off = s.copy(notifyDone = false)
        assertEquals(Announce.NONE, StatusPolicy.announce(BotState.WORKING, BotState.FINISHED, off, noon, false))
        assertEquals(Announce.NONE, StatusPolicy.announce(BotState.WORKING, BotState.ERROR, off, noon, false))
        assertTrue(StatusPolicy.announce(BotState.WORKING, BotState.QUESTION, off, noon, false).notify)
    }

    @Test fun quietHoursKeepTheNoticeInTheShadeWithoutSoundOrPill() {
        val quiet = s.copy(quiet = QuietHours(true, 22 * 60, 8 * 60))
        assertEquals(Announce(sound = false, notify = true, pill = false), StatusPolicy.announce(BotState.WORKING, BotState.FINISHED, quiet, night, false))
        // A question needs the user: quiet hours do not hide it.
        assertEquals(Announce(sound = true, notify = true, pill = true), StatusPolicy.announce(BotState.WORKING, BotState.QUESTION, quiet, night, false))
    }

    @Test fun soundOffMeansNoSoundAnywhere() {
        val mute = s.copy(soundOn = false)
        assertFalse(StatusPolicy.announce(BotState.WORKING, BotState.FINISHED, mute, noon, false).sound)
        assertFalse(StatusPolicy.stateSoundWanted(BotState.WORKING, BotState.APPROVAL, mute))
        assertTrue(StatusPolicy.stateSoundWanted(BotState.WORKING, BotState.APPROVAL, s))
        assertFalse(StatusPolicy.stateSoundWanted(null, BotState.APPROVAL, s))
    }

    // ── decision history ────────────────────────────────────────────────────

    @Test fun historyKeepsNewestFirstAndAtMostFifty() {
        val log = DecisionLog(Memory())
        for (i in 1..60) log.add(Decision("Claude", "Bash", "cmd $i", allowed = i % 2 == 0, atMs = i.toLong()))
        val all = log.all()
        assertEquals(DecisionLog.MAX, all.size)
        assertEquals("cmd 60", all.first().command)
        assertEquals("cmd 11", all.last().command)
        assertTrue(all.first().allowed)
        assertFalse(all[1].allowed)
    }

    @Test fun historyCutsLongCommandsAndSurvivesOddCharacters() {
        val disk = Memory()
        DecisionLog(disk).add(Decision("A\u001Eb", "Bash", "x".repeat(500) + "\u001Fy\nz", allowed = false, atMs = 5))
        val d = DecisionLog(disk).all().single()
        assertEquals(DecisionLog.COMMAND_MAX, d.command.length)
        assertEquals("A b", d.agent)
        assertFalse(d.allowed)
    }

    @Test fun aRowThePreviousVersionWroteStillReadsAndItsOutcomeIsUnknown() {
        val disk = Memory()
        disk.put("decisions", listOf(
            previousRow("Claude Code", "Bash", "Ejecutar un comando · npm", true, 1_759_490_460_000),
            previousRow("Codex", "Edit", "Editando archivos", false, 1_759_404_060_000),
        ).joinToString(ROW))
        val all = DecisionLog(disk).all()
        // Every field it had is still there, in order, and nothing is invented for the one it did not have: not even from «allowed».
        assertEquals(
            listOf(
                Decision("Claude Code", "Bash", "Ejecutar un comando · npm", true, 1_759_490_460_000, DetailOutcome.UNKNOWN),
                Decision("Codex", "Edit", "Editando archivos", false, 1_759_404_060_000, DetailOutcome.UNKNOWN),
            ),
            all,
        )
    }

    @Test fun aNewDecisionLandsNextToTheOldRowsAndNeverRewritesWhatTheySaid() {
        val disk = Memory()
        disk.put("decisions", previousRow("Claude Code", "Bash", "npm test", true, 1_000))
        DecisionLog(disk).add(Decision("Codex", "Edit", "Editando archivos", false, 2_000, DetailOutcome.DENIED))
        // Read again from the store: what the phone holds now, not what the writer had in memory.
        val all = DecisionLog(disk).all()
        assertEquals(
            listOf(
                Decision("Codex", "Edit", "Editando archivos", false, 2_000, DetailOutcome.DENIED),
                Decision("Claude Code", "Bash", "npm test", true, 1_000, DetailOutcome.UNKNOWN),
            ),
            all,
        )
    }

    @Test fun everyOutcomeWordTheDetailCanSaySurvivesThePhone() {
        for (outcome in DetailOutcome.entries) {
            val disk = Memory()
            DecisionLog(disk).add(Decision("A", "Bash", "ls", true, 1, outcome))
            assertEquals(outcome, DecisionLog(disk).all().single().outcome)
        }
    }

    @Test fun aCorruptOrHalfWrittenRowIsSkippedAndTheOthersStay() {
        val disk = Memory()
        disk.put("decisions", listOf(
            "basura", // not a row at all
            previousRow("A", "Bash", "ls", true, 1), // the previous version's row
            "B${COL}Bash${COL}rm -rf${COL}1${COL}no-es-una-hora${COL}denied", // half written: the time is gone
            "C${COL}Bash${COL}ls${COL}0${COL}2", // a new row cut short: no outcome
            "D${COL}Bash${COL}ls${COL}0${COL}3${COL}denied${COL}extra", // more fields than the phone knows
            "E${COL}Bash${COL}ls${COL}0${COL}4${COL}denied", // a whole new row
            "", // a trailing separator
        ).joinToString(ROW))
        val all = DecisionLog(disk).all()
        assertEquals(listOf("A", "C", "E"), all.map { it.agent })
        assertEquals(listOf(DetailOutcome.UNKNOWN, DetailOutcome.UNKNOWN, DetailOutcome.DENIED), all.map { it.outcome })
    }

    @Test fun onlyTheFourWordsAreReadAndAnythingElseIsUnknown() {
        val disk = Memory()
        disk.put("decisions", listOf("allowed", "denied", "chosen", "expired", "sending", "failed", "").mapIndexed { i, word ->
            "A${COL}Bash${COL}ls${COL}1${COL}${i + 1}${COL}$word"
        }.joinToString(ROW))
        assertEquals(
            listOf(
                DetailOutcome.ALLOWED, DetailOutcome.DENIED, DetailOutcome.CHOSEN, DetailOutcome.EXPIRED,
                DetailOutcome.UNKNOWN, DetailOutcome.UNKNOWN, DetailOutcome.UNKNOWN,
            ),
            DecisionLog(disk).all().map { it.outcome },
        )
    }

    /**
     * KN-24 T2: the phone writes the outcome it has — the one its own decision produced — and never a word the detail would have to
     * guess at. The model needs Android to exist, so it is read as a source, as the other guards here do.
     */
    @Test fun theModelRecordsTheOutcomeItsDecisionHas() {
        val model = java.io.File("src/main/kotlin/com/kenai/android/app/AppModel.kt").readText()
        val decided = model.substringAfter("if (ok && request != null) {").substringBefore("// Sending until")
        assertTrue(decided.contains("recordDecision("))
        assertTrue(decided.contains("DetailOutcome.sent(allow)"))
        assertFalse("a row never starts out unknown", decided.contains("DetailOutcome.UNKNOWN"))
    }

    @Test fun clearingEmptiesTheHistory() {
        val log = DecisionLog(Memory())
        log.add(Decision("A", "Bash", "ls", true, 1))
        log.clear()
        assertTrue(log.all().isEmpty())
    }

    @Test fun historyIsGroupedByDay() {
        val zone = ZoneId.of("UTC")
        val now = java.time.ZonedDateTime.of(2026, 10, 9, 15, 0, 0, 0, zone).toInstant().toEpochMilli()
        fun at(day: Int, hour: Int) = java.time.ZonedDateTime.of(2026, 10, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()
        val list = listOf(
            Decision("A", "Bash", "1", true, at(9, 14)), Decision("A", "Bash", "2", true, at(9, 1)),
            Decision("A", "Bash", "3", false, at(8, 23)), Decision("A", "Bash", "4", false, at(2, 10)),
        )
        val groups = HistoryDays.group(list, now, zone)
        assertEquals(listOf(HistoryDays.Day.TODAY, HistoryDays.Day.YESTERDAY, HistoryDays.Day.OTHER), groups.map { it.first.first })
        assertEquals(listOf(2, 1, 1), groups.map { it.second.size })
    }
}
