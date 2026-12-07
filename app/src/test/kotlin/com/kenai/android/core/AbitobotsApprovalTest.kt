package com.kenai.android.core

import com.kenai.android.link.HoyItem
import com.kenai.android.link.ServerMsg
import com.kenai.android.link.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T3 (S2, risk item 2): what the phone may approve, proven BY CONSTRUCTION. A permission grant on the owner's computer is
 * decided by [HoyPolicy], so every case the document names has its own test here, and the only builder of a `hoyApprove` is
 * pinned by reflection to the one decision type that is allowed to exist for a pending `read`/`write`/`network` row
 * (`PROTOCOL-abitobots` §7, §10, §13 @ `376c610`; fixtures read from `app/src/test/resources/abitobots/`).
 */
class AbitobotsApprovalTest {
    private fun fixture(name: String): String = requireNotNull(javaClass.classLoader?.getResourceAsStream("abitobots/$name")) {
        "no fixture at app/src/test/resources/abitobots/$name"
    }.use { it.readBytes().toString(Charsets.UTF_8) }

    private fun decoded(name: String): ServerMsg = requireNotNull(Wire.decodeServer(fixture(name))) { "$name does not decode" }

    private fun row(
        permission: String?,
        host: String? = null,
        status: String? = "pending",
        kind: String = "tool_call",
        tool: String? = null,
        detail: String? = null,
        text: String? = null,
    ) = HoyItem(id = "e1", kind = kind, status = status, tool = tool, permission = permission, host = host, detail = detail, text = text)

    private fun decide(r: HoyItem): HoyDecision = HoyPolicy.decide(r)

    @Test fun theOneRowThePhoneMayApproveIsTheNetworkGrantOfTheFixture() {
        val item = (decoded("linkHoy.json") as ServerMsg.Hoy).items.single()
        val d = decide(item) as HoyDecision.Approvable
        assertEquals("e4b7a2c9-1d3f-4a6b-8c2d-5f9e1a7b3c60", d.item)
        assertEquals(HoyGrant.NETWORK, d.grant)
        assertEquals("the host is the grant's own field and is drawn as a value of its own", "api.coingecko.com", d.host)
        assertNull("no sentence of its own: the card says what it always says", d.sentence)
        assertEquals(HoyRequest.Approve("e4b7a2c9-1d3f-4a6b-8c2d-5f9e1a7b3c60"), d.approve())
        assertEquals("rejecting is allowed on the same row", HoyRequest.Reject("e4b7a2c9-1d3f-4a6b-8c2d-5f9e1a7b3c60"), d.reject())
    }

    @Test fun readAndWriteGrantsAreApprovableAndTheRequestNamesTheRowsOwnItem() {
        val read = decide(row("read")) as HoyDecision.Approvable
        assertEquals("e1", read.item)
        assertEquals(HoyGrant.READ, read.grant)
        assertNull("a host belongs to a network grant only", read.host)
        assertEquals(HoyRequest.Approve("e1"), read.approve())
        val write = decide(row("write")) as HoyDecision.Approvable
        assertEquals(HoyGrant.WRITE, write.grant)
        assertEquals("the request names the row's own item and nothing invented", HoyRequest.Approve("e1"), write.approve())
    }

    @Test fun theExecuteGrantOfABashRowIsNeverApprovableFromThePhone() {
        // §7's own bash row, built here and not read from a fixture.
        val bash = row(
            permission = "execute",
            tool = "bash",
            detail = "curl -s https://api.nan.builders/v1/quotes",
            text = "«Finanzas» pidió «bash» y no está en sus permisos. Aprobar se lo permite; esta llamada no se repite.",
        )
        val d = decide(bash) as HoyDecision.DesktopOnly
        assertEquals(HoySentence.APPROVE_ON_COMPUTER, d.sentence)
        assertEquals("rejecting the row is still allowed", HoyRequest.Reject("e1"), d.reject())
    }

    @Test fun theEnginesOwnRefusalIsTheSameRuleAnsweredWithTheDesktopSentence() {
        val refusal = decoded("linkDesktopOnly.json") as ServerMsg.Error
        assertEquals("§13's own answer to a phone that widens a bot: the engine refuses it with desktop_only", "desktop_only", refusal.code)
        assertEquals("Approve this one on the computer.", refusal.message)
        assertEquals(HoyAnswers.Instruction.ON_THE_COMPUTER, HoyAnswers.error(refusal.code))
    }

