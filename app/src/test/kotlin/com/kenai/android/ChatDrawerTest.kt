package com.kenai.android

import com.kenai.android.core.ChatConversationOption
import com.kenai.android.core.ChatDrawer
import com.kenai.android.core.ChatGroup
import com.kenai.android.core.ChatHeaderAction
import com.kenai.android.core.ChatMessage
import com.kenai.android.core.ChatRole
import com.kenai.android.core.ChatTitles
import com.kenai.android.core.DrawerFooter
import com.kenai.android.core.DrawerGroup
import com.kenai.android.core.Screen
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-20 S2 and S3 (artboard 10): the conversations drawer. Everything the Compose drawer paints is decided here — when it
 * opens, the four groups, the search over what the phone holds, the highlighted row and what a long press may offer —
 * so the screen has no rule of its own to drift from, and none of it needs Android or the wire.
 */
class ChatDrawerTest {
    private val zone = ZoneId.of("Europe/Madrid")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 3, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    /** A Thursday at noon: the reference the groups are read from. */
    private val now = at(16, 12)

    private fun conv(id: String, title: String = id, updatedAtMs: Long = now, open: Boolean = false) =
        ChatConversationOption(id, title, updatedAtMs, open)

    // ── the four groups ─────────────────────────────────────────────────────

    @Test fun theGroupsAreThePhonesCalendarDaysNotADuration() {
        // Said at 23:50, read at 00:10: «Ayer», because it is another day of the phone's calendar.
        assertEquals(ChatGroup.TODAY, ChatDrawer.groupOf(at(16, 0, 5), now, zone))
        assertEquals(ChatGroup.YESTERDAY, ChatDrawer.groupOf(at(15, 23, 50), now, zone))
        assertEquals(ChatGroup.LAST_7_DAYS, ChatDrawer.groupOf(at(14, 12), now, zone)) // two days back
        assertEquals(ChatGroup.LAST_7_DAYS, ChatDrawer.groupOf(at(9, 12), now, zone)) // seven days back
        assertEquals(ChatGroup.OLDER, ChatDrawer.groupOf(at(8, 12), now, zone)) // eight days back
        assertEquals(ChatGroup.OLDER, ChatDrawer.groupOf(at(1, 12), now, zone))
    }

    @Test fun aConversationWithNoDateOrOneAheadOfTheClockIsTodays() {
        // A back end that sends no date must not bury a conversation in «Anteriores», and neither must a clock skew.
        assertEquals(ChatGroup.TODAY, ChatDrawer.groupOf(0, now, zone))
        assertEquals(ChatGroup.TODAY, ChatDrawer.groupOf(at(17, 9), now, zone))
    }

    @Test fun onlyGroupsWithRowsComeBackAndInTheArtboardsOrder() {
        val items = listOf(conv("old", updatedAtMs = at(1, 9)), conv("today"), conv("week", updatedAtMs = at(12, 9)))
        val groups = ChatDrawer.groups(items, emptyMap(), "", now, zone)
        assertEquals(listOf(ChatGroup.TODAY, ChatGroup.LAST_7_DAYS, ChatGroup.OLDER), groups.map { it.group })
        assertEquals(listOf("today"), groups[0].rows.map { it.id })
        assertEquals(listOf("week"), groups[1].rows.map { it.id })
        assertEquals(listOf("old"), groups[2].rows.map { it.id })
    }

    @Test fun rowsKeepTheEnginesOrderInsideAGroup() {
        val items = listOf(conv("b", updatedAtMs = at(16, 10)), conv("a", updatedAtMs = at(16, 9)))
        assertEquals(listOf("b", "a"), ChatDrawer.groups(items, emptyMap(), "", now, zone).single().rows.map { it.id })
        // A group the engine put at the end still comes back under its own label, in its own order.
        assertEquals(listOf("a", "b"), ChatDrawer.groups(items.reversed(), emptyMap(), "", now, zone).single().rows.map { it.id })
    }

    // ── the search ──────────────────────────────────────────────────────────

    @Test fun theSearchReadsTitlesAndWhatThePhoneHoldsAndKeepsTheGroups() {
        val items = listOf(
            conv("a", "Recetas de pasta"),
            conv("b", "Kotlin coroutines", updatedAtMs = at(15, 9)),
            conv("c", "Sin título", updatedAtMs = at(14, 9)),
        )
        val held = mapOf("b" to listOf(ChatMessage("1", ChatRole.ASSISTANT, "usa un SUPERVISOR")))
        assertEquals(
            listOf(ChatGroup.TODAY, ChatGroup.YESTERDAY, ChatGroup.LAST_7_DAYS),
            ChatDrawer.groups(items, held, "", now, zone).map { it.group },
        )
        assertEquals(listOf("a"), ChatDrawer.groups(items, held, "pasta", now, zone).single().rows.map { it.id })
        // A word that only appears in a cached message matches, and the row stays under its own group.
        val byText = ChatDrawer.groups(items, held, "supervisor", now, zone).single()
        assertEquals(ChatGroup.YESTERDAY, byText.group)
        assertEquals(listOf("b"), byText.rows.map { it.id })
        assertEquals(emptyList<DrawerGroup>(), ChatDrawer.groups(items, held, "zzz", now, zone))
    }

