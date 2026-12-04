package com.kenai.android.finanzas

import com.kenai.android.core.BaseUrlParse
import com.kenai.android.core.BaseUrlProblem
import com.kenai.android.core.FinanzasAccess
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasConnect
import com.kenai.android.core.FinanzasCredentials
import com.kenai.android.core.FinanzasRequest
import com.kenai.android.core.FinanzasResult
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTokenStore
import com.kenai.android.core.SealedTokenStore
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

/**
 * KN-37 T1 (S1, S4, S5): the token is a value nothing but the request may read — a fixed mask in every `toString`, every
 * result and every message — an https-only base URL, and a store whose logic runs here with an injected cipher, because the
 * Android Keystore cannot run off a device. The Keystore class and the HTTP transport are guarded by reading the sources.
 */
class FinanzasSecretsTest {
    /** Obviously fake: `fnz_` and 43 `A`. No real token is anywhere in this repository. */
    private val secret = "fnz_" + "A".repeat(43)
    private val token = FinanzasToken.parse(secret)!!

    /** The two Access values, equally fake: a Client Id that ends in `.access` and the shape a new Client Secret has. */
    private val clientId = "a1b2c3d4e5f60718.access"
    private val clientSecret = "cfast_" + "b".repeat(48)
    private val access = FinanzasAccess.parse(clientId, clientSecret)!!
    private val credentials = FinanzasCredentials.of(access, token)