    @Test fun anUnknownPermissionSuchAsTelepathyIsOnlyRejectable() {
        assertEquals(HoyDecision.RejectOnly("e1", NotApprovable.UNKNOWN_PERMISSION), decide(row("telepathy")))
        assertEquals("the closed set is exact: a capital R is one more unknown value", HoyDecision.RejectOnly("e1", NotApprovable.UNKNOWN_PERMISSION), decide(row("Read")))
        assertEquals("nor is a grant guessed from half a word", HoyDecision.RejectOnly("e1", NotApprovable.UNKNOWN_PERMISSION), decide(row("net")))
    }

    @Test fun aPendingToolCallWithoutItsPermissionIsOnlyRejectable() {
        assertEquals(HoyDecision.RejectOnly("e1", NotApprovable.MISSING_PERMISSION), decide(row(null)))
        assertEquals("an empty string is no permission either", HoyDecision.RejectOnly("e1", NotApprovable.MISSING_PERMISSION), decide(row("")))
    }

    @Test fun aNetworkGrantWhoseHostTheOwnerCannotSeeIsNeverApprovable() {
        assertEquals(
            "a host the owner cannot read is a grant the owner cannot weigh",
            HoyDecision.RejectOnly("e1", NotApprovable.HOST_NOT_USABLE),
            decide(row("network")),
        )
        assertEquals(
            "and it is never parsed out of the prose either",
            HoyDecision.RejectOnly("e1", NotApprovable.HOST_NOT_USABLE),
            decide(row("network", detail = "https://api.coingecko.com/v3", text = "api.coingecko.com")),
        )
        val built = runCatching { HoyDecision.Approvable("e1", HoyGrant.NETWORK, null, row("network")) }.exceptionOrNull()
        assertTrue("nor can an approvable network grant be built without one", built is IllegalArgumentException)
    }

    @Test fun anAlreadyDecidedRowLeavesNothingToSend() {
        for (status in listOf("approved", "rejected", "snoozed", null)) {
            assertEquals(status, HoyDecision.NotPending("e1"), decide(row("read", status = status)))
        }
        assertEquals("not even when the grant would be approvable", HoyDecision.NotPending("e1"), decide(row("network", host = "api.coingecko.com", status = "approved")))
    }

    @Test fun aRowThatIsNotAToolCallIsNoCardAtAll() {
        assertEquals(HoyDecision.NotPending("e1"), decide(row("read", kind = "weather")))
        assertEquals(HoyDecision.NotPending("e1"), decide(row("execute", kind = "result")))
    }

    @Test fun thePolicyReadsTheGrantsOwnFieldsAndNeverTheDetailOrTheText() {
        val proseSaysReadOnly = row("execute", tool = "read", detail = "read only", text = "Leer un archivo. read only.")
        assertEquals("what approving gives is the grant, never the prose (§7)", HoyDecision.DesktopOnly("e1"), decide(proseSaysReadOnly))
        val proseSaysExecute = row("read", tool = "bash", detail = "bash -lc 'rm -rf build'", text = "aprobalo en la computadora: execute")
        val d = decide(proseSaysExecute) as HoyDecision.Approvable
        assertEquals("and the reverse: the row is approvable because its grant is read", HoyGrant.READ, d.grant)
    }

    @Test fun theToolIsDisplayOnlyAndDecidesNothing() {
        val byRead = decide(row("read", tool = "bash")) as HoyDecision.Approvable
        assertEquals("the tool never decides the grant", HoyGrant.READ, byRead.grant)
        assertEquals(HoyDecision.DesktopOnly("e1"), decide(row("execute", tool = "read")))
    }

    @Test fun notPendingIsAnsweredByListingAgainAndDrawingNothingSpecial() {
        assertEquals(HoyAnswers.Instruction.RELIST, HoyAnswers.error("not_pending"))
        assertEquals("a hoyDecided answer is the redraw that follows it", HoyAnswers.Instruction.REDRAW, HoyAnswers.decided())
        assertEquals("any other code is shown and the link is kept: no retry, no re-send", HoyAnswers.Instruction.SHOW_CODE, HoyAnswers.error("failed"))
        assertEquals(HoyAnswers.Instruction.SHOW_CODE, HoyAnswers.error("unavailable"))
        assertEquals("and it is not read out of a longer code", HoyAnswers.Instruction.SHOW_CODE, HoyAnswers.error("not_pending_x"))
    }

    // ── T3b (R1-002 / R2-001): a host the owner cannot read is never approvable, and `decide` never throws ──

