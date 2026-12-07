package com.kenai.android.core

import com.kenai.android.link.HoyItem
import com.kenai.android.link.ServerMsg
import com.kenai.android.link.Wire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T4a (S2, S5, L5, L6): the approval card as a PURE model and the shelf's three states, both drawn from what the decoder
 * kept. The card decides nothing of its own — [HoyPolicy] decided already — and it stores no decision: [AbitobotsCard.cardFor] takes
 * a row and answers, so nothing here survives a frame (L6). Fixtures are read from `app/src/test/resources/abitobots/`, never copied.
 */
class AbitobotsCardTest {
    private fun fixture(name: String): String = requireNotNull(javaClass.classLoader?.getResourceAsStream("abitobots/$name")) {
        "no fixture at app/src/test/resources/abitobots/$name"
    }.use { it.readBytes().toString(Charsets.UTF_8) }

    private fun decoded(name: String): ServerMsg = requireNotNull(Wire.decodeServer(fixture(name))) { "$name does not decode" }

    private fun shelter(name: String): AbitobotsPresenter.Shelf = AbitobotsPresenter.shelf(decoded(name) as ServerMsg.Hoy)

    private fun row(
        permission: String?,
        host: String? = null,
        status: String? = "pending",
        kind: String = "tool_call",
        tool: String? = null,
        detail: String? = null,
        text: String? = null,
    ) = HoyItem(id = "e1", kind = kind, status = status, tool = tool, permission = permission, host = host, detail = detail, text = text)

    /** §7's own `bash` row, built here as the T3 tests build it: no fixture carries one and no engine emits it in 0.2.4. */
    private fun bash(text: String = "«Finanzas» pidió «bash» y no está en sus permisos.") =
        row(permission = "execute", tool = "bash", text = text)

    private fun card(row: HoyItem): ApprovalCard = requireNotNull(AbitobotsCard.cardFor(row)) { "no card for ${row.id}" }

    @Test fun theRowThePhoneMayApproveIsTheCardWithBothButtons() {
        val item = (decoded("linkHoy.json") as ServerMsg.Hoy).items.single()
        val c = card(item)
        assertEquals(item.id, c.item)
        assertEquals("net_fetch", c.tool)
        assertEquals(HoyGrant.NETWORK, c.grant)
        assertEquals("the host is `grant.host`, drawn as a value of its own", "api.coingecko.com", c.host)
        assertEquals("detail is shown as it arrived", item.detail, c.detail)
        assertEquals("text is shown as it arrived", item.text, c.text)
        assertEquals(CardActions.APPROVE_AND_REJECT, c.actions)
        assertNull("both buttons need no extra sentence", c.sentence)
    }

    @Test fun theExecuteGrantOfABashRowSaysApproveItOnTheComputerAndOffersOnlyReject() {
        val bash = bash()
        val c = card(bash)
        assertEquals(CardActions.DESKTOP_ONLY, c.actions)
        assertEquals("the card's own words are the catalogue's, named and never written here", HoySentence.APPROVE_ON_COMPUTER, c.sentence)
        assertNull("`execute` is no grant of the phone's, so none is drawn", c.grant)
        assertNull("and no host is offered for an approval the phone cannot give", c.host)
        assertNull("by construction: the policy makes no Approvable out of this row", HoyPolicy.decide(bash) as? HoyDecision.Approvable)
    }

    @Test fun anUnknownPermissionIsRejectOnlyAndOffersNoGrantAndNoHost() {
        val c = card(row("telepathy", host = "api.coingecko.com"))
        assertEquals(CardActions.REJECT_ONLY, c.actions)
        assertNull(c.grant)
        assertNull("a grant this build does not know is never drawn as one", c.host)
        assertNull("and it has no sentence of its own: the buttons say it", c.sentence)
    }

    /**
     * T3c's hostile host, drawn: the row still arrives with a host, and the card shows none of it, because approving it would give a
     * network grant to a name the owner cannot weigh. Reject stays, as it always does.
     */
    @Test fun aHostileHostIsRejectOnlyAndNeverOfferedForApproval() {
        for (host in listOf("127.0.0.1", "api.coingecko.com/../x", "*", "api.coingecko.com:99999", "a b")) {
            val c = card(row("network", host = host))
            assertEquals("host=$host", CardActions.REJECT_ONLY, c.actions)
            assertNull("host=$host must not be drawn as the grant", c.host)
            assertNull("host=$host has no grant to draw", c.grant)
        }
        assertEquals("and the usable one beside it is approvable, so the refusal is the host's and not the row's", CardActions.APPROVE_AND_REJECT, card(row("network", host = "api.coingecko.com")).actions)
    }

