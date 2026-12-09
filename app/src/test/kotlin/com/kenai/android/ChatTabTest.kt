package com.kenai.android

import com.kenai.android.core.BarFit
import com.kenai.android.core.ChatHeader
import com.kenai.android.core.ChatHeaderAction
import com.kenai.android.core.ChatOffline
import com.kenai.android.core.ChatTab
import com.kenai.android.core.ChatTabState
import com.kenai.android.core.Screen
import com.kenai.android.ui.chatStateTitle
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatTabTest {
    private fun s(paired: Boolean = true, connected: Boolean = true, offered: Boolean = true, models: Int = 2) =
        ChatTab.state(paired, connected, offered, models)

    @Test fun nothingPairedComesFirst() {
        assertEquals(ChatTabState.NOT_PAIRED, s(paired = false, connected = false, offered = false, models = 0))
        assertEquals(ChatTabState.NOT_PAIRED, s(paired = false, connected = true, offered = true, models = 3))
    }

    @Test fun pairedButNotConnectedIsNotConnectedWhateverWasOfferedBefore() {
        assertEquals(ChatTabState.NOT_CONNECTED, s(connected = false))
        assertEquals(ChatTabState.NOT_CONNECTED, s(connected = false, offered = false, models = 0))
    }

    @Test fun connectedWithoutTheChatCapabilityIsChatOff() {
        assertEquals(ChatTabState.CHAT_OFF, s(offered = false, models = 0))
        assertEquals("models without the capability still mean chat is off", ChatTabState.CHAT_OFF, s(offered = false, models = 2))
    }

    @Test fun offeredWithNoModelAllowedIsNoModels() {
        assertEquals(ChatTabState.NO_MODELS, s(models = 0))
        assertEquals(ChatTabState.NO_MODELS, s(models = -1))
    }

    @Test fun connectedOfferedWithAModelIsReady() {
        assertEquals(ChatTabState.READY, s())
        assertEquals(ChatTabState.READY, s(models = 1))
    }

    @Test fun everyStateButReadyHasAWayOutOrAHint() {
        assertEquals(Screen.HOME, ChatTab.action(ChatTabState.NOT_PAIRED))
        assertEquals(Screen.SETTINGS, ChatTab.action(ChatTabState.NOT_CONNECTED))
        assertNull(ChatTab.action(ChatTabState.CHAT_OFF))
        assertNull(ChatTab.action(ChatTabState.NO_MODELS))
        assertNull(ChatTab.action(ChatTabState.READY))
    }

    @Test fun allFiveStatesAreReachable() {
        val seen = setOf(s(paired = false), s(connected = false), s(offered = false), s(models = 0), s())
        assertEquals(ChatTabState.entries.toSet(), seen)
    }
}

/**
 * KN-20 S1: one header for every chat state, decided here and drawn by `ui/ChatScreen.kt`. The action is the one
 * [ChatHeader.action] already rules, and it answers whenever it has something to do — with the engine off or down it still
 * has, because the list is the phone's copy — and the pill belongs to the header in every state, as the artboards draw it
 * (artboard 14, with the engine down, shows it too): it reads «Model» with a dash when the phone holds no model to name.
 */
class ChatHeaderPlanTest {
    private fun plan(state: ChatTabState, conversations: Boolean = false, messages: Boolean = false) =
        ChatHeader.plan(state, hasConversations = conversations, hasMessages = messages)

    @Test fun theEmptyScreenOffersNothingInTheHeader() {
        // The screen that says why there is nothing to chat with (not paired, not reachable, chat off on the computer, no
        // model allowed) keeps its one button in the middle and asks nothing of the header but its shape.
        for (state in listOf(ChatTabState.NOT_PAIRED, ChatTabState.NOT_CONNECTED, ChatTabState.CHAT_OFF, ChatTabState.NO_MODELS)) {
            val p = plan(state)
            assertEquals("$state", ChatHeaderAction.NONE, p.action)
            assertFalse("$state has nothing to act on", p.actionEnabled)
            assertTrue("$state draws the same header, pill included", p.modelPill)
        }
    }

