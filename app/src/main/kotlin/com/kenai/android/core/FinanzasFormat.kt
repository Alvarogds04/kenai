package com.kenai.android.core

import java.util.Locale

/**
 * KN-38 T4 (S1, S2, S5, S10, S11): the words the finanzas figures need, handed in from outside so the formatter stays
 * Android-free. The real table is T5's — one `R.string.finanzas_*` per property, in `i18n/app-strings.json` and
 * `i18n/app-strings.es.json` — and the tests bring their own, with a word no locale would produce, so a swapped or
 * hard-coded word cannot pass.
 *
 * Every property is an app-owned word, never a server word: [unknown] is the ONE word an unknown enum value, a free
 * `accountKind`, an absent enum and an absent figure all get (L6: frases de la app, nunca un comando de finanzas).
 */
interface FinanzasWords {
    /** «desconocido» — `finanzas_figure_unknown`. */
    val unknown: String

    /** «gasto» — `finanzas_sign_expense`. The word that carries a movement's minus. */
    val expense: String

    /** «ingreso» — `finanzas_sign_income`. */
    val income: String

    /** «traspaso» — `finanzas_sign_transfer`. An internal movement, whatever its sign. */
    val transfer: String

    /** «inversión» — `finanzas_kind_investment`. `expense`/`income`/`transfer` reuse the three sign words above. */
    val investment: String

    /** «confirmada» — `finanzas_status_confirmed`. */
    val statusConfirmed: String

    /** «sugerida» — `finanzas_status_suggested`. */
    val statusSuggested: String

    /** «sin categoría» — `finanzas_status_uncategorised`. `interno` is [transfer]. */
    val statusUncategorised: String

    /** «esencial» — `finanzas_tier_essential`. */
    val tierEssential: String

    /** «flexible» — `finanzas_tier_flexible`. */
    val tierFlexible: String

    /** «prescindible» — `finanzas_tier_prescindible`. */
    val tierPrescindible: String

    /** «propuesto» — `finanzas_cap_proposed`. */
    val capProposed: String

    /** «elegido» — `finanzas_cap_chosen`. */
    val capChosen: String

    /** «con margen» — `finanzas_verdict_positive`. */
    val verdictPositive: String

    /** «en déficit» — `finanzas_verdict_negative`. */
    val verdictNegative: String

    /** «dentro del límite» — `finanzas_progress_within`. */
    val progressWithin: String

    /** «a este ritmo» — `finanzas_progress_pace`. */
    val progressPace: String

    /** «por encima del límite» — `finanzas_progress_over`. */
    val progressOver: String

    /** «el mes que elegiste» — `finanzas_month_explicit`. The plan's `explicito` and the dashboard's `explicit` are one word. */
    val monthExplicit: String

    /** «el mes de la meta» — `finanzas_month_meta`. Plan only. */
    val monthMeta: String

    /** «el mes que eligió finanzas» — `finanzas_month_default`. The plan's `defecto` and the dashboard's `default`. */
    val monthDefault: String

    /**
     * «cuenta» — `finanzas_account_cuenta`. One of the FOUR kinds the samples' field table names for
     * `movements[].accountKind` — «always (`cuenta`, `credito`, `prepago`, `debito`)» (README:184 of the samples folder);
     * every other value, including `null`, stays the [unknown] word.
     */
    val accountCuenta: String

    /** «crédito»/«credit» — `finanzas_account_credito`. The `credito` of `accountKind` (README:184), never drawn raw. */
    val accountCredito: String

    /** «prepago»/«prepaid» — `finanzas_account_prepago`. The `prepago` of `accountKind` (README:184), never drawn raw. */
    val accountPrepago: String

    /** «débito»/«debit» — `finanzas_account_debito`. The `debito` of `accountKind` (README:184), never drawn raw. */
    val accountDebito: String

    /** «sin movimientos este mes» — `finanzas_empty_movements`. */
    val noMovements: String

    /** «sin meses» — `finanzas_empty_months`. */
    val noMonths: String
}

