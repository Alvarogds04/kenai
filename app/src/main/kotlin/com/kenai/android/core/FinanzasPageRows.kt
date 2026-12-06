package com.kenai.android.core

import java.text.BreakIterator
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * How a page's single sentence reads (KN-38 T5): [PROGRESS] while one read is on its way, [WARNING] for everything else the
 * page has to say when it cannot show rows — a missing key, a failed read, an answer that contradicts itself.
 */
enum class FinanzasSeverity { PROGRESS, WARNING }

/** The direction of a figure, as a hint for the drawing layer only: the sign itself is always said with a word (S1). */
enum class FinanzasTone { PLAIN, OUT, IN }

/** One line of a row: the column label it sits under, the value, and the hint above. */
data class FinanzasPageLine(val label: String, val value: String, val tone: FinanzasTone = FinanzasTone.PLAIN)

/** One row of a list page: its lines, in the order the page's header names them. */
data class FinanzasPageRow(val lines: List<FinanzasPageLine>)

/** What a page draws and nothing else: one [Message], or a titled list with an optional [note] under it. */
sealed interface FinanzasPageView {
    data class Message(val text: String, val severity: FinanzasSeverity) : FinanzasPageView

    /**
     * [title] always says the page and, when the page has a month, which month in the owner's language (S11). [header] names
     * the columns the row lines use. [note] is the one sentence a list may carry — «hay más», «sin movimientos», or the page's
     * own explanation of a figure it draws (F9's months note) — and is `null` when the page has none.
     */
    data class Rows(
        val title: String,
        val header: List<String>,
        val rows: List<FinanzasPageRow>,
        val note: String?,
    ) : FinanzasPageView
}

/**
 * The sentences, page titles and column labels a page needs, handed in from outside so this file stays Android-free and pure.
 * It is deliberately SEPARATE from [FinanzasWords]: the formatter's interface does not grow a page's vocabulary, and T5's C3
 * backs both with string resources. Every property is an app-owned word — never a server sentence, never an English server
 * text, never a `finanzas …` command (L6) — and the words are reused from KN-37's `finanzas_result_*` where they exist:
 * [accessDenied], [tokenRejected], [offline] and [notUnderstood] are those keys, plus [busy] for a `429`.
 */
interface FinanzasLabels {
    /** The page's own name: «Movimientos», «Meses», «Categorías», «Plan», «Panel». */
    fun pageTitle(page: FinanzasPage): String

    /**
     * A page that has a month: the page's own name and the month label, in one title (S11). The month arrives already in the
     * owner's language, and the sentence is one string resource with one slot — `finanzas_page_movimientos_month` today.
     */
    fun pageTitleWithMonth(page: FinanzasPage, month: String): String

    val columnDate: String
    val columnConcept: String
    val columnAmount: String
    val columnSign: String
    val columnStatus: String
    val columnCategory: String
    val columnAccount: String

    /**
     * F10: the ACCOUNT a movement belongs to, by the name the answer gives it (`movements[].accountName`, the samples'
     * field table at `/home/alvaro/Apps/finanzas/odd/api-samples/README.md:183-184`; the producer's `MovementRow` is «already
     * joined with its account and category», `/home/alvaro/Apps/finanzas/src/core/movements.ts:93-104`, and the name comes from
     * `a.name AS account_name` at `:209`). Without it a month with several accounts draws balances nobody can attribute —
     * every row's kind is «cuenta».
     */
    val columnAccountName: String

    /**
     * F10: the BANK of that account (`movements[].bank`, same field table, same join). Its own label, because the account's
     * name and its bank are two facts the answer states separately.
     */
    val columnBank: String

    val columnBalance: String
    val columnMonth: String

    /** S9: the raw `count` of `/meses`, which does not reconcile with the movements page — the label never claims it does. */
    val columnCount: String
    val columnIncome: String
    val columnExpense: String
    val columnNet: String
    val columnPending: String