    // ── the highlighted row ─────────────────────────────────────────────────

    @Test fun theHighlightedRowIsTheConversationTheEngineHasOpen() {
        assertEquals("b", ChatDrawer.selected(listOf(conv("a"), conv("b", open = true))))
        assertNull(ChatDrawer.selected(listOf(conv("a"))))
        assertNull(ChatDrawer.selected(emptyList()))
    }

    // ── what a long press may offer ─────────────────────────────────────────

    @Test fun renamingIsThePhonesOwnAndNeedsNoEngine() {
        // The link has chatDelete and no rename frame: a new title never leaves the phone, so it works while the
        // conversation answers and while the engine is off.
        assertTrue(ChatDrawer.actions("a", open = "a", running = true, engineAvailable = false, keepsTitles = true).rename)
        assertTrue(ChatDrawer.actions("a", open = "a", running = true, engineAvailable = true, keepsTitles = true).rename)
    }

    @Test fun deletingNeedsTheEngineAndNeverTouchesTheConversationThatIsAnswering() {
        assertTrue(ChatDrawer.actions("a", "a", running = false, engineAvailable = true, keepsTitles = true).delete)
        assertFalse(ChatDrawer.actions("a", "a", running = true, engineAvailable = true, keepsTitles = true).delete)
        assertTrue("another one may go while one streams", ChatDrawer.actions("b", "a", running = true, engineAvailable = true, keepsTitles = true).delete)
        assertFalse("with the engine off the frame would never arrive", ChatDrawer.actions("a", "a", running = false, engineAvailable = false, keepsTitles = true).delete)
    }

    @Test fun renamingNeedsAComputerInForceToKeepTheTitleOn() {
        // m5: with no pairing in force — the offline reading of a cached copy — a title has nowhere to be kept, so the rule
        // does not offer the rename at all: the row dims it exactly as it already dims a delete that could not go, instead of
        // opening a field whose ✓ silently does nothing. Delete is not affected by this question.
        assertFalse(ChatDrawer.actions("a", "a", running = false, engineAvailable = false, keepsTitles = false).rename)
        assertTrue(ChatDrawer.actions("a", "a", running = false, engineAvailable = false, keepsTitles = true).rename)
        assertTrue(ChatDrawer.actions("a", "a", running = false, engineAvailable = true, keepsTitles = false).delete)
        assertFalse(ChatDrawer.actions("a", "a", running = true, engineAvailable = true, keepsTitles = true).delete)
    }

    @Test fun theDraftIsCappedWithoutCuttingAnEmojiInHalf() {
        // m2: the field and the store cap by characters, so a two-unit emoji on the boundary is never stored as half of itself.
        val emoji = "\uD83D\uDE00"
        val opened = ChatDrawer.State(open = true).renamingFrom("a", "a".repeat(59) + emoji)
        assertEquals(60, opened.draft.codePointCount(0, opened.draft.length))
        assertTrue("the emoji survives whole", opened.draft.endsWith(emoji))
        assertEquals("a".repeat(60), ChatDrawer.State(open = true).renamingFrom("a", "x").drafted("a".repeat(60) + emoji).draft)
    }

    @Test fun theHighlightAndTheRowTheDeleteRuleIsAskedAboutAreTwoDifferentThings() {
        // While a turn runs, the list holds its open flag back (`ChatConversations.onList`), so the row the drawer paints as
        // active and the conversation the engine really has open can differ: only the engine's own id may be given to the
        // rule, or the row that is answering would read deletable and `AppModel.chatDeleteConversation` would refuse it.
        val items = listOf(conv("b", open = true), conv("a"))
        assertEquals("the highlight comes from the list's own flag", "b", ChatDrawer.selected(items))
        assertFalse("the row the engine has open and is answering cannot go", ChatDrawer.actions("a", "a", running = true, engineAvailable = true, keepsTitles = true).delete)
        assertTrue("the highlighted one is not the one answering, so it may", ChatDrawer.actions("b", "a", running = true, engineAvailable = true, keepsTitles = true).delete)
    }

    // ── the long press of S3, in the place artboard 10 draws it ─────────────

    @Test fun aLongPressOpensOneRowsMenuAndDrawsTheListAsItWas() {
        val open = ChatDrawer.State(open = true)
        assertEquals("a", open.menuOn("a").menuFor)
        assertEquals("another row's menu closes the first", "b", open.menuOn("a").menuOn("b").menuFor)
        assertNull(open.menuOn("a").menuOn(null).menuFor)
        // A menu is no search and no filter: the rows under it are exactly the ones without it.
        val items = listOf(conv("a"), conv("b", updatedAtMs = at(15, 9)))
        assertEquals(
            open.rows(items, emptyMap(), now, zone),
            open.menuOn("a").rows(items, emptyMap(), now, zone),
        )
    }

