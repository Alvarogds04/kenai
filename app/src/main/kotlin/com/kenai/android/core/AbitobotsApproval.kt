package com.kenai.android.core

import com.kenai.android.link.HoyItem

/**
 * §3's own shape for the host of a `network` grant, and the ONE predicate [HoyDecision.Approvable] and [HoyPolicy] share: a
 * lowercase ASCII DNS name with an optional explicit port, `*.suffix` allowed, no bare `*`, no IP literal, at most 200 characters —
 * and nothing else: no scheme, path, userinfo, space or non-ASCII character (T3c). A host this refuses is never approved from the
 * phone: the owner cannot weigh a name the engine did not write (§3 `network`, §7 `grant`). A name without a dot (`localhost`) is
 * accepted as §3 only says «DNS name»; the wildcard is accepted because §3 allows `*.suffix`.
 */
internal fun isApprovableHost(host: String?): Boolean {
    if (host == null || host.isEmpty() || host.length > MAX_APPROVABLE_HOST) return false
    val named = host.removePrefix("*.")
    val colon = named.indexOf(':')
    val name = if (colon < 0) named else named.substring(0, colon)
    val port = if (colon < 0) null else named.substring(colon + 1)
    if (port != null && !isApprovablePort(port)) return false
    val labels = name.split('.')
    // No IP literal, in any spelling a resolver accepts: a TLD never starts with a digit, so `1.2.3.4`, `0x7f000001`, `0x7f.1`,
    // `0x7f.0.0.1`, `a.1` and `3com` are refused here and not read as 127.0.0.1 (T3e F1).
    val tld = labels.last()
    if (tld.isEmpty() || tld.first() !in 'a'..'z') return false
    return labels.all { label ->
        label.isNotEmpty() && label.length <= 63 && label.first() != '-' && label.last() != '-' &&
            label.all { c -> c in 'a'..'z' || c in '0'..'9' || c == '-' }
    }
}

private const val MAX_APPROVABLE_HOST = 200

/**
 * The optional explicit port of §3's host (T3c, R3-001): decimal 1–65535, written with no sign and no leading zero, so `:0`,
 * `:00080`, `:65536`, `:99999`, `:+80`, `:-1` and `: 80` name no transport port and are refused rather than read as one.
 */
private fun isApprovablePort(port: String): Boolean =
    port.isNotEmpty() && port.length <= 5 && port.first() != '0' && port.all { it in '0'..'9' } && port.toInt() <= 65535

/**
 * KN-43 T3/T3b (S2, risk item 2): what the phone may do with one «Hoy» row, as a CLOSED type plus a pure policy. Approving a
 * `tool_call` is a permission grant on the owner's computer (§7, §13 @ `376c610`), so the shape of this file IS the rule:
 * `hoyApprove` is only buildable from [HoyDecision.Approvable], and [HoyPolicy] only answers that for a pending `tool_call`
 * whose `grant.permission` is exactly `read`, `write` or `network` — a `network` grant only when `grant.host` is one the owner
 * can read. `execute` (§7's `bash` row) is [HoyDecision.DesktopOnly] and says «aprobalo en la computadora»; an unknown or missing
 * permission is [HoyDecision.RejectOnly]; a row that is not pending is [HoyDecision.NotPending] and the phone sends nothing at
 * all. Nothing here is a socket: the requests are pure data, and this build's `ClientMsg` has no such message.
 */
sealed interface HoyDecision {
    /** The row id, which the request carries as `item`. */
    val item: String

    /** The card's own sentence as a catalogue KEY the screen resolves: no string is built here (S2's words are T4's). */
    val sentence: HoySentence? get() = null

    /** A pending row: `hoyReject` is always allowed on one (§7), so only a [Pending] can build a [reject] request. */
    sealed interface Pending : HoyDecision {
        fun reject(): HoyRequest.Reject = HoyRequest.Reject(item)
    }

    /**
     * The ONLY shape `hoyApprove` is built from: a pending `tool_call` whose grant is `read`, `write`, or a `network` grant whose
     * host has §3's own shape. The grant is the enum, so a value read from the engine is never echoed back as one (§2 rule 5).
     *
     * It carries the [row] it was decided from and is NOT a data class, for two reasons of the same rule (T3b R1-001/R2-002): a
     * generated `copy` would let a caller re-point a decision at another row, and a decision built by hand (this module can — the
     * JVM keeps `internal` public, which visibility cannot forbid) must still not produce a request, so [approve] asks
     * [HoyPolicy] again and answers nothing unless the policy's own answer for that row is this same decision.
     */
    class Approvable internal constructor(
        override val item: String,
        val grant: HoyGrant,
        val host: String?,
        private val row: HoyItem,
    ) : Pending {
        init {
            // The policy's own predicate: no approvable `network` grant exists outside §3's host shape.
            require(grant != HoyGrant.NETWORK || isApprovableHost(host)) { "a network grant is approvable only with §3's own host shape" }
        }

        /**
         * The request, or null when this decision is not what [HoyPolicy] makes of the row it carries: anything built by hand, a
         * grant that disagrees with its row, a spelling the decoder's cleaner would have altered. This is a guard on the DECISION,
         * not a re-read of the world: **a decision is a SNAPSHOT of the row it was decided from**, so a later `hoy` frame never
         * updates it — a caller must discard its decisions per frame and decide again from the new rows.
         */
        fun approve(): HoyRequest.Approve? =
            (HoyPolicy.decide(row) as? Approvable)?.takeIf { it == this }?.let { HoyRequest.Approve(item) }

        /** Identity of the DECISION, row included: what [approve] compares the policy's fresh answer with. */
        override fun equals(other: Any?): Boolean =
            other is Approvable && other.item == item && other.grant == grant && other.host == host && other.row == row

        override fun hashCode(): Int = listOf(item, grant, host, row).hashCode()

        /** The decision only: the row's text is never printed, so nothing the engine sent ends up in a log. */
        override fun toString(): String = "Approvable($item, $grant, $host)"
    }

