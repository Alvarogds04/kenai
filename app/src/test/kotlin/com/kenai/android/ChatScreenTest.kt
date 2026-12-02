package com.kenai.android

import com.kenai.android.core.ChatReasons
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source-level guards for the Chat screen (Compose cannot be rendered in a JVM test). */
class ChatScreenTest {
    private fun src(name: String) = File("src/main/kotlin/com/kenai/android/$name").readText()
    private val strings get() = File("src/main/res/values/strings.xml").readText()

    /** The drawer's own body: from its declaration to the next composable, so guards cannot match a neighbour's code. */
    private fun drawerBody() =
        src("ui/ChatScreen.kt").substringAfter("private fun ConversationsDrawer(").substringBefore("@Composable")

    /** One row's body, from its declaration to the next composable. */
    private fun rowBody() = src("ui/ChatScreen.kt").substringAfter("private fun DrawerRow(").substringBefore("@Composable")

    @Test fun everyReasonCodeHasAnEnglishSentence() {
        for (code in ChatReasons.KNOWN) assertTrue("chat_err_$code", strings.contains("name=\"chat_err_$code\""))
        assertEquals("internal", ChatReasons.key("something-new"))
        assertEquals("internal", ChatReasons.key(null))
        assertEquals("rate", ChatReasons.key("rate"))
    }

    @Test fun theScreenMapsEveryKnownReasonToItsSentence() {
        val ui = src("ui/ChatScreen.kt")
        for (code in ChatReasons.KNOWN.filter { it != "internal" }) assertTrue("reason $code", ui.contains("\"$code\" -> R.string.chat_err_$code"))
    }

    @Test fun noKeyIsEverHandledHere() {
        val ui = src("ui/ChatScreen.kt")
        // KN-19 (S3): the API-key notice left the chat, so neither the call site nor the key is shipped.
        assertFalse(ui.contains("R.string.chat_note"))
        assertFalse(strings.contains("name=\"chat_note\""))
        // the phone has no key, address or provider call of its own
        for (word in listOf("api-key", "apiKey", "Authorization", "https://")) assertFalse(word, ui.contains(word))
    }

    @Test fun clearAsksFirstAndTellsTheComputerToForget() {
        val ui = src("ui/ChatScreen.kt")
        assertTrue(ui.contains("AlertDialog"))
        assertTrue(ui.contains("model.chatClear()"))
        assertTrue(src("app/AppModel.kt").contains("chatBackend.reset()"))
    }

    @Test fun theChatHasOneComposerUsedByEveryStateThatShowsOne() {
        // KN-20 S1: one composer in the file, called once from the column every state draws (ready, offline, engine down and
        // a cached conversation are that same column), so no state can carry a copy of its own. The empty screen has nothing
        // to write to, so it draws none, and the sheet opens over the chat, so it composes none either.
        val ui = src("ui/ChatScreen.kt")
        assertEquals("exactly one composer", 1, Regex("""private fun Composer\(""").findAll(ui).count())
        assertEquals("one declaration and one call site", 2, Regex("""\bComposer\(""").findAll(ui).count())
        val chat = ui.substringAfter("fun ChatScreen(").substringBefore("private fun ConversationsDrawer(")
        assertTrue("the states that show it all reach that one", chat.contains("Composer("))
        val empty = ui.substringAfter("private fun ChatEmpty(").substringBefore("fun ChatScreen(")
        assertFalse("the empty screen has nothing to write to", empty.contains("Composer("))
        val drawer = ui.substringAfter("private fun ConversationsDrawer(").substringBefore("@Composable")
        assertFalse(drawer.contains("Composer("))
    }

    @Test fun theComposerTakesItsDecisionsFromTheOneRule() {
        // The composer no longer decides by itself: whether the field and the circle answer, what the field hints and what
        // is said underneath are ChatComposer.plan's, which says it once for every state (ChatComposerStateTest pins each).
        val ui = src("ui/ChatScreen.kt")
        val composer = ui.substringAfter("private fun Composer(").substringBefore("@Composable")
        assertTrue("it asks the rule", composer.contains("ChatComposer.plan("))
        assertFalse("the decision is not taken again here", composer.contains("model.chatAvailable"))
        assertTrue("the field answers as the rule says", composer.contains("enabled = plan.fieldEnabled"))
        assertTrue("the circle too", composer.contains("clickable(enabled = plan.send"))
        assertTrue("Stop stands in the circle while an answer runs", composer.contains("if (plan.stop)"))
        assertTrue("the hint is the rule's", composer.contains("when (plan.hint)"))
        assertTrue("and so is the sentence under it", composer.contains("when (plan.note)"))
        assertTrue("a count is not an error", composer.contains("plan.note == ComposerNote.COUNT"))
        assertTrue("the field never cuts the words at the limit by itself", composer.contains("ChatComposer.accepted("))
        assertTrue("a refused send keeps the draft by the same rule", ui.contains("ChatComposer.draftAfterSend("))
    }