    @Test fun renamingStartsFromTheTitleOnScreenAndTheDraftIsCapped() {
        // The field opens with what the user is reading — this phone's title if it gave one, the engine's otherwise — so a
        // rename can be a small edit instead of typing the whole name again.
        val renaming = ChatDrawer.State(open = true).menuOn("a").renamingFrom("a", "Pasta del domingo")
        assertEquals("a", renaming.renaming)
        assertEquals("Pasta del domingo", renaming.draft)
        assertNull("choosing rename closes the menu it came from", renaming.menuFor)
        assertEquals(ChatTitles.MAX_TITLE, renaming.drafted("x".repeat(500)).draft.length)
        assertEquals("giving up leaves nothing behind", "", renaming.doneRenaming().draft)
        assertNull(renaming.doneRenaming().renaming)
    }

    @Test fun closingTheDrawerEndsTheRenameItWasIn() {
        // Nothing is half-edited behind a closed drawer: reopening it starts on the whole list, as it already did with the search.
        val renamed = ChatDrawer.State(open = true).renamingFrom("a", "Pasta").drafted("Otra")
        assertEquals(ChatDrawer.State(), renamed.closed())
    }

    @Test fun theDrawerPaintsTheTitlesThePhoneGaveAndSearchesThem() {
        // The rows the drawer is given are the ones the model already overlaid for the computer in force (AppModel), so what
        // the rule groups and searches is exactly what is on screen.
        val items = listOf(conv("a", "Pasta"), conv("b", "Kotlin", updatedAtMs = at(15, 9)))
        val titles = ChatTitles.NONE.renamed("computer", "b", "Corrutinas", shown = "Kotlin")
        val drawn = titles.applied("computer", items)
        val open = ChatDrawer.State(open = true)
        assertEquals(listOf("Pasta", "Corrutinas"), open.rows(drawn, emptyMap(), now, zone).flatMap { it.rows }.map { it.title })
        assertEquals(listOf("b"), open.searched("corrutinas").rows(drawn, emptyMap(), now, zone).flatMap { it.rows }.map { it.id })
        assertEquals(
            "and another computer's drawer reads the engine's titles",
            listOf("Pasta", "Kotlin"),
            open.rows(titles.applied("other", items), emptyMap(), now, zone).flatMap { it.rows }.map { it.title },
        )
    }

    // ── open and closed ─────────────────────────────────────────────────────

    @Test fun theDrawerOpensOnlyFromTheListsOwnAction() {
        assertTrue(ChatDrawer.opensOn(ChatHeaderAction.CONVERSATIONS))
        assertFalse("a desktop of 0.1 gets Clear, not a list", ChatDrawer.opensOn(ChatHeaderAction.CLEAR))
        assertFalse(ChatDrawer.opensOn(ChatHeaderAction.NONE))
    }

    @Test fun aClosedDrawerDrawsNothingAndClosingForgetsTheSearch() {
        val items = listOf(conv("a", "Recetas de pasta"))
        val closed = ChatDrawer.State()
        assertEquals(emptyList<DrawerGroup>(), closed.rows(items, emptyMap(), now, zone))
        val open = closed.opened().searched("pasta")
        assertEquals(listOf("a"), open.rows(items, emptyMap(), now, zone).single().rows.map { it.id })
        assertEquals(ChatDrawer.State(), open.closed())
        // Reopening starts on the whole list, not on the last search.
        assertEquals(1, open.closed().opened().rows(items, emptyMap(), now, zone).single().rows.size)
    }

    @Test fun theSearchFieldIsCapped() {
        assertEquals(ChatDrawer.MAX_QUERY, ChatDrawer.State(open = true).searched("x".repeat(500)).query.length)
    }

    // ── the footer artboard 10 pins under the list ──────────────────────────

    @Test fun theFooterIsSettingsAndTheProfileInThatOrder() {
        assertEquals(listOf(DrawerFooter.SETTINGS, DrawerFooter.PROFILE), ChatDrawer.footer())
    }

    @Test fun bothFooterRowsOpenSettings() {
        // There is no profile screen in the app, and the only identity this phone holds is the paired computer, which is
        // managed in Settings: the profile row goes where it can actually do something instead of drawing a dead row.
        assertEquals(Screen.SETTINGS, ChatDrawer.target(DrawerFooter.SETTINGS))
        assertEquals(Screen.SETTINGS, ChatDrawer.target(DrawerFooter.PROFILE))
    }

    @Test fun theProfileNamesTheComputerAndNeverABlankName() {
        assertEquals("Mac de Álvaro", ChatDrawer.identity("  Mac de Álvaro  "))
        assertNull("an empty name is no name", ChatDrawer.identity("   "))
        assertNull("nothing paired has no name", ChatDrawer.identity(null))
    }

    @Test fun theAvatarIsTheNamesFirstLetterUppercasedOrAQuestionMark() {
        assertEquals("M", ChatDrawer.initial("mac mini"))
        assertEquals("Á", ChatDrawer.initial(" Álvaro"))
        assertEquals("?", ChatDrawer.initial(null))
        assertEquals("?", ChatDrawer.initial("   "))
    }
}
