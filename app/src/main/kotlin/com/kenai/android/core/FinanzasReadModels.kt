package com.kenai.android.core

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import org.json.JSONObject

/**
 * A category kind, as `categoryKind` and `/categorias`' `kind` spell it in English (contract S4: `expense | income | transfer |
 * investment`). A value this build does not know is KEPT as it arrived — [Unknown] — so a page can say «desconocido» about
 * the very value the server sent, instead of defaulting it to the first case, dropping the row or crashing (S5).
 */
sealed interface FinanzasKind {
    data object Expense : FinanzasKind
    data object Income : FinanzasKind
    data object Transfer : FinanzasKind
    data object Investment : FinanzasKind
    data class Unknown(val raw: String) : FinanzasKind

    companion object {
        /** [raw] exactly as the bytes spell it: the four known values, everything else as [Unknown]. */
        fun of(raw: String): FinanzasKind = when (raw) {
            "expense" -> Expense
            "income" -> Income
            "transfer" -> Transfer
            "investment" -> Investment
            else -> Unknown(raw)
        }
    }
}

/**
 * A movement's `status`, as the bytes spell it: `interno | confirmada | sugerida | sin categoria`. The last one has **no
 * accent** — a category's *name* is `Sin categoría`, with one, and the two are different things. An unknown value is kept
 * as [Unknown] for the same reason as [FinanzasKind]'s.
 */
sealed interface FinanzasRowStatus {
    data object Interno : FinanzasRowStatus
    data object Confirmada : FinanzasRowStatus
    data object Sugerida : FinanzasRowStatus
    data object SinCategoria : FinanzasRowStatus
    data class Unknown(val raw: String) : FinanzasRowStatus

    companion object {
        fun of(raw: String): FinanzasRowStatus = when (raw) {
            "interno" -> Interno
            "confirmada" -> Confirmada
            "sugerida" -> Sugerida
            "sin categoria" -> SinCategoria
            else -> Unknown(raw)
        }
    }
}

/**
 * One row of `/movimientos`, as the answer carries it (S1, S10). [amountCents] is **signed** exactly as the server sent it: a
 * payment out is negative, money in positive, and an internal transfer is still signed — [isInternal] and [status] are what
 * say it is a traspaso, never the sign alone. Nothing is re-signed, re-ordered or reconciled here.
 *
 * `id`, `date`, `concept`, `amountCents`, `status` and `isInternal` are required: a row without one of them is not a row this
 * app reads (the whole answer becomes [FinanzasReadResult.NotUnderstood]) rather than a row with an invented figure. Every
 * other value is `null` when the answer says null or says nothing — a `balanceCents: null` means the statement declares no
 * balance and is never `0` (S2) — and a present value of another type is an answer this app does not understand (R3-001).
 */
data class FinanzasMovement(
    val id: Long,
    val date: String,
    val concept: String,
    val amountCents: Long,
    val status: FinanzasRowStatus,
    val isInternal: Boolean,
    val bank: String?,
    val accountName: String?,
    val accountKind: String?,
    val balanceCents: Long?,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryKind: FinanzasKind?,
    val groupKey: String?,
)

/**
 * `/movimientos`' answer: the month it is about ([month] is `null` when the request carried no `mes`), the server's [total]
 * and the rows. [total] is kept **apart** from [movements] and is never derived from their size: the «hay más» guard reads
 * the difference (S3), even though this server never caps and always sends `total == movements.size` (S3-der).
 */
data class FinanzasMovements(val month: String?, val total: Long, val movements: List<FinanzasMovement>)

/**
 * One row of `/meses`: `incomeCents` and `expenseCents` are **positive magnitudes** and `netCents` is their difference, which
 * may be negative (S10). [count] excludes internal rows (and transfer/investment ones) while the movements list includes
 * them — the app shows both as answered and reconciles neither (S9). A month with only internal rows is listed with `0`s.
 */
data class FinanzasMonthSummary(
    val month: String,
    val count: Long,
    val incomeCents: Long,
    val expenseCents: Long,
    val netCents: Long,
    val pending: Long,
)

/** `/meses`' answer, newest first as the server answers it. An empty list is a database with no movements: there is no flag. */
data class FinanzasMonths(val months: List<FinanzasMonthSummary>)

/** One row of `/categorias`. [name] keeps its accents (`Restauración`, `Nómina`); `Sin categoría` here is a name. */
data class FinanzasCategory(val id: Long, val name: String, val kind: FinanzasKind)

/** `/categorias`' answer, in the order the server answered. */
data class FinanzasCategories(val categories: List<FinanzasCategory>)

/**
 * The UTC clock of S5: a timestamp is read as `YYYY-MM-DD HH:MM:SS` **in UTC**, never in the phone's zone, so the same bytes
 * are the same instant everywhere. No field of these three routes carries one today (S5-der), so nothing calls [instant];
 * it is here, and tested, for the day a field does.
 */