/**
 * KN-38 T4: money, signs and absence as pure functions — the layer that turns a figure the decoders already returned into
 * what a page may DRAW, so no page computes one (S4). Android-free: the words arrive in a [FinanzasWords] and the language
 * in a [Locale]; nothing here reads `R`, a resource, a clock or a phone setting, nothing is kept between calls, so every
 * function is safe from any thread.
 *
 * The money is integer arithmetic only — no `Double`, no `Float`, no `BigDecimal` — because a cent is an integer and a
 * rounding step would be a recomputed figure: euros and cents are a division and a remainder, and the digits are grouped
 * by hand. One value is not a figure at all and is [Figure.Unknown] instead of a number: see [UNREADABLE].
 *
 * Where a figure carries its sign by itself, it is drawn with the contract's minus (U+2212); where a WORD carries the sign
 * (`/movimientos`'s gasto/ingreso), the magnitude is drawn without one, so the same figure never says «−» and «gasto» at
 * once (S1, S10).
 * An absent figure is a distinct case, [Figure.Unknown]: never a `0`, never an empty string and never a dash, because a real
 * zero is a figure and an unknown is not (S2).
 *
 * **Two languages, and only two.** The app speaks Spanish and English. The LANGUAGE alone decides — the country never does —
 * so every Spanish tag (`es`, `es-AR`, `es-419`, `Locale("ES")`) gets the Spanish layout, and EVERY other locale gets the
 * English one: `en`, `en-GB`, `pt-BR`, `fr`, `de`, `ar`, `hi-IN`, a Thai locale that asks for Thai digits, a language this
 * build has never seen, and `Locale.ROOT`. The English words and the English separators go together, so no page ever mixes
 * «gasto» with `1,234.56 €`; the digits are always the ASCII ones (this formatter never asks a `NumberFormat` for them), and
 * the formatter never throws for a locale. [MINUS] and [EURO] are the only two non-ASCII characters it can produce.
 *
 * **Two money entries, and the contract decides which one a figure uses.** [money] is the SIGNED entry — `netCents`, a
 * month's and a category line's balance, a movement's `amountCents` through [movementAmount], and every `result`/`plan`
 * figure the samples answer negative (`roomCents`, `distanceToGoalCents`, `shortfallCents`, `gapCents`). [magnitude] is the
 * entry for a family the contract calls a POSITIVE magnitude — `incomeCents`, `expenseCents`, `actualExpenseCents`, a
 * category line's `amountCents`, a `totalCents` and every other magnitude of `/plan` and `/dashboard` — and it refuses a
 * negative value instead of drawing a minus the contract does not carry. A page chooses the entry by the family, never by
 * the value it happens to hold.
 */
object FinanzasFormat {
    /** The minus of a figure: U+2212, as the contract writes it, never the hyphen-minus of a keypress. */
    const val MINUS: Char = '\u2212'

    /**
     * The app's one currency (S9: euros, the contract's «Single user, Spain, EUR»; no answer carries a `currency` field).
     * Its placement does not follow the language — one currency, one placement — and the samples' own prose writes it the
     * same way: figure, a plain space, the symbol (`plan.json`: «0,00 €»).
     */
    const val EURO: Char = '€'

    /**
     * The one `Long` this app will NOT draw as money: `Long.MIN_VALUE`. Its magnitude is one past [Long.MAX_VALUE], so no
     * `Long` holds it — `-x` and `abs` both answer a negative number — and no real account holds 9.2e18 cents (92 quadrillion
     * euros), so the value cannot be a figure of the owner. It is treated as a figure that cannot be read: the page draws the
     * unknown word, never a made-up number and never a digit of it. [Long.MAX_VALUE] is therefore the largest figure that is
     * drawn, exactly, to the last cent.
     */
    private const val UNREADABLE: Long = Long.MIN_VALUE

    /** One figure a page may draw: the money it is, or the app's word for a figure the answer did not carry. */
    sealed interface Figure {
        /** What the page draws. Always non-empty, in both cases. */
        val text: String

        /** A real figure, in euros, with the sign its cents carry. */
        data class Shown(override val text: String) : Figure

        /** The answer said `null`: [text] is the unknown word, never `0,00 €` and never an empty string (S2). */
        data class Unknown(override val text: String) : Figure
    }

    /** A movement's money as a page draws it: the magnitude, and the word that carries its sign — never both a minus and a word. */
    data class MovementAmount(val text: String, val word: String)