    /**
     * F9: what `/meses`'s `count` counts, said ONCE under the months list. The samples' README names it
     * (`/home/alvaro/Apps/finanzas/odd/api-samples/README.md:140-160` and the per-key table at `:201`: `count` leaves out the
     * internal rows and the rows of the `transfer`/`investment` kinds), and so does the producer's own KDoc
     * (`/home/alvaro/Apps/finanzas/src/core/movements.ts:612-621`, and `MonthSummary.count` at `:143-144`). It matters because a
     * month that only holds internal rows is still LISTED with `count: 0` (`meses.json`, `2026-04`): without this sentence the
     * owner reads a month of zeros as a month of nothing.
     */
    val monthsCountMeaning: String

    val columnKind: String

    val loading: String

    /** No key is saved: the page points at Ajustes › Finanzas, which is where it is fixed. Never «sin conexión». */
    val noKey: String

    /** The saved key could not be opened just now: it may be temporary, it must not be replaced. Never «sin conexión». */
    val keyUnreadable: String
    val badMonth: String
    val inconsistent: String

    /** A `400`: finanzas refused a parameter, and not one character of its English prose is drawn (S7). */
    val refused: String

    /** A `503` with no wait to quote: finanzas answered and could not do it. */
    val busyLater: String
    val accessDenied: String
    val tokenRejected: String
    val offline: String
    val notUnderstood: String

    /**
     * S3: how many rows are shown, and that there are more. Only the shown count is a figure of this sentence, and the
     * number arrives as the number it is: the resource's `%1$d` draws it, so no page formats a figure by hand.
     */
    fun moreThanShown(shown: Long): String

    /** A `429`: finanzas asked to wait this many seconds. Reuses KN-37's `finanzas_result_busy`, whose `%1$d` draws it. */
    fun busy(seconds: Long): String
}

/**
 * KN-38 T5, commit C1 (S1, S2, S3, S9, S11, L6): what the three LIST pages say — movimientos, meses and categorias — decided in
 * pure code, so the Compose layer only draws what this returns and every decision is testable on the JVM.
 *
 * **No figure is computed here and none is formatted here.** Every number a row shows is an output of [FinanzasFormat]
 * (`money` for a signed figure, `magnitude` for a contract magnitude, `movementAmount` for a movement's row), asked for the
 * family the document names, never for the value that happens to be in hand (S10). A count (`count`, `total`, `pending`) is
 * not money: it is drawn by [digits] as the plain digits the formatter uses everywhere, never grouped, never with a currency.
 *
 * **The app's own words, always** (L6): a sentence here comes from [FinanzasLabels] or from [FinanzasWords], an enum goes
 * through [FinanzasFormat.word], and the owner's DATA — a movement's concept, a category's name, a date — is shown as data,
 * trimmed and truncated by [shownData] and never interpreted: no markup is stripped, no format is expanded, no `finanzas …`
 * command is passed on. A `null` category is the uncategorised word, a `null` account kind is the unknown word, and a `null`
 * balance is the unknown word ON a balance line the header promised — never no line at all, and never a `0` (S2, R3-001).
 *
 * **The states** (see [FinanzasReadState]): a page that is loading draws its one sentence and NO row, so no stale figure
 * survives a second read. `NoKey` and `KeyUnreadable` are two different sentences and neither is «sin conexión», which belongs
 * to [FinanzasReadResult.Offline] alone. `Empty` is the page's own empty sentence ([FinanzasFormat.emptyPage]) with no figure
 * in it, `MoreThanShown` says how many rows are shown and that there are more (S3, and never draws `total` as a complete
 * list), `Inconsistent` says the answer does not add up and draws nothing, and every `Unavailable` cause gets its one
 * sentence. The pages are [FinanzasPage]; the PLAN page is delegated to [FinanzasPlanRows] (C2) and the DASHBOARD page to
 * [FinanzasDashboardRows] (C2b), which own their figures and their own labels: this file draws neither — never a figure of a
 * page it does not present — and hands both the answer and the state's own note.
 */
object FinanzasPageRows {
    /** The longest piece of the owner's data a line draws before the ellipsis: one row, one line, never a wall of text. */
    private const val MAX_DATA = 80

    /** What ends a truncated value. One character, so the cut length is exactly [MAX_DATA]. */
    private const val ELLIPSIS = "…"