object FinanzasUtc {
    private val SHAPE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)

    /** The instant [raw] denotes, or `null` when it is not that shape or not a real moment (`2026-02-30` is not). */
    fun instant(raw: String): Instant? = try {
        java.time.LocalDateTime.parse(raw, SHAPE).toInstant(ZoneOffset.UTC)
    } catch (_: DateTimeParseException) {
        null
    }
}

/**
 * The decoders of the three list routes (T2a). Every figure is the answer's own: an integer arrives as a `Long` and a
 * `null` stays `null`, a key this build does not know is ignored (the additive rule, S5), and an array's order is preserved.
 * The reading rules themselves live below, at file level, so the plan decoder (T2b) reads a value the same way.
 *
 * A required value that is absent, JSON `null` or not the type the contract says makes the whole answer `null` — which the
 * client reports as [FinanzasReadResult.NotUnderstood] — because the alternative would be a figure this app invented.
 */
object FinanzasDecode {
    fun movements(data: JSONObject): FinanzasMovements? {
        val rows = data.optJSONArray("movements") ?: return null
        val total = data.integer("total") ?: return null
        if (!data.optionalFits("month", ::isText)) return null
        val list = ArrayList<FinanzasMovement>(rows.length())
        for (i in 0 until rows.length()) list += movement(rows.optJSONObject(i) ?: return null) ?: return null
        return FinanzasMovements(data.text("month"), total, list)
    }

    fun months(data: JSONObject): FinanzasMonths? {
        val rows = data.optJSONArray("months") ?: return null
        val list = ArrayList<FinanzasMonthSummary>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: return null
            list += FinanzasMonthSummary(
                month = row.text("month") ?: return null,
                count = row.integer("count") ?: return null,
                incomeCents = row.integer("incomeCents") ?: return null,
                expenseCents = row.integer("expenseCents") ?: return null,
                netCents = row.integer("netCents") ?: return null,
                pending = row.integer("pending") ?: return null,
            )
        }
        return FinanzasMonths(list)
    }

    fun categories(data: JSONObject): FinanzasCategories? {
        val rows = data.optJSONArray("categories") ?: return null
        val list = ArrayList<FinanzasCategory>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: return null
            list += FinanzasCategory(
                id = row.integer("id") ?: return null,
                name = row.text("name") ?: return null,
                kind = FinanzasKind.of(row.text("kind") ?: return null),
            )
        }
        return FinanzasCategories(list)
    }

    private fun movement(row: JSONObject): FinanzasMovement? {
        // R3-001: the TYPE of every optional field is checked before it is read, so a malformed value is not read as absence.
        val optionalsFit = row.optionalFits("bank", ::isText) && row.optionalFits("accountName", ::isText) &&
            row.optionalFits("accountKind", ::isText) && row.optionalFits("balanceCents", ::isInteger) &&
            row.optionalFits("categoryId", ::isInteger) && row.optionalFits("categoryName", ::isText) &&
            row.optionalFits("categoryKind", ::isText) && row.optionalFits("groupKey", ::isText)
        if (!optionalsFit) return null
        return FinanzasMovement(
            id = row.integer("id") ?: return null,
            date = row.text("date") ?: return null,
            concept = row.text("concept") ?: return null,
            amountCents = row.integer("amountCents") ?: return null,
            status = FinanzasRowStatus.of(row.text("status") ?: return null),
            isInternal = row.flag("isInternal") ?: return null,
            bank = row.text("bank"),
            accountName = row.text("accountName"),
            accountKind = row.text("accountKind"),
            balanceCents = row.integer("balanceCents"),
            categoryId = row.integer("categoryId"),
            categoryName = row.text("categoryName"),
            categoryKind = row.text("categoryKind")?.let(FinanzasKind::of),
            groupKey = row.text("groupKey"),
        )
    }
}

/**
 * The reading rules every decoder of a finanzas answer shares (KN-38 T2a, reused by the plan decoder of T2b): they live at
 * file level so both decoders read a value the same way, instead of growing a second copy of the three-case rule.
 */

/**
 * An integer as the bytes carry it, or `null`. Cents are integers (contract), so a `Double` is no figure at all — it is
 * refused rather than truncated — and `opt` is read instead of `optLong`/`optInt`, which answer `0` for an absent key: a
 * missing value must never become a zero figure (S2).
 */
internal fun JSONObject.integer(key: String): Long? = when (val value = opt(key)) {
    is Int -> value.toLong()
    is Long -> value
    else -> null
}

internal fun JSONObject.text(key: String): String? = opt(key) as? String

internal fun JSONObject.flag(key: String): Boolean? = opt(key) as? Boolean

/** R3-001, three cases kept apart: absent or JSON `null` fits (the answer says nothing), the contract's type fits, and a present value of any other type does NOT — the whole answer is refused, not read as `null`. */
internal fun JSONObject.optionalFits(key: String, accept: (Any) -> Boolean): Boolean =
    (if (isNull(key)) null else opt(key))?.let(accept) ?: true

internal fun isText(value: Any): Boolean = value is String

internal fun isInteger(value: Any): Boolean = value is Int || value is Long

internal fun isObject(value: Any): Boolean = value is JSONObject