    /**
     * [cents] in euros, as the [locale] separates them — Spanish `1.234,56 €`, English `1,234.56 €` — with [MINUS] in front
     * of a negative figure. `null` is [Figure.Unknown] with the unknown word, and a real `0` stays `0,00 €`: the answer said
     * zero, which is a figure. [UNREADABLE] is [Figure.Unknown] too, because it cannot be a figure of the owner.
     *
     * This is the SIGNED entry: the cents carry their own sign, and it is drawn. A figure of a family the contract calls a
     * MAGNITUDE goes through [magnitude], never here — a minus that reaches this function in such a family would be drawn.
     */
    fun money(cents: Long?, locale: Locale, words: FinanzasWords): Figure = when (cents) {
        null, UNREADABLE -> Figure.Unknown(words.unknown)
        else -> Figure.Shown(euros(cents, negative = cents < 0, locale))
    }

    /**
     * [cents] as a MAGNITUDE — the entry for every figure the contract says cannot be negative (`/meses`'
     * `incomeCents`/`expenseCents`, a category line's `amountCents`, a `totalCents`, `/dashboard`'s `actualExpenseCents`,
     * and the plan's and dashboard's totals). For a non-negative figure it answers exactly what [money] answers: the same
     * text, in both languages, character for character, and a real `0` stays `0,00 €`.
     *
     * A NEGATIVE value is refused, and it is refused as an absence: the contract says this family carries no sign, so a minus
     * in the bytes is a broken answer, and drawing it would show «−1.042,34 €» as the owner's expenses — a made-up figure.
     * The page draws [FinanzasWords.unknown] instead, with no digit of the value and no minus, exactly as for `null` and
     * [UNREADABLE]. A magnitude is never given a minus the contract does not carry, and a bad number is never repaired into a
     * plausible one.
     */
    fun magnitude(cents: Long?, locale: Locale, words: FinanzasWords): Figure = when {
        cents == null || cents == UNREADABLE || cents < 0 -> Figure.Unknown(words.unknown)
        else -> Figure.Shown(euros(cents, negative = false, locale))
    }

    /**
     * A row of `/movimientos` as the page draws it (S1, S10). A row is a traspaso when it is internal — by `isInternal` or by
     * `status: "interno"`, whichever the answer carries — and internal wins over the sign, so the sample's `-50000` traspaso
     * is never a gasto. **A traspaso has no direction word of its own** («traspaso» only says the money did not leave), so
     * there the sign IS the direction: its text keeps the minus its cents carry, drawn exactly as [money] draws it, and an
     * outgoing transfer is never drawn as the same amount as an incoming one of equal magnitude (R3-001). Every other row
     * does carry its direction in [MovementAmount.word] — a negative amount is a gasto (money out of an account) and a
     * positive one an ingreso — so its text is the magnitude, **without** a minus. A `0` is not negative, so it is an ingreso
     * drawn as `0,00 €`: the document does not speak of a zero amount and that is the decision taken here — neither a gasto,
     * which would draw a minus the cents do not carry, nor a traspaso, which would claim a transfer the answer did not claim.
     * An amount that cannot be read ([UNREADABLE]) is the unknown word **twice** for a row that is not internal: its text and
     * its direction word, because the app refuses to read the figure and therefore never claims a direction its own reading
     * did not find. An internal row keeps [FinanzasWords.transfer] whatever its amount: it is a traspaso regardless (S10).
     */
    fun movementAmount(movement: FinanzasMovement, locale: Locale, words: FinanzasWords): MovementAmount {
        val internal = movement.isInternal || movement.status is FinanzasRowStatus.Interno
        val unreadable = movement.amountCents == UNREADABLE
        val word = when {
            internal -> words.transfer
            unreadable -> words.unknown
            movement.amountCents < 0 -> words.expense
            else -> words.income
        }
        val text = when {
            internal -> money(movement.amountCents, locale, words).text
            unreadable -> words.unknown
            else -> euros(movement.amountCents, negative = false, locale)
        }
        return MovementAmount(text, word)
    }