    @Test fun aReadyChatNamesItsModelEvenBeforeTheFirstMessage() {
        // READY with nothing in it: no action, but the pill still says which model will answer.
        val p = plan(ChatTabState.READY)
        assertEquals(ChatHeaderAction.NONE, p.action)
        assertFalse(p.actionEnabled)
        assertTrue("a ready chat says which model answers", p.modelPill)
    }

    @Test fun aReadyChatOpensTheConversationsWhenTheEngineHoldsThem() {
        val p = plan(ChatTabState.READY, conversations = true, messages = true)
        assertEquals(ChatHeaderAction.CONVERSATIONS, p.action)
        assertTrue(p.actionEnabled)
        assertTrue(p.modelPill)
    }

    @Test fun theCachedCopyKeepsOpeningTheListItHoldsWithTheEngineOffOrDown() {
        // KN-01 AC-2: offline and engine down are the same header. The conversations are the phone's own copy, so the
        // action keeps answering, and the pill stays where artboard 14 draws it — reading «Model» with a dash, because the
        // models went with the link.
        for (state in listOf(ChatTabState.NOT_CONNECTED, ChatTabState.CHAT_OFF)) {
            val p = plan(state, conversations = true, messages = true)
            assertEquals("$state", ChatHeaderAction.CONVERSATIONS, p.action)
            assertTrue("$state still opens the copy it holds", p.actionEnabled)
            assertTrue("$state keeps the pill of artboard 14", p.modelPill)
        }
    }

    @Test fun theOfflineStateAndTheChatOffStateShowTheSameHeaderOverTheCachedCopy() {
        assertTrue(ChatOffline.saysEngineDown(ChatTabState.NOT_CONNECTED, hasConversations = true))
        assertEquals(
            plan(ChatTabState.NOT_CONNECTED, conversations = true, messages = true),
            plan(ChatTabState.CHAT_OFF, conversations = true, messages = true),
        )
    }

    @Test fun aDesktopOf01KeepsItsClearAndItsModel() {
        // The engine never sent a list and the one conversation is here: the 0.1 Clear, which is enabled and still shows
        // the model the chat is using.
        val p = plan(ChatTabState.READY, messages = true)
        assertEquals(ChatHeaderAction.CLEAR, p.action)
        assertTrue(p.actionEnabled)
        assertTrue(p.modelPill)
    }

    @Test fun aDesktopOf01ThatIsOfflineKeepsItsClearOverTheMessagesItHolds() {
        // A 0.1 desktop never sends a list, so with the link down the phone says «not connected» and never «engine down»
        // (ChatOffline): the header of that state is the 0.1 Clear over what the phone holds, and the pill stays.
        assertFalse(ChatOffline.saysEngineDown(ChatTabState.NOT_CONNECTED, hasConversations = false))
        val p = plan(ChatTabState.NOT_CONNECTED, messages = true)
        assertEquals(ChatHeaderAction.CLEAR, p.action)
        assertTrue(p.actionEnabled)
        assertTrue(p.modelPill)
    }

    @Test fun thePlanNeverContradictsTheActionRule() {
        for (state in ChatTabState.entries) for (c in listOf(false, true)) for (m in listOf(false, true)) {
            assertEquals("$state, conversations=$c, messages=$m", ChatHeader.action(c, m), ChatHeader.plan(state, c, m).action)
        }
    }

    @Test fun everyStateDrawsThePill() {
        // Every state of the tab (all five) gets a plan, and the header keeps its pill in all of them; the conversation sheet
        // is drawn over the chat and keeps the chat's header. Hiding the pill per state is what this pins against.
        assertEquals(ChatTabState.entries.size, ChatTabState.entries.map { plan(it) }.size)
        assertTrue("one header for all five states", ChatTabState.entries.all { plan(it).modelPill })
    }
}

/**
 * KN-47 S1/S2: the sentence drawn over a cached conversation names the cause the LINK gives it, never the phone's own
 * file. The cache is exactly what outlives a lost link (`AppModel.chatLinkLost`) and what a restart restores
 * (`ChatConversations.restored`), so it cannot decide whether the engine is blamed for what is another thing.
 */
