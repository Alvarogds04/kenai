package com.kenai.android.link

import org.json.JSONArray
import org.json.JSONObject

/**
 * The model of one bot row of `abitobots` (draft `PROTOCOL-abitobots` §3, §13 @ `376c610`): [provider] and [id] name the model the
 * bot runs on and [local] says whether it is a local account. `accountId` is not kept: nothing of layer 1 draws it.
 */
data class AbitobotModel(val provider: String, val id: String, val local: Boolean)

/**
 * One row of `abitobots`: the fields layer 1 draws. Every open vocabulary ([kind], [status], [ring], [colour] and
 * [permissions]) is kept exactly as it arrived, so a value this build does not know is drawn as one more line and never guessed
 * (§2 rule 4). Nothing here is a decision: what may be approved is T3's policy.
 */
data class Abitobot(
    val id: String,
    val kind: String,
    val name: String,
    val role: String? = null,
    val status: String? = null,
    val ring: String? = null,
    val official: Boolean = false,
    /** Initials or ONE emoji, never a URL, a path or image data (O5); null when the engine sent none or sent one of those. */
    val avatar: String? = null,
    val colour: String? = null,
    val model: AbitobotModel? = null,
    val permissions: List<String> = emptyList(),
    val networkHosts: List<String> = emptyList(),
    val networkPost: Boolean = false,
    /** How many skill rows carried an id; layer 1 draws the count, so their descriptions are not kept. */
    val skillsCount: Int? = null,
    val routinesCount: Int? = null,
    val nextRunAtMs: Long? = null,
    val createdAtMs: Long? = null,
    val lastRunAtMs: Long? = null,
    /** An open vocabulary (`done`, `failed`, …): whatever arrived. */
    val lastRunOutcome: String? = null,
)

/**
 * One row of `hoy` this build knows (`tool_call`, §7). [permission] and [host] are read from the row's own `grant` — «the one
 * machine-readable statement of what approving gives» — and never from [detail] or [text], which arrive already redacted by the
 * engine and are display only (P3). [status], [tool], [kind] and [permission] are open vocabularies, kept as they arrived.
 *
 * [exactness] is the rule that decides an approval (T3c, verifier C1): the four values that decide one — `kind`, `status`,
 * `grant.permission` and `grant.host` — are kept here as this build displays them, AND flagged when the WIRE spelling was not
 * exactly that value (see [AbitobotsDecode.exact]). Nothing is repaired: a value the cleaner would alter is never approvable.
 *
 * Not a data class, and not constructible from outside this module on purpose: a public `copy` would let this app re-grant a row
 * the engine never sent (T3c, C2.1).
 */
class HoyItem internal constructor(
    val id: String,
    val kind: String,
    val botId: String? = null,
    val status: String? = null,
    val tool: String? = null,
    val permission: String? = null,
    val host: String? = null,
    val code: String? = null,
    val detail: String? = null,
    val via: String? = null,
    val text: String? = null,
    val createdAtMs: Long? = null,
    /** Whether each deciding value arrived exactly as this build reads it; all of them when the row was built in-process. */
    val exactness: Exactness = Exactness(),
) {
    override fun equals(other: Any?): Boolean = other is HoyItem &&
        other.id == id && other.kind == kind && other.botId == botId && other.status == status && other.tool == tool &&
        other.permission == permission && other.host == host && other.code == code && other.detail == detail &&
        other.via == via && other.text == text && other.createdAtMs == createdAtMs && other.exactness == exactness

    override fun hashCode(): Int =
        listOf(id, kind, botId, status, tool, permission, host, code, detail, via, text, createdAtMs, exactness).hashCode()
}

/** Which of a `hoy` row's four DECIDING values came off the wire exactly as this build reads them (T3c). */
data class Exactness(
    val kind: Boolean = true,
    val status: Boolean = true,
    val permission: Boolean = true,
    val host: Boolean = true,
)

/**
 * The tolerant reading of the family's frames (§2, §3, §7, §13). Every row is decoded on its own, so a row this build cannot draw
 * — a `kind` it does not know, a missing required field, a `tool_call` with no `grant` — is dropped while the frame stays valid
 * and its other rows are still drawn. Nothing here throws: a row that cannot be read is a dropped row.
 */
