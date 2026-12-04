package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-02 (kenai-0.2 S14 «3b»): the direct providers of T1a-2, T1a-3a and T1a-3b are archived on `archive/direct-providers`
 * and are not part of this app any more. The phone talks to no provider itself and holds no key: the chat is the chat of
 * 0.1 over the link. What stays is the one seam that will take the engine later, `ChatBackend` (T1a-1), with the link as
 * its only implementation.
 *
 * A source guard, like `KeepAliveSourceTest` or the note test in `ChatScreenTest`: the removal is a property of the tree
 * (no file, no screen, no key field), and only reading the tree proves it.
 */
class NoDirectProvidersTest {
    private val main = File("src/main")

    private fun files(): List<File> = main.walkTopDown().filter { it.isFile }.toList()

    /** The files of the app whose text contains [word], relative to `src/main`, sorted so a failure reads well. */
    private fun holders(word: String): List<String> =
        files().filter { it.readText().contains(word) }.map { it.path.removePrefix("src/main/") }.sorted()

    private fun source(path: String): File = File(main, path)

    /**
     * KN-37 (T1) brought back a credential of the user's own, sent as `Authorization: Bearer` because that is the
     * finanzas contract's header. The human approved the exception through the coordinator (odd/tasks/kn-37-finanzas-conexion.md,
     * L4), narrowed to exactly these two paths: the request this phone builds for finanzas and the HTTPS that sends it.
     * Every other file under `src/main` stays free of the word, and this list cannot grow without failing below.
     */
    private val authorizationFiles = setOf(
        "kotlin/com/kenai/android/core/FinanzasRequest.kt",
        "kotlin/com/kenai/android/app/FinanzasHttpsTransport.kt",
    )

    /** The one of the two that names the word today: it builds the header, and the transport sends exactly that map. */
    private val authorizationNamedBy = "kotlin/com/kenai/android/core/FinanzasRequest.kt"

    @Test fun theAppNamesNoProviderPackageAndNoProviderKey() {
        // A provider the phone called itself needed three things: a package of its own, a vault for the key and the header
        // that carried it. None of the three survives the update (AC-01, AC-03) — the header's word survives only in the
        // two files of the finanzas request, which is another credential entirely (KN-37, L4).
        for (word in listOf("provider/", "ProviderVault", "apiKey")) {
            assertEquals("«$word» is gone from the app", emptyList<String>(), holders(word))
        }
        val namingAuthorization = holders("Authorization").toSet()
        assertTrue("«Authorization» is named only by $authorizationFiles, found $namingAuthorization", authorizationFiles.containsAll(namingAuthorization))
        assertEquals("the exemption is these two files and can never grow silently", 2, authorizationFiles.size)
        assertEquals("allowing a third file to name it takes a human decision, not an edit here", setOf(authorizationNamedBy), namingAuthorization)
        for (path in authorizationFiles) {
            val file = source(path)
            assertTrue("$path is the finanzas request or its transport", file.isFile)
            val text = file.readText()
            // The exemption is the one word: the provider words, an address and a token stay out of these two files as well.
            for (word in listOf("provider/", "ProviderVault", "apiKey")) assertFalse("$path still names «$word»", text.contains(word))
            assertFalse("$path hardcodes an address", Regex("""https?://\S+""").containsMatchIn(text))
            assertFalse("$path holds something token-shaped", Regex("""fnz_[A-Za-z0-9_-]{20,}""").containsMatchIn(text))
        }
    }

    @Test fun theProviderFilesAreGone() {
        for (path in listOf(
            "kotlin/com/kenai/android/provider",
            "kotlin/com/kenai/android/app/ProviderVault.kt",
            "kotlin/com/kenai/android/core/ProviderSettings.kt",
            "kotlin/com/kenai/android/ui/ProvidersScreen.kt",
        )) {
            assertFalse("$path is archived, not in the app", source(path).exists())
        }
    }

    @Test fun thereIsNoProvidersScreenAndNoRowPointingAtIt() {
        // AC-01: Ajustes has no «Chat con proveedores» and no field where a key could be typed.
        assertEquals("no code names the screen", emptyList<String>(), holders("Screen.PROVIDERS"))
        assertEquals("no code draws the providers' strings", emptyList<String>(), holders("R.string.providers_"))
        val settings = source("kotlin/com/kenai/android/ui/SettingsScreens.kt").readText()
        assertFalse("Settings › More has no row for it", settings.contains("onProviders"))
        assertFalse("the screen hides no keys because it has none", source("kotlin/com/kenai/android/core/SecureScreens.kt").readText().contains("PROVIDERS"))
    }

    @Test fun theKeyStatesOfAProviderAreGoneAndTheLinksOwnStatesAreAll() {
        val tab = source("kotlin/com/kenai/android/core/ChatTab.kt").readText()
        assertFalse("no key, key lost", tab.contains("NO_KEY") || tab.contains("KEY_LOST"))
        assertFalse("no provider key in the tab's rule", tab.contains("ProviderKeyState"))
        assertEquals("the states are the five of 0.1", 5, com.kenai.android.core.ChatTabState.entries.size)
    }

    @Test fun theSeamForTheEngineIsStillThereWithTheLinkAsItsImplementation() {
        // T1a-1 (e240166) is kept on purpose: the engine's client plugs in here instead of a provider.
        val model = source("kotlin/com/kenai/android/app/AppModel.kt").readText()
        assertTrue("one selection point", model.contains("private val chatBackend: ChatBackend get() = chatLink"))
        assertTrue("the seam is a file of its own", source("kotlin/com/kenai/android/core/ChatBackend.kt").exists())
        assertTrue("the link implements it", source("kotlin/com/kenai/android/link/ChatLinkBackend.kt").readText().contains(": ChatBackend"))
    }

    @Test fun theChatBehavesAsInZeroOne() {
        val chat = source("kotlin/com/kenai/android/ui/ChatScreen.kt").readText()
        // KN-19 (S3): the API-key notice left the app, so neither its call site nor a second sentence is shipped.
        assertFalse("the note left the chat", chat.contains("R.string.chat_note"))
        assertFalse("no second sentence for a source that is gone", chat.contains("chat_note_provider"))
        assertFalse("the composer keeps the computer's limit", chat.contains("model.chatMaxText"))
        assertTrue("the same limit as 0.1", chat.contains("Protocol.CHAT_MAX_TEXT"))
    }

    @Test fun theProviderWordsAreGoneFromBothLanguagesAndFromTheSourceTheyAreWrittenIn() {
        // The words of the providers screen and of a provider's own key had no other user: they leave with the screen
        // (AC-01). They are written in i18n/ and generated from there, so both places must be free of them.
        val xmlKeys = listOf("providers_", "chat_nokey", "chat_keylost", "chat_provider", "chat_note_provider", "chat_nomodel_provider")
        for (file in listOf("res/values/strings.xml", "res/values-es/strings.xml")) {
            val xml = source(file).readText()
            for (key in xmlKeys) assertFalse("$file still draws \"$key", xml.contains("name=\"$key"))
        }
        for (file in listOf("app-strings.json", "app-strings.es.json")) {
            val json = File("../i18n/$file").readText()
            for (key in xmlKeys) assertFalse("i18n/$file still holds \"$key", json.contains("\"$key"))
        }
    }

    @Test fun theAppHoldsNoProviderSourceInTheSettingsItKeeps() {
        // The provider settings were one JSON document in the settings store; nothing reads or writes it now except the
        // one-time sweep, which only deletes it.
        assertEquals("«providers» is only named by the purge", listOf("kotlin/com/kenai/android/app/ProviderPurge.kt"), holders("\"providers\""))
    }
}