class ChatOfflineTest {
    @Test fun theLinkDownOverTheCachedListNamesTheEngine() {
        // Row 3, and the one state where the sentence is true: the link that carried the engine is gone and the phone
        // still holds its conversations to read. S2 keeps it, so this passes before the fix and after it.
        assertTrue(ChatOffline.saysEngineDown(ChatTabState.NOT_CONNECTED, hasConversations = true))
    }

    @Test fun theLinkUpWithTheChatOffNamesTheComputerInsteadOfTheEngine() {
        // Row 1: the computer does not offer chat and the phone still holds a list to read. The engine is answering.
        assertFalse(ChatOffline.saysEngineDown(ChatTabState.CHAT_OFF, hasConversations = true))
    }

    @Test fun theLinkUpWithNoModelAllowedNamesTheModelInsteadOfTheEngine() {
        // Row 2, the 9 Dec failure: connected, chat offered by the desktop, an empty model list, a cached conversation.
        assertFalse(ChatOffline.saysEngineDown(ChatTabState.NO_MODELS, hasConversations = true))
    }

    @Test fun theCacheAloneNeverDecidesWhoseWordsTheBannerUses() {
        // The other two states of the tab over the same phone file: neither of them names an engine either.
        assertFalse(ChatOffline.saysEngineDown(ChatTabState.NOT_PAIRED, hasConversations = true))
        assertFalse(ChatOffline.saysEngineDown(ChatTabState.READY, hasConversations = true))
    }

    @Test fun aPhoneWithNothingCachedNeverNamesTheEngineWhateverTheLink() {
        // S2's other half and decision (d): with no list the engine's sentence would not be true, so no state uses it —
        // a desktop of 0.1 with the link down keeps the words it always had, before the fix and after it.
        for (state in ChatTabState.entries) {
            assertFalse("$state with nothing cached", ChatOffline.saysEngineDown(state, hasConversations = false))
        }
    }
}

class BarFitTest {
    private val labels = listOf("Home", "Chat", "Settings")

    @Test fun threeLabelsFitOnTheAverageAndOnTheNarrowestPhoneAtLargeFonts() {
        for (width in listOf(360, 392, 411, 432)) for (scale in listOf(1.0, 1.15, 1.3)) {
            assertTrue("width $width dp, font scale $scale", BarFit.fits(width, labels, scale))
        }
    }

    @Test fun theLongestLabelIsTheOneThatDecidesAndStillFitsAt360DpAtOnePointThree() {
        val w = BarFit.itemWidthDp(360, 3)
        assertTrue(BarFit.labelWidthDp("Settings", 1.3) <= w)
        assertTrue("room to spare at 1.3x", w - BarFit.labelWidthDp("Settings", 1.3) > 10)
    }

    @Test fun theCheckCanFailSoItMeansSomething() {
        assertFalse(BarFit.fits(360, labels, 3.0))
        assertFalse(BarFit.fits(200, labels, 1.0))
    }

    @Test fun moreTabsWouldNotFitAtLargeFonts() {
        assertFalse(BarFit.fits(360, labels + listOf("History", "Gallery"), 1.3))
    }

    /** KN-22 S1: the bar has four items now, and every label still has to make it on one line at the largest font. */
    private val fourLabels = listOf("Home", "Agents", "Chat", "Settings")
    private val fourLabelsEs = listOf("Inicio", "Agents", "Chat", "Ajustes")
    private val phones = listOf(360, 392, 411, 432)

    @Test fun theFourLabelsFitOnEveryReferencePhoneAtLargeFonts() {
        for (width in phones) for (scale in listOf(1.0, 1.15, 1.3)) {
            assertTrue("width $width dp, font scale $scale", BarFit.fits(width, fourLabels, scale))
        }
    }

    @Test fun theFourLabelsFitInSpanishToo() {
        for (width in phones) for (scale in listOf(1.0, 1.15, 1.3)) {
            assertTrue("width $width dp, font scale $scale", BarFit.fits(width, fourLabelsEs, scale))
        }
    }

