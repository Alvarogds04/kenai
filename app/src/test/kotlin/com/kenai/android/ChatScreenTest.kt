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
        val chat = ui.substringAfter("fun ChatScreen(").substringBefore("private fun ConversationsSheet(")
        assertTrue("the states that show it all reach that one", chat.contains("Composer("))
        val empty = ui.substringAfter("private fun ChatEmpty(").substringBefore("fun ChatScreen(")
        assertFalse("the empty screen has nothing to write to", empty.contains("Composer("))
        val sheet = ui.substringAfter("private fun ConversationsSheet(").substringBefore("@Composable")
        assertFalse(sheet.contains("Composer("))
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

    @Test fun everyChatStateReachesThatHeaderAndTheSheetComposesNoneOfItsOwn() {
        val ui = src("ui/ChatScreen.kt")
        val empty = ui.substringAfter("private fun ChatEmpty(").substringBefore("@Composable")
        assertTrue("the empty screen", empty.contains("ChatTopBar("))
        val chat = ui.substringAfter("fun ChatScreen(").substringBefore("private fun ConversationsSheet(")
        assertTrue("the ready chat, the offline copy and the engine-down copy are this one", chat.contains("ChatTopBar("))
        // The sheet opens over the chat, so its state's header is the chat's: it must not compose a second one.
        val sheet = ui.substringAfter("private fun ConversationsSheet(").substringBefore("@Composable")
        assertFalse(sheet.contains("ScreenTitle("))
        assertFalse(sheet.contains("ChatTopBar("))
        assertFalse(sheet.contains("ModelChip("))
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