    @Test fun theScreenListsTheEngineSConversationsAndOpensThem() {
        // KN-01: opening the Chat shows the engine's list, a row opens that conversation, and one button creates another.
        val ui = src("ui/ChatScreen.kt")
        assertTrue("the list is drawn", ui.contains("model.chatConversationList"))
        assertTrue("a row opens it", ui.contains("model.chatOpenConversation("))
        assertTrue("there is a way to create one", ui.contains("model.chatNewConversation()"))
        assertTrue("the list only exists when the engine has conversations", ui.contains("model.chatHasConversations"))
        assertTrue("a title the engine left blank still reads", ui.contains("R.string.chat_conversations_new"))
    }

    @Test fun deletingAConversationAsksFirstAndSaysItIsIrreversible() {
        // DESIGN Q3/Q11: the one destructive frame on the front. The user is asked, the question says it is
        // irreversible in both languages, and only then is the engine told.
        val ui = src("ui/ChatScreen.kt")
        assertTrue("the confirmation exists", ui.contains("AlertDialog"))
        assertTrue("it uses the irreversible sentence", ui.contains("R.string.chat_conversations_delete_body"))
        assertTrue("and only then deletes", ui.contains("model.chatDeleteConversation("))
        for (file in listOf("res/values/strings.xml", "res/values-es/strings.xml")) {
            assertTrue("$file must say irreversible", File("src/main/$file").readText().contains("irreversible"))
        }
        for (file in listOf("../i18n/app-strings.json", "../i18n/app-strings.es.json")) {
            assertTrue("$file must say irreversible", File(file).readText().contains("irreversible"))
        }
    }

    @Test fun theChatHasOneHeaderUsedByEveryStateAndConversationsIsAnIconWithItsWords() {
        // KN-20 S1: one header composable, built once (`ScreenTitle` appears nowhere else in the file), drawn by the empty
        // screen and by the chat itself: the five states cannot drift apart again. «Conversaciones» is an icon whose words
        // live in its contentDescription, and the model pill is part of the header, not of the composer.
        val ui = src("ui/ChatScreen.kt")
        assertEquals("exactly one header", 1, Regex("""ScreenTitle\(""").findAll(ui).count())
        assertEquals("one declaration and two screens drawing it", 3, Regex("""\bChatTopBar\(""").findAll(ui).count())
        val header = ui.substringAfter("private fun ChatTopBar(").substringBefore("@Composable")
        assertTrue("the action comes from the rule", header.contains("plan.action"))
        assertTrue("its words are the contentDescription", header.contains("contentDescription = words"))
        assertTrue(header.contains("R.string.chat_conversations"))
        assertTrue("an icon, not a text button", header.contains("KenaiIcon(IconKind.LIST"))
        assertFalse("the list glyph is not the Agents tab's icon, which is on screen too", header.contains("IconKind.AGENTS"))
        assertTrue("the pill is part of the header in every state, as artboard 14 draws it", header.contains("if (plan.modelPill) ModelChip(model)"))
        assertTrue("the pill belongs to the header", header.contains("ModelChip(model)"))
        assertFalse("and not to the composer", ui.substringAfter("private fun Composer(").substringBefore("@Composable").contains("ModelChip("))
    }

    @Test fun everyChatStateReachesThatHeaderAndTheDrawerComposesNoneOfItsOwn() {
        val ui = src("ui/ChatScreen.kt")
        val empty = ui.substringAfter("private fun ChatEmpty(").substringBefore("@Composable")
        assertTrue("the empty screen", empty.contains("ChatTopBar("))
        val chat = ui.substringAfter("fun ChatScreen(").substringBefore("private fun ConversationsDrawer(")
        assertTrue("the ready chat, the offline copy and the engine-down copy are this one", chat.contains("ChatTopBar("))
        // The drawer opens over the chat (artboard 10 draws it over the header and the composer), so its state's header is
        // the chat's: it must not compose a second one.
        val drawer = ui.substringAfter("private fun ConversationsDrawer(").substringBefore("@Composable")
        assertFalse(drawer.contains("ScreenTitle("))
        assertFalse(drawer.contains("ChatTopBar("))
        assertFalse(drawer.contains("ModelChip("))
    }