    @Test fun anUnreadableHostIsOnlyRejectableAndNeverAThrow() {
        for (host in listOf(null, "", "   ", "\t", "\n\t ", "\u0001")) {
            assertEquals(
                "host=<$host> names nothing the owner can read, so it is rejected-only and never an exception",
                HoyDecision.RejectOnly("e1", NotApprovable.HOST_NOT_USABLE),
                decide(row("network", host = host)),
            )
        }
    }

    @Test fun aHostWithAnEmbeddedControlCharacterIsUnreadableToo() {
        assertEquals(
            HoyDecision.RejectOnly("e1", NotApprovable.HOST_NOT_USABLE),
            decide(row("network", host = "api.coingecko.com\u0001")),
        )
    }

    @Test fun anExactHostOfTheContractsShapeIsKeptAsItsOwnValue() {
        // T3c: the uppercase spelling this test used to pin is NOT §3's shape (lowercase ASCII), so it is refused now.
        val d = decide(row("network", host = "api.coingecko.com:8443")) as HoyDecision.Approvable
        assertEquals("nothing the owner may weigh is trimmed or normalised", "api.coingecko.com:8443", d.host)
        assertEquals(HoyRequest.Approve("e1"), d.approve())
        assertEquals("and the engine's uppercase spelling is not silently lowercased into an approval", HoyDecision.RejectOnly("e1", NotApprovable.HOST_NOT_USABLE), decide(row("network", host = "Api.Coingecko.com:8443")))
    }

    @Test fun decideNeverThrowsForAnyRow() {
        for (permission in listOf(null, "", "read", "write", "network", "execute", "telepathy", "READ")) {
            for (host in listOf(null, "", "  ", "\t")) {
                for (status in listOf(null, "pending", "approved", "rejected", "snoozed")) {
                    for (kind in listOf("tool_call", "weather")) {
                        val r = row(permission, host = host, status = status, kind = kind)
                        assertEquals("no row ever throws: $r", "e1", HoyPolicy.decide(r).item)
                    }
                }
            }
        }
    }

    // ── T3b (R1-001 / R2-002): a decision the policy did not make cannot produce a request ──

    @Test fun aHandBuiltDecisionCannotApproveARowThePolicyRefuses() {
        val bash = row("execute", tool = "bash")
        val forged = HoyDecision.Approvable(bash.id, HoyGrant.READ, null, bash)
        assertNull("a decision built by hand over a bash row produces no hoyApprove", forged.approve())
    }

    @Test fun aDecisionForARowWhoseStatusChangedIsNoLongerApprovable() {
        val live = row("read")
        val d = decide(live) as HoyDecision.Approvable
        assertEquals("the decision the policy made is approvable", HoyRequest.Approve("e1"), d.approve())
        val stale = HoyDecision.Approvable("e1", HoyGrant.READ, null, row("read", status = "approved"))
        assertNull("the same grant on a row that is no longer pending is no request", stale.approve())
        val disagreed = HoyDecision.Approvable("e1", HoyGrant.WRITE, null, live)
        assertNull("and a decision that disagrees with its own row is no request either", disagreed.approve())
        val unreadable = runCatching { HoyDecision.Approvable("e1", HoyGrant.NETWORK, "   ", row("network", host = "   ")) }.exceptionOrNull()
        assertTrue("nor does a network decision exist with a host nobody can read", unreadable is IllegalArgumentException)
    }

    @Test fun aRequestCannotBeReItemedByAnyMethodOfItsOwn() {
        for (c in listOf(HoyRequest.Approve::class.java, HoyRequest.Reject::class.java)) {
            assertTrue(
                "${c.simpleName} has no generated copy: a real request is never re-pointed at another item (R1-001)",
                c.declaredMethods.none { it.name == "copy" },
            )
        }
    }

    // ── T3c (verifier C1/C2): the wire spelling decides, never the cleaned one; a row cannot be re-granted by copying ──

    /**
     * The real path the phone takes: the engine's bytes → the real decoder → the policy. Nothing here is a hand-built row, so a
     * spelling the decoder's cleaner would alter cannot slip in between decoding and deciding.
     */
    private fun decidedWire(
        permission: String = "read",
        host: String? = null,
        status: String = "pending",
        kind: String = "tool_call",
    ): HoyDecision {
        val grant = if (host == null) "{\"permission\":\"$permission\"}" else "{\"permission\":\"$permission\",\"host\":\"$host\"}"
        val frame = """{"type":"hoy","items":[{"id":"e1","kind":"$kind","status":"$status","tool":"net_fetch","grant":$grant}],"truncated":false}"""
        val row = requireNotNull((Wire.decodeServer(frame) as ServerMsg.Hoy?)?.items?.singleOrNull()) { "the row was dropped: $frame" }
        return HoyPolicy.decide(row)
    }