    private val ZWNJ: Int = 0x200C // U+200C ZERO WIDTH NON-JOINER: a format character, but text inside a real name (R1-001).
    private val ZWJ: Int = 0x200D // U+200D ZERO WIDTH JOINER: the other one, U+200D.

    private val SPANISH: Locale = Locale.forLanguageTag("es")
    private val ENGLISH: Locale = Locale.ENGLISH

    /**
     * A `YYYY-MM` month in the owner's language: «marzo de 2026», «March 2026» (S11). Two languages only, read exactly as
     * [FinanzasFormat] reads one — Spanish for every `es` tag, English for every other locale — so no page mixes a Spanish
     * month with English figures. No clock is read. Anything that is not a month this app would ask finanzas about is
     * [unknown]: a malformed month is never drawn, and neither is the text the owner typed.
     */
    fun monthLabel(raw: String?, locale: Locale, unknown: String): String {
        val month = raw?.let(FinanzasMonth::parse) ?: return unknown
        val named = Month.of(month.value.substring(5, 7).toInt())
        val year = month.value.substring(0, 4).toInt()
        return if (locale.language == "es") {
            "${named.getDisplayName(TextStyle.FULL, SPANISH)} de $year"
        } else {
            "${named.getDisplayName(TextStyle.FULL, ENGLISH)} $year"
        }
    }

    /** The whole page: one state, one page, one language, the words it draws and the labels it reads. Pure and thread-safe. */
    fun of(
        state: FinanzasReadState,
        page: FinanzasPage,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
        planLabels: FinanzasPlanLabels,
        dashboardLabels: FinanzasDashboardLabels,
    ): FinanzasPageView = when (state) {
        FinanzasReadState.NotAsked -> rows(page, null, locale, words, labels, null, planLabels, dashboardLabels)
        // A read on its way: the sentence and nothing else, so a figure of the last answer is never left standing (S8).
        is FinanzasReadState.Loading -> FinanzasPageView.Message(labels.loading, FinanzasSeverity.PROGRESS)
        is FinanzasReadState.Loaded -> rows(page, state.answer, locale, words, labels, null, planLabels, dashboardLabels)
        is FinanzasReadState.Empty ->
            rows(page, state.answer, locale, words, labels, FinanzasFormat.emptyPage(page, words), planLabels, dashboardLabels)
        is FinanzasReadState.MoreThanShown ->
            rows(page, state.answer, locale, words, labels, labels.moreThanShown(shownRows(state.answer)), planLabels, dashboardLabels)
        // Understood and contradictory: neither figure is dropped to 0 nor drawn as if they agreed.
        is FinanzasReadState.Inconsistent -> FinanzasPageView.Message(labels.inconsistent, FinanzasSeverity.WARNING)
        FinanzasReadState.NoKey -> FinanzasPageView.Message(labels.noKey, FinanzasSeverity.WARNING)
        FinanzasReadState.KeyUnreadable -> FinanzasPageView.Message(labels.keyUnreadable, FinanzasSeverity.WARNING)
        is FinanzasReadState.Unavailable -> FinanzasPageView.Message(sentence(state.cause, labels), FinanzasSeverity.WARNING)
    }

    /** One cause, one of the app's sentences: KN-37's own words where they exist, and one of its own where they do not. */
    private fun sentence(cause: FinanzasReadResult<Nothing>, labels: FinanzasLabels): String = when (cause) {
        FinanzasReadResult.AccessNotAuthorised -> labels.accessDenied
        FinanzasReadResult.NotRecognised -> labels.tokenRejected
        is FinanzasReadResult.RateLimited -> labels.busy(cause.retryAfterSeconds.toLong())
        FinanzasReadResult.Busy -> labels.busyLater
        FinanzasReadResult.Offline -> labels.offline
        FinanzasReadResult.ParameterRefused -> labels.refused
        FinanzasReadResult.NotUnderstood -> labels.notUnderstood
        FinanzasReadResult.BadMonth -> labels.badMonth
        // Not a cause a page can be in: a failure carries no answer, so this case is unreachable through FinanzasReadState.
        is FinanzasReadResult.Loaded<*> -> labels.notUnderstood
    }