object AbitobotsDecode {
    /** The `abitobots` kinds this build draws (§3: open; `abitobot` and Koda's `agent` today). */
    val BOT_KINDS = setOf("abitobot", "agent")
    /** The `hoy` kinds this build draws. Every other kind is one more open value and is skipped (§2 rule 1). */
    val HOY_KINDS = setOf("tool_call")
    private const val MAX_ID = 64
    private const val MAX_NAME = 80
    private const val MAX_ROLE = 120
    private const val MAX_COLOUR = 32
    private const val MAX_VOCABULARY = 64
    private const val MAX_CODE = 40
    private const val MAX_VIA = 120
    /** Over the link `text` and `detail` are capped at 400 by the engine; a longer one is cut here as well (§13). */
    private const val MAX_TEXT = 400
    private const val MAX_HOST = 200
    private const val MAX_HOSTS = 16
    private const val MAX_SKILLS = 32
    private const val MAX_PERMISSIONS = 4
    private const val MAX_MODEL_ID = 200
    private const val MAX_PROVIDER = 60
    private const val MAX_AVATAR_CODEPOINTS = 8

    /** The bot list. [ServerMsg.Abitobots.truncated] is the engine's own flag: rows it left out are not this build's business. */
    fun bots(o: JSONObject): ServerMsg.Abitobots? {
        val rows = o.optJSONArray("abitobots") ?: return null
        val list = (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.let(::bot) }
        return ServerMsg.Abitobots(echo(o), list, o.optBoolean("truncated", false))
    }

    /**
     * The «Hoy» inbox: the rows this build draws, plus a count of the rows of the same frame it could not draw — an undrawable
     * row, an invalid id, a missing `grant`, a non-object element. The frame itself always arrives (§2 rule 1), so it always
     * redraws the list; the count is what keeps an all-skipped frame from looking like «nothing pending». A frame whose `items` is
     * absent, JSON null or not an array is NO frame (null), never an empty inbox: a frame this build cannot read must not clear
     * what is on screen.
     */
    fun hoy(o: JSONObject): ServerMsg.Hoy? {
        val rows = o.optJSONArray("items") ?: return null
        val total = rows.length()
        val list = (0 until total).mapNotNull { rows.optJSONObject(it)?.let(::hoyItem) }
        return ServerMsg.Hoy(echo(o), list, o.optBoolean("truncated", false), total - list.size)
    }

    /** §13: `item` is the row and `status` an open vocabulary, both JSON strings; without either there is no answer to read. */
    fun decided(o: JSONObject): ServerMsg.HoyDecided? {
        val item = str(o, "item") ?: return null
        val status = str(o, "status") ?: return null
        return ServerMsg.HoyDecided(echo(o), item, status)
    }

    /** The `id` a request carried, echoed verbatim: opaque, 1–64 characters, never interpreted (P2, §13). */
    private fun echo(o: JSONObject): String? = id(o, "id")

    /** A wire id as it arrived (R1-001): 1–64 characters without a control character, kept EXACTLY — never trimmed, cut or normalised. */
    private fun id(o: JSONObject, key: String): String? =
        str(o, key)?.takeIf { it.isNotEmpty() && it.length <= MAX_ID && it.none { c -> c.isISOControl() } }

    /**
     * The JSON string at [key]; null when it is absent, a JSON `null` or not a string at all (R1-002): on the phone `optString`
     * answers the four letters "null" for a JSON null, so the raw value is read here instead of its text.
     */
    private fun str(o: JSONObject, key: String): String? = o.opt(key) as? String

    /**
     * A required field of a row: `id`, `kind` and `name` (the row §2 rule 6 keeps shows exactly those, so everything else stays
     * optional and a row missing it is drawn with what arrived).
     */
    private fun bot(o: JSONObject): Abitobot? {
        val id = id(o, "id") ?: return null
        val kind = line(str(o, "kind"), MAX_VOCABULARY) ?: return null
        if (kind !in BOT_KINDS) return null
        val name = line(str(o, "name"), MAX_NAME) ?: return null
        val network = o.optJSONObject("network")
        val routines = o.optJSONObject("routines")
        val lastRun = o.optJSONObject("lastRun")
        return Abitobot(
            id = id,
            kind = kind,
            name = name,
            role = line(str(o, "role"), MAX_ROLE),
            status = line(str(o, "status"), MAX_VOCABULARY),
            ring = line(str(o, "ring"), MAX_VOCABULARY),
            official = o.optBoolean("official", false),
            avatar = avatar(str(o, "avatar")),
            colour = line(str(o, "colour"), MAX_COLOUR),
            model = o.optJSONObject("model")?.let(::model),
            permissions = strings(o.optJSONArray("permissions"), MAX_PERMISSIONS, MAX_VOCABULARY).orEmpty(),
            networkHosts = strings(network?.optJSONArray("hosts"), MAX_HOSTS, MAX_HOST).orEmpty(),
            networkPost = network?.optBoolean("post", false) ?: false,
            skillsCount = skills(o.optJSONArray("skills")),
            routinesCount = routines?.optInt("count", -1)?.takeIf { it in 0..64 },
            nextRunAtMs = routines?.let { ms(it, "nextAt") },
            createdAtMs = ms(o, "createdAt"),
            lastRunAtMs = lastRun?.let { ms(it, "at") },
            lastRunOutcome = lastRun?.let { line(str(it, "outcome"), MAX_VOCABULARY) },
        )
    }