    /** A pending row no build of this app may approve, and [why]; rejecting it is still allowed. */
    data class RejectOnly(override val item: String, val why: NotApprovable) : Pending

    /** `execute`: approved on the computer, never from the phone (S2, §7, §13 O3), whatever the app does. */
    data class DesktopOnly(override val item: String) : Pending {
        override val sentence: HoySentence get() = HoySentence.APPROVE_ON_COMPUTER
    }

    /** Not a pending `tool_call`: no button, no request, nothing to say. */
    data class NotPending(override val item: String) : HoyDecision
}

/** The grants the phone may write: exactly §7's `read`, `write` and `network`. `execute` is not one of them. */
enum class HoyGrant { READ, WRITE, NETWORK }

/** Why a pending row is not approvable here; every one of them may still be rejected. */
enum class NotApprovable {
    MISSING_PERMISSION,

    /** The permission is one this build does not know, or its wire spelling is not exactly one it knows (T3c). */
    UNKNOWN_PERMISSION,

    /** A `network` grant whose `grant.host` is missing, was altered by the cleaner, or is not §3's shape: not weighable. */
    HOST_NOT_USABLE,
}

/** The card's sentences, named and never written: T4 resolves each to the app's own string in es and en. */
enum class HoySentence {
    /** S2's own words: «aprobalo en la computadora». */
    APPROVE_ON_COMPUTER,
}

/**
 * The two requests the phone may send about a row (§13: `hoyApprove{item,id?}` and `hoyReject{item,id?}`), as pure data. Not
 * data classes on purpose: with Kotlin 2.0.21 an `internal` constructor still generates a PUBLIC `copy` (checked with `javap`),
 * so a real request could be re-pointed at another item (T3b R1-001). `internal` does keep the constructor out of another module;
 * inside this one the decisions above are the only intended source. Nothing here opens a socket, sends a frame or touches the
 * link — layer 1 sends neither verb.
 */
sealed interface HoyRequest {
    val item: String

    class Approve internal constructor(override val item: String) : HoyRequest {
        override fun equals(other: Any?): Boolean = other is Approve && other.item == item

        override fun hashCode(): Int = item.hashCode()

        override fun toString(): String = "hoyApprove($item)"
    }

    class Reject internal constructor(override val item: String) : HoyRequest {
        override fun equals(other: Any?): Boolean = other is Reject && other.item == item

        override fun hashCode(): Int = item.hashCode()

        override fun toString(): String = "hoyReject($item)"
    }
}

/** What the card does with the answer to a decision. Never a retry and never a re-send (§13, P4). */
object HoyAnswers {
    enum class Instruction {
        /** `hoyDecided{…}`: the `hoy` frame that follows redraws the list and nothing special is drawn. */
        REDRAW,

        /** `error{code:"not_pending"}`: send `hoyList` again, draw nothing special — no dialog and no retry loop. */
        RELIST,

        /** `error{code:"desktop_only"}`: the card says «aprobalo en la computadora». */
        ON_THE_COMPUTER,

        /** Any other code: show it as it arrived and keep the link (only `auth` and `version` are fatal, §10). */
        SHOW_CODE,
    }

    fun decided(): Instruction = Instruction.REDRAW

    fun error(code: String): Instruction = when (code) {
        "not_pending" -> Instruction.RELIST
        "desktop_only" -> Instruction.ON_THE_COMPUTER
        else -> Instruction.SHOW_CODE
    }
}

/**
 * S2's rule as one pure function over the row, and the only producer of an [HoyDecision.Approvable]. It reads `kind`, `status`,
 * their EXACTNESS on the wire, and the row's own `grant.permission`, `grant.host` and its exactness — and NOTHING else: `detail`,
 * `text` and `tool` are display only, so prose that says «read only» can neither widen nor narrow a grant and prose that says
 * «bash» can neither grant nor block one (§7: `grant` is «the one machine-readable statement of what approving gives»). A value
 * the decoder's cleaner would have altered is refused, never repaired (T3c, verifier C1).
 */
object HoyPolicy {
    fun decide(row: HoyItem): HoyDecision {
        val exact = row.exactness
        if (!exact.kind || row.kind != "tool_call") return HoyDecision.NotPending(row.id)
        if (!exact.status || row.status != "pending") return HoyDecision.NotPending(row.id)
        if (!exact.permission) return HoyDecision.RejectOnly(row.id, NotApprovable.UNKNOWN_PERMISSION)
        return when (row.permission) {
            null, "" -> HoyDecision.RejectOnly(row.id, NotApprovable.MISSING_PERMISSION)
            "read" -> HoyDecision.Approvable(row.id, HoyGrant.READ, null, row)
            "write" -> HoyDecision.Approvable(row.id, HoyGrant.WRITE, null, row)
            "execute" -> HoyDecision.DesktopOnly(row.id)
            "network" -> if (exact.host && isApprovableHost(row.host)) {
                HoyDecision.Approvable(row.id, HoyGrant.NETWORK, row.host, row)
            } else {
                HoyDecision.RejectOnly(row.id, NotApprovable.HOST_NOT_USABLE)
            }
            else -> HoyDecision.RejectOnly(row.id, NotApprovable.UNKNOWN_PERMISSION)
        }
    }
}
