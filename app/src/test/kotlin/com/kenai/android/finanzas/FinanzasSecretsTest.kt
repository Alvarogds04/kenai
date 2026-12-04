package com.kenai.android.finanzas

import com.kenai.android.core.BaseUrlParse
import com.kenai.android.core.BaseUrlProblem
import com.kenai.android.core.FinanzasBaseUrl
import com.kenai.android.core.FinanzasRequest
import com.kenai.android.core.FinanzasResult
import com.kenai.android.core.FinanzasToken
import com.kenai.android.core.FinanzasTokenStore
import com.kenai.android.core.SealedTokenStore
import com.kenai.android.core.TokenUnrecoverableException
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-37 T1 (S1, S4, S5): the token is a value nothing but the request may read — a fixed mask in every `toString`, every
 * result and every message — an https-only base URL, and a store whose logic runs here with an injected cipher, because the
 * Android Keystore cannot run off a device. The Keystore class and the HTTP transport are guarded by reading the sources.
 */
class FinanzasSecretsTest {
    /** Obviously fake: `fnz_` and 43 `A`. No real token is anywhere in this repository. */
    private val secret = "fnz_" + "A".repeat(43)
    private val token = FinanzasToken.parse(secret)!!

    private fun source(path: String) = File("src/main/kotlin/com/kenai/android/$path").readText()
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