    /** A `categoryKind` / `/categorias` `kind` in the app's words; a value this build does not know is the unknown word, never its bytes. */
    fun word(kind: FinanzasKind, words: FinanzasWords): String = when (kind) {
        FinanzasKind.Expense -> words.expense
        FinanzasKind.Income -> words.income
        FinanzasKind.Transfer -> words.transfer
        FinanzasKind.Investment -> words.investment
        is FinanzasKind.Unknown -> words.unknown
    }

    /** A movement's `status` in the app's words. `interno` is [FinanzasWords.transfer], the same word as the sign of an internal row. */
    fun word(status: FinanzasRowStatus, words: FinanzasWords): String = when (status) {
        FinanzasRowStatus.Interno -> words.transfer
        FinanzasRowStatus.Confirmada -> words.statusConfirmed
        FinanzasRowStatus.Sugerida -> words.statusSuggested
        FinanzasRowStatus.SinCategoria -> words.statusUncategorised
        is FinanzasRowStatus.Unknown -> words.unknown
    }

    /** A plan `tier` in the app's words; `null` (`unclassified.tier`, always) and an unknown word are the unknown word. */
    fun word(tier: FinanzasTier?, words: FinanzasWords): String = when (tier) {
        FinanzasTier.Esencial -> words.tierEssential
        FinanzasTier.Flexible -> words.tierFlexible
        FinanzasTier.Prescindible -> words.tierPrescindible
        is FinanzasTier.Unknown, null -> words.unknown
    }

    /** A cut line's `capSource` in the app's words. */
    fun word(capSource: FinanzasCapSource, words: FinanzasWords): String = when (capSource) {
        FinanzasCapSource.Propuesto -> words.capProposed
        FinanzasCapSource.Elegido -> words.capChosen
        is FinanzasCapSource.Unknown -> words.unknown
    }

    /** The dashboard headline's `verdict` in the app's words: whether the month ends with room or short. */
    fun word(verdict: FinanzasVerdict, words: FinanzasWords): String = when (verdict) {
        FinanzasVerdict.Positive -> words.verdictPositive
        FinanzasVerdict.Negative -> words.verdictNegative
        is FinanzasVerdict.Unknown -> words.unknown
    }

    /** A plan progress line's `status` (`dentro | ritmo | pasado`) in the app's words — a different vocabulary from a movement's. */
    fun word(status: FinanzasProgressStatus, words: FinanzasWords): String = when (status) {
        FinanzasProgressStatus.Dentro -> words.progressWithin
        FinanzasProgressStatus.Ritmo -> words.progressPace
        FinanzasProgressStatus.Pasado -> words.progressOver
        is FinanzasProgressStatus.Unknown -> words.unknown
    }

    /** `/plan`'s `monthSource` (`explicito | meta | defecto`) in the app's words, never the Spanish of the bytes (S11). */
    fun word(source: FinanzasPlanMonthSource, words: FinanzasWords): String = when (source) {
        FinanzasPlanMonthSource.Explicito -> words.monthExplicit
        FinanzasPlanMonthSource.Meta -> words.monthMeta
        FinanzasPlanMonthSource.Defecto -> words.monthDefault
        is FinanzasPlanMonthSource.Unknown -> words.unknown
    }

    /** `/dashboard`'s `monthSource` (`explicit | default`) in the app's words — its own closed set, never the plan's (S11). */
    fun word(source: FinanzasDashboardMonthSource, words: FinanzasWords): String = when (source) {
        FinanzasDashboardMonthSource.Explicit -> words.monthExplicit
        FinanzasDashboardMonthSource.Default -> words.monthDefault
        is FinanzasDashboardMonthSource.Unknown -> words.unknown
    }