    @Test fun theConversationsAreTheArtboardsDrawerReachedFromTheHeaderIcon() {
        // KN-20 S2: the header's «Conversaciones» icon opens the drawer of artboard 10, and the drawer replaces the sheet
        // instead of living beside it, so there is one list on this screen and nothing left to drift from it.
        val ui = src("ui/ChatScreen.kt")
        assertEquals("exactly one drawer", 1, Regex("""private fun ConversationsDrawer\(""").findAll(ui).count())
        assertEquals("one declaration and one call site", 2, Regex("""\bConversationsDrawer\(""").findAll(ui).count())
        assertFalse("the sheet it replaces is gone, not kept beside it", ui.contains("ConversationsSheet"))
        val chat = ui.substringAfter("fun ChatScreen(").substringBefore("private fun ConversationsDrawer(")
        assertTrue("the header's one action opens it", chat.contains("onConversations = {"))
        assertTrue("the drawer opens from that action", chat.contains("drawer = drawer.opened()"))
        // And where it may open is the rule's too (ChatDrawer.opensOn, ChatDrawerTest), not a second opinion taken here.
        assertTrue("it opens where ChatDrawer says", chat.contains("ChatDrawer.opensOn(headerPlan.action)"))
        assertTrue("it is drawn while it is open", chat.contains("if (drawer.open)") && chat.contains("ConversationsDrawer("))
        assertTrue("and it starts closed", chat.contains("mutableStateOf(ChatDrawer.State())"))
    }

    @Test fun theDrawerPaintsTheRulesOfChatDrawerAndDecidesNothingOfItsOwn() {
        // Every rule the drawer needs is ChatDrawer's (behaviour-tested in ChatDrawerTest): the four groups, the search over
        // what the phone holds, the row to highlight, what a long press may offer and the footer's targets. What the ui adds
        // is the drawing and the words.
        val drawer = drawerBody()
        assertTrue("the groups and the search come from the rule", drawer.contains("state.rows("))
        assertTrue("the highlighted row is the rule's", drawer.contains("ChatDrawer.selected("))
        assertTrue("what may be deleted is the rule's", drawer.contains("ChatDrawer.actions("))
        assertTrue("the footer rows are the rule's", drawer.contains("ChatDrawer.footer()"))
        assertTrue("and so is where each one leads", drawer.contains("ChatDrawer.target("))
        assertTrue("the phone's own identity is classified by the rule", drawer.contains("ChatDrawer.identity("))
        assertTrue("including the avatar's letter", drawer.contains("ChatDrawer.initial("))
        assertFalse("the drawer never decides for itself", drawer.contains("model.canDeleteConversation("))
        assertTrue("the chat's own rows open through the model", drawer.contains("model.chatOpenConversation("))
    }

    @Test fun theDrawerDrawsTheArtboardsTenParts() {
        val ui = src("ui/ChatScreen.kt")
        val drawer = drawerBody()
        assertTrue("«Nuevo chat» on top", drawer.contains("R.string.chat_drawer_new"))
        assertTrue("the search field", drawer.contains("R.string.chat_search_hint"))
        assertTrue("and what it says with no match", drawer.contains("R.string.chat_search_none"))
        assertTrue("a label per date group", ui.contains("fun chatGroupLabel("))
        for (label in listOf("chat_drawer_today", "chat_drawer_yesterday", "chat_drawer_last7", "chat_drawer_older")) {
            assertTrue(label, ui.contains("R.string.$label"))
        }
        assertTrue("one line with an ellipsis", drawer.contains("maxLines = 1") && drawer.contains("TextOverflow.Ellipsis"))
        assertTrue("the title artboard 10 draws, «Chats»", drawer.contains("R.string.chat_drawer_title"))
        assertTrue("Ajustes at the bottom", drawer.contains("R.string.settings_title"))
        assertTrue("and the profile with it", drawer.contains("R.string.chat_drawer_profile"))
    }

    @Test fun theDrawerSpeaksToTalkBackThroughTheCatalogue() {
        // S2 draws an icon and an avatar letter: whatever is not a word on screen is said from the string catalogue.
        val drawer = drawerBody()
        assertTrue("the close icon", drawer.contains("R.string.chat_conversations_close"))
        assertTrue("the settings row", drawer.contains("R.string.settings_title"))
        assertTrue("the profile row is named", drawer.contains("R.string.chat_drawer_profile"))
        assertEquals("three sayings in the drawer, all from the catalogue", 3, Regex("""contentDescription = """).findAll(drawer).count())
        // A full-screen overlay is a pane of its own: TalkBack announces the drawer it just entered, in the catalogue's words
        // (artboard 10 labels the aside «Conversaciones»).
        assertTrue("the drawer names its pane", drawer.contains("paneTitle = "))
        assertTrue("in the catalogue's words", drawer.contains("stringResource(R.string.chat_conversations)"))
        val row = rowBody()
        assertTrue("the active row says it is active", row.contains("R.string.chat_drawer_active"))
        assertTrue("the row's delete names the row it deletes", row.contains("R.string.chat_drawer_delete_row"))
        assertTrue("and it is said, not only drawn", row.contains("contentDescription = deleteWords"))
    }