    /** How many rows the answer brought — the shown count of the «hay más» sentence, never its `total` (S3). */
    private fun shownRows(answer: FinanzasAnswer): Long = when (answer) {
        is FinanzasAnswer.Movements -> answer.answer.movements.size.toLong()
        is FinanzasAnswer.Months -> answer.answer.months.size.toLong()
        is FinanzasAnswer.Categories -> answer.answer.categories.size.toLong()
        is FinanzasAnswer.Plan, is FinanzasAnswer.Dashboard -> 0L
    }

    /**
     * A page of rows: the title of the page (and of its month, when it has one), the columns, the rows the answer carries in
     * the order it carries them, and the one note the state adds. An answer that is not this page's answer answers the page's
     * title and no row at all.
     *
     * The PLAN page is C2's and the DASHBOARD page is C2b's, each delegated whole to its presenter, which builds its title, its
     * columns, its rows and its own note; the state's note wins when the state has one (a page that is not loaded says why, and
     * never draws a figure).
     */
    private fun rows(
        page: FinanzasPage,
        answer: FinanzasAnswer?,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
        note: String?,
        planLabels: FinanzasPlanLabels,
        dashboardLabels: FinanzasDashboardLabels,
    ): FinanzasPageView {
        if (page == FinanzasPage.PLAN) {
            val plan = FinanzasPlanRows.of((answer as? FinanzasAnswer.Plan)?.answer, locale, words, labels, planLabels)
            return note?.let { plan.copy(note = it) } ?: plan
        }
        if (page == FinanzasPage.DASHBOARD) {
            val dashboard = FinanzasDashboardRows.of((answer as? FinanzasAnswer.Dashboard)?.answer, locale, words, labels, dashboardLabels)
            return note?.let { dashboard.copy(note = it) } ?: dashboard
        }
        val body = answer?.let { body(it, page, locale, words, labels) }
        return FinanzasPageView.Rows(
            title = title(page, body?.first, locale, words, labels),
            header = header(page, labels),
            rows = body?.second.orEmpty(),
            // The state's own sentence wins; when it has none, the page may explain one of its own figures (F9).
            note = note ?: explanation(answer, labels),
        )
    }

    /**
     * F9: the ONE sentence a page adds under its list when nothing else has to be said, and the only page that has one today.
     * The months page's `count` leaves out the internal rows and the `transfer`/`investment` kinds — the samples' README names
     * it (`/home/alvaro/Apps/finanzas/odd/api-samples/README.md:140-160`, `:201`) and so does the producer
     * (`/home/alvaro/Apps/finanzas/src/core/movements.ts:612-621`) — so `<Movimientos contados> 0` on a month that only holds
     * internal rows (`meses.json`, `2026-04`) reads as a month of nothing. The sentence says what the figure counts, never how
     * much: it carries no figure of its own (S4).
     *
     * It is drawn ONLY when the answer brought months. An empty list already has the page's own «sin meses» sentence (which
     * wins the one note slot), and a page that was not asked says nothing at all.
     */
    private fun explanation(answer: FinanzasAnswer?, labels: FinanzasLabels): String? = when {
        answer is FinanzasAnswer.Months && answer.answer.months.isNotEmpty() -> labels.monthsCountMeaning
        else -> null
    }

    /** The month the page is about (for the title) and the rows of its answer, or `null` for a page this commit does not draw. */
    private fun body(
        answer: FinanzasAnswer,
        page: FinanzasPage,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
    ): Pair<String?, List<FinanzasPageRow>>? = when (page) {
        FinanzasPage.MOVIMIENTOS -> (answer as? FinanzasAnswer.Movements)?.answer?.let { movements ->
            movements.month to movements.movements.map { movementRow(it, locale, words, labels) }
        }
        FinanzasPage.MESES -> (answer as? FinanzasAnswer.Months)?.answer?.let { months ->
            null to months.months.map { monthRow(it, locale, words, labels) }
        }
        FinanzasPage.CATEGORIAS -> (answer as? FinanzasAnswer.Categories)?.answer?.let { categories ->
            null to categories.categories.map { categoryRow(it, words, labels) }
        }
        // Both are delegated above, whole; nothing of them is drawn on this path.
        FinanzasPage.PLAN, FinanzasPage.DASHBOARD -> null
    }