    @Test fun theFourTabsShareTheBarAndTheLongestLabelHasRoom() {
        assertEquals(72.0, BarFit.itemWidthDp(360, 4), 0.5)
        assertTrue(BarFit.labelWidthDp("Settings", 1.3) <= BarFit.itemWidthDp(360, 4))
        assertTrue("room to spare at 1.0x", BarFit.itemWidthDp(360, 4) - BarFit.labelWidthDp("Settings", 1.0) > 6)
    }

    @Test fun fourItemsAreStillCaughtWhenTheyCannotFit() {
        assertFalse(BarFit.fits(320, fourLabels, 2.0))
        assertFalse(BarFit.fits(360, fourLabels + listOf("More"), 1.3))
    }
}

/** Guards for the Chat tab's screens and the bar (Compose cannot be rendered in a JVM test, so these read the sources). */
class ChatTabSourceTest {
    private fun src(name: String) = File("src/main/kotlin/com/kenai/android/$name").readText()
    private val chat get() = src("ui/ChatScreen.kt")
    private val bar get() = src("ui/BottomBar.kt")
    private val strings get() = File("src/main/res/values/strings.xml").readText()

    @Test fun theBarKeepsEveryLabelOnOneLineAndGrowsWithTheFont() {
        assertTrue(bar.contains("maxLines = 1, softWrap = false"))
        assertTrue(bar.contains("height(IntrinsicSize.Min).heightIn(min = 64.dp)"))
        assertTrue(bar.contains("BarFit.ITEM_SIDE_PADDING_DP"))
        assertTrue(Regex("""BAR_SIDE_MARGIN_DP\s*=\s*24""").containsMatchIn(src("core/ChatTab.kt")) && bar.contains("padding(horizontal = 24.dp)"))
    }

    @Test fun theChatScreenShowsAnEmptyStateWhenThereIsNothingToChatWithOrRead() {
        // KN-01 AC-2: once the phone holds the engine's list there is always something to read, so the copy of the chat is
        // shown instead of the empty state, with the reason above it.
        assertTrue(chat.contains("if (tabState != ChatTabState.READY && !model.chatHasConversations && messages.isEmpty())"))
        assertTrue(chat.contains("ChatEmpty(model, tabState, headerPlan, onHome, onSettings)"))
        assertTrue("a sleeping Kenai", chat.contains("BotState.SLEEPING"))
    }

    @Test fun anExistingConversationStaysReadableWithTheReasonAboveIt() {
        assertTrue(chat.contains("chatStateTitle(tabState)") && chat.contains("chatStateBody(tabState)"))
        assertTrue("it cannot be sent to while unavailable, which the composer's own rule decides", chat.contains("ChatComposer.plan("))
    }

    @Test fun theWordsAreTheRequestedOnesAndNoRawErrorOrSecretIsInThem() {
        assertTrue(strings.contains("Not connected"))
        assertTrue(strings.contains("Chat is off on your computer"))
        assertTrue(strings.contains("Your computer has no model allowed for the phone yet"))
        assertTrue(strings.contains("On your computer open Koda &gt; Settings &gt; Android phone, turn on"))
        assertTrue(strings.contains("Let the phone chat with my AI providers"))
        assertTrue(strings.contains("tick a model"))
        val body = Regex("""<string name="chat_(off|nomodel)[a-z_]*">([^<]*)</string>""").findAll(strings).map { it.groupValues[2].lowercase() }.toList()
        for (b in body) for (bad in listOf("token", "key=", "exception", "error:", "http", "sha")) assertFalse("'$b' mentions $bad", b.contains(bad))
    }

    @Test fun theModelStatePicksTheScreen() {
        assertTrue(src("app/AppModel.kt").contains("val chatTabState: ChatTabState get() = ChatTab.state("))
    }

    @Test fun theHeaderOpensTheListWhenTheEngineHasConversationsAndKeepsClearOtherwise() {
        // The 0.1 Clear promises the computer forgets the conversation, which only stays true while the engine has no
        // conversations: with a list the header opens it instead, so no reachable word promises a deletion that no
        // longer happens (DESIGN Q3: the delete is its own button, asking «irreversible» first).
        assertEquals(ChatHeaderAction.CONVERSATIONS, ChatHeader.action(hasConversations = true, hasMessages = true))
        assertEquals(ChatHeaderAction.CONVERSATIONS, ChatHeader.action(hasConversations = true, hasMessages = false))
        assertEquals(ChatHeaderAction.CLEAR, ChatHeader.action(hasConversations = false, hasMessages = true))
        assertEquals(ChatHeaderAction.NONE, ChatHeader.action(hasConversations = false, hasMessages = false))
    }