    /**
     * A share as the answer carries it, in BASIS POINTS (one hundredth of a percent), drawn as a percentage — never as a
     * `Double` and never by dividing a formatted figure. 2500 is `25 %`, 1234 is `12,34 %`, 0 is `0 %`, 10000 is `100 %`;
     * a trailing decimal zero is not drawn, so a whole share never says `25,00 %`.
     *
     * It is [money]'s and [magnitude]'s sibling, deliberately: the same locale rule (Spanish `1.234,56 %`, English
     * `1,234.56%`, every other locale English), the same integer arithmetic (euros and cents are a division and a remainder, and
     * so are percent and hundredths of a percent), the same [Figure] with the same unknown case. The one convention that is the
     * symbol's own is the space before it, which Spanish writes and English does not.
     *
     * `null` and [UNREADABLE] are [Figure.Unknown], and so is a NEGATIVE share: a share of a total is a family the contract says
     * carries no sign, so a minus in the bytes is a broken answer and never a figure the app draws (S10).
     */
    fun percentage(basisPoints: Long?, locale: Locale, words: FinanzasWords): Figure = when {
        basisPoints == null || basisPoints == UNREADABLE || basisPoints < 0 -> Figure.Unknown(words.unknown)
        else -> Figure.Shown(percent(basisPoints, locale))
    }

    /**
     * `accountKind`, which is free text and therefore never drawn raw: the samples' field table names the vocabulary the
     * route answers — «always (`cuenta`, `credito`, `prepago`, `debito`)» (README:184 of the samples folder) — so those four
     * get the app's own words through the existing catalogue members, and everything else — including a value the contract
     * never named and a `null` — is the unknown word.
     */
    fun accountKind(raw: String?, words: FinanzasWords): String = when (raw) {
        "cuenta" -> words.accountCuenta
        "credito" -> words.accountCredito
        "prepago" -> words.accountPrepago
        "debito" -> words.accountDebito
        else -> words.unknown
    }

    /**
     * The sentence of a page that answered no rows (S2-der): «sin movimientos este mes» for `/movimientos` (`movements` empty
     * with `total == 0`) and «sin meses» for `/meses` (`months` empty) — a sentence with no count in it, because «0
     * movimientos» would read as a figure and the answer carries no flag to wait for. The other three pages have no empty
     * sentence, so this answers `null` for them instead of inventing one.
     */
    fun emptyPage(page: FinanzasPage, words: FinanzasWords): String? = when (page) {
        FinanzasPage.MOVIMIENTOS -> words.noMovements
        FinanzasPage.MESES -> words.noMonths
        FinanzasPage.CATEGORIAS, FinanzasPage.PLAN, FinanzasPage.DASHBOARD -> null
    }

    /**
     * The magnitude of [cents] as a [Long]. Safe for every value this function is reached with: [UNREADABLE] is refused
     * before the digit path, so `-x` cannot overflow here.
     */
    private fun unsigned(cents: Long): Long = if (cents < 0) -cents else cents

    /** [cents] in euros for [locale]: [MINUS] when [negative], the grouped euros, the decimal separator and two decimals, then the symbol. */
    private fun euros(cents: Long, negative: Boolean, locale: Locale): String {
        val absolute = unsigned(cents)
        val spanish = locale.language == "es"
        return buildString {
            if (negative) append(MINUS)
            append(grouped((absolute / 100L).toString(), if (spanish) '.' else ','))
            append(if (spanish) ',' else '.')
            append((absolute % 100L).toString().padStart(2, '0'))
            append(' ')
            append(EURO)
        }
    }

    /** [digits] with [separator] every three from the right: `123456789` → `123.456.789`. */
    private fun grouped(digits: String, separator: Char): String = buildString(digits.length + digits.length / 3) {
        for ((i, digit) in digits.withIndex()) {
            if (i > 0 && (digits.length - i) % 3 == 0) append(separator)
            append(digit)
        }
    }

    /**
     * [basisPoints] as a percentage for [locale]: the grouped whole percent, the [locale]'s decimal mark and the hundredths
     * that are left, the symbol and — in Spanish only — one space before it. A hundredths part of `05` is `.05`, and a part of
     * `50` is `.5`: the trailing zero of a whole share is not drawn. Integer arithmetic only; [UNREADABLE] never reaches here.
     */
    private fun percent(basisPoints: Long, locale: Locale): String {
        val spanish = locale.language == "es"
        val hundredths = (basisPoints % 100L).toString().padStart(2, '0').trimEnd('0')
        return buildString {
            append(grouped((basisPoints / 100L).toString(), if (spanish) '.' else ','))
            if (hundredths.isNotEmpty()) {
                append(if (spanish) ',' else '.')
                append(hundredths)
            }
            if (spanish) append(' ')
            append('%')
        }
    }
}