    /** The page's name, and the month in the owner's language when the page has one (S11). */
    private fun title(
        page: FinanzasPage,
        month: String?,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
    ): String {
        val base = labels.pageTitle(page)
        return month?.let { labels.pageTitleWithMonth(page, monthLabel(it, locale, words.unknown)) } ?: base
    }

    /** The columns of a page, in the order its rows write their lines. */
    private fun header(page: FinanzasPage, labels: FinanzasLabels): List<String> = when (page) {
        FinanzasPage.MOVIMIENTOS -> listOf(
            labels.columnDate,
            labels.columnConcept,
            labels.columnAmount,
            labels.columnSign,
            labels.columnStatus,
            labels.columnCategory,
            labels.columnAccount,
            labels.columnAccountName,
            labels.columnBank,
            labels.columnBalance,
        )
        FinanzasPage.MESES -> listOf(
            labels.columnMonth,
            labels.columnCount,
            labels.columnIncome,
            labels.columnExpense,
            labels.columnNet,
            labels.columnPending,
        )
        FinanzasPage.CATEGORIAS -> listOf(labels.columnCategory, labels.columnKind)
        FinanzasPage.PLAN, FinanzasPage.DASHBOARD -> emptyList()
    }

    /**
     * One row of `/movimientos`: the date and the concept as data, [FinanzasFormat.movementAmount]'s own text and word (an
     * internal row is a traspaso and keeps its own sign, S10), the status word, the category's name or the uncategorised word,
     * the account kind through its own word, the account's NAME and its BANK as the answer states them (F10 — the kind alone
     * said «cuenta» on every row, so a month of several accounts showed balances nobody could attribute), and the balance
     * through `money` — ALWAYS, because [header] names a balance column and a reader cannot tell a missing line from a
     * misaligned one (R3-001). A `null` balance is therefore `money`'s own answer, the unknown word, and a real `0` stays
     * `0,00 €` — the answer said zero, which is a figure (S2). Its tone stays the default: [FinanzasTone] only hints a
     * DIRECTION, and an unknown balance has none.
     *
     * The date, the concept, the account and the bank are the lines a row may NOT have: they are drawn only when the answer
     * carries them after [shownData]'s cleaning (see [data]) — a blank-after-cleaning date or concept draws NO line at all,
     * never a label over an empty value. An absent account is not an unknown account — there is nothing to say, and no line
     * is drawn.
     */
    private fun movementRow(
        movement: FinanzasMovement,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
    ): FinanzasPageRow {
        val amount = FinanzasFormat.movementAmount(movement, locale, words)
        val tone = when {
            amount.word == words.unknown -> FinanzasTone.PLAIN
            movement.amountCents < 0 -> FinanzasTone.OUT
            else -> FinanzasTone.IN
        }
        val lines = buildList {
            // The never-draw-an-empty-value rule of [data] reaches the row's own opening lines too: a date or a concept that
            // is blank once [shownData] has cleaned it draws NO line, never a label over an empty value (S2/never-empty).
            data(labels.columnDate, movement.date)?.let(::add)
            data(labels.columnConcept, movement.concept)?.let(::add)
            add(FinanzasPageLine(labels.columnAmount, amount.text, tone))
            add(FinanzasPageLine(labels.columnSign, amount.word, tone))
            add(FinanzasPageLine(labels.columnStatus, FinanzasFormat.word(movement.status, words)))
            add(FinanzasPageLine(labels.columnCategory, movement.categoryName?.let(::shownData) ?: words.statusUncategorised))
            add(FinanzasPageLine(labels.columnAccount, FinanzasFormat.accountKind(movement.accountKind, words)))
            // F10: the account it belongs to and its bank, under their own labels, never merged and never filled in.
            data(labels.columnAccountName, movement.accountName)?.let(::add)
            data(labels.columnBank, movement.bank)?.let(::add)
            add(FinanzasPageLine(labels.columnBalance, FinanzasFormat.money(movement.balanceCents, locale, words).text))
        }
        return FinanzasPageRow(lines)
    }

