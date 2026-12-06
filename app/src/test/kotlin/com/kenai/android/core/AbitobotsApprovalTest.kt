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
        assertEquals(HoyDecision.Approvable("e1", HoyGrant.READ), decide(row("read")))
        assertEquals(HoyDecision.Approvable("e1", HoyGrant.WRITE), decide(row("write")))
        assertEquals(HoyRequest.Approve("e1"), (decide(row("write")) as HoyDecision.Approvable).approve())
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
            HoyDecision.RejectOnly("e1", NotApprovable.NETWORK_WITHOUT_HOST),
            decide(row("network")),
        )
        assertEquals(
            "and it is never parsed out of the prose either",
            HoyDecision.RejectOnly("e1", NotApprovable.NETWORK_WITHOUT_HOST),
            decide(row("network", detail = "https://api.coingecko.com/v3", text = "api.coingecko.com")),
        )
        val built = runCatching { HoyDecision.Approvable("e1", HoyGrant.NETWORK) }.exceptionOrNull()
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
        assertEquals(HoyDecision.Approvable("e1", HoyGrant.READ), decide(row("read", tool = "bash")))
        assertEquals(HoyDecision.DesktopOnly("e1"), decide(row("execute", tool = "read")))
    }

    @Test fun notPendingIsAnsweredByListingAgainAndDrawingNothingSpecial() {
        assertEquals(HoyAnswers.Instruction.RELIST, HoyAnswers.error("not_pending"))
        assertEquals("a hoyDecided answer is the redraw that follows it", HoyAnswers.Instruction.REDRAW, HoyAnswers.decided())
        assertEquals("any other code is shown and the link is kept: no retry, no re-send", HoyAnswers.Instruction.SHOW_CODE, HoyAnswers.error("failed"))
        assertEquals(HoyAnswers.Instruction.SHOW_CODE, HoyAnswers.error("unavailable"))
        assertEquals("and it is not read out of a longer code", HoyAnswers.Instruction.SHOW_CODE, HoyAnswers.error("not_pending_x"))
    }

    @Test fun theOnlyBuilderOfAnApproveRequestTakesAnApprovableAndNothingElse() {
        val decisions = HoyDecision::class.java.declaredClasses.toList()
        val methods = decisions.flatMap { it.declaredMethods.toList() }
        val builders = methods.filter { it.returnType == HoyRequest.Approve::class.java }
        assertEquals("exactly one builder of hoyApprove in the whole closed type", 1, builders.size)
        assertEquals("and it lives on the approvable decision alone", HoyDecision.Approvable::class.java, builders.single().declaringClass)
        assertTrue("no builder takes a row, a decision or anything else as its argument", builders.single().parameterCount == 0)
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
