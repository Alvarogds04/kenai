package com.kenai.android.core

import com.kenai.android.link.HoyItem

/**
 * What a card offers, as a CLOSED set: two buttons, one button, or the computer's sentence. [NONE] is the enum's own name for «no
 * card at all» — [AbitobotsCard.cardFor] answers `null` for it instead of a card, so a screen that draws a card never sees it.
 * The value is read off the decision and never off the row's prose, so a card cannot offer an approval [HoyPolicy] refused (S2).
 */
enum class CardActions {
    /** A pending `read`, `write`, or `network` grant with a host the owner can weigh: Aprobar and Rechazar. */
    APPROVE_AND_REJECT,

    /** A pending row the phone may not approve — an unknown or missing permission, a host with no usable shape: Rechazar only. */
    REJECT_ONLY,

    /** `execute` (§7's `bash` row): «aprobalo en la computadora», and Rechazar, and nothing else (S2). */
    DESKTOP_ONLY,

    /** No card: see [AbitobotsCard.cardFor]'s `null`. */
    NONE,
}

/**
 * The approval card as a PURE model, built from one `hoy` row: what the sheet draws and nothing it decides. [grant] is the
 * decision's own enum and [host] the row's `grant.host` (§7: «the one machine-readable statement of what approving gives»), while
 * [detail] and [text] are carried as they arrived — already redacted by the engine, display only, never parsed and never used to
 * decide (P1, P3). No card carries [CardActions.NONE]: a row with no card has no card, which is [AbitobotsCard.cardFor]'s `null`.
 */
data class ApprovalCard(
    val item: String,
    val tool: String?,
    val grant: HoyGrant?,
    val host: String?,
    val detail: String?,
    val text: String?,
    val actions: CardActions,
) {
    /** The card's own sentence besides its buttons, as a catalogue key the screen resolves: only the computer case has one. */
    val sentence: HoySentence? get() = if (actions == CardActions.DESKTOP_ONLY) HoySentence.APPROVE_ON_COMPUTER else null
}

/** The shelf's three states, as one closed set: rows to draw, nothing at all, or something this version cannot show (L5). */
enum class ShelfState {
    /** The frame's own rows, and none of them was skipped. */
    LIST,

    /** No row and none skipped: «no tenés nada pendiente». */
    EMPTY,

    /** Rows this build could not draw: «hay pedidos que esta versión no puede mostrar», with the list beside it when there is one. */
    HAS_UNDRAWABLE,
}

/**
 * KN-43 T4a (S2, S6, L5, L6): the card and the shelf, decided from the frame's rows every time. [cardFor] is the ONLY entry and it
 * stores nothing — no decision, no row, no map — because a decision is a snapshot of the row it was taken from: a later `hoy` frame
 * redraws the list, and L6 forbids keeping an old [HoyDecision] beside a new frame. Deciding again from the row passed in is
 * therefore not a precaution here: it is the only thing this file can do.
 */
object AbitobotsCard {
    /**
     * The card for [row], or null when it is not a pending `tool_call` ([HoyDecision.NotPending]): an already decided row draws
     * nothing, never a card whose buttons would answer `not_pending`. `detail`/`text` and `tool` are copied for display only.
     */
    fun cardFor(row: HoyItem): ApprovalCard? = when (val decision = HoyPolicy.decide(row)) {
        is HoyDecision.Approvable -> card(row, decision.grant, decision.host, CardActions.APPROVE_AND_REJECT)
        is HoyDecision.RejectOnly -> card(row, null, null, CardActions.REJECT_ONLY)
        is HoyDecision.DesktopOnly -> card(row, null, null, CardActions.DESKTOP_ONLY)
        is HoyDecision.NotPending -> null
    }

    /** [ApprovalCard] with the values every case shares, so the four arms above differ only in what they decide. */
    private fun card(row: HoyItem, grant: HoyGrant?, host: String?, actions: CardActions) =
        ApprovalCard(row.id, row.tool, grant, host, row.detail, row.text, actions)

    /**
     * The shelf's state: rows beside skipped ones draw the list AND the note, which is why it is [ShelfState.HAS_UNDRAWABLE] and
     * not [ShelfState.LIST] — the screen has the rows in the [AbitobotsPresenter.Shelf] it passed in, and what it must not say is
     * «no tenés nada pendiente» over a frame that hid something (L5).
     */
    fun shelfState(shelf: AbitobotsPresenter.Shelf): ShelfState = when {
        shelf.hasUndrawable -> ShelfState.HAS_UNDRAWABLE
        shelf.rows.isEmpty() -> ShelfState.EMPTY
        else -> ShelfState.LIST
    }
}

/**
 * The catalogue KEY of a sentence the card draws (T4a: the text lives in `i18n/`, in es and en, and never in Kotlin). It is a
 * plain string and not an Android `R` reference on purpose: this file is pure Kotlin and its test reads the JSON catalogue.
 */
fun HoySentence.key(): String = when (this) {
    HoySentence.APPROVE_ON_COMPUTER -> "abitobots_approve_on_computer"
}

/** The catalogue KEY of a ring this build knows (T4b): the screen resolves it, and no word of it is written in Kotlin. */
fun KnownRing.key(): String = when (this) {
    KnownRing.WORKING -> "abitobots_ring_working"
    KnownRing.WAITING -> "abitobots_ring_waiting"
    KnownRing.DONE -> "abitobots_ring_done"
    KnownRing.IDLE -> "abitobots_ring_idle"
    KnownRing.ERROR -> "abitobots_ring_error"
}

/**
 * R1-001/R3-001 (S3): whether the approval sheet will DRAW a card for [sheetRow] — which is the only reason the page under it hides
 * ([SecureScreens.needed]'s `abitobotsApproval`). The activity owns the row, hands this same value to the sheet and to the security
 * rule in one composition, so the flag cannot arrive one composition late and no first frame of the card is capturable. It is
 * [AbitobotsCard.cardFor]'s own predicate and never a copy of it: no row, a decided row, and a family gated off by [cardAvailable]
 * (the caller's [AbitobotsGate.visible]) all answer false, while every other row answers exactly what the sheet draws.
 */
fun abitobotsApprovalOpen(sheetRow: HoyItem?, cardAvailable: Boolean): Boolean =
    cardAvailable && sheetRow != null && AbitobotsCard.cardFor(sheetRow) != null

/**
 * KN-43 T4b (S2, L6): the request a tap on Aprobar builds, from the row in front of the owner AT TAP TIME — never the card's
 * snapshot, which a later frame may already have replaced. It is [HoyDecision.Approvable.approve] and nothing else, so the
 * re-check the decision already makes is the only gate; null means the row changed, was decided, or was never approvable, and
 * the sheet then sends nothing. Deciding again here is the rule, not a precaution.
 */
fun approveAtTap(item: String, latest: (String) -> HoyItem?): HoyRequest.Approve? =
    latest(item)?.takeIf { it.id == item }?.let { (HoyPolicy.decide(it) as? HoyDecision.Approvable)?.approve() }

/** The same rule for Rechazar, which every pending row allows (§7): null when [latest] has no row, another row, or none pending. */
fun rejectAtTap(item: String, latest: (String) -> HoyItem?): HoyRequest.Reject? =
    latest(item)?.takeIf { it.id == item }?.let { (HoyPolicy.decide(it) as? HoyDecision.Pending)?.reject() }