    /**
     * F10: one line of the owner's data — the label and the value — or NO line at all. It is `null` when the answer carried
     * nothing for the field (a `null` is «the answer did not say», so there is nothing to label) and also when the value is
     * blank once [shownData] has cleaned it (a label over an empty line would say less than no line at all, and a page must
     * never draw an empty value). What is left then goes through the SAME rule a concept does: controls dropped, whitespace
     * collapsed, 80 characters and the ellipsis.
     */
    private fun data(label: String, raw: String?): FinanzasPageLine? =
        raw?.let(::shownData)?.takeIf { it.isNotEmpty() }?.let { FinanzasPageLine(label, it) }

    /**
     * One row of `/meses`: the month in the owner's language, the answer's own `count` under a label that never claims it is
     * the movements page's total (S9), `incomeCents` and `expenseCents` as the MAGNITUDES they are, `netCents` as the signed
     * figure it is (it may be negative, S10), and `pending` as a count with its own word.
     */
    private fun monthRow(
        summary: FinanzasMonthSummary,
        locale: Locale,
        words: FinanzasWords,
        labels: FinanzasLabels,
    ): FinanzasPageRow = FinanzasPageRow(
        listOf(
            FinanzasPageLine(labels.columnMonth, monthLabel(summary.month, locale, words.unknown)),
            FinanzasPageLine(labels.columnCount, digits(summary.count)),
            FinanzasPageLine(labels.columnIncome, FinanzasFormat.magnitude(summary.incomeCents, locale, words).text),
            FinanzasPageLine(labels.columnExpense, FinanzasFormat.magnitude(summary.expenseCents, locale, words).text),
            FinanzasPageLine(labels.columnNet, FinanzasFormat.money(summary.netCents, locale, words).text),
            FinanzasPageLine(labels.columnPending, digits(summary.pending)),
        ),
    )

    /** One row of `/categorias`: the name as data — `Sin categoría` here is a name, with its accent — and the kind as a word. */
    private fun categoryRow(category: FinanzasCategory, words: FinanzasWords, labels: FinanzasLabels): FinanzasPageRow =
        FinanzasPageRow(
            listOf(
                FinanzasPageLine(labels.columnCategory, shownData(category.name)),
                FinanzasPageLine(labels.columnKind, FinanzasFormat.word(category.kind, words)),
            ),
        )

    /**
     * A COUNT, drawn as the plain digits the formatter uses everywhere — never grouped, never with a currency, because a
     * count is not money. A count is the answer's own integer: nothing here adds, subtracts or divides. Internal because the
     * plan and the dashboard pages (C2, C2b) draw their own counts through it instead of growing a second one.
     */
    internal fun digits(value: Long): String = value.toString()