    @Test fun noResultOrFailureCarriesTheTokenInItsMessage() {
        val results = listOf(
            FinanzasResult.Connected("1"), FinanzasResult.NotRecognised, FinanzasResult.RateLimited(60),
            FinanzasResult.Busy, FinanzasResult.Offline, FinanzasResult.WrongContract("2"),
            FinanzasResult.BadToken(), FinanzasResult.Unreadable,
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

    @Test fun aTrailingSlashIsNormalisedAndTheTokenRidesInTheHeaderOnly() {
        assertEquals(accepted("https://finanzas.example").value, accepted("https://finanzas.example/").value)
        assertEquals("https://finanzas.example/base/api/v1/version", FinanzasRequest.url(accepted("https://finanzas.example/base/")))
        assertEquals("Authorization", FinanzasRequest.AUTHORIZATION)
        assertEquals("Bearer $secret", FinanzasRequest.authorization(token))
        assertEquals(setOf("Authorization"), FinanzasRequest.headers(token).keys)
        assertEquals("Bearer $secret", FinanzasRequest.headers(token).getValue("Authorization"))
        for (url in listOf(FinanzasRequest.url(accepted("https://finanzas.example")), FinanzasRequest.url(accepted("https://h/b/")))) {
            assertFalse(url, url.contains(secret) || url.contains("Bearer"))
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
        /** The disk refuses this store's file: a write reports false, and so would a rollback. */
        var writeFails = false
        var writeThrows = false
        var restores = 0
        /** A Keystore that fails THIS TIME (service unavailable): not the same thing as a value nothing can ever open. */
        var keystoreUnavailable = false
        /** Something the test does while the store is sealing: how a second operation is shown to wait for the lock. */
        var onSeal: (() -> Unit)? = null
        override fun seal(plain: String): String {
            onSeal?.invoke()
            return "v1:" + plain.reversed()
        }
        override fun open(blob: String): String {
            if (keystoreUnavailable) error("the Keystore is unavailable right now")
            if (keyGone) throw TokenUnrecoverableException()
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
            if (fileStuck) return false
            saved = null
            return try {
                if (deleteThrows) error("the Keystore refused the deletion")
                keyGone = true
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    @Test fun theStoreSavesReadsAndDeletesAndWhatItKeepsIsNotTheToken() {
        val store: FinanzasTokenStore = TestStore()
        assertFalse(store.exists())
        assertNull(store.read())
        assertTrue("a saved token is on the disk", store.save(token))
        assertTrue(store.exists())
        assertEquals(token, store.read())
        assertFalse("the bytes on the disk are sealed, never the token", (store as TestStore).saved!!.contains(secret))
        assertTrue("both the bytes and the key went", store.delete())
        assertFalse(store.exists())
        assertNull(store.read())
        assertTrue("deleting wipes what it kept", (store as TestStore).wiped && store.saved == null)
    }

    @Test fun aDeletionSucceedsOnlyWhenTheBytesAndTheKeyAreBothGone() {
        val store = TestStore()
        assertTrue(store.save(token))
        assertTrue(store.delete())
        assertNull("the bytes went", store.saved)
        assertTrue("the key went with them", store.keyGone)
    }

    @Test fun aWriteThatDidNotReachTheDiskIsAFailureAndKeepsWhatWasThere() {
        // Advisory C: the write was `.apply()`, so a failed disk write looked like a saved token until a restart. The fake
        // now models Android, whose commit() edits memory before writing, so only the store's rollback makes the assertion
        // below true — and the disk refuses during that rollback too, which is the «restore that cannot write» case.
        val store = TestStore()
        assertTrue(store.save(token))
        val other = FinanzasToken.parse("fnz_" + "B".repeat(43))!!
        store.writeFails = true
        assertFalse("a write that did not persist is a failure, never a silent success", store.save(other))
        assertEquals("the token that was there is still the one it reads", token, store.read())
        store.writeFails = false
        assertTrue(store.save(other))
        assertEquals(other, store.read())
        assertEquals("a successful save puts nothing back", 1, store.restores)
    }

    @Test fun aFailedFirstSaveLeavesNothingAndAWriteThatThrewPutsThePreviousValueBack() {
        val store = TestStore()
        val other = FinanzasToken.parse("fnz_" + "B".repeat(43))!!
        store.writeFails = true
        assertFalse("nothing was stored before, so a failed save is still a failure", store.save(token))
        assertNull("and this process has none: the rollback removed what the commit had put in memory", store.read())
        assertFalse(store.exists())
        store.writeFails = false
        assertTrue(store.save(other))
        store.writeThrows = true
        assertFalse("a write that threw is a failed write, never a crash", store.save(token))
        assertEquals("the previous token, not the one the throwing write had already put in memory", other, store.read())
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
        assertTrue(store.save(token))
        store.deleteThrows = true
        assertFalse("a Keystore that refuses the deletion is a failure, never success", store.delete())
        assertNull("the bytes went first, so the key alone opens nothing", store.saved)
        store.deleteThrows = false
        assertTrue("the retry the caller offers finishes the job", store.delete())
        assertTrue(store.keyGone)
    }

    @Test fun bytesThatWillNotBeRemovedAreAFailureAndAnAliasThatWasNeverMadeIsSuccess() {
        val stuck = TestStore()
        assertTrue(stuck.save(token))
        stuck.fileStuck = true
        assertFalse("the caller can say it could not disconnect", stuck.delete())
        assertNotNull("the bytes are still there for the retry", stuck.saved)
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
        assertTrue("the class says plainly what the JVM cannot prove", source.contains("cannot prove"))
        assertFalse("no catch ends in nothing", Regex("""catch\s*\([^)]*\)\s*\{\s*(//[^\n]*\s*)*\}""").containsMatchIn(source))
    }

    @Test fun aValueTheKeyCannotOpenReadsAsAbsentNotAsThePlaintextAndIsWiped() {
        val store = TestStore()
        assertTrue(store.save(token))
        store.keyGone = true
        assertNull(store.read())
        assertNull("an unreadable value is wiped instead of failing twice", store.saved)
    }

    @Test fun aStoredValueThatIsNotATokenReadsAsAbsent() {
        val store = TestStore()
        store.saved = "v1:not-a-token"
        assertNull(store.read())
        assertNull(store.saved)
    }

    @Test fun aKeystoreThatFailsThisTimeKeepsTheTokenForALaterRead() {
        // Advisory B: a transient failure wiped the key and the bytes and disconnected the owner for good.
        val store = TestStore()
        assertTrue(store.save(token))
        store.keystoreUnavailable = true
        assertNull("an unreadable right now reads as absent", store.read())
        assertFalse("nothing was wiped on a transient failure", store.wiped)
        assertNotNull("the bytes are still there for the next attempt", store.saved)
        assertFalse("exists() calls read and must not wipe either", store.exists())
        assertFalse(store.wiped)
        assertNotNull(store.saved)
        store.keystoreUnavailable = false
        assertEquals("the next read recovers the same token", token, store.read())
    }

    @Test fun aSaveAndAReadNeverRunOverEachOther() {
        // Advisory D: two concurrent operations could seal with two different keys under one alias, and the ciphertext of
        // the displaced key could never be opened again.
        val store = TestStore()
        assertTrue(store.save(token))
        var other: Thread? = null
        var read: FinanzasToken? = null
        store.onSeal = {
            val started = CountDownLatch(1)
            val reader = Thread { started.countDown(); read = store.read() }
            reader.start()
            assertTrue("the second operation is running", started.await(2, TimeUnit.SECONDS))
            reader.join(300)
            assertTrue("a read cannot run inside a save: it waits for the one lock", reader.isAlive)
            other = reader
        }
        assertTrue(store.save(token))
        other?.join(2_000)
        assertFalse("the read finished once the save released the lock", other?.isAlive ?: true)
        assertEquals("and it read what the save left", token, read)
    }

    @Test fun onlyAConfirmedPermanentCauseIsUnrecoverable() {
        val keystore = source("app/KeystoreFinanzasTokenStore.kt")
        for (cause in listOf(
            "AEADBadTagException", "UnrecoverableKeyException", "InvalidKeyException",
            "KeyPermanentlyInvalidatedException", "Base64.decode", "TokenUnrecoverableException",
        )) assertTrue("the permanent cause «$cause» is named", keystore.contains(cause))
        val base = source("core/FinanzasTokenStore.kt")
        assertTrue(
            "the wipe follows the unrecoverable type and nothing else",
            Regex("""catch \(_: TokenUnrecoverableException\) \{\s*wipe\(\)""").containsMatchIn(base),
        )
        assertFalse("a failure that may pass never wipes", Regex("""catch \(_: Exception\) \{\s*wipe\(\)""").containsMatchIn(base))
        assertTrue("the type says nothing, so no value can travel in it", source("core/FinanzasTokenUnrecoverable.kt").contains("class TokenUnrecoverableException : Exception()"))
        assertNull("and it carries no message", TokenUnrecoverableException().message)
    }

    @Test fun oneProcessWideLockSerialisesEveryOperation() {
        val keystore = source("app/KeystoreFinanzasTokenStore.kt")
        assertTrue("the phone's store supplies the lock the base holds", keystore.contains("override val lock: Any = LOCK"))
        assertEquals("one lock for the whole process: the alias and the file are shared", 1, Regex("""= Any\(\)""").findAll(keystore).count())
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
        assertTrue(source.contains("FinanzasRequest.headers(token)"))
        assertEquals("exactly one request property, the contract's header", 1, Regex("setRequestProperty\\(").findAll(source).count())
        assertFalse("no cookie, no second header", source.contains("\"Cookie\"") || source.contains("\"X-"))
        assertFalse("no log of any kind", source.contains("Log.") || Regex("""\bprintln\(""").containsMatchIn(source))
        assertFalse("no retry loop", source.contains("while (") || source.contains("repeat("))
        assertTrue("https only, from the base URL type", source.contains("HttpsURLConnection"))
    }

    @Test fun theTokenStaysOffEveryBackupAndOffEveryTransfer() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        for (file in listOf("src/main/res/xml/backup_rules.xml", "src/main/res/xml/data_extraction_rules.xml")) {
            val xml = File(file).readText()
            for (domain in listOf("root", "sharedpref", "database", "file")) {
                assertTrue("$file excludes $domain", xml.contains("domain=\"$domain\""))
            }
        }
    }

    @Test fun nothingInTheAppWritesTheTokenAnywhereButTheHeader() {
        val all = File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        assertFalse("no source holds a token literal", Regex("""fnz_[A-Za-z0-9_-]{20,}""").containsMatchIn(all))
        assertFalse("no source hardcodes finanzas' address", all.contains("finanzas.example"))
        assertFalse("no line logs the header or the token", all.lines().any { line ->
            (line.contains("Authorization") || line.contains("token")) && (line.contains("Log.") || line.contains("println("))
        })
    }

    @Test fun theClientNeverBuildsAUrlWithACredentialAndNeverHardcodesTheAddress() {
        val client = source("core/FinanzasClient.kt")
        assertFalse(client.contains("http://") || client.contains("https://"))
        assertFalse(client.contains("Bearer") || client.contains("Authorization"))
    }
}