    @Test fun aPermissionSpellingTheDecoderWouldCleanIsNeverApprovable() {
        val hostile = listOf(" read", "read ", "read\\n", "read\\t", "read\\u0000", "re\\u0000ad", "read\\u00a0", "\\u3000read")
        for (spelling in hostile) {
            assertEquals(
                "permission <$spelling> is not exactly `read`: refuse it, never repair it",
                HoyDecision.RejectOnly("e1", NotApprovable.UNKNOWN_PERMISSION),
                decidedWire(permission = spelling),
            )
        }
    }

    @Test fun aStatusSpellingTheDecoderWouldCleanIsNoPendingRow() {
        for (spelling in listOf(" pending", "pending ", "pending\\n", "pend\\u0000ing", "pending\\u00a0")) {
            assertEquals("status <$spelling> is not exactly `pending`", HoyDecision.NotPending("e1"), decidedWire(status = spelling))
        }
    }

    @Test fun aKindSpellingTheDecoderWouldCleanIsNoCardAtAll() {
        for (spelling in listOf("tool\\u0000_call", "tool_call ", "tool_call\\n", " tool_call")) {
            assertEquals("kind <$spelling> is not exactly `tool_call`", HoyDecision.NotPending("e1"), decidedWire(kind = spelling))
        }
    }

    @Test fun aHostSpellingTheDecoderWouldCleanIsNeverApprovable() {
        for (spelling in listOf("api.coingecko.com\\u0001", "api.coingecko.com\\n", "api.coingecko.com\\nevil.com", "api.coingecko.com ", " api.coingecko.com")) {
            assertTrue(
                "host <$spelling> is not the engine's own spelling, so the owner cannot approve it",
                decidedWire(permission = "network", host = spelling) is HoyDecision.RejectOnly,
            )
        }
    }

    @Test fun aHostMustMatchTheContractsOwnShape() {
        val refused = listOf(
            "", "\\u200b", "\\ufeff", "\\ud800", "evil.com\\u202emoc.okceg", "аpi.coingecko.com", "api.coingecko.com evil.com",
            "*", "http://evil.com/x", "127.0.0.1", "[::1]", "Api.Coingecko.com:8443", "/path", "a:b:c", "-evil.com",
        )
        for (host in refused) {
            assertTrue("host <$host> is not §3's shape", decidedWire(permission = "network", host = host) is HoyDecision.RejectOnly)
        }
        assertEquals("the fixture host stays approvable", HoyGrant.NETWORK, (decidedWire(permission = "network", host = "api.coingecko.com") as HoyDecision.Approvable).grant)
        assertEquals("and the contract's other example too", HoyGrant.NETWORK, (decidedWire(permission = "network", host = "api.nan.builders") as HoyDecision.Approvable).grant)
        assertEquals(
            "§3 allows `*.suffix` (only a bare `*` is refused), so the phone approves it with the suffix the engine wrote",
            "*.evil.com",
            (decidedWire(permission = "network", host = "*.evil.com") as HoyDecision.Approvable).host,
        )
        assertEquals("an explicit port is part of the shape and is kept", "api.coingecko.com:8443", (decidedWire(permission = "network", host = "api.coingecko.com:8443") as HoyDecision.Approvable).host)
        assertEquals(
            "a single-label suffix is still `*.suffix` in §3's own words, so it is approved as written: narrowing that is a" +
                " product decision, not this unit's",
            "*.com",
            (decidedWire(permission = "network", host = "*.com") as HoyDecision.Approvable).host,
        )
    }

    @Test fun aPortMustBeAnExplicitTransportPort() {
        for (port in listOf("1", "80", "8443", "65535")) {
            for (host in listOf("api.coingecko.com:$port", "*.evil.com:$port")) {
                assertEquals(
                    "host <$host> names a real port, so it approves with the port it was given",
                    host,
                    (decidedWire(permission = "network", host = host) as HoyDecision.Approvable).host,
                )
            }
        }
        val refused = listOf("0", "00080", "080", "65536", "99999", "655360", "+80", "-1", " 80", "", "8 0", "0x50")
        for (port in refused) {
            for (host in listOf("api.coingecko.com:$port", "*.evil.com:$port")) {
                assertTrue(
                    "host <$host> does not name a transport port (1–65535, no sign, no leading zero)",
                    decidedWire(permission = "network", host = host) is HoyDecision.RejectOnly,
                )
            }
        }
    }