    /**
     * The owner's data, ready for one line: every character that is not part of the text the owner can READ is dropped, then
     * every run of whitespace and every control character becomes ONE space, the ends are trimmed, and a value longer than
     * [MAX_DATA] is cut at the last character boundary [BreakIterator] names and ended with [ELLIPSIS]: never in the middle
     * of a pair of surrogate halves, never between a joiner and the character it joins — whatever the 80 units would split is
     * dropped whole before the ellipsis. Nothing else is
     * done to it: `<`, `%s` and `{x}` are the owner's characters and are drawn as they are, never escaped, never expanded and
     * never executed (L6). Internal because a page's own label can carry the owner's data (C2's category and cut lines) and
     * must pass it through THIS rule, not a second copy of it.
     *
     * **F14: the cleaning comes BEFORE the collapse and BEFORE the cut**, so what is measured is what the owner will see.
     * Every Unicode FORMAT character is dropped except the two joiners (F17): one of them reorders the line around itself — an
     * RLO makes the rest of the row read backwards — or hides the character next to it, and none is text the owner wrote to be
     * read. The rule is the CATEGORY, not a list of names. And so are the surrogate halves that are not a character at all:
     *
     * - **Unpaired surrogates**: half of a pair is not a character at all (`String` can hold one), and it can never be drawn.
     *   A PAIR — an emoji, a character outside the basic plane — is one character of the owner's text and stays whole.
     *
     * **R1-001/R3-002: a JOINER is not one of them.** `U+200D` (zero-width joiner) and `U+200C` (zero-width non-joiner) are
     * part of names the owner really has — «👩‍💻» is one character built from a pair, a joiner and a pair, and Persian
     * words carry the non-joiner between their parts — so dropping them SPLIT those names instead of neutralising anything.
     * They stay byte for byte, and they are the ONLY format characters that do.
     *
     * **F17: what is left with no visible character is blank.** A value of nothing but whitespace and/or those two joiners is
     * the empty string, as an empty value is: a joiner alone is not text the owner can read, so no label is drawn over it and a
     * page that JOINS a list of names drops it. An invisible that is not a joiner cannot keep a value alive either — it is
     * gone BEFORE the check, so it neither counts as text nor buys room before the [MAX_DATA] cut.
     */
    internal fun shownData(text: String): String {
        val readable = text.withoutFormattingButJoiners()
        // Every blank becomes one space, and the empty pieces around them are dropped: that collapses a run and trims the ends.
        val trimmed = readable.map { if (isBlank(it)) ' ' else it }.joinToString("").split(' ').filter { it.isNotEmpty() }.joinToString(" ")
        // F17: nothing the owner can read — only whitespace and/or the two joiners — is blank, however long it is.
        if (trimmed.none { it.code != ZWNJ && it.code != ZWJ && !isBlank(it) }) return ""
        if (trimmed.length <= MAX_DATA) return trimmed
        // The cut falls on a CHARACTER boundary ([BreakIterator]'s own character break), then walks BACKWARD over whatever
        // the 80 units would split: a pair of surrogate halves straddling the cut, a joiner dangling at its end, or a ZWJ
        // sequence it would cut in half — any partly drawn one is dropped WHOLE before the [ELLIPSIS], so the owner never
        // reads half one of their own characters (F14).
        val breaker = BreakIterator.getCharacterInstance()
        breaker.setText(trimmed)
        var cut = breaker.preceding(MAX_DATA + 1)
        while (cut > 0) {
            val splitsNext = trimmed[cut].code == ZWNJ || trimmed[cut].code == ZWJ // the kept end is joined to what follows
            val danglingLast = trimmed[cut - 1].code == ZWNJ || trimmed[cut - 1].code == ZWJ // a trailing invisible joiner
            val halfPair = Character.isHighSurrogate(trimmed[cut - 1]) // its low half was cut off
            if (!splitsNext && !danglingLast && !halfPair) break
            cut -= 1
        }
        return trimmed.substring(0, cut) + ELLIPSIS
    }

    /**
     * [text] without the invisible characters a line cannot show (F14/F17, R1-001/R3-002): every Unicode FORMAT character
     * except the two joiners ([ZWNJ], [ZWJ] — text inside real names) and every surrogate half with no partner, read per CODE
     * POINT (so a format character outside the basic plane, like a tag, goes too) and copied through whole when it is a pair.
     */
    private fun String.withoutFormattingButJoiners(): String {
        val source = this
        return buildString(source.length) {
            var index = 0
            while (index < source.length) {
                val codePoint = source.codePointAt(index)
                val width = Character.charCount(codePoint)
                // Half a pair with no partner is not a character at all: neither a joiner nor anything else.
                val half = width == 1 && Character.isSurrogate(source[index])
                if (!half && (codePoint == ZWNJ || codePoint == ZWJ || Character.getType(codePoint) != Character.FORMAT.toInt())) {
                    append(source, index, index + width)
                }
                index += width
            }
        }
    }

    /** A character a line cannot draw as itself: whitespace, a C0 control character or a C1 one. */
    private fun isBlank(character: Char): Boolean =
        character.isWhitespace() || character < ' ' || character in '\u007F'..'\u009F'
}