    /**
     * A `hoy` row layer 1 can draw. `grant` is REQUIRED on a `tool_call` and its `permission` with it: without them the row is
     * undrawable and is skipped, never the frame (§7, §2 rule 6). An INEXACT spelling (T3c) never drops the row: the owner can
     * still reject it, so it is kept and flagged in [HoyItem.exactness] instead — refuse, never repair.
     */
    private fun hoyItem(o: JSONObject): HoyItem? {
        val rawKind = str(o, "kind") ?: return null
        val kind = line(rawKind, MAX_VOCABULARY) ?: return null
        if (kind !in HOY_KINDS) return null
        val id = id(o, "id") ?: return null
        val grant = o.optJSONObject("grant") ?: return null
        val rawPermission = str(grant, "permission") ?: return null
        val rawStatus = str(o, "status")
        val rawHost = str(grant, "host")
        return HoyItem(
            id = id,
            kind = kind,
            botId = id(o, "minikoda"),
            status = line(rawStatus, MAX_VOCABULARY),
            tool = line(str(o, "tool"), MAX_VOCABULARY),
            permission = line(rawPermission, MAX_VOCABULARY),
            host = line(rawHost, MAX_HOST),
            code = line(str(o, "code"), MAX_CODE),
            detail = line(str(o, "detail"), MAX_TEXT),
            via = line(str(o, "via"), MAX_VIA),
            text = line(str(o, "text"), MAX_TEXT),
            createdAtMs = ms(o, "createdAt"),
            exactness = Exactness(
                kind = exact(rawKind, MAX_VOCABULARY),
                status = rawStatus == null || exact(rawStatus, MAX_VOCABULARY),
                permission = exact(rawPermission, MAX_VOCABULARY),
                host = rawHost == null || exact(rawHost, MAX_HOST),
            ),
        )
    }

    /**
     * A DECIDING value is EXACT only when the wire spelling already IS what this build reads from it (T3c, verifier C1): nothing
     * [line] would remove (no control or format character), nothing it would trim (whitespace of ANY kind — NBSP and U+3000
     * included), nothing it would cut (its own bound), and not blank. So `" read"`, `"re\u0000ad"` and a 217-character host are
     * not `read` and not that host: they are exactly what arrived, and [com.kenai.android.core.HoyPolicy] refuses them instead of
     * repairing them.
     */
    private fun exact(raw: String, max: Int): Boolean =
        raw.length <= max && raw.isNotBlank() && raw.trim() == raw &&
            raw.none { c -> c.isISOControl() || Character.getType(c) == Character.FORMAT.toInt() }

    /** A model names a provider and an id; one without an id is no model, so the row is drawn without it. */
    private fun model(o: JSONObject): AbitobotModel? {
        val id = line(str(o, "id"), MAX_MODEL_ID) ?: return null
        return AbitobotModel(line(str(o, "provider"), MAX_PROVIDER).orEmpty(), id, o.optBoolean("local", false))
    }

    /**
     * Initials or ONE emoji. A URL, a path and image data are not an avatar any engine sends (O5), so one that looks like them is
     * dropped instead of drawn: absent already means the client draws its own.
     */
    private fun avatar(raw: String?): String? {
        val s = raw?.filter { !it.isISOControl() }?.trim().orEmpty()
        if (s.isEmpty() || s.codePointCount(0, s.length) > MAX_AVATAR_CODEPOINTS) return null
        return s.takeIf { v -> v.none { it == '/' || it == '\\' || it == ':' } }
    }

    /** How many skill rows carry an id, at most [MAX_SKILLS]; null when the field did not arrive. */
    private fun skills(a: JSONArray?): Int? =
        a?.let { arr -> (0 until arr.length()).count { (arr.optJSONObject(it)?.opt("id") as? String)?.isNotEmpty() == true }.coerceAtMost(MAX_SKILLS) }

    /** A bounded one-line display value: control characters removed and cut; null when nothing is left. Never a default. */
    private fun line(raw: String?, max: Int): String? = raw?.filter { !it.isISOControl() }?.trim()?.take(max)?.ifBlank { null }

    private fun strings(a: JSONArray?, max: Int, each: Int): List<String>? =
        a?.let { arr -> (0 until arr.length()).mapNotNull { line(arr.opt(it) as? String, each) }.take(max) }

    /** An epoch-ms timestamp: a positive number or nothing. The island's ISO strings are its own rule, never the link's (§2, O6). */
    private fun ms(o: JSONObject, key: String): Long? = o.optLong(key, 0L).takeIf { it > 0L }
}