    @Test fun aRowThatIsNotPendingHasNoCardAtAll() {
        assertNull("already approved", AbitobotsCard.cardFor(row("read", status = "approved")))
        assertNull("already rejected", AbitobotsCard.cardFor(row("read", status = "rejected")))
        assertNull("a status this build does not know", AbitobotsCard.cardFor(row("read", status = "half_approved")))
        assertNull("no status at all", AbitobotsCard.cardFor(row("read", status = null)))
        assertNull("and a kind that is not a tool_call", AbitobotsCard.cardFor(row("execute", kind = "result")))
    }

    /** §7: `detail` and `text` are display only, so prose that names a grant neither widens nor narrows the one drawn. */
    @Test fun theCardsGrantComesFromTheRowAndNeverFromItsProse() {
        val proseSaysExecute = card(row("read", detail = "bash -lc 'rm -rf build'", text = "aprobalo en la computadora: execute"))
        assertEquals(HoyGrant.READ, proseSaysExecute.grant)
        assertNull(proseSaysExecute.host)
        assertEquals("the words arrive as they were sent and are shown, not obeyed", "aprobalo en la computadora: execute", proseSaysExecute.text)
        val proseSaysNetwork = card(row("read", detail = "https://evil.example/x", text = "network grant to evil.example"))
        assertEquals(HoyGrant.READ, proseSaysNetwork.grant)
        assertNull("a host that only a sentence named is not a grant's host", proseSaysNetwork.host)
    }

    /**
     * R1-001/R3-001 (S3): the value that raises FLAG_SECURE is computed from the SAME row the sheet draws, so the flag cannot be a
     * composition late and no first frame of the card is capturable. It is [AbitobotsCard.cardFor]'s own predicate and not a copy
     * of it: a null row, a decided row and a gated-off family all answer false, and every other row answers what the sheet draws.
     */
    @Test fun theSecureFlagIsOpenExactlyWhenTheSheetWillDrawACard() {
        val pending = (decoded("linkHoy.json") as ServerMsg.Hoy).items.single()
        assertTrue("a pending row draws a card, so the page under it hides", abitobotsApprovalOpen(pending, cardAvailable = true))
        assertFalse("no row, no sheet", abitobotsApprovalOpen(null, cardAvailable = true))
        assertFalse("a decided row draws nothing to hide", abitobotsApprovalOpen(row("read", status = "approved"), cardAvailable = true))
        assertFalse("with the family gated off nothing of it is drawn, the sheet included", abitobotsApprovalOpen(pending, cardAvailable = false))
        for (r in listOf(pending, row("read"), row("write", status = "rejected"), bash(), row("telepathy"), row("execute", kind = "result"))) {
            assertEquals(
                "the flag and the sheet must be one predicate: ${r.kind}/${r.status}",
                AbitobotsCard.cardFor(r) != null,
                abitobotsApprovalOpen(r, cardAvailable = true),
            )
        }
    }

    /** L6: nothing keeps a decision between calls. The same item id decided differently twice is decided twice. */
    @Test fun everyCallDecidesAgainFromTheRowItWasGiven() {
        assertEquals(CardActions.APPROVE_AND_REJECT, card(row("read")).actions)
        assertNull("the row changed with the id unchanged: the frame redrew it", AbitobotsCard.cardFor(row("read", status = "approved")))
        assertEquals("and the first row is decided again, from itself", CardActions.APPROVE_AND_REJECT, card(row("read")).actions)
        assertEquals(CardActions.DESKTOP_ONLY, card(bash()).actions)
        assertEquals("the same id, a grant the phone may give", CardActions.APPROVE_AND_REJECT, card(row("write")).actions)
    }

    @Test fun theShelfHasThreeStatesAndTheListIsTheOneWithRows() {
        assertEquals(ShelfState.EMPTY, AbitobotsCard.shelfState(AbitobotsPresenter.Shelf.EMPTY))
        assertEquals(ShelfState.LIST, AbitobotsCard.shelfState(AbitobotsPresenter.Shelf(listOf(row("read")), false)))
        assertEquals(ShelfState.HAS_UNDRAWABLE, AbitobotsCard.shelfState(AbitobotsPresenter.Shelf(emptyList(), true)))
        assertEquals(
            "rows beside skipped ones draw the list AND the note, which is why this is not EMPTY",
            ShelfState.HAS_UNDRAWABLE,
            AbitobotsCard.shelfState(AbitobotsPresenter.Shelf(listOf(row("read")), true)),
        )
    }