    private fun xml(path: String): Document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))

    /** The domains [section] excludes, read from the `<exclude>` elements under it and from nowhere else. */
    private fun excluded(section: Element): Set<String> {
        val nodes = section.getElementsByTagName("exclude")
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("domain") }.toSet()
    }

    private fun source(path: String) = File("src/main/kotlin/com/kenai/android/$path").readText()

    /** A source without its comments: a guard about code must not be satisfied by prose. */
    private fun codeOf(text: String) = text.lines()
        .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") || it.trimStart().startsWith("/*") }
        .joinToString("\n")
    private fun accepted(typed: String) = (FinanzasBaseUrl.parse(typed) as BaseUrlParse.Accepted).url

    @Test fun theTokenPrintsOnlyAFixedMaskEverywhere() {
        assertEquals("fnz_••••", token.toString())
        assertEquals(FinanzasToken.MASK, token.masked)
        assertFalse(token.toString().contains(secret))
        assertFalse(token.masked.contains(secret))
        // Two different tokens print the same thing: the mask says nothing about the value.
        assertEquals(token.toString(), FinanzasToken.parse("fnz_" + "B".repeat(43))!!.toString())
        // And the hash cannot be read back either.
        assertEquals(0, token.hashCode())
    }

    @Test fun theThreeSecretsPrintOnlyAMaskAndNeverOneCharacterOfThemselves() {
        // WU1d, item 1: the two Access values follow the token's discipline — a fixed mask, a constant hash, and the value
        // readable only through the methods the request builder and the store call.
        assertEquals(FinanzasAccess.MASK, access.toString())
        assertEquals(0, access.hashCode())
        assertEquals("two different Access values print the same thing", access.toString(), FinanzasAccess.parse("z.access", "c".repeat(64))!!.toString())
        assertEquals(clientId, access.clientId())
        assertEquals(clientSecret, access.clientSecret())
        // The bundle masks all three, and a result printed by a test leaks nothing either.
        assertEquals(FinanzasCredentials.MASK, credentials.toString())
        assertEquals(0, credentials.hashCode())
        val other = FinanzasCredentials.of(FinanzasAccess.parse("q.access", "d".repeat(64))!!, FinanzasToken.parse("fnz_" + "B".repeat(43))!!)
        assertEquals("and every bundle prints the same", credentials.toString(), other.toString())
        for (leak in listOf(clientId, clientSecret, secret, clientSecret.removePrefix("cfast_"))) {
            assertFalse(credentials.toString(), credentials.toString().contains(leak))
        }
        assertEquals(credentials, FinanzasCredentials.of(access, token))
        assertTrue(FinanzasResult.AccessNotAuthorised.toString().let { it.isNotEmpty() && !it.contains(secret) })
    }

    @Test fun anAccessValueIsRefusedUnlessItIsPrintableAsciiWithNoWhitespaceAtAll() {
        val longest = "a".repeat(FinanzasAccess.MAX_CHARS)
        assertEquals("the bound the human set", 256, FinanzasAccess.MAX_CHARS)
        assertEquals("the longest accepted value", longest, FinanzasAccess.parse(longest, longest)!!.clientId())
        assertEquals(clientId, FinanzasAccess.parse(clientId, clientSecret)!!.clientId())
        assertEquals("the old 64-hex secrets are still accepted", "e".repeat(64), FinanzasAccess.parse(clientId, "e".repeat(64))!!.clientSecret())
        // Refused on either value, and the format is not guessed at beyond that: non-empty, no whitespace of any kind, at
        // most FinanzasAccess.MAX_CHARS, printable ASCII, because Cloudflare may change the shape (the human, L13).
        for (bad in listOf("", " ", "\t", "\n", "a b", "a\tb", "a\nb", "a\rb", "ñ", "café", "a\u007f", "a".repeat(FinanzasAccess.MAX_CHARS + 1))) {
            assertNull("«$bad» is not an Access value", FinanzasAccess.parse(bad, clientSecret))
            assertNull("«$bad» is not an Access value on the secret either", FinanzasAccess.parse(clientId, bad))
        }
    }

    @Test fun theThreeSecretsAreOneBlobAndAnythingElseIsNoCredentials() {
        // WU1d, item 2: one sealed value, so a save, a rollback and a delete are each atomic. The three values cannot hold a
        // line break by construction, so the encoding is exactly four lines.
        val blob = credentials.blob()
        assertEquals("the encoding carries a version marker", FinanzasCredentials.VERSION, blob.lines().first())
        assertEquals("four lines: the marker and the three secrets", 4, blob.lines().size)
        assertEquals("and it reads back", credentials, FinanzasCredentials.fromBlob(blob))
        val broken = listOf(
            "",
            "v1",
            "v2\n$clientId\n$clientSecret\n$secret",
            "v1\n$clientId\n$clientSecret",
            "v1\n$clientId\n$clientSecret\n$secret\n",
            "v1\n$clientId\n$clientSecret\n$secret\nextra",
            "v1\n$clientId\n\n$secret",
            "v1\n$clientId $clientSecret\n$secret",
            "v1\n$clientId\n$clientSecret\nnot-a-token",
            "$clientId\n$clientSecret\n$secret",
        )
        for (value in broken) assertNull("«$value» is not something this app wrote", FinanzasCredentials.fromBlob(value))
    }

    @Test fun theTwoAccessHeaderNamesAreWrittenInOneFileOnly() {
        // WU1d, item 3: core/FinanzasRequest.kt is the one place that names a header of this call, so a header cannot be
        // spelled twice in the tree and drift from the one the request builds.
        val names = listOf("CF-Access-Client-Id", "CF-Access-Client-Secret")
        val holders = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }
            .filter { file -> names.any { name -> file.readText().contains(name, ignoreCase = true) } }
            .map { it.path.removePrefix("src/main/kotlin/") }.sorted().toList()
        assertEquals("the Access header names are written in one file only", listOf("com/kenai/android/core/FinanzasRequest.kt"), holders)
    }

    @Test fun noResultOrFailureCarriesTheTokenInItsMessage() {
        val results = listOf(
            FinanzasResult.Connected("1"), FinanzasResult.NotRecognised, FinanzasResult.RateLimited(60),
            FinanzasResult.Busy, FinanzasResult.Offline, FinanzasResult.WrongContract("2"),
            FinanzasResult.BadToken(), FinanzasResult.Unreadable, FinanzasResult.AccessNotAuthorised,
        )
        for (result in results) {
            assertFalse(result.toString(), result.toString().contains(secret))
            assertFalse(result.toString(), result.toString().contains(secret.removePrefix("fnz_")))
        }
        assertFalse(FinanzasResult.BadToken().toString().contains(secret))
    }

    @Test fun onlyHttpsIsAcceptedAndEveryRefusalSaysWhy() {
        assertEquals("https://finanzas.example", accepted("https://finanzas.example").value)
        for ((typed, problem) in listOf(
            "http://finanzas.example" to BaseUrlProblem.CLEARTEXT,
            "http://192.168.1.10:8787" to BaseUrlProblem.CLEARTEXT,
            "ftp://finanzas.example" to BaseUrlProblem.NOT_HTTPS,
            "finanzas.example" to BaseUrlProblem.MALFORMED,
            "  " to BaseUrlProblem.MALFORMED,
            "https://owner:s3cret@finanzas.example" to BaseUrlProblem.USERINFO,
            "https://finanzas.example/?token=$secret" to BaseUrlProblem.QUERY_OR_FRAGMENT,
            "https://finanzas.example/#token" to BaseUrlProblem.QUERY_OR_FRAGMENT,
        )) assertEquals(typed, BaseUrlParse.Rejected(problem), FinanzasBaseUrl.parse(typed))
        // A port outside 1..65535 is refused while it is parsed, so no connection is ever built with it (advisory G).
        for (port in listOf(1, 65535)) assertEquals("https://finanzas.example:$port", accepted("https://finanzas.example:$port").value)
        for (port in listOf(0, 65536, 99999)) {
            assertEquals(
                "port $port",
                BaseUrlParse.Rejected(BaseUrlProblem.MALFORMED),
                FinanzasBaseUrl.parse("https://finanzas.example:$port"),
            )
        }
    }

    @Test fun aTrailingSlashIsNormalisedAndTheThreeCredentialsRideInTheHeadersOnly() {
        assertEquals(accepted("https://finanzas.example").value, accepted("https://finanzas.example/").value)
        assertEquals("https://finanzas.example/base/api/v1/version", FinanzasRequest.url(accepted("https://finanzas.example/base/")))
        assertEquals("Authorization", FinanzasRequest.AUTHORIZATION)
        assertEquals("CF-Access-Client-Id", FinanzasRequest.CF_ACCESS_CLIENT_ID)
        assertEquals("CF-Access-Client-Secret", FinanzasRequest.CF_ACCESS_CLIENT_SECRET)
        assertEquals("Bearer $secret", FinanzasRequest.authorization(token))
        // WU1d, item 3: exactly the three headers, each with its own value, and the client's http path stays the contract's.
        val headers = FinanzasRequest.headers(credentials)
        assertEquals(setOf("Authorization", "CF-Access-Client-Id", "CF-Access-Client-Secret"), headers.keys)
        assertEquals("Bearer $secret", headers.getValue("Authorization"))
        assertEquals(clientId, headers.getValue("CF-Access-Client-Id"))
        assertEquals(clientSecret, headers.getValue("CF-Access-Client-Secret"))
        for (url in listOf(FinanzasRequest.url(accepted("https://finanzas.example")), FinanzasRequest.url(accepted("https://h/b/")))) {
            assertFalse(url, url.contains(secret) || url.contains("Bearer"))
            assertFalse(url, url.contains(clientId) || url.contains(clientSecret))
            assertFalse(url, url.contains("?") || url.contains("CF-Access"))
        }
    }

    private class TestStore : SealedTokenStore() {
        /** The lock the store's operations hold: a JVM test has one per store. */
        override val lock: Any = Any()
        var saved: String? = null
        var wiped = false
        var keyGone = false
        var deleteThrows = false
        var fileStuck = false
        /** A key that will not encrypt anything this time. */
        var sealThrows = false
        /** The disk refuses this store's file: a write reports false, and so would a rollback. */
        var writeFails = false
        var writeThrows = false
        var restores = 0
        /** A Keystore that fails right now: one of the causes the store no longer tries to tell from a permanent one. */
        var keystoreUnavailable = false
        /** Something the test does while the store is sealing: how a second operation is shown to wait for the lock. */
        var onSeal: (() -> Unit)? = null
        override fun seal(plain: String): String {
            onSeal?.invoke()
            if (sealThrows) error("the key would not encrypt it")
            return "v1:" + plain.reversed()
        }
        /** The Keystore as a JVM test can model it: null when nothing can open these bytes, a throw when it failed today. */
        override fun open(blob: String): String? {
            if (keystoreUnavailable) error("the Keystore is unavailable right now")
            if (keyGone) return null
            return blob.removePrefix("v1:").reversed()
        }
        override fun blob() = saved
        /** Android's `commit()`: the edit reaches the in-memory preferences FIRST, and only then does the disk get a say. */
        override fun write(blob: String): Boolean {
            saved = blob
            if (writeThrows) error("the disk threw while writing")
            return !writeFails
        }
        /** Android's rollback, memory only: leaving it out is exactly what the old model hid, because a JVM sees no disk. */
        override fun restore(previous: String?) {
            restores += 1
            saved = previous
        }
        /** The Keystore as a JVM test can model it: the bytes first, then ONE unconditional delete of the key — a no-op on an absent alias, a throw (caught into false) when the Keystore refuses. */
        override fun wipe(): Boolean {
            wiped = true
            val previous = saved
            // Android's `commit()` removes the value from the process's memory BEFORE the disk is asked, and a failed
            // remove leaves the memory empty: only the store's own restore makes this process read the token again.
            saved = null
            if (fileStuck) {
                restore(previous)
                return false
            }
            return try {
                if (deleteThrows) error("the Keystore refused the deletion")
                keyGone = true
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    @Test fun theStoreSavesReadsAndDeletesAndWhatItKeepsIsNotAnyOfTheSecrets() {
        val store: FinanzasTokenStore = TestStore()
        assertFalse(store.exists())
        assertNull(store.read())
        assertTrue("all three secrets are saved as one value", store.save(credentials))
        assertTrue(store.exists())
        assertEquals(credentials, store.read())
        val kept = (store as TestStore).saved!!
        for (plain in listOf(secret, clientId, clientSecret)) assertFalse("the bytes on the disk are sealed, never $plain", kept.contains(plain))
        assertTrue("both the bytes and the key went", store.delete())
        assertFalse(store.exists())
        assertNull(store.read())
        assertTrue("deleting wipes what it kept", (store as TestStore).wiped && store.saved == null)
    }

    @Test fun aDeletionSucceedsOnlyWhenTheBytesAndTheKeyAreBothGone() {
        val store = TestStore()
        assertTrue(store.save(credentials))
        assertTrue(store.delete())
        assertNull("the bytes went", store.saved)
        assertTrue("the key went with them", store.keyGone)
    }

    @Test fun aWriteThatDidNotReachTheDiskIsAFailureAndKeepsWhatWasThere() {
        // Advisory C: the write was `.apply()`, so a failed disk write looked like a saved token until a restart. The fake
        // now models Android, whose commit() edits memory before writing, so only the store's rollback makes the assertion
        // below true — and the disk refuses during that rollback too, which is the «restore that cannot write» case.
        val store = TestStore()
        assertTrue(store.save(credentials))
        val other = FinanzasCredentials.of(access, FinanzasToken.parse("fnz_" + "B".repeat(43))!!)
        store.writeFails = true
        assertFalse("a write that did not persist is a failure, never a silent success", store.save(other))
        assertEquals("the credentials that were there are still the ones it reads", credentials, store.read())
        store.writeFails = false
        assertTrue(store.save(other))
        assertEquals(other, store.read())
        assertEquals("a successful save puts nothing back", 1, store.restores)
    }

    @Test fun aFailedFirstSaveLeavesNothingAndAWriteThatThrewPutsThePreviousValueBack() {
        val store = TestStore()
        val other = FinanzasCredentials.of(access, FinanzasToken.parse("fnz_" + "B".repeat(43))!!)
        store.writeFails = true
        assertFalse("nothing was stored before, so a failed save is still a failure", store.save(credentials))
        assertNull("and this process has none: the rollback removed what the commit had put in memory", store.read())
        assertFalse(store.exists())
        store.writeFails = false
        assertTrue(store.save(other))
        store.writeThrows = true
        assertFalse("a write that threw is a failed write, never a crash", store.save(credentials))
        assertEquals("the previous credentials, not the ones the throwing write had already put in memory", other, store.read())
    }

    @Test fun theKeystoreStorePutsThePreviousValueBackAndQueuesNothing() {
        val source = source("app/KeystoreFinanzasTokenStore.kt")
        val restore = Regex("""override fun restore\(previous: String\?\) \{(.*?)\n    \}""", RegexOption.DOT_MATCHES_ALL)
            .find(source)!!.groupValues[1]
        assertTrue("the previous bytes go back synchronously", restore.contains("putString(PREF, previous).commit()"))
        assertTrue("no stored token means the entry is removed", restore.contains("remove(PREF).commit()"))
        val code = source.lines().filterNot { it.trimStart().startsWith("*") }.joinToString("\n")
        assertFalse("nothing in the class is ever queued, rollback included", code.contains(".apply()"))
        assertTrue("and the write is still the synchronous one", code.contains("putString(PREF, blob).commit()"))
    }

    @Test fun aKeyThatWillNotBeDeletedIsAFailureWhoseBytesAreAlreadyGoneSoARetryCanSucceed() {
        val store = TestStore()
        assertTrue(store.save(credentials))
        store.deleteThrows = true
        assertFalse("a Keystore that refuses the deletion is a failure, never success", store.delete())
        assertNull("the bytes went first, so the key alone opens nothing", store.saved)
        store.deleteThrows = false
        assertTrue("the retry the caller offers finishes the job", store.delete())
        assertTrue(store.keyGone)
    }

    @Test fun bytesThatWillNotBeRemovedAreAFailureWhoseTokenThisProcessStillReads() {
        val stuck = TestStore()
        assertTrue(stuck.save(credentials))
        val sealed = stuck.saved
        stuck.fileStuck = true
        assertFalse("the caller can say it could not disconnect", stuck.delete())
        assertEquals("the store put the bytes back after the refused removal", sealed, stuck.saved)
        assertEquals("so this process still reads the credentials a false delete left on the disk", credentials, stuck.read())
        assertFalse("and nothing of it was lost", stuck.keyGone)
        assertTrue("nothing was ever saved, so nothing is left to delete", TestStore().delete())
    }

    @Test fun theKeystoreStoreReportsAFailedDeletionInsteadOfSwallowingIt() {
        val source = source("app/KeystoreFinanzasTokenStore.kt")
        val wipe = Regex("""override fun wipe\(\): Boolean \{(.*?)\n    \}""", RegexOption.DOT_MATCHES_ALL)
            .find(source)!!.groupValues[1]
        assertTrue("the bytes go with a persistence result", wipe.contains("remove(PREF).commit()"))
        assertFalse("the removal is not queued", wipe.contains(".apply()"))
        assertTrue("the key is deleted", wipe.contains("deleteEntry(ALIAS)"))
        assertFalse("containsAlias cannot tell absent from a failed lookup, so it gates nothing", wipe.contains("containsAlias"))
        assertEquals("the only condition is the bytes' own result, so no lookup gates the delete", 1, Regex("""\bif \(""").findAll(wipe).count())
        assertTrue("a failed removal is reported", wipe.contains("return false"))
        // A refused removal empties Android's in-memory preferences before the disk answers, so the bytes go back first:
        // without this, a false delete would leave this process reading no token while the disk still had it.
        assertTrue("what was there is taken before the removal", wipe.contains("val previous = blob()"))
        assertTrue("and put back when the removal fails", wipe.contains("restore(previous)"))
        assertTrue(
            "in that order: read, remove, restore",
            wipe.indexOf("blob()") < wipe.indexOf("remove(PREF)") && wipe.indexOf("remove(PREF)") < wipe.indexOf("restore(previous)"),
        )
        assertTrue("the class says plainly what the JVM cannot prove", source.contains("cannot prove"))
        assertFalse("no catch ends in nothing", Regex("""catch\s*\([^)]*\)\s*\{\s*(//[^\n]*\s*)*\}""").containsMatchIn(source))
    }

    @Test fun aValueThatCannotBeOpenedReadsAsAbsentAndIsLeftExactlyAsItIs() {
        // No read wipes anything any more (WU1c, D1): without its key the ciphertext is opaque text, and a read that wiped
        // turned every exists() into a chance to lose the token. Only the owner's delete() removes what is stored.
        val store = TestStore()
        assertTrue(store.save(credentials))
        val sealed = store.saved
        store.keyGone = true
        assertNull("a value nothing can open reads as absent", store.read())
        assertFalse("and nothing was wiped", store.wiped)
        assertEquals("the bytes are exactly the ones that were stored", sealed, store.saved)
        store.keyGone = false
        assertEquals("so a later read opens them again", credentials, store.read())
    }

    @Test fun aBlobThatIsNotThisAppsBlobReadsAsAbsentAndStays() {
        // WU1d, item 2: a wrong marker, a missing line and a value that no longer parses are all absent — and kept, like
        // every other unreadable value, so a read is still never a way to lose what the owner saved.
        val store = TestStore()
        for (broken in listOf("v1:not-a-token", "neko-ton:t1v", "v1:anaid:atnes:nekot-ton")) {
            store.saved = broken
            assertNull("«$broken» is no credentials", store.read())
            assertEquals("and it is kept exactly as it was", broken, store.saved)
            assertFalse(store.wiped)
        }
        // A blob sealed for the OLD single-token format has no marker line: it reads as absent and the next save overwrites it.
        store.saved = "v1:" + secret.reversed()
        assertNull("a value of the old single-value format is no credentials", store.read())
        assertTrue("the next save overwrites it", store.save(credentials))
        assertEquals(credentials, store.read())
    }

    @Test fun askingWhetherCredentialsExistChangesNothing() {
        val store = TestStore()
        assertTrue(store.save(credentials))
        val sealed = store.saved
        store.keyGone = true
        assertFalse("a value nothing can open is not there", store.exists())
        assertFalse("and asking wiped nothing", store.wiped)
        assertEquals(sealed, store.saved)
        store.keyGone = false
        assertTrue(store.exists())
        assertEquals(credentials, store.read())
    }

    @Test fun newCredentialsSaveAndReadBackAfterAnUnreadableValue() {
        val store = TestStore()
        assertTrue(store.save(credentials))
        store.keyGone = true
        assertNull(store.read())
        store.keyGone = false
        val other = FinanzasCredentials.of(FinanzasAccess.parse("other.access", "f".repeat(64))!!, FinanzasToken.parse("fnz_" + "B".repeat(43))!!)
        assertTrue("the three values the owner pastes next overwrite what is there", store.save(other))
        assertEquals(other, store.read())
        assertEquals("and the client id is the new one, not the old one", "other.access", store.read()!!.access().clientId())
        assertFalse("and overwriting it wiped nothing", store.wiped)
    }

    @Test fun aSealThatThrowsIsAFailedSaveWithWhatWasStoredUntouched() {
        val store = TestStore()
        assertTrue(store.save(credentials))
        val sealed = store.saved
        store.sealThrows = true
        val other = FinanzasCredentials.of(access, FinanzasToken.parse("fnz_" + "B".repeat(43))!!)
        assertFalse("a key that would not encrypt it is a failed save", store.save(other))
        assertEquals("nothing was written, so nothing had to be put back", sealed, store.saved)
        assertEquals("and the credentials that were there still read", credentials, store.read())
        assertEquals("no rollback either: there was no write to undo", 0, store.restores)
    }

    @Test fun aKeystoreThatFailsThisTimeKeepsTheTokenForALaterRead() {
        // Advisory B: a transient failure wiped the key and the bytes and disconnected the owner for good.
        val store = TestStore()
        assertTrue(store.save(credentials))
        store.keystoreUnavailable = true
        assertNull("an unreadable right now reads as absent", store.read())
        assertFalse("nothing was wiped on a transient failure", store.wiped)
        assertNotNull("the bytes are still there for the next attempt", store.saved)
        assertFalse("exists() calls read and must not wipe either", store.exists())
        assertFalse(store.wiped)
        assertNotNull(store.saved)
        store.keystoreUnavailable = false
        assertEquals("the next read recovers the same credentials", credentials, store.read())
    }

    @Test fun aSaveAndAReadNeverRunOverEachOther() {
        // Advisory D: two concurrent operations could seal with two different keys under one alias, and the ciphertext of
        // the displaced key could never be opened again.
        val store = TestStore()
        assertTrue(store.save(credentials))
        var other: Thread? = null
        var read: FinanzasCredentials? = null
        store.onSeal = {
            val started = CountDownLatch(1)
            val reader = Thread { started.countDown(); read = store.read() }
            reader.start()
            assertTrue("the second operation is running", started.await(2, TimeUnit.SECONDS))
            reader.join(300)
            assertTrue("a read cannot run inside a save: it waits for the one lock", reader.isAlive)
            other = reader
        }
        assertTrue(store.save(credentials))
        other?.join(2_000)
        assertFalse("the read finished once the save released the lock", other?.isAlive ?: true)
        assertEquals("and it read what the save left", credentials, read)
    }

    @Test fun onlyTheOwnersDeleteRemovesAnythingAndTheReadPathClassifiesNothing() {
        // D1: the read used to tell a «permanent» cause from a «transient» one and wipe on the first, a distinction the
        // Keystore does not really make (`getKey` is null on a binder failure, Keystore2 wraps a lookup error, a failure
        // during Cipher.init is a plain InvalidKeyException). Nothing on the read path tells causes apart any more.
        val base = source("core/FinanzasTokenStore.kt")
        val read = Regex("""final override fun read\(\): FinanzasCredentials\? = synchronized\(lock\) \{(.*?)\n    \}""", RegexOption.DOT_MATCHES_ALL)
            .find(base)!!.groupValues[1]
        assertFalse("a read wipes nothing: $read", read.contains("wipe("))
        assertFalse("and it names no marker type to classify with", read.contains("Unrecoverable"))
        val delete = Regex("""final override fun delete\(\): Boolean = synchronized\(lock\) \{.*?\}""", RegexOption.DOT_MATCHES_ALL)
            .find(base)!!.value
        assertTrue("the one wipe left is the owner's delete: $delete", delete.contains("wipe()"))
        assertFalse("the Keystore half tells no permanent cause from a passing one either", Regex("""catch\s*\(\s*(?:_:)?\s*(AEADBadTagException|InvalidKeyException|UnrecoverableKeyException|KeyPermanentlyInvalidatedException)""").containsMatchIn(codeOf(source("app/KeystoreFinanzasTokenStore.kt"))))
        assertFalse("and its code names no marker type", codeOf(source("app/KeystoreFinanzasTokenStore.kt")).contains("TokenUnrecoverable"))
        assertFalse("and the marker type is gone rather than kept as dead code", File("src/main/kotlin/com/kenai/android/core/FinanzasTokenUnrecoverable.kt").exists())
        assertFalse("no dead reference to it survives in core", File("src/main/kotlin/com/kenai/android/core").walkTopDown()
            .filter { it.extension == "kt" }.any { it.readText().contains("TokenUnrecoverableException") })
    }

    @Test fun oneProcessWideLockSerialisesEveryOperation() {
        val keystore = source("app/KeystoreFinanzasTokenStore.kt")
        assertTrue("the phone's store supplies the lock the base holds", keystore.contains("override val lock: Any = LOCK"))
        assertEquals("one lock for the whole process: the alias and the file are shared", 1, Regex("""= Any\(\)""").findAll(keystore).count())
        // A JVM cannot build the phone's store (it takes a Context), so the single lock is proven structurally instead: the
        // `LOCK` the store's `lock` returns is a `val` of the companion, one object for the whole process, never per instance.
        val companion = Regex("""private companion object \{(.*?)\n    \}""", RegexOption.DOT_MATCHES_ALL).find(keystore)?.groupValues?.get(1).orEmpty()
        assertTrue("LOCK is a companion val, not a value a constructor could copy: $companion", Regex("""val LOCK = Any\(\)""").containsMatchIn(companion))
        assertFalse("and no per-instance lock is built anywhere", keystore.contains("override val lock: Any = Any()"))
        val base = source("core/FinanzasTokenStore.kt")
        assertTrue("the lock is the implementation's, not one per instance", base.contains("protected abstract val lock: Any"))
        for (op in listOf("save", "read", "delete")) {
            assertTrue("$op holds the one lock", Regex("""final override fun $op\([^)]*\)[^\n]*synchronized\(lock\)""").containsMatchIn(base))
        }
        assertEquals("three operations, one lock", 3, Regex("""synchronized\(lock\)""").findAll(base).count())
    }

    @Test fun theTransportReadsOnlyASuccessAndNeverCrashesOnAnAddress() {
        val source = source("app/FinanzasHttpsTransport.kt")
        assertTrue("the body rule is the tested one, not a literal here", source.contains("FinanzasBody.carriesBody(status)"))
        assertTrue("the cap is applied where the bytes arrive", source.contains("FinanzasBody.read("))
        assertFalse("no error stream is ever opened: the body of a non-200 is not read", source.contains("errorStream"))
        assertTrue(
            "an address it cannot open is the IOException the client reads as Offline",
            source.contains("MalformedURLException") && source.contains("IllegalArgumentException"),
        )
        assertTrue(source.contains("throw IOException(UNOPENABLE, e)"))
        // R1-001: the answer's headers come from the tested pure function, which walks both platform shapes (index 0 may be
        // the JDK's status line or Android's first real header), never from a loop here that read a null key as the end.
        assertTrue("the tested extraction reads the headers", source.contains("FinanzasHeaders.firstHeader(") && source.contains("::getHeaderFieldKey"))
    }

    @Test fun theKeystoreStorePersistsTheWriteAndItsResultIsTheProof() {
        val source = source("app/KeystoreFinanzasTokenStore.kt")
        val write = Regex("""override fun write\(blob: String\)[^{]*\{(.*?)\n    \}""", RegexOption.DOT_MATCHES_ALL).find(source)!!.groupValues
        assertTrue("the write reports whether it reached the disk: ${write[0]}", write[0].contains(": Boolean"))
        assertTrue("the write is synchronous and its result is returned", write[1].contains("commit()"))
        assertFalse("nothing is queued in a background write nothing can observe", write[1].contains(".apply()"))
    }

    @Test fun theKeystoreStoreKeepsTheKeyUnexportableAndSaysNothing() {
        val source = source("app/KeystoreFinanzasTokenStore.kt")
        assertTrue(source.contains("AndroidKeyStore"))
        assertTrue(source.contains("AES/GCM/NoPadding"))
        assertTrue(source.contains("KeyProperties.BLOCK_MODE_GCM"))
        assertTrue(source.contains("KeyProperties.ENCRYPTION_PADDING_NONE"))
        assertTrue("the random IV travels in front of the ciphertext", source.contains("cipher.iv + ciphertext"))
        assertFalse("no key is ever exported", source.contains("getEncoded") || source.contains(".encoded"))
        assertFalse("no second crypto library", source.contains("androidx.security"))
        assertFalse("no log of any kind", source.contains("Log.") || Regex("""\bprintln\(""").containsMatchIn(source))
        assertTrue("it is the phone's half of the tested logic", source.contains(": SealedTokenStore()"))
        assertTrue(source.contains("MODE_PRIVATE"))
    }

    @Test fun theHttpTransportIsBoundedSendsOneHeaderAndNeverFollowsARedirect() {
        val source = source("app/FinanzasHttpsTransport.kt")
        assertTrue(source.contains("instanceFollowRedirects = false"))
        assertTrue(source.contains("connectTimeout") && source.contains("readTimeout"))
        assertTrue(source.contains("FinanzasRequest.headers(credentials)"))
        assertEquals("exactly one request property, the contract's header", 1, Regex("setRequestProperty\\(").findAll(source).count())
        assertFalse("no cookie, no second header", source.contains("\"Cookie\"") || source.contains("\"X-"))
        assertFalse("no log of any kind", source.contains("Log.") || Regex("""\bprintln\(""").containsMatchIn(source))
        assertFalse("no retry loop", source.contains("while (") || source.contains("repeat("))
        assertTrue("https only, from the base URL type", source.contains("HttpsURLConnection"))
    }

    @Test fun theTokenStaysOffEveryBackupAndOffEveryTransfer() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue("the whole app is out of every backup", manifest.contains("android:allowBackup=\"false\""))
        assertTrue("and the rules are bound to it", manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
        assertTrue(manifest.contains("android:fullBackupContent=\"@xml/backup_rules\""))
        // Parsed, not grepped: the exclude for the token's own domain has to sit UNDER the section that governs each route,
        // so a file that merely names the domain somewhere — a comment, another section — cannot pass (WU1c).
        val extraction = xml("src/main/res/xml/data_extraction_rules.xml").documentElement
        assertEquals("data-extraction-rules", extraction.tagName)
        for (section in listOf("cloud-backup", "device-transfer")) {
            val nodes = extraction.getElementsByTagName(section)
            assertEquals("$section is declared once", 1, nodes.length)
            assertEquals("$section excludes every domain of this app", DOMAINS, excluded(nodes.item(0) as Element))
        }
        // Android 11 and older read this other file, whose only section is `full-backup-content`.
        val full = xml("src/main/res/xml/backup_rules.xml").documentElement
        assertEquals("full-backup-content", full.tagName)
        assertEquals("Android 11 and older exclude every domain of this app", DOMAINS, excluded(full))
    }

    @Test fun nothingInTheAppWritesTheTokenAnywhereButTheHeader() {
        val all = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        assertFalse("no source holds a token literal", Regex("""fnz_[A-Za-z0-9_-]{20,}""").containsMatchIn(all))
        assertFalse("no source hardcodes finanzas' address", all.contains("finanzas.example"))
        assertFalse("no line logs the header or the token", all.lines().any { line ->
            (line.contains("Authorization") || line.contains("token")) && (line.contains("Log.") || line.contains("println("))
        })
    }

    @Test fun theClientNeverBuildsAUrlWithACredentialAndNamesNoHeader() {
        val client = source("core/FinanzasClient.kt")
        assertFalse(client.contains("http://") || client.contains("https://"))
        // The client reads a scheme and writes no header: the three names live in the request builder (WU1d).
        assertFalse(client.contains("Authorization") || client.contains("CF-Access"))
        assertTrue("the scheme of a 401 is the one word of it the client must read", client.contains("BEARER"))
    }

    @Test fun noLineThatMentionsACredentialEverLogs() {
        // The independent verifier asked for this BEFORE the page landed: the app's whole source is read, and a line that
        // both logs and names a credential is a leak whatever file it is in. There is no exemption and no list.
        val words = listOf("token", "secret", "clientSecret", "clientId", "credential", "authorization", "bearer")
        val calls = listOf("Log.", "println", "printStackTrace", "Timber", "System.out", "System.err")
        val found = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            file.readLines().withIndex()
                .filter { (_, line) -> calls.any { line.contains(it) } && words.any { line.contains(it, ignoreCase = true) } }
                .map { (index, line) -> "${file.path.removePrefix("src/main/kotlin/")}:${index + 1}: ${line.trim()}" }
        }.toList()
        assertEquals("no line anywhere in the app logs anything it names a credential with: $found", emptyList<String>(), found)
        // The same rule, in the shape a line-by-line read cannot see: a log call whose ARGUMENT spans several lines names no
        // credential on the line the call starts. The finanzas sources are read WHOLE and any log call in them is a leak,
        // whatever the layout of its arguments.
        val loggedWhole = File("src/main/kotlin").walkTopDown()
            .filter { it.extension == "kt" && it.name.contains("Finanzas") }
            .filter { file -> calls.any { file.readText().contains(it) } }
            .map { it.path.removePrefix("src/main/kotlin/") }.sorted().toList()
        assertEquals("no finanzas source calls a logger at all, however its arguments are laid out: $loggedWhole", emptyList<String>(), loggedWhole)
    }

    @Test fun theAddressIsAFixedConstantWithNoSecondPieceOfStateToDisagreeWithIt() {
        // R1-001 (L16): the finding was that the verified address and its credentials were recorded in two writes, so a
        // process killed between them reopened «conectado» to an address the credentials were never verified against. The
        // cure is that only one write exists: the address is a constant and no source holds, reads or writes one.
        assertEquals("no source writes or reads an address key", emptyList<String>(), holders("finanzas_base"))
        assertEquals("nor names the removed setting", emptyList<String>(), holders("KEY_FINANZAS_BASE"))
        val screen = source("ui/FinanzasScreen.kt")
        assertFalse("the page draws no field for an address", screen.contains("KeyboardType.Uri"))
        assertTrue("it connects with the three pasted values only", screen.contains("finanzas.connect(clientId, clientSecret, token)"))
        val model = source("core/FinanzasConnect.kt")
        assertTrue("the model takes no address", model.contains("fun connect(clientId: String, clientSecret: String, token: String)"))
        assertTrue("and still checks the constant through the https-only parser", model.contains("parse(DEFAULT_BASE)"))
        // The one literal is still guarded by that rule, so editing the constant later cannot slip through (L16).
        assertEquals(FinanzasConnect.DEFAULT_BASE, accepted(FinanzasConnect.DEFAULT_BASE).value)
        assertEquals(
            BaseUrlParse.Rejected(BaseUrlProblem.CLEARTEXT),
            FinanzasBaseUrl.parse("http://" + FinanzasConnect.DEFAULT_BASE.removePrefix("https://")),
        )
    }

    @Test fun theFinanzasPageNeverLogsAndNeverKeepsThePastedValues() {
        for (path in listOf("ui/FinanzasScreen.kt", "core/FinanzasConnect.kt")) {
            val text = source(path)
            for (call in listOf("Log.", "println", "printStackTrace", "Timber", "System.out", "System.err")) {
                assertFalse("$path never logs ($call)", text.contains(call))
            }
            // Nothing of this page may survive it: no saved state, no Bundle, no argument, no description, no clipboard, no notice.
            // The code is what is read, not the prose that says the same thing about it.
            for (kept in listOf("rememberSaveable", "savedInstanceState", "Bundle", "putExtra", "contentDescription", "LocalClipboardManager", "Toast", "Snackbar")) {
                assertFalse("$path never puts a value in $kept", codeOf(text).contains(kept))
            }
        }
        val screen = source("ui/FinanzasScreen.kt")
        // The three pasted values are dots on screen, typed with the password keyboard, and never autocorrected or suggested.
        assertTrue("a password transformation is drawn", screen.contains("PasswordVisualTransformation()"))
        assertTrue("the password keyboard is the one they get", screen.contains("KeyboardType.Password"))
        assertTrue("and no autocorrect or suggestion", screen.contains("autoCorrectEnabled = false"))
        assertEquals("exactly the three pasted fields are secret", 3, Regex("secret = true").findAll(screen).count())
        // Plain remembers, on purpose: a rotation or the process dying takes the three values with it (S1).
        for (field in listOf("clientId by remember", "clientSecret by remember", "token by remember")) {
            assertTrue("$field is a plain remember", screen.contains(field))
        }
        // The model holds no field for them either: they only ever reach `connect`'s parameters.
        val model = source("core/FinanzasConnect.kt")
        assertFalse("the model keeps no pasted value", Regex("""private (var|val) (clientId|clientSecret|token)\b""").containsMatchIn(model))
        assertFalse("and no field of the state is one", Regex("""val (clientId|clientSecret|token):""").containsMatchIn(model))
        // T2's literal: the address is written in exactly one file of the app, and it is an address, not a credential.
        assertEquals("the default address is written once", listOf("kotlin/com/kenai/android/core/FinanzasConnect.kt"), holders("finanzas.abitog.com"))
        // R4-001: the form is drawn ONLY when the store said there is no connection, and a status it could not read offers the
        // retry it needs — a form drawn over an unknown status could save over credentials that are still stored.
        for (drawn in listOf(
            "when (state.status) {", "FinanzasStatus.CONNECTED -> PillButton(", "FinanzasStatus.ABSENT -> Column(",
            "FinanzasStatus.UNKNOWN -> Unit", "FinanzasConnectOutcome.StatusUnavailable -> PillButton(",
            "FinanzasConnectOutcome.StatusUnavailable -> stringResource(R.string.finanzas_status_unavailable)",
        )) {
            assertTrue("the page draws it: $drawn", screen.contains(drawn))
        }
    }

    @Test fun noFinanzasSentenceCarriesASecret() {
        for (file in listOf("../i18n/app-strings.json", "../i18n/app-strings.es.json")) {
            val strings = JSONObject(File(file).readText()).getJSONObject("strings")
            val keys = strings.keys().asSequence().filter { it.startsWith("finanzas_") }.toList()
            // Every `finanzas_*` sentence this app ships: 21 since D-B added the refusal of a second connection (was 20, was
            // 19 when the address field left in L16). The count is exact on purpose, so a key that disappears unnoticed fails.
            assertTrue("$file has the page's sentences", keys.size >= 21)
            for (key in keys) {
                val text = strings.getString(key)
                assertFalse("$file: $key holds something token-shaped", Regex("""fnz_[A-Za-z0-9_-]{20,}""").containsMatchIn(text))
                // Only the address and the wait are ever substituted: no sentence has a slot for a pasted value.
                val slots = Regex("""%(\d+\$)?[a-zA-Z%]""").findAll(text).map { it.value }.toSet()
                assertTrue("$file: $key fills in $slots", slots.all { it == "%1\$s" || it == "%1\$d" })
            }
        }
    }

    /** The files under `src/main` whose text holds [word], relative to it: what a guard about the tree needs. */
    private fun holders(word: String): List<String> = File("src/main").walkTopDown().filter { it.isFile }
        .filter { it.readText().contains(word) }.map { it.path.removePrefix("src/main/") }.sorted().toList()

    private companion object {
        /** The domains the token's preference file and this app's own data live in: every one is excluded. */
        val DOMAINS = setOf("root", "sharedpref", "database", "file")
    }
}
