package com.kenai.android

import com.kenai.android.core.ChatReasons
import com.kenai.android.core.MessageAction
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

    @Test fun theChatsTextComesFromTheOneChatTextToken() {
        // KN-20 S5: one choice (Pequeño · Normal · Grande) for every chat screen at once, so the screen reads it from the
        // settings once and draws the chat's body and code steps from that one token. No message surface keeps a size of
        // its own: the user's bubble, the Markdown around it, its tables, its inline code and its fenced blocks all move
        // together. What is drawn at the app's own scale by its own artboard — the header's title and pill, the composer's
        // field and hint, the drawer's rows and labels, and the failure line — is deliberately not here (see the report).
        val ui = src("ui/ChatScreen.kt")
        assertTrue("the screen reads the user's choice", ui.contains("model.settings.chatTextSize"))
        val bubble = ui.substringAfter("private fun Bubble(").substringBefore("/** The three dots")
        assertFalse("the bubble is not the app's body any more", bubble.contains("TypeScale.BODY"))
        assertTrue("it reads the chat's body token", bubble.contains(".body.style("))
        val md = ui.substringAfter("private fun MarkdownText(").substringBefore("private fun TableRow(")
        assertFalse("no Markdown surface keeps the app's body", md.contains("TypeScale.BODY"))
        assertFalse("and the message's code is not the app's mono step", md.contains("TypeScale.MONO"))
        assertTrue("paragraphs, lists and tables read the chat body", md.contains("val body = size.body.style("))
        assertTrue("fenced blocks read the chat's code step", md.contains("val codeStyle = size.code.style("))
        assertTrue("and so does inline code", md.contains("codeSize = size.code.sizeSp.sp"))
        // One size, one place: the only size written here is the inline code's step over the body, read from the same token.
        assertEquals("one size is written, and it is the code step", 1, Regex("""fontSize\s*=""").findAll(ui).count())
        assertFalse("no literal sp anywhere in the chat", Regex("""fontSize\s*=\s*\d""").containsMatchIn(ui))
    }

    @Test fun aMessagesActionsAreIconsWithTheirWordsAndNoTextButton() {
        // KN-20 S4 (artboard 12): copy, copy code and share are round icon buttons in the message's own row, never words,
        // each saying its words from the catalogue and each a full 48 dp target under a 20 dp glyph. Which of them a
        // message offers, and in what order, is ChatActions' rule (behaviour-tested in ChatActionsTest); the screen paints
        // the answer and decides nothing. Selection needs no button: the text itself is the SelectionContainer around it.
        val ui = src("ui/ChatScreen.kt")
        val row = ui.substringAfter("private fun MessageActions(").substringBefore("/** The three dots")
        assertTrue("the actions come from the rule", row.contains("ChatActions.actions(m)"))
        assertTrue("each one is an icon", row.contains("MessageActionIcon("))
        assertTrue("named by the catalogue and not by a literal", row.contains("stringResource(messageActionWords(action))"))
        assertTrue("its words are the contentDescription", row.contains("contentDescription = words"))
        assertTrue("a finger gets 48 dp under the 20 dp glyph", row.contains("Spacing.MIN_TOUCH"))
        assertTrue("the artboard's round button", row.contains("clip(CircleShape)"))
        assertFalse("no text button is left", Regex("""\bText\(\s*stringResource""").containsMatchIn(row))
        assertFalse("and the screen never decides what the rule decides", row.contains("ChatActions.codeBlocks("))
        // Every action of the rule has a glyph and a word, so a new one cannot ship half drawn.
        val icons = src("ui/DesignIcons.kt")
        for (a in MessageAction.entries) {
            assertTrue("$a has a glyph", icons.contains("MessageAction.$a ->"))
            assertTrue("$a has words in the chat", ui.contains("MessageAction.$a -> R.string.chat_"))
        }
    }

    @Test fun theScreenListsTheEngineSConversationsAndOpensThem() {
        // KN-01: opening the Chat shows the engine's list, a row opens that conversation, and one button creates another.
        val ui = src("ui/ChatScreen.kt")
        assertTrue("the list is drawn", ui.contains("model.chatTitledConversations"))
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
        // Every saying is a word from the catalogue: no literal is ever put in a contentDescription here.
        assertFalse(
            "no hand-written saying in the drawer",
            Regex("""contentDescription = "[^$]""").containsMatchIn(drawer),
        )
        // A full-screen overlay is a pane of its own: TalkBack announces the drawer it just entered, in the catalogue's words
        // (artboard 10 labels the aside «Conversaciones»).
        assertTrue("the drawer names its pane", drawer.contains("paneTitle = "))
        assertTrue("in the catalogue's words", drawer.contains("stringResource(R.string.chat_conversations)"))
        val row = rowBody()
        assertTrue("the active row says it is active", row.contains("R.string.chat_drawer_active"))
        assertTrue("the row's menu says it is there", row.contains("R.string.chat_drawer_options"))
        assertTrue("the menu's delete names the row it deletes", row.contains("R.string.chat_drawer_delete_row"))
        assertTrue("and the menu's rename does too", row.contains("R.string.chat_drawer_rename_row"))
        assertTrue("and they are said, not only drawn", row.contains("contentDescription = deleteRowWords"))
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
        // The row's menu is a popup: it takes the panel's own colour instead of the theme's, or the light theme would put the
        // drawer's near-white words on a near-white menu.
        assertTrue("the menu is the panel's colour", rowBody().contains("containerColor = t.panel2.c()"))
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
        assertTrue(
            "the rule is asked with the engine's own open id",
            Regex("""ChatDrawer\.actions\(\s*c\.id, model\.chatOpenId,""").containsMatchIn(drawer),
        )
        assertFalse("never with the highlighted row", Regex("""ChatDrawer\.actions\(\s*c\.id, openId\b""").containsMatchIn(drawer))
        assertTrue(
            "which is what the highlight alone uses",
            drawer.contains("ChatDrawer.selected(") && drawer.contains("active = c.id == highlighted"),
        )
    }

    @Test fun theCopyNamesItsComputerBeforeTheListIsWrittenIntoIt() {
        // The order is the whole point: onList writes the file at once (ChatConversations.changed -> persist), so naming the
        // computer after it leaves a window where the file holds this computer's rows and names nobody — and a process killed
        // there drops the same computer's copy on the next start. Name it first (a copy that names nobody is adopted first),
        // apply second — and both for the computer the link that sent the list talks to, not whichever is paired by then.
        val block = src("app/AppModel.kt")
            .substringAfter("private fun onConversations(")
            .substringBefore("private fun onConversationDeleted(")
        val adopting = block.indexOf("conversations.adopting(binding.pairing)")
        val adopted = block.indexOf("adoptCachedCopy(binding.pairing)")
        val onList = block.indexOf("conversations.onList(")
        assertTrue("all three are in the list handler", adopting >= 0 && adopted >= 0 && onList >= 0)
        assertTrue("an unowned copy is adopted before the list is applied and written", adopted < onList)
        assertTrue("the computer is recorded before the list is applied and written", adopting < onList)
    }

    @Test fun theCachedCopyIsShownOnlyToTheComputerItCameFrom() {
        // BLK-1: the engine's conversation ids restart at c0 on every computer, so a copy loaded from another computer's run
        // would be drawn as this one's conversations — and a rename would land under this computer for that id. The copy
        // names the computer it came from, is shown only to it, is dropped the moment another one comes into force (written
        // away at once, so a process killed before that computer's first list cannot resurrect it), and a copy that names
        // nobody is shown to nobody.
        val model = src("app/AppModel.kt")
        assertTrue("the copy is checked against the computer in force", model.contains("conversations.belongsTo("))
        assertTrue("as soon as one comes into force", model.contains("adoptCachedCopy("))
        assertTrue("and a list records whose copy it is", model.contains("conversations.adopting("))
        val store = src("core/ChatConversations.kt")
        assertTrue("the rule lives with the copy", store.contains("fun belongsTo("))
        assertTrue("and the file names the computer", store.contains("pairing"))
        val cache = src("core/ChatCache.kt")
        assertTrue("in the file too", cache.contains("pairing"))
    }

    @Test fun aLongPressOnADrawerRowOpensRenameAndDeleteInPlace() {
        // KN-20 S3 (artboard 10): the row's own menu, with Renombrar and Borrar, opened by keeping the row pressed, and no
        // dialog between the long press and the menu — what the artboard draws is the menu itself.
        val row = rowBody()
        assertTrue("the row answers a long press", row.contains("onLongClick = onLongPress"))
        assertTrue("the menu is the row's own, in place", row.contains("DropdownMenu("))
        assertTrue("«Renombrar» comes from the catalogue", row.contains("R.string.chat_drawer_rename"))
        assertTrue("and Borrar is the word the confirmation already uses", row.contains("R.string.chat_conversations_delete"))
        assertTrue("delete is offered exactly where the rule allows it", row.contains("enabled = actions.delete"))
        // m5: rename is this phone's own, but only a computer in force can keep a title, so it is gated exactly like delete
        // where there is nowhere to keep it — dimmed, not a ✓ that silently does nothing.
        assertTrue("rename is gated by whether a title can be kept", row.contains("enabled = actions.rename"))
        assertTrue("and the rule is asked with that", drawerBody().contains("model.chatKeepsTitles"))
        assertTrue("the long press opens it through the drawer's own state", drawerBody().contains("state.menuOn("))
        assertTrue("the row says its menu is there", row.contains("R.string.chat_drawer_options"))
    }

    @Test fun renamingHappensInsideTheRowAndOnlyThisPhoneKeepsTheTitle() {
        // S3 and the finding behind it: the link has chatDelete and **no rename frame**, so a new title is never sent. It is
        // kept in the phone's own store (core/ChatTitles.kt), belonging to the computer that owns the conversation, laid over
        // the engine's title where there is one, and the drawer paints and searches the result.
        val drawer = drawerBody()
        assertTrue("the row itself becomes the field, with no dialog", drawer.contains("RenameRow("))
        assertTrue("it starts from the title on screen", drawer.contains("state.renamingFrom("))
        assertTrue("a keystroke is the drawer's state, not the screen's", drawer.contains("state.drafted("))
        assertTrue("the finished title goes to the phone's own store", src("ui/ChatScreen.kt").contains("model.chatRenameConversation("))
        val model = src("app/AppModel.kt")
        assertTrue("which is the settings, kept for the computer in force", model.contains("val pairing = titlesPairing ?: return"))
        assertTrue("and committed with the title that was on screen", model.contains("chatTitles.renamed(pairing, id, title, shown)"))
    }

    @Test fun theDrawerDrawsAndSearchesWhatThePhoneShows() {
        // The overlay is applied before the list is grouped and searched, so a new title is also a new word to look for.
        val drawer = drawerBody()
        assertTrue("the phone's titles are laid over the engine's", drawer.contains("model.chatTitledConversations"))
        assertTrue("and what is drawn and searched is that overlay", drawer.contains("state.rows("))
    }

    @Test fun theTitlesBelongToThePairedComputerAndAreForgottenOnlyWhenItDeletesOne() {
        // B1: the engine's ids restart with every computer (its own conversations store starts again at c0), so a title keyed
        // by id alone would be drawn on another computer's c0 and lost by the other's clean-up. The store is keyed by the
        // pairing's pinned certificate — the one part of a pairing that an address change keeps — and the demo has its own key.
        // M1/M2: a list that no longer names an id proves nothing (abito-core PROTOCOL §chatConversations), so titles are
        // forgotten by exactly one event: that conversation's chatDeleted.
        val model = src("app/AppModel.kt")
        assertTrue("the pairing's own identity is what the store is keyed by", model.contains("certSha256"))
        assertTrue("and the demo has a bucket of its own", model.contains("ChatTitles.DEMO"))
        // It forgets on the deletion, under the computer that sent it — the link's own pairing, not whichever is in force when
        // the frame is applied (R1-001) — and it forgets that one id, never a list.
        val deletion = model.substringAfter("private fun onConversationDeleted(").substringBefore("override fun onSessions(")
        assertTrue("the deletion is the event that forgets", deletion.contains("forgetTitleOf(binding.pairing, id)"))
        val forgetting = model.substringAfter("private fun forgetTitleOf(").substringBefore("private fun adoptCachedCopy(")
        assertTrue("a deletion forgets exactly that conversation", forgetting.contains("settings.chatTitles.without(pairing, id)"))
        assertEquals("forgotten in exactly one place, and that is the deletion", 2, Regex("""\bforgetTitleOf\(""").findAll(model).count())
        assertFalse("no title is ever forgotten because of a list", model.contains("forgetTitlesOf"))
        assertFalse("and never by rebuilding the store from the whole list", model.contains("retaining("))
    }

    @Test fun choosingDeleteInTheRowMenuClosesItAndTheLongPressIsAnnounced() {
        // The menu is not left open behind the confirmation dialog when the user gives up on it, and TalkBack is told what a
        // long press does before it happens, in the catalogue's words.
        assertTrue("choosing Borrar closes the menu it came from", drawerBody().contains("onDrawer(state.menuOn(null)); onDelete(c)"))
        assertTrue("the long press says what it does", rowBody().contains("onLongClickLabel ="))
        assertTrue("in the catalogue's words", rowBody().contains("R.string.chat_drawer_row_hold"))
    }

    @Test fun theDeletePathIsUnchangedByTheMenu() {
        // WU3a's rules stay exactly as they were: the same confirmation, the same irreversible sentence and the same gating on
        // the engine's own open id. Only the row's word goes, because artboard 10 draws delete in the menu, not on the row.
        val ui = src("ui/ChatScreen.kt")
        assertTrue(ui.contains("R.string.chat_conversations_delete_body"))
        assertTrue(ui.contains("model.chatDeleteConversation("))
        assertTrue(Regex("""ChatDrawer\.actions\(\s*c\.id, model\.chatOpenId,""").containsMatchIn(drawerBody()))
        // Artboard 10 draws no delete word on the row: the word lives in the menu, so the parameter that drew it is gone.
        assertFalse("no per-row delete button left", rowBody().contains("canDelete"))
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