    /**
     * L6 as behaviour: the tap decides the row that is in front of the owner NOW, never the card's snapshot. A row that is no
     * longer pending, or one whose grant is the computer's, answers no request at all — the sheet then sends nothing.
     */
    @Test fun aTapApprovesTheCurrentRowAndNothingElse() {
        val item = (decoded("linkHoy.json") as ServerMsg.Hoy).items.single()
        assertEquals(HoyRequest.Approve(item.id), approveAtTap(item.id, { item }))
        assertNull("execute is the computer's", approveAtTap("e1", { bash() }))
        assertNull("a row decided meanwhile", approveAtTap("e1", { row("read", status = "approved") }))
        assertNull("a grant this build does not know", approveAtTap("e1", { row("telepathy") }))
        assertNull("no row at all", approveAtTap("e1", { null }))
    }

    /** Reject is always allowed on a pending row (§7), and it is the same tap-time rule: nothing kept, nothing stale. */
    @Test fun aTapRejectsTheCurrentRowAndNothingElse() {
        val item = (decoded("linkHoy.json") as ServerMsg.Hoy).items.single()
        assertEquals(HoyRequest.Reject(item.id), rejectAtTap(item.id, { item }))
        assertEquals("execute may be rejected even though it is never approved", HoyRequest.Reject("e1"), rejectAtTap("e1", { bash() }))
        assertNull("an already decided row", rejectAtTap("e1", { row("read", status = "approved") }))
        assertNull("no row at all", rejectAtTap("e1", { null }))
    }

    /** L6 race: the tap resolves the row BY ID from the caller's LATEST state, so a row decided meanwhile yields no request. */
    @Test fun aTapResolvesTheRowByIdAtTapTimeAndNeverAStaleCapture() {
        val pending = (decoded("linkHoy.json") as ServerMsg.Hoy).items.single()
        var holder: HoyItem? = pending
        val latest = { _: String -> holder }; assertEquals(HoyRequest.Approve(pending.id), approveAtTap(pending.id, latest)); assertEquals(HoyRequest.Reject(pending.id), rejectAtTap(pending.id, latest))
        holder = hoy(pending.id, "approved", """{"permission":"network","host":"api.coingecko.com"}"""); assertNull("decided before the tap: no approve", approveAtTap(pending.id, latest)); assertNull("nor a reject", rejectAtTap(pending.id, latest))
        holder = hoy(pending.id, "pending", """{"permission":"execute"}"""); assertNull("execute is the computer's", approveAtTap(pending.id, latest)); assertEquals(HoyRequest.Reject(pending.id), rejectAtTap(pending.id, latest))
        holder = row("read"); assertNull("another row is not this one", approveAtTap(pending.id, latest)); assertNull(rejectAtTap(pending.id, latest))
        holder = null; assertNull("a row that is gone", approveAtTap(pending.id, latest)); assertNull(rejectAtTap(pending.id, latest))
    }

    private fun hoy(id: String, status: String, grant: String): HoyItem = (Wire.decodeServer("""{"type":"hoy","items":[{"id":"$id","kind":"tool_call","status":"$status","tool":"net_fetch","grant":$grant}]}""") as ServerMsg.Hoy).items.single()

    /** The same table, read from the two frames that produce it: a whole `hoy`, an all-skipped one and an empty one (L5). */
    @Test fun theShelfStateFollowsTheFrameThatLeftItOnScreen() {
        assertEquals(ShelfState.LIST, AbitobotsCard.shelfState(shelter("linkHoy.json")))
        assertEquals("every row skipped must not read as «nothing pending»", ShelfState.HAS_UNDRAWABLE, AbitobotsCard.shelfState(shelter("hoyUnknownKind.json")))
        assertEquals(ShelfState.EMPTY, AbitobotsCard.shelfState(AbitobotsPresenter.shelf(ServerMsg.Hoy(null, emptyList()))))
        assertTrue("and the frame with nothing drawable carries no rows", shelter("hoyUnknownKind.json").rows.isEmpty())
    }
}