    @Test fun theDrawerIsDarkInBothThemesSoItsOwnTokensResolveThere() {
        // B1: the panel is the artboard's near-black in both themes, so every token inside must resolve to its dark value —
        // the sheet wrapped its content in AlwaysDark for the same reason. Read inside it, `tokens()` is Tokens.DARK and the
        // title, the group labels, the footer, the ✕ and the search field stay readable on the light theme too.
        val drawer = drawerBody()
        assertTrue("the panel is the artboards near-black", drawer.contains("background(Color(IslandSurface.HERO))"))
        val dark = drawer.indexOf("AlwaysDark {")
        assertTrue("its content is wrapped in AlwaysDark", dark >= 0)
        assertTrue(
            "and every token is read inside that wrapper, not before it",
            drawer.indexOf("val t = tokens()") > dark,
        )
    }

    @Test fun aTapOnTheDrawersOwnBodyNeverFallsThroughToTheScrimBehindIt() {
        // B2: the scrim closes the drawer, and the panel's title, padding, divider and footer gaps answer no tap of their own,
        // so without swallowing the gesture a tap there would reach the scrim and close the drawer under the finger.
        val drawer = drawerBody()
        // The gesture has to sit on the panel itself: the scrim is the one thing that must keep receiving taps.
        val panel = drawer.substringAfter("background(Color(IslandSurface.HERO))").substringBefore(".padding(vertical = 8.dp)")
        assertTrue("the panel keeps its own taps", panel.contains("pointerInput(Unit) { detectTapGestures { } }"))
    }

    @Test fun theDeleteRuleIsAskedAboutTheRowTheEngineHasOpenNotTheHighlightedOne() {
        // M1: the highlight is ChatDrawer.selected (the list's `open` flag), but while a turn runs the list holds that flag
        // back (ChatConversations.onList), so the row that is answering can be another one. The delete frame is judged on the
        // id AppModel.chatDeleteConversation refuses on — model.chatOpenId — and that is what the rule must be given.
        val drawer = drawerBody()
        assertTrue("the rule is asked with the engine's own open id", drawer.contains("ChatDrawer.actions(c.id, model.chatOpenId,"))
        assertFalse("never with the highlighted row", Regex("""ChatDrawer\.actions\(c\.id, openId\b""").containsMatchIn(drawer))
        assertTrue(
            "which is what the highlight alone uses",
            drawer.contains("ChatDrawer.selected(") && drawer.contains("active = c.id == highlighted"),
        )
    }

    @Test fun renameAndTheLongPressMenuAreTheNextUnitNotThisOne() {
        // Honest slice boundary: T4/S3 (rename, and the in-place menu on a long press) is WU3b. Until then the drawer has no
        // rename affordance and no long press, and delete stays the row's own word with the same confirmation as before.
        for (body in listOf(drawerBody(), rowBody())) {
            assertFalse("no long press yet", body.contains("onLongClick"))
            assertFalse("no rename yet", body.contains("rename") || body.contains("Renombrar"))
        }
        assertFalse("and no string for it", File("../i18n/app-strings.es.json").readText().contains("chat_drawer_rename"))
        assertTrue("delete is still the row's word", rowBody().contains("R.string.chat_conversations_delete)"))
        assertTrue(
            "and it still asks first, in the one dialog the screen already had",
            src("ui/ChatScreen.kt").contains("R.string.chat_conversations_delete_body"),
        )
    }

    @Test fun aMessageNamesItsConversationAndADeletionDropsThePhoneSCopy() {
        // Q11: what the phone held for a deleted conversation goes with it, and a message says which one it belongs to.
        val model = src("app/AppModel.kt")
        assertTrue("the send names the open conversation", model.contains("chatBackend.send(sent.id, sent.model, sent.text, chatOpenId)"))
        assertTrue("a deletion is applied to the phone's copy", model.contains("conversations.onDeleted("))
        assertTrue("a list is applied to the phone's copy", model.contains("conversations.onList("))
        assertTrue("a new computer starts from nothing", model.contains("conversations.reset()"))
        // The header's rule itself is behaviour-tested in ChatTabTest (`ChatHeader.action`), not by this text.
        assertTrue("the screen asks the rule which shape the header has", src("ui/ChatScreen.kt").contains("ChatHeader.plan("))
    }
}