    @Test fun withTheEngineOffTheCachedChatIsReadAndTheWordsNameTheEngine() {
        // KN-01 AC-2 and KN-47 S1/S2: once the phone holds the engine's conversations the copy of the chat is read rather
        // than hidden behind the empty state, and the reason drawn above it is the state's own words whenever the link is
        // up. «Tu motor no responde» is the sentence of the one row where the link is down, which is what this pins: the
        // cache alone never picks it (the 9 Dec failure), and the banner asks that rule with the state in hand.
        assertTrue(
            "the link down over the cached list is the engine's sentence",
            ChatOffline.saysEngineDown(ChatTabState.NOT_CONNECTED, hasConversations = true),
        )
        assertFalse(
            "the same cache with the link up is not",
            ChatOffline.saysEngineDown(ChatTabState.NO_MODELS, hasConversations = true),
        )
        assertFalse(
            "a desktop with no list is not called an engine",
            ChatOffline.saysEngineDown(ChatTabState.NOT_CONNECTED, hasConversations = false),
        )
        val ui = src("ui/ChatScreen.kt")
        assertTrue("the banner asks it with the state and the cache", ui.contains("ChatOffline.saysEngineDown(tabState, model.chatHasConversations)"))
        assertTrue("and otherwise draws the state's own words", ui.contains("else chatStateTitle(tabState)") && ui.contains("else chatStateBody(tabState)"))
        // S1's two rows are answered by the catalogue pair the empty state already draws, by name, so the banner cannot be
        // pointed at a sentence of its own for either cause.
        val named = R.string::class.java.declaredFields.associate { it.getInt(null) to it.name }
        assertEquals("chat open on the computer but not offered", "chat_off_title", named[chatStateTitle(ChatTabState.CHAT_OFF)])
        assertEquals("offered with no model allowed", "chat_nomodel_title", named[chatStateTitle(ChatTabState.NO_MODELS)])
        // The engine's words stay reachable, but only as the `engineDown` half of that one choice, never as a branch of
        // their own on some other cause.
        val titleLine = ui.lines().filter { it.contains("R.string.chat_engine_down_title") }
        val bodyLine = ui.lines().filter { it.contains("R.string.chat_engine_down_body") }
        assertEquals("exactly one place chooses the engine's title: $titleLine", 1, titleLine.size)
        assertEquals("exactly one place chooses the engine's body: $bodyLine", 1, bodyLine.size)
        assertTrue(titleLine.single(), titleLine.single().contains("if (engineDown)"))
        assertTrue(bodyLine.single(), bodyLine.single().contains("if (engineDown)"))
        assertTrue("the cached list still opens with the engine off", ui.contains("!model.chatHasConversations"))
        assertTrue("creating waits for the engine", ui.contains("enabled = model.chatAvailable, onDark = true"))
        // Deleting is a frame the engine has to take, so the drawer asks the rule with the engine's availability and whether a
        // turn is running in hand (ChatDrawer.actions, behaviour-tested in ChatDrawerTest) instead of taking the decision
        // inline as the sheet did. Pinned by intent, not by the signature of the call it happens to be today.
        val drawer = ui.substringAfter("private fun ConversationsDrawer(").substringBefore("@Composable")
        assertTrue(
            "deleting too",
            drawer.contains("ChatDrawer.actions(") && drawer.contains("model.chatAvailable") && drawer.contains("model.chatBusy"),
        )
    }

    @Test fun homeNoLongerHasAChatEntryAndThereIsNoUnreadDotToKeep() {        val main = src("MainActivity.kt")
        assertFalse(main.contains("AskBar") || main.contains("ChatEntry"))
        assertFalse(File("src/main").walkTopDown().filter { it.isFile && it.extension == "kt" }.any { Regex("""\bunread\b""", RegexOption.IGNORE_CASE).containsMatchIn(it.readText()) })
    }
}