    @Test fun noIpLiteralInAnySpellingIsApprovable() {
        val refused = listOf("0x7f000001", "0x7f.1", "0x7f.0.0.1", "a.1", "1.2.3.4", "3com", "a.com.1", "0x7f.1:80")
        for (host in refused) {
            assertTrue(
                "host <$host> is an address parsers read, not a DNS name (a TLD never starts with a digit)",
                decidedWire(permission = "network", host = host) is HoyDecision.RejectOnly,
            )
        }
        val kept = listOf(
            "localhost", "*.com", "api.coingecko.com", "api.nan.builders", "xn--80ak6aa92e.com", "*.a.com:443",
            "a".repeat(63) + ".com", ("a".repeat(48) + ".").repeat(3) + "a".repeat(49) + ".com",
        )
        for (host in kept) {
            assertEquals("host <$host> is a DNS name and stays approvable", host, (decidedWire(permission = "network", host = host) as HoyDecision.Approvable).host)
        }
    }

    @Test fun aHostLongerThanItsOwnFieldIsNeverApprovable() {
        assertTrue("200 is the field's bound: a 201-char host was cut, so it is not the engine's spelling", decidedWire(permission = "network", host = "a".repeat(201)) is HoyDecision.RejectOnly)
        assertTrue("and a 217-char one no less", decidedWire(permission = "network", host = "a".repeat(217)) is HoyDecision.RejectOnly)
    }

    @Test fun anInexactPermissionKeepsTheRowOnTheShelfAndRejectable() {
        val frame = """{"type":"hoy","items":[{"id":"e1","kind":"tool_call","status":"pending","tool":"net_fetch","grant":{"permission":" read"}}],"truncated":false}"""
        val row = (Wire.decodeServer(frame) as ServerMsg.Hoy).items.single()
        assertEquals("the row is kept and drawn with the cleaned value", "read", row.permission)
        val d = HoyPolicy.decide(row)
        assertEquals(HoyDecision.RejectOnly("e1", NotApprovable.UNKNOWN_PERMISSION), d)
        assertEquals("and the owner can still reject it", HoyRequest.Reject("e1"), (d as HoyDecision.Pending).reject())
    }

    @Test fun theExactSpellingsFromTheWireStayApprovable() {
        for (permission in listOf("read", "write")) {
            assertEquals(permission, (decidedWire(permission = permission) as HoyDecision.Approvable).grant.name.lowercase())
        }
        assertEquals(HoyGrant.NETWORK, (decidedWire(permission = "network", host = "api.coingecko.com") as HoyDecision.Approvable).grant)
        assertEquals("execute is still the computer's, whatever the spelling", HoyDecision.DesktopOnly("e1"), decidedWire(permission = "execute"))
    }

    @Test fun aRowCannotBeReGrantedByCopyingIt() {
        assertTrue(
            "HoyItem declares no copy, so no part of the app can re-grant a row the engine never sent (C2.1)",
            com.kenai.android.link.HoyItem::class.java.declaredMethods.none { it.name == "copy" },
        )
    }

    @Test fun theOnlyBuilderOfAnApproveRequestTakesAnApprovableAndNothingElse() {
        val decisions = HoyDecision::class.java.declaredClasses.toList()
        val methods = decisions.flatMap { it.declaredMethods.toList() }
        val builders = methods.filter { it.returnType == HoyRequest.Approve::class.java }
        assertEquals("exactly one builder of hoyApprove in the whole closed type", 1, builders.size)
        assertEquals("and it lives on the approvable decision alone", HoyDecision.Approvable::class.java, builders.single().declaringClass)
        assertTrue("no builder takes a row, a decision or anything else as its argument", builders.single().parameterCount == 0)
        assertTrue(
            "but it re-checks provenance: the decision carries the row it was decided from",
            HoyDecision.Approvable::class.java.declaredFields.any { it.type == HoyItem::class.java },
        )
        assertTrue(
            "and it has no generated copy that could hand it another row",
            HoyDecision.Approvable::class.java.declaredMethods.none { it.name == "copy" },
        )
        assertTrue(
            "so nothing can be built out of a decision that is not Approvable",
            methods.none { it.returnType == HoyRequest.Approve::class.java && it.parameterCount > 0 },
        )
        assertTrue(
            "and a row that is not pending has no request of any kind",
            HoyDecision.NotPending::class.java.declaredMethods.none { m ->
                HoyRequest::class.java.isAssignableFrom(m.returnType)
            },
        )
    }
}
