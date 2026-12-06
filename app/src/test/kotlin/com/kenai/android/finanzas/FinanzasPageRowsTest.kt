package com.kenai.android.finanzas

import com.kenai.android.core.FinanzasAnswer
import com.kenai.android.core.FinanzasCategories
import com.kenai.android.core.FinanzasCategory
import com.kenai.android.core.FinanzasDecode
import com.kenai.android.core.FinanzasFormat
import com.kenai.android.core.FinanzasKind
import com.kenai.android.core.FinanzasLabels
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasMonthSummary
import com.kenai.android.core.FinanzasMonths
import com.kenai.android.core.FinanzasMovement
import com.kenai.android.core.FinanzasMovements
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPageRows
import com.kenai.android.core.FinanzasPageView
import com.kenai.android.core.FinanzasPlanLabels
import com.kenai.android.core.FinanzasReadResult
import com.kenai.android.core.FinanzasReadState
import com.kenai.android.core.FinanzasRowStatus
import com.kenai.android.core.FinanzasSeverity
import com.kenai.android.core.FinanzasTone
import com.kenai.android.core.FinanzasWords
import java.io.File
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-38 T5/C1 (S1, S2, S3, S9, S11, L6): what the three LIST pages (movimientos, meses, categorias) SAY, decided in pure code
 * so the Compose layer only draws it. Every figure below is the sample's own — the tests decode the real fixtures with the
 * real decoders — and every sentence is a word no locale would produce, so a swapped state, a raw enum or a hand-formatted
 * figure cannot pass.
 */
class FinanzasPageRowsTest {
    private class FakeWords : FinanzasWords {
        override val unknown = "W-unknown"
        override val expense = "W-expense"
        override val income = "W-income"
        override val transfer = "W-transfer"
        override val investment = "W-investment"
        override val statusConfirmed = "W-confirmed"
        override val statusSuggested = "W-suggested"
        override val statusUncategorised = "W-uncategorised"
        override val tierEssential = "W-essential"
        override val tierFlexible = "W-flexible"
        override val tierPrescindible = "W-prescindible"
        override val capProposed = "W-proposed"
        override val capChosen = "W-chosen"
        override val verdictPositive = "W-positive"
        override val verdictNegative = "W-negative"
        override val progressWithin = "W-within"
        override val progressPace = "W-pace"
        override val progressOver = "W-over"
        override val monthExplicit = "W-month-explicit"
        override val monthMeta = "W-month-meta"
        override val monthDefault = "W-month-default"
        override val accountCuenta = "W-account"
        override val accountCredito = "W-account-credito"
        override val accountPrepago = "W-account-prepago"
        override val accountDebito = "W-account-debito"
        override val noMovements = "W-no-movements"
        override val noMonths = "W-no-months"
    }

    private class FakeLabels : FinanzasLabels {
        override fun pageTitle(page: FinanzasPage): String = "L-page-" + page.name.lowercase()
        override fun pageTitleWithMonth(page: FinanzasPage, month: String): String = pageTitle(page) + "@" + month
        override val columnDate = "L-col-date"
        override val columnConcept = "L-col-concept"
        override val columnAmount = "L-col-amount"
        override val columnSign = "L-col-sign"
        override val columnStatus = "L-col-status"
        override val columnCategory = "L-col-category"
        override val columnAccount = "L-col-account"
        override val columnAccountName = "L-col-account-name"
        override val columnBank = "L-col-bank"
        override val columnBalance = "L-col-balance"
        override val columnMonth = "L-col-month"
        override val columnCount = "L-col-count"
        override val columnIncome = "L-col-income"
        override val columnExpense = "L-col-expense"
        override val columnNet = "L-col-net"
        override val columnPending = "L-col-pending"
        override val columnKind = "L-col-kind"
        override val monthsCountMeaning = "L-months-count-meaning"
        override val loading = "L-loading"
        override val noKey = "L-no-key"
        override val keyUnreadable = "L-key-unreadable"
        override val badMonth = "L-bad-month"
        override val inconsistent = "L-inconsistent"
        override val refused = "L-refused"
        override val busyLater = "L-busy-later"
        override val accessDenied = "L-access"
        override val tokenRejected = "L-token"
        override val offline = "L-offline"
        override val notUnderstood = "L-not-understood"
        override fun moreThanShown(shown: Long): String = "L-more($shown)"
        override fun busy(seconds: Long): String = "L-busy($seconds)"
    }

    /** C2 forced this into C1's test: the plan page's own labels are a second interface and belong to the plan's tests. */
    private class FakePlanLabels : FinanzasPlanLabels {
        override val columnFigure = "P-col-figure"
        override val columnAmount = "P-col-amount"
        override val tierNone = "P-tier-none"
        override val noDataYet = "P-no-data"
        override val serverNotice = "P-notice"
        override val goalMeta = "P-goal-meta"
        override val goalSaving = "P-goal-saving"
        override val goalReserved = "P-goal-reserved"
        override val goalTotal = "P-goal-total"
        override val incomeTotal = "P-income-total"
        override val incomeSavings = "P-income-savings"
        override val incomeFixed = "P-income-fixed"
        override val noFixedIncome = "P-no-fixed-income"
        override val fixedTotal = "P-fixed-total"
        override val fixedDuplicates = "P-fixed-duplicates"
        override val essentialTotal = "P-essential-total"
        override val flexibleTotal = "P-flexible-total"
        override val prescindibleTotal = "P-prescindible-total"
        override val nonEssentialTotal = "P-non-essential-total"
        override val unclassifiedTotal = "P-unclassified-total"
        override val excludedTotal = "P-excluded-total"
        override val excludedCategories = "P-excluded-categories"
        override val oneOffTotal = "P-one-off-total"
        override val debtDueTotal = "P-debt-due-total"
        override val priorityDebtsTotal = "P-priority-debts-total"
        override val debtsEndDate = "P-debts-end-date"
        override val debtsMonthlyToClear = "P-debts-monthly-to-clear"
        override val habitualNonEssential = "P-habitual-non-essential"
        override val room = "P-room"
        override val shortfall = "P-shortfall"
        override val shortfallNoFreeSpending = "P-shortfall-no-free"
        override val freeBeforeSpending = "P-free-before-spending"
        override val noCutOutcome = "P-no-cut-outcome"
        override val withCutsOutcome = "P-with-cuts-outcome"
        override val distanceToGoal = "P-distance-to-goal"
        override val cutsNeeded = "P-cuts-needed"
        override val cutsFreed = "P-cuts-freed"
        override val cutsGap = "P-cuts-gap"
        override val optimisticSaving = "P-optimistic-saving"
        override val possibleSaving = "P-possible-saving"
        override val paceDays = "P-pace-days"
        override val roomPerDay = "P-room-per-day"
        override val habitualPerDay = "P-habitual-per-day"
        override val latestDataMonth = "P-latest-data-month"
        override val monthsWithoutData = "P-months-without-data"
        override val confirmedShare = "P-confirmed-share"
        override val monthSource = "P-month-source"
        override fun categoryHabitual(name: String): String = "P-category-habitual($name)"
        override fun categoryTier(name: String): String = "P-category-tier($name)"
        override fun cutHabitual(name: String): String = "P-cut-habitual($name)"
        override fun cutCap(name: String): String = "P-cut-cap($name)"
        override fun cutFreed(name: String): String = "P-cut-freed($name)"
        override fun cutTier(name: String): String = "P-cut-tier($name)"
        override fun cutSource(name: String): String = "P-cut-source($name)"
    }

    private val W = FakeWords()
    private val L = FakeLabels()
    private val P = FakePlanLabels()
    private val D = FakeDashboardLabels()
    private val es: Locale = Locale.forLanguageTag("es")
    private val en: Locale = Locale.ENGLISH
    private val minus = "\u2212"

    private val listPages = listOf(FinanzasPage.MOVIMIENTOS, FinanzasPage.MESES, FinanzasPage.CATEGORIAS)

    private fun data(name: String): JSONObject = JSONObject(Fixtures.text(name)).getJSONObject("data")

    private fun movements(name: String): FinanzasMovements = requireNotNull(FinanzasDecode.movements(data(name)))

    private fun months(name: String): FinanzasMonths = requireNotNull(FinanzasDecode.months(data(name)))

    private fun categories(name: String): FinanzasCategories = requireNotNull(FinanzasDecode.categories(data(name)))

    private fun march(): FinanzasMovements = movements("movimientos-mes.json")

    private fun view(
        state: FinanzasReadState,
        page: FinanzasPage = FinanzasPage.MOVIMIENTOS,
        locale: Locale = es,
    ): FinanzasPageView = FinanzasPageRows.of(state, page, locale, W, L, P, D)

    private fun loaded(page: FinanzasPage = FinanzasPage.MOVIMIENTOS, locale: Locale = es): FinanzasPageView =
        view(FinanzasReadState.Loaded(answerFor(page)), page, locale)

    private fun answerFor(page: FinanzasPage): FinanzasAnswer = when (page) {
        FinanzasPage.MOVIMIENTOS -> FinanzasAnswer.Movements(march())
        FinanzasPage.MESES -> FinanzasAnswer.Months(months("meses.json"))
        FinanzasPage.CATEGORIAS -> FinanzasAnswer.Categories(categories("categorias.json"))
        FinanzasPage.PLAN, FinanzasPage.DASHBOARD -> FinanzasAnswer.Categories(categories("categorias.json"))
    }

    private fun rows(view: FinanzasPageView): FinanzasPageView.Rows {
        assertTrue("a page of rows was expected, got $view", view is FinanzasPageView.Rows)
        return view as FinanzasPageView.Rows
    }

    private fun message(view: FinanzasPageView): FinanzasPageView.Message {
        assertTrue("a one-sentence page was expected, got $view", view is FinanzasPageView.Message)
        return view as FinanzasPageView.Message
    }

    private fun line(row: FinanzasPageView.Rows, index: Int, label: String): String? =
        row.rows[index].lines.firstOrNull { it.label == label }?.value

    private fun tone(row: FinanzasPageView.Rows, index: Int, label: String): FinanzasTone? =
        row.rows[index].lines.firstOrNull { it.label == label }?.tone

    private fun strings(view: FinanzasPageView): List<String> = when (view) {
        is FinanzasPageView.Message -> listOf(view.text)
        is FinanzasPageView.Rows -> listOf(view.title) + listOfNotNull(view.note) + view.header +
            view.rows.flatMap { r -> r.lines.map { it.value } }
    }

    private fun figures(view: FinanzasPageView): List<String> = strings(view).filter { s -> s.any { it.isDigit() } }

    private fun movement(
        cents: Long,
        balance: Long? = null,
        status: FinanzasRowStatus = FinanzasRowStatus.Confirmada,
        concept: String = "Fila de ejemplo",
        category: String? = null,
    ): FinanzasMovement = FinanzasMovement(
        id = 1L,
        date = "2026-03-01",
        concept = concept,
        amountCents = cents,
        status = status,
        isInternal = false,
        bank = null,
        accountName = null,
        accountKind = "cuenta",
        balanceCents = balance,
        categoryId = null,
        categoryName = category,
        categoryKind = null,
        groupKey = null,
    )

    private fun movementsOf(vararg rows: FinanzasMovement): FinanzasAnswer =
        FinanzasAnswer.Movements(FinanzasMovements(month = "2026-03", total = rows.size.toLong(), movements = rows.toList()))

    // ── Every state is one of the app's sentences ───────────────────────────────────────────────────

    @Test fun everyMessageStateOfEveryListPageIsOneOfTheAppsOwnSentences() {
        val causes = mapOf<FinanzasReadResult<Nothing>, String>(
            FinanzasReadResult.AccessNotAuthorised to L.accessDenied,
            FinanzasReadResult.NotRecognised to L.tokenRejected,
            FinanzasReadResult.RateLimited(60) to L.busy(60),
            FinanzasReadResult.RateLimited(7) to L.busy(7),
            FinanzasReadResult.Busy to L.busyLater,
            FinanzasReadResult.Offline to L.offline,
            FinanzasReadResult.ParameterRefused to L.refused,
            FinanzasReadResult.NotUnderstood to L.notUnderstood,
            FinanzasReadResult.BadMonth to L.badMonth,
        )
        for (page in listPages) {
            assertEquals(L.loading, message(view(FinanzasReadState.Loading(FinanzasMonth.parse("2026-03")), page)).text)
            assertEquals(L.inconsistent, message(view(FinanzasReadState.Inconsistent(answerFor(page)), page)).text)
            assertEquals(L.noKey, message(view(FinanzasReadState.NoKey, page)).text)
            assertEquals(L.keyUnreadable, message(view(FinanzasReadState.KeyUnreadable, page)).text)
            for ((cause, sentence) in causes) {
                assertEquals("$page: $cause", sentence, message(view(FinanzasReadState.Unavailable(cause), page)).text)
            }
        }
        // The two shapes are told apart by the page, so a failure never arrives as a list of nothing.
        assertEquals(FinanzasSeverity.PROGRESS, message(view(FinanzasReadState.Loading(null))).severity)
        assertEquals(FinanzasSeverity.WARNING, message(view(FinanzasReadState.NoKey)).severity)
        assertEquals(FinanzasSeverity.WARNING, message(view(FinanzasReadState.Unavailable(FinanzasReadResult.Offline))).severity)
    }

    @Test fun aMissingKeyAndAnUnreadableKeyAreTwoDifferentSentencesAndNeitherIsOffline() {
        val noKey = message(view(FinanzasReadState.NoKey)).text
        val unreadable = message(view(FinanzasReadState.KeyUnreadable)).text
        assertEquals(L.noKey, noKey)
        assertEquals(L.keyUnreadable, unreadable)
        assertNotEquals("a missing key is not a key that would not open", noKey, unreadable)
        val offline = message(view(FinanzasReadState.Unavailable(FinanzasReadResult.Offline))).text
        assertEquals(L.offline, offline)
        for (sentence in listOf(noKey, unreadable)) {
            assertNotEquals("neither of the two key states is «sin conexión»", offline, sentence)
            assertTrue(offline !in sentence && sentence !in offline)
        }
        // Between them and the real transport failure: three states, three sentences, no pair equal.
        assertEquals(3, setOf(noKey, unreadable, offline).size)
    }

    @Test fun aLoadingPageNeverCarriesFigures() {
        for (page in listPages) {
            // A page that is loading draws the sentence and nothing else, whatever was loaded before it: no stale row survives.
            for (month in listOf(null, FinanzasMonth.parse("2026-03"))) {
                val view = view(FinanzasReadState.Loading(month), page)
                assertEquals(L.loading, message(view).text)
                assertTrue("a loading page draws no figure: $view", figures(view).isEmpty())
            }
        }
    }

    @Test fun aPageNotAskedYetClaimsNothing() {
        for (page in listPages) {
            val view = rows(view(FinanzasReadState.NotAsked, page))
            assertTrue("nothing was asked, so nothing is drawn: $view", view.rows.isEmpty())
            assertEquals(null, view.note)
            assertEquals(L.pageTitle(page), view.title)
        }
    }

    @Test fun aMoreThanShownPageSaysHowManyAreShownAndThatThereIsMore() {
        // Hand-written: this server never caps and always answers `total == rows.size` (S3-der), so only a synthetic answer
        // can make the guard fire. `total: 42` with two rows.
        val answer = movements("movimientos-total-mayor-que-filas-sintetico.json")
        assertEquals(42L, answer.total)
        val view = rows(view(FinanzasReadState.MoreThanShown(FinanzasAnswer.Movements(answer))))
        assertEquals("the page says how many it shows", L.moreThanShown(2), view.note)
        assertEquals(2, view.rows.size)
        // And it never draws the total as if the list were complete: the number 42 is nowhere.
        assertTrue("the hidden rows are not counted: ${figures(view)}", figures(view).none { it.contains("42") })
    }

    @Test fun anEmptyMonthAndAnEmptyListUseThePageWordsAndStillSayWhichMonth() {
        val emptyMonth = rows(view(FinanzasReadState.Empty(FinanzasAnswer.Movements(movements("movimientos-mes-sin-filas.json")))))
        assertEquals(W.noMovements, emptyMonth.note)
        assertTrue(emptyMonth.rows.isEmpty())
        assertEquals("L-page-movimientos@enero de 2099", emptyMonth.title)
        // A month with no rows is not a count of nothing: the sentence carries no figure.
        assertTrue("no figure in the empty sentence: ${emptyMonth.note}", emptyMonth.note!!.none { it.isDigit() })

        val emptyList = rows(view(FinanzasReadState.Empty(FinanzasAnswer.Months(months("empty-db-meses.json"))), FinanzasPage.MESES))
        assertEquals(W.noMonths, emptyList.note)
        assertTrue(emptyList.rows.isEmpty())
        assertEquals(L.pageTitle(FinanzasPage.MESES), emptyList.title)
        assertEquals(L.columnMonth, emptyList.header.first())
    }

    @Test fun theCategoriesPageHasNoEmptySentenceAndIsDrawnAsLoaded() {
        val view = rows(loaded(FinanzasPage.CATEGORIAS))
        assertEquals(null, view.note)
        assertEquals(19, view.rows.size)
        assertEquals(listOf(L.columnCategory, L.columnKind), view.header)
        assertEquals(L.pageTitle(FinanzasPage.CATEGORIAS), view.title)
    }

    // ── One row of each list page ───────────────────────────────────────────────────────────────────

    @Test fun aMovementRowDrawsTheAnswersOwnLinesInOrder() {
        val view = rows(loaded())
        assertEquals(
            listOf(
                L.columnDate, L.columnConcept, L.columnAmount, L.columnSign, L.columnStatus, L.columnCategory,
                L.columnAccount, L.columnAccountName, L.columnBank, L.columnBalance,
            ),
            view.header,
        )
        assertEquals(7, view.rows.size)
        // The sample's newest row, line by line: the date and the concept as data, the figure as the formatter draws it, the
        // sign as a word (S1), the status word, the category name as data and the account kind through its own word.
        assertEquals("2026-03-18", line(view, 0, L.columnDate))
        assertEquals("Suministro de ejemplo", line(view, 0, L.columnConcept))
        assertEquals("95,00 €", line(view, 0, L.columnAmount))
        assertEquals(W.expense, line(view, 0, L.columnSign))
        assertEquals(W.statusSuggested, line(view, 0, L.columnStatus))
        assertEquals("Suministros", line(view, 0, L.columnCategory))
        assertEquals(W.accountCuenta, line(view, 0, L.columnAccount))
        assertEquals("4.231,00 €", line(view, 0, L.columnBalance))
        assertEquals(FinanzasTone.OUT, tone(view, 0, L.columnAmount))
        // An expense row's magnitude carries no minus of its own: the word says the sign, not the figure.
        assertTrue("a gasto is drawn without a minus", line(view, 0, L.columnAmount)!!.none { it == FinanzasFormat.MINUS })
        // Money in: the same rule, the other word.
        assertEquals("2.500,00 €", line(view, 6, L.columnAmount))
        assertEquals(W.income, line(view, 6, L.columnSign))
        assertEquals("Nómina", line(view, 6, L.columnCategory))
        assertEquals(FinanzasTone.IN, tone(view, 6, L.columnAmount))
    }

    /**
     * The kinds the samples' field table names (README:184 of the samples folder) flow through the page as words, and
     * everything else stays the unknown word: `accountKind` is free text and is never drawn raw.
     */
    @Test fun anAccountKindTheVocabularyNamesDrawsItsOwnWordAndWhateverElseIsUnknown() {
        assertEquals(W.accountCredito, line(rows(view(FinanzasReadState.Loaded(
            movementsOf(movement(-1234).copy(accountKind = "credito")),
        ))), 0, L.columnAccount))
        assertEquals(W.accountPrepago, line(rows(view(FinanzasReadState.Loaded(
            movementsOf(movement(-1234).copy(accountKind = "prepago")),
        ))), 0, L.columnAccount))
        assertEquals(W.accountDebito, line(rows(view(FinanzasReadState.Loaded(
            movementsOf(movement(-1234).copy(accountKind = "debito")),
        ))), 0, L.columnAccount))
        assertEquals(W.unknown, line(rows(view(FinanzasReadState.Loaded(
            movementsOf(movement(-1234).copy(accountKind = "Cuenta de ahorro")),
        ))), 0, L.columnAccount))
    }

    @Test fun anInternalRowIsATraspasoThatKeepsItsOwnSign() {
        val row = rows(loaded())
        // The sample's `-50000` internal row: `money()`'s own text, minus included, and the traspaso word — never a gasto.
        assertEquals("$minus" + "500,00 €", line(row, 4, L.columnAmount))
        assertEquals(W.transfer, line(row, 4, L.columnSign))
        assertEquals(W.transfer, line(row, 4, L.columnStatus))
        assertEquals(FinanzasTone.OUT, tone(row, 4, L.columnAmount))
        assertNotEquals(W.expense, line(row, 4, L.columnSign))
        // A traspaso's incoming twin is the same amount with the other sign, and the two are never one string (R3-001).
        val incoming = rows(view(FinanzasReadState.Loaded(movementsOf(movement(50000, status = FinanzasRowStatus.Interno)))))
        assertEquals("500,00 €", line(incoming, 0, L.columnAmount))
        assertNotEquals(line(row, 4, L.columnAmount), line(incoming, 0, L.columnAmount))
    }

    @Test fun anAbsentBalanceSaysUnknownAndAZeroBalanceStaysZero() {
        val view = rows(loaded())
        // R3-001: a movement row ALWAYS has its balance line, because the header names one. `balanceCents: null` is not a
        // balance of 0 (S2) and not an omitted field either: the line is there, valued with the formatter's unknown word.
        val unknown = line(view, 3, L.columnBalance)
        for (index in listOf(3, 4)) {
            assertEquals("row $index is the unknown word: ${view.rows[index]}", W.unknown, line(view, index, L.columnBalance))
            // F10: the ten lines of a row the answer filled — eight columns plus the account's name and its bank.
            assertEquals(10, view.rows[index].lines.size)
        }
        // A real zero is a figure the answer carried, and it is drawn as one.
        val zero = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234, balance = 0)))))
        assertEquals("0,00 €", line(zero, 0, L.columnBalance))
        assertEquals("12,34 €", line(zero, 0, L.columnAmount))
        val owed = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234, balance = -1500)))))
        assertEquals("$minus" + "15,00 €", line(owed, 0, L.columnBalance))
        // The three are three different strings, so a lost `null`, a zero drawn as unknown and an unknown drawn as zero all fail.
        assertEquals(setOf(W.unknown, "0,00 €", "$minus" + "15,00 €"), setOf(unknown, line(zero, 0, L.columnBalance), line(owed, 0, L.columnBalance)))
    }

    @Test fun aMonthRowDrawsTheAnsweredMagnitudesTheCountAndThePendingWord() {
        val view = rows(loaded(FinanzasPage.MESES))
        assertEquals(
            listOf(L.columnMonth, L.columnCount, L.columnIncome, L.columnExpense, L.columnNet, L.columnPending),
            view.header,
        )
        assertEquals(4, view.rows.size)
        // `2026-03` of `meses.json`: two magnitudes, a signed net and a month label in the owner's language.
        assertEquals("marzo de 2026", line(view, 1, L.columnMonth))
        assertEquals("6", line(view, 1, L.columnCount))
        assertEquals("2.500,00 €", line(view, 1, L.columnIncome))
        assertEquals("1.042,34 €", line(view, 1, L.columnExpense))
        assertEquals("1.457,66 €", line(view, 1, L.columnNet))
        assertEquals("1", line(view, 1, L.columnPending))
        // A month with only internal rows is listed with a count of 0 — a real zero, drawn as one (S2).
        assertEquals("0", line(view, 0, L.columnCount))
        assertEquals("0,00 €", line(view, 0, L.columnIncome))
        // S9: the count is `count`'s own and its label never claims it is the movements page's total; `pending` is its own word.
        for (row in view.rows) assertEquals(row.lines.size, row.lines.map { it.label }.distinct().size)
        assertNotEquals(L.columnAmount, L.columnCount)
        assertNotEquals(L.columnNet, L.columnPending)
        assertNotEquals(L.columnCount, L.columnPending)
        // A negative net keeps its minus: it is a signed figure, not a magnitude (S10).
        val negative = rows(view(FinanzasReadState.Loaded(FinanzasAnswer.Months(FinanzasMonths(listOf(
            FinanzasMonthSummary(month = "2026-05", count = 3, incomeCents = 100, expenseCents = 250, netCents = -150, pending = 2),
        )))), FinanzasPage.MESES))
        assertEquals("$minus" + "1,50 €", line(negative, 0, L.columnNet))
        assertEquals("1,00 €", line(negative, 0, L.columnIncome))
        assertEquals("2,50 €", line(negative, 0, L.columnExpense))
    }

    @Test fun aCategoryRowDrawsItsNameAsDataAndItsKindAsTheAppsWord() {
        val view = rows(loaded(FinanzasPage.CATEGORIAS))
        val answer = categories("categorias.json")
        for ((index, category) in answer.categories.withIndex()) {
            assertEquals(category.name, line(view, index, L.columnCategory))
            assertEquals(FinanzasFormat.word(category.kind, W), line(view, index, L.columnKind))
        }
        // The kind is never drawn as the bytes spell it (L6): «expense», «income», «transfer», «investment» appear nowhere.
        for (raw in listOf("expense", "income", "transfer", "investment")) {
            assertTrue("a raw kind reached the page: $raw", strings(view).none { it == raw })
        }
        assertEquals("Sin categoría", line(view, 12, L.columnCategory))
        assertEquals(W.expense, line(view, 12, L.columnKind))
    }

    // ── S11: which month, in the owner's language ──────────────────────────────────────────────────

    @Test fun theTitleSaysTheMonthInTheOwnersLanguageAndNeverTheBytesShape() {
        assertEquals("marzo de 2026", FinanzasPageRows.monthLabel("2026-03", es, W.unknown))
        assertEquals("March 2026", FinanzasPageRows.monthLabel("2026-03", en, W.unknown))
        assertEquals("enero de 2099", FinanzasPageRows.monthLabel("2099-01", es, W.unknown))
        assertEquals("December 2026", FinanzasPageRows.monthLabel("2026-12", en, W.unknown))
        // Any other language is English, exactly as the formatter reads a locale: one Spanish, everything else English.
        assertEquals("March 2026", FinanzasPageRows.monthLabel("2026-03", Locale.forLanguageTag("pt-BR"), W.unknown))
        assertEquals("March 2026", FinanzasPageRows.monthLabel("2026-03", Locale.ROOT, W.unknown))
        // The page says it, both languages, and the loading state says it too.
        assertEquals("L-page-movimientos@marzo de 2026", rows(loaded()).title)
        assertEquals("L-page-movimientos@March 2026", rows(loaded(locale = en)).title)
        // A loading page carries the loading sentence and no title of its own: nothing of the month is claimed until it answers.
        assertEquals(L.loading, message(view(FinanzasReadState.Loading(FinanzasMonth.parse("2026-03")))).text)
    }

    @Test fun aMalformedMonthIsNeverDrawnRaw() {
        // Neither the bytes' own bad shape nor a word this build does not know is ever printed: the app says unknown.
        for (raw in listOf("2026-13", "26-03", "ZZRAWZZ-03", "", "2026-03-01")) {
            assertEquals("a malformed month is the unknown word: $raw", W.unknown, FinanzasPageRows.monthLabel(raw, es, W.unknown))
        }
        assertEquals(W.unknown, FinanzasPageRows.monthLabel(null, es, W.unknown))
        val bad = rows(view(FinanzasReadState.Loaded(FinanzasAnswer.Months(FinanzasMonths(listOf(
            FinanzasMonthSummary(month = "ZZRAWZZ-03", count = 1, incomeCents = 0, expenseCents = 0, netCents = 0, pending = 0),
        )))), FinanzasPage.MESES))
        assertEquals(W.unknown, line(bad, 0, L.columnMonth))
        assertTrue("a malformed month reached the page: ${strings(bad)}", strings(bad).none { it.contains("ZZRAWZZ") })
        // A movements answer whose `month` is not `YYYY-MM` leaves the title without a raw month either.
        val odd = rows(view(FinanzasReadState.Loaded(FinanzasAnswer.Movements(FinanzasMovements("ZZRAWZZ", 0, emptyList())))))
        assertEquals("L-page-movimientos@" + W.unknown, odd.title)
    }

    // ── L6: the owner's data is drawn as data, and never interpreted ───────────────────────────────

    @Test fun aConceptIsShownAsDataTruncatedSafelyAndNeverInterpreted() {
        val hostile = "<b>%s</b>\nsegunda línea\tcon tabulador"
        val shown = line(rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, concept = hostile))))), 0, L.columnConcept)!!
        // No markup is stripped and no format is expanded: the characters arrive as characters.
        assertTrue("the concept is data: $shown", shown.contains("<b>%s</b>"))
        // Whitespace is collapsed: a concept is one line on a page.
        assertTrue("no newline in a concept: $shown", shown.none { it == '\n' || it == '\t' })
        assertEquals("<b>%s</b> segunda línea con tabulador", shown)

        val long = "x".repeat(400)
        val cut = line(rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, concept = long))))), 0, L.columnConcept)!!
        // Pinned: at most 80 characters of the answer plus the ellipsis, and never half of a surrogate pair.
        assertEquals(81, cut.length)
        assertEquals("x".repeat(80) + "…", cut)
        val pair = "a" + "\uD83D\uDE00".repeat(40)
        val cutPair = line(rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, concept = pair))))), 0, L.columnConcept)!!
        assertEquals(80, cutPair.length)
        assertTrue("no half surrogate: $cutPair", cutPair.none { Character.isHighSurrogate(it) && cutPair.indexOf(it) == cutPair.length - 1 })
        // A category name is data too, and goes through the same rule.
        val name = "Restauración"
        assertEquals(name, line(rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, category = name))))), 0, L.columnCategory))
    }

    // ── F14: a format character or half a pair is never part of the owner's data ──────────────────

    @Test fun bidiControlsAndLoneSurrogatesNeverReachALine() {
        // The characters a reader cannot see AND that reorder or hide the owner's own text: the bidi embeddings, overrides,
        // isolates and marks, the zero-width space and the BOM. Each one would flip or hide the line around itself, so none of
        // them reaches a row (R1-001/R3-002: a JOINER is not one of them — see the test below).
        val controls = listOf(
            "\u202A", "\u202B", "\u202C", "\u202D", "\u202E", "\u2066", "\u2067", "\u2068", "\u2069",
            "\u200B", "\u200E", "\u200F", "\u061C", "\uFEFF",
        )
        for (control in controls) {
            assertEquals("a control reached the line: $control", "Compra de ejemplo", FinanzasPageRows.shownData("Compra$control de ejemplo"))
            assertEquals("a control at the end reached the line: $control", "Compra de ejemplo", FinanzasPageRows.shownData("Compra de ejemplo$control"))
        }
        // Half a pair is not a character at all: a high half with no low half after it, and a low half with no high before it.
        for (half in listOf("\uD83D", "\uDBFF", "\uD800", "\uDE00", "\uDFFF", "\uDC00")) {
            assertEquals("half a pair at the end reached the line: $half", "Compra de ejemplo", FinanzasPageRows.shownData("Compra de ejemplo$half"))
            assertEquals("half a pair inside reached the line: $half", "Compra de ejemplo", FinanzasPageRows.shownData("Compra $half de ejemplo"))
        }
        // A PAIR is one character of the owner's text and stays whole, and so do ordinary punctuation and the literals the
        // owner may type (L6: never escaped, never expanded, never executed).
        assertEquals("Café \uD83D\uDE00", FinanzasPageRows.shownData("Café \uD83D\uDE00"))
        assertEquals("%1\$s %s {x} · € — «hola» 😀", FinanzasPageRows.shownData("%1\$s %s {x} · € — «hola» \uD83D\uDE00"))

        // The cut counts what the owner can SEE: 80 visible characters stay whole even when the bytes carry 160 controls the
        // line would never draw — the controls go BEFORE the cut, never after it.
        val visible = "a".repeat(80)
        val dressed = visible.map { "$it\u202E\u200B" }.joinToString("")
        assertEquals(240, dressed.length)
        assertEquals(visible, FinanzasPageRows.shownData(dressed))

        // A pair that straddles the cut is dropped WHOLE — never half of one — and the ellipsis takes its place.
        val straddling = FinanzasPageRows.shownData("x".repeat(79) + "\uD83D\uDE00" + "y")
        assertEquals("x".repeat(79) + "…", straddling)
        assertEquals(80, straddling.length)
        assertTrue("no half a pair: $straddling", straddling.none { Character.isSurrogate(it) })
        // A pair that ends exactly at the cut stays whole: the cut falls after it, not inside it.
        assertEquals("x".repeat(78) + "\uD83D\uDE00" + "…", FinanzasPageRows.shownData("x".repeat(78) + "\uD83D\uDE00" + "y"))

        // A ZWJ sequence straddling the cut is dropped WHOLE too: the cut falls back to the last character boundary,
        // never between the joiner and the character it joins, and never inside a pair.
        val cutJoined = FinanzasPageRows.shownData("a".repeat(77) + "\uD83D\uDC69\u200D\uD83D\uDCBB" + "y")
        assertEquals("a".repeat(77) + "…", cutJoined)
        assertEquals(78, cutJoined.length)
        assertTrue("a broken cut left a dangling joiner: $cutJoined", cutJoined.none { it.code == 0x200D })
        // ... and when the whole sequence ends inside the kept part, it stays there whole.
        assertEquals(
            "a".repeat(75) + "\uD83D\uDC69\u200D\uD83D\uDCBB" + "…",
            FinanzasPageRows.shownData("a".repeat(75) + "\uD83D\uDC69\u200D\uD83D\uDCBB" + "y"),
        )

        // An entry that is nothing but controls is blank once cleaned, exactly as a blank one is today: the line is there and
        // empty, and a joined list drops it instead of leaving a comma behind (tested on the two pages that join names).
        assertEquals("", FinanzasPageRows.shownData(controls.joinToString("")))
        assertEquals("", FinanzasPageRows.shownData("\u202E \u200B"))
        val blank = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, concept = "\u202E\u200B\uFEFF")))))
        assertTrue(
            "a blank concept drew a line: ${blank.rows[0].lines}",
            blank.rows[0].lines.none { it.label == L.columnConcept },
        )
    }

    /**
     * The movement's own lines obey the NEVER-DRAW-AN-EMPTY-VALUE rule its account lines already obey: a date or a concept
     * that is blank once [FinanzasPageRows.shownData] has cleaned it draws NO line at all — never a label over an empty
     * value — and the rest of the row (amount, word, status, category, account kind, balance) is drawn as the answer says.
     */
    @Test fun aMovementWhoseDateOrConceptIsBlankAfterCleaningDrawsNoSuchLine() {
        val blankConcept = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234, concept = "\u202E\u200B")))))
        assertTrue(
            "a blank concept drew a line: ${blankConcept.rows[0].lines}",
            blankConcept.rows[0].lines.none { it.label == L.columnConcept },
        )
        assertEquals(7, blankConcept.rows[0].lines.size)
        assertEquals("2026-03-01", line(blankConcept, 0, L.columnDate))
        val blankDate = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(date = "  ")))))
        assertTrue(
            "a blank date drew a line: ${blankDate.rows[0].lines}",
            blankDate.rows[0].lines.none { it.label == L.columnDate },
        )
        assertEquals("Fila de ejemplo", line(blankDate, 0, L.columnConcept))
        // Both blank: only the six lines the answer measures are left — never a label over nothing.
        val bothBlank = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(date = "\t", concept = "\uFEFF")))))
        assertEquals(6, bothBlank.rows[0].lines.size)
        assertTrue(bothBlank.rows[0].lines.none { it.label == L.columnDate })
        assertTrue(bothBlank.rows[0].lines.none { it.label == L.columnConcept })
    }

    /**
     * R1-001/R3-002 (F1): the strip took EVERY format character, so a name whose characters are joined by U+200D or U+200C —
     * the sequence of an emoji like «👩‍💻», a Persian word with a zero-width non-joiner — arrived at the row split in two.
     * The two joiners are part of the owner's text and stay BYTE for byte; the controls that reorder or hide a line still go.
     */
    @Test fun joinersInsideANameStayAndOnlyTheControlsThatReorderALineGo() {
        // The whole sequence, not just its letters: the woman and the laptop are one character, joined by U+200D.
        val programmer = "\uD83D\uDC69\u200D\uD83D\uDCBB"
        assertEquals(5, programmer.length)
        assertTrue("the joiner is in the fixture: $programmer", programmer.contains("\u200D"))
        assertEquals("a joined emoji is the owner's text", programmer, FinanzasPageRows.shownData(programmer))
        assertEquals(programmer, FinanzasPageRows.shownData("  $programmer  "))

        // Persian: «می‌خواهم» carries a ZWNJ (U+200C) between its two parts, and the word is unreadable without it.
        val persian = "\u0645\u06CC\u200C\u062E\u0648\u0627\u0647\u0645"
        assertTrue("the non-joiner is in the fixture: $persian", persian.contains("\u200C"))
        assertEquals("a zero-width non-joiner is the owner's text", persian, FinanzasPageRows.shownData(persian))

        // Both arrive at a row as they are: a concept with a joined emoji, and a category name with a ZWNJ.
        val view = rows(view(FinanzasReadState.Loaded(movementsOf(
            movement(-1, concept = "Compré un $programmer", category = persian),
        ))))
        assertEquals("Compré un $programmer", line(view, 0, L.columnConcept))
        assertEquals(persian, line(view, 0, L.columnCategory))

        // A name that is a joined sequence and nothing else is NOT blank: the joiner is text the owner wrote, so the line is
        // drawn and the joined list keeps it instead of dropping a name the owner can see.
        assertEquals(programmer, FinanzasPageRows.shownData(programmer))
        assertNotEquals("", FinanzasPageRows.shownData(programmer))

        // The controls that DO reorder or hide the line still go, one by one, and around the joiner too: both rules at once.
        for (control in listOf("\u202E", "\u2067", "\u200E", "\u200B", "\uFEFF", "\u061C")) {
            assertEquals(
                "a control next to a joined emoji reached the line: $control",
                programmer,
                FinanzasPageRows.shownData("$control$programmer$control"),
            )
            assertEquals("a control next to a ZWNJ reached the line: $control", persian, FinanzasPageRows.shownData("$control$persian"))
        }
        // And a value that is nothing but the stripped controls is still the empty string, exactly as F17 says.
        assertEquals("", FinanzasPageRows.shownData("\u202A\u2066\u200B\uFEFF\u200E"))
        // ... and on a row an empty value is NO line at all, never a label over nothing (the never-empty rule).
        val blank = rows(view(FinanzasReadState.Loaded(movementsOf(
            movement(-1, concept = "\u202A\u2066\u200B\uFEFF"),
        ))))
        assertTrue("a blank concept drew a line: ${blank.rows[0].lines}", blank.rows[0].lines.none { it.label == L.columnConcept })
    }

    // ── F17: what is invisible and is NOT a joiner is not the owner's text ─────────────────────────

    /**
     * F17 (review-85da05d51846663d): keeping every other format character of the class meant a value of nothing but U+2060
     * WORD JOINER — or U+00AD, or a joiner with nothing to join — passed the non-empty check, and the row drew an account or
     * a bank label over nothing. Only the two joiners survive (R1-001); what has no visible character left is blank: NO line.
     */
    @Test fun anAccountOrBankOfNothingButInvisibleCharactersDrawsNoLine() {
        // Through the PUBLIC presenter, in a row that keeps every other line it had: eight, as F10 counts a movement with none.
        for (invisible in listOf("\u2060", "\u00AD", "\u200D", "\u200C", "\u2060 ", " \u200D\u200C ", "\u2063\u2060")) {
            assertEquals("an invisible-only value is blank: $invisible", "", FinanzasPageRows.shownData(invisible))
            val view = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(accountName = invisible, bank = invisible)))))
            assertTrue("an account line was drawn: $invisible", view.rows[0].lines.none { it.label == L.columnAccountName })
            assertTrue("a bank line was drawn: $invisible", view.rows[0].lines.none { it.label == L.columnBank })
            assertEquals(8, view.rows[0].lines.size)
            assertEquals("12,34 €", line(view, 0, L.columnAmount))
        }
        // Ten with the two values, so the eight is not a row that lost something else; a joiner BETWEEN visible characters
        // stays, and the invisibles around a visible character still go.
        assertEquals(10, rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(accountName = "Cuenta", bank = "Banco"))))).rows[0].lines.size)
        assertEquals("Cuen\u200D\u200Cta", FinanzasPageRows.shownData("Cuen\u200D\u200Cta"))
        assertEquals("Cuenta", FinanzasPageRows.shownData("\u2060\u00ADC\u00ADuenta\u2060"))
    }

    /** F17: those characters also COUNTED toward the 80-character limit, so a concept that fit was cut early. The cut counts
     * what the owner can SEE (F14), and the old hostile set still vanishes, now the whole class with it. */
    @Test fun invisibleCharactersNeverCountTowardTheLimitAndTheOldHostileSetStillGoes() {
        // 80 VISIBLE characters, each dressed with a word joiner and a soft hyphen: neither may buy a cut, alone or in a row.
        val visible = "Concepto " + "x".repeat(71)
        val dressed = visible.map { "$it\u2060\u00AD" }.joinToString("")
        assertEquals(visible, FinanzasPageRows.shownData(dressed))
        val shown = line(rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, concept = dressed))))), 0, L.columnConcept)!!
        assertEquals(visible, shown)
        assertEquals("", shown.filter { it == '\u2060' || it == '\u00AD' })
        // (d) The class itself, not a list of names: every format character goes and the ONLY two that stay are the joiners —
        // the old hostile set (bidi, ZWSP, BOM), the soft hyphen, U+180E and the tags outside the basic plane included.
        val formats = (0..0x10FFFF).filter { Character.getType(it) == Character.FORMAT.toInt() }
        assertTrue("the class is what this test means by invisible: ${formats.size}", formats.size >= 150)
        for (codePoint in formats) {
            val character = String(Character.toChars(codePoint))
            val kept = if (codePoint == 0x200C || codePoint == 0x200D) character else ""
            assertEquals("U+%04X".format(codePoint), "Comprax$kept", FinanzasPageRows.shownData("Comprax$character"))
        }
        assertEquals("Compra de ejemplo", FinanzasPageRows.shownData("Compra \uD83D de ejemplo")) // half a pair still goes
        // (e) The cut did not move: 81 VISIBLE characters become 80 and the ellipsis, invisibles or not.
        val longer = visible + "y"
        assertEquals(visible + "…", line(rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1, concept = longer))))), 0, L.columnConcept)!!)
        assertEquals(visible + "…", FinanzasPageRows.shownData(longer.map { "$it\u2060\u00AD" }.joinToString("")))
    }

    // ── F10: a movement says which account it belongs to, when the answer names one ────────────────

    /**
     * F10: the page drew every row's balance but never the account it belongs to, and its only account column is the KIND —
     * «cuenta» on every row of the sample — so a month with several accounts showed balances nobody could attribute. The
     * account's name and its bank are the answer's own data (`movements[].accountName`, `movements[].bank`, the samples'
     * field table `README.md:183-184`; the producer's `MovementRow` is «already joined with its account and category»,
     * `src/core/movements.ts:93-104`), so they are drawn as data, through the same `shownData` rule, and only when the answer
     * carries one: a `null` draws no line at all, and neither does a value that is blank once cleaned.
     */
    @Test fun aMovementRowNamesTheAccountItBelongsToAndDrawsNoLineWhenTheAnswerHasNone() {
        // The sample's own two values, under their own labels, between the kind and the balance.
        val view = rows(loaded())
        assertEquals(
            listOf(
                L.columnDate, L.columnConcept, L.columnAmount, L.columnSign, L.columnStatus, L.columnCategory,
                L.columnAccount, L.columnAccountName, L.columnBank, L.columnBalance,
            ),
            view.header,
        )
        assertEquals("Cuenta corriente de ejemplo", line(view, 0, L.columnAccountName))
        assertEquals("Banco Ejemplo", line(view, 0, L.columnBank))
        // Data is not translated: the same two values in the other language, under the app's label for that language.
        val english = rows(loaded(locale = en))
        assertEquals("Cuenta corriente de ejemplo", line(english, 0, L.columnAccountName))
        assertEquals("Banco Ejemplo", line(english, 0, L.columnBank))
        // Every row of the sample carries both, and neither is ever the account KIND's word — the misattribution F10 found.
        for (index in view.rows.indices) {
            assertEquals("Cuenta corriente de ejemplo", line(view, index, L.columnAccountName))
            assertEquals("Banco Ejemplo", line(view, index, L.columnBank))
            assertNotEquals(W.accountCuenta, line(view, index, L.columnAccountName))
        }

        // No value, no line: a label is not drawn over a blank, and a `null` is «the answer did not say», not «say nothing».
        val bare = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234)))))
        assertEquals(8, bare.rows[0].lines.size)
        assertTrue("no account line without an account", bare.rows[0].lines.none { it.label == L.columnAccountName })
        assertTrue("no bank line without a bank", bare.rows[0].lines.none { it.label == L.columnBank })
        // One of the two is one line: the fields are separate facts and neither pulls the other in.
        val onlyName = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(accountName = "Cuenta de ejemplo")))))
        assertEquals("Cuenta de ejemplo", line(onlyName, 0, L.columnAccountName))
        assertTrue(onlyName.rows[0].lines.none { it.label == L.columnBank })

        // The owner's data goes through the SAME rule a concept does: controls dropped (a joined emoji survives whole, F1), a
        // long name cut at 80 with the ellipsis, a value that is nothing but controls is no line at all.
        val hostile = rows(view(FinanzasReadState.Loaded(movementsOf(
            movement(-1234).copy(accountName = "\u202E" + "x".repeat(400), bank = "Banco\u200B Ejemplo\uD800"),
        ))))
        assertEquals("x".repeat(80) + "…", line(hostile, 0, L.columnAccountName))
        assertEquals("Banco Ejemplo", line(hostile, 0, L.columnBank))
        val joined = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(accountName = "Cuenta \uD83D\uDC69\u200D\uD83D\uDCBB")))))
        assertEquals("Cuenta \uD83D\uDC69\u200D\uD83D\uDCBB", line(joined, 0, L.columnAccountName))
        val blank = rows(view(FinanzasReadState.Loaded(movementsOf(movement(-1234).copy(accountName = "\u202E\u200B", bank = "  ")))))
        assertEquals(8, blank.rows[0].lines.size)
    }

    // ── F9: the months page says what its own count counts ───────────────────────────────────────

    /**
     * F9: April 2026 is listed as `<Movimientos contados> 0` although it HAS rows — only internal ones — and nothing on the
     * page said that `count` leaves internal, transfer and investment rows out. The samples' README names it
     * (`README.md:140-160`, per-key table `:201`) and so does the producer (`src/core/movements.ts:612-621`), so the page says
     * it once, under the list, in its own words.
     */
    @Test fun theMonthsPageExplainsUnderTheListWhatItsCountLeavesOut() {
        val view = rows(loaded(FinanzasPage.MESES))
        assertEquals(L.monthsCountMeaning, view.note)
        // A sentence, not a figure: it says what the count counts, never how much.
        assertTrue("the explanation carries no figure", view.note!!.none { it.isDigit() })
        // UNDER the list: the rows are all there, and the sentence is the page's note, never a row of the answer.
        assertEquals(4, view.rows.size)
        assertTrue("the note is not a row", view.rows.none { row -> row.lines.any { it.value == L.monthsCountMeaning } })
        // The case that needs it: `meses.json`'s 2026-04, a month of internal rows listed with a count of zero (S2, S9).
        assertEquals("0", line(view, 0, L.columnCount))
        // Both languages carry the sentence (it is a label, not data, so the same fake member answers both).
        assertEquals(L.monthsCountMeaning, rows(loaded(FinanzasPage.MESES, en)).note)
        // NOT drawn when there are no months to explain: the page's own «sin meses» sentence takes the one note slot.
        val none = rows(view(FinanzasReadState.Empty(FinanzasAnswer.Months(months("empty-db-meses.json"))), FinanzasPage.MESES))
        assertEquals(W.noMonths, none.note)
        // Nor on a page that was not asked yet, nor on the other two list pages, nor when the read brought more rows than shown.
        assertEquals(null, rows(view(FinanzasReadState.NotAsked, FinanzasPage.MESES)).note)
        assertEquals(null, rows(loaded()).note)
        assertEquals(null, rows(loaded(FinanzasPage.CATEGORIAS)).note)
        val more = rows(view(FinanzasReadState.MoreThanShown(FinanzasAnswer.Months(months("meses.json"))), FinanzasPage.MESES))
        assertEquals(L.moreThanShown(4), more.note)
    }

    /**
     * F9/F10 in the CATALOGUE's own words, in both languages: a labels implementation delegated to C1's fake except for the
     * three new members, which read the catalogue — run through the public presenter, so the note and the two column labels the
     * owner reads are the exact strings the app ships, not the fake's, and neither language is a copy of the other.
     */
    @Test fun theMonthsNoteAndTheTwoAccountColumnsAreTheCataloguesExactWordsInBothLanguages() {
        val english = catalogue("../i18n/app-strings.json")
        val spanish = catalogue("../i18n/app-strings.es.json")
        for ((locale, strings) in listOf(es to spanish, en to english)) {
            val labels = object : FinanzasLabels by L {
                override val columnAccountName = strings.getValue("finanzas_column_account_name")
                override val columnBank = strings.getValue("finanzas_column_bank")
                override val monthsCountMeaning = strings.getValue("finanzas_month_count_meaning")
            }
            val monthsPage = rows(
                FinanzasPageRows.of(
                    FinanzasReadState.Loaded(FinanzasAnswer.Months(months("meses.json"))),
                    FinanzasPage.MESES, locale, W, labels, P, D,
                ),
            )
            assertEquals(strings.getValue("finanzas_month_count_meaning"), monthsPage.note)
            assertTrue("no figure in the note: ${monthsPage.note}", monthsPage.note!!.none { it.isDigit() })
            val movementsPage = rows(
                FinanzasPageRows.of(
                    FinanzasReadState.Loaded(answerFor(FinanzasPage.MOVIMIENTOS)),
                    FinanzasPage.MOVIMIENTOS, locale, W, labels, P, D,
                ),
            )
            val account = movementsPage.rows[0].lines.single { it.value == "Cuenta corriente de ejemplo" }
            val bank = movementsPage.rows[0].lines.single { it.value == "Banco Ejemplo" }
            assertEquals(strings.getValue("finanzas_column_account_name"), account.label)
            assertEquals(strings.getValue("finanzas_column_bank"), bank.label)
        }
        // Two languages, three sentences, no pair equal: a copy-paste between them fails here.
        for (key in listOf("finanzas_month_count_meaning", "finanzas_column_account_name", "finanzas_column_bank")) {
            assertNotEquals("$key is the same in both languages", spanish.getValue(key), english.getValue(key))
        }
    }

    @Test fun anUnknownEnumNeverReachesTheOutput() {
        val sentinel = "ZZRAWZZ"
        val weird = movement(-1).copy(status = FinanzasRowStatus.Unknown(sentinel), accountKind = sentinel, categoryKind = FinanzasKind.Unknown(sentinel))
        val movementPage = rows(view(FinanzasReadState.Loaded(movementsOf(weird))))
        val categoriesPage = rows(view(FinanzasReadState.Loaded(FinanzasAnswer.Categories(FinanzasCategories(listOf(
            FinanzasCategory(id = 1, name = "Fila", kind = FinanzasKind.Unknown(sentinel)),
        )))), FinanzasPage.CATEGORIAS))
        for (page in listOf(movementPage, categoriesPage)) {
            assertTrue("an unknown enum reached the page: ${strings(page)}", strings(page).none { it.contains(sentinel) })
        }
        assertEquals(W.unknown, line(movementPage, 0, L.columnStatus))
        assertEquals(W.unknown, line(movementPage, 0, L.columnAccount))
        assertEquals(W.unknown, line(categoriesPage, 0, L.columnKind))
    }

    @Test fun noPageDrawsAFigureTheAnswerDidNotCarry() {
        // Every digit-bearing string of the movements page is either a formatter output of a field of the answer or data of
        // the answer itself: a sum, a difference or a percentage would be a string in neither set.
        val answer = march()
        val page = rows(loaded())
        val drawn = answer.movements.flatMap { m ->
            listOfNotNull(
                m.date,
                m.concept,
                m.accountName,
                m.bank,
                FinanzasFormat.movementAmount(m, es, W).text,
                FinanzasFormat.money(m.balanceCents, es, W).text,
            )
        }
        val allowed = (drawn + L.pageTitleWithMonth(FinanzasPage.MOVIMIENTOS, FinanzasPageRows.monthLabel(answer.month, es, W.unknown))).toSet()
        assertEquals(emptyList<String>(), figures(page).filter { it !in allowed })
        assertTrue("the page draws figures, so the check is not vacuous", figures(page).size >= 12)

        // The months page: the same, with magnitudes and the count's own digits.
        val monthsAnswer = months("meses.json")
        val monthsPage = rows(loaded(FinanzasPage.MESES))
        val monthsAllowed = monthsAnswer.months.flatMap { m ->
            listOf(
                FinanzasPageRows.monthLabel(m.month, es, W.unknown),
                m.count.toString(),
                m.pending.toString(),
                FinanzasFormat.magnitude(m.incomeCents, es, W).text,
                FinanzasFormat.magnitude(m.expenseCents, es, W).text,
                FinanzasFormat.money(m.netCents, es, W).text,
            )
        }.toSet()
        assertEquals(emptyList<String>(), figures(monthsPage).filter { it !in monthsAllowed })

        // The categories page draws no figure at all: a name and a kind word are all it says.
        assertEquals(emptyList<String>(), figures(loaded(FinanzasPage.CATEGORIAS)))
    }

    @Test fun thePagesKeepTheAnswersOrderAndShowEveryRow() {
        assertEquals(march().movements.map { it.date }, rows(loaded()).rows.map { r -> r.lines.first().value })
        assertEquals(
            categories("categorias.json").categories.map { it.name },
            rows(loaded(FinanzasPage.CATEGORIAS)).rows.map { r -> r.lines.first().value },
        )
        assertEquals(
            months("meses.json").months.map { FinanzasPageRows.monthLabel(it.month, es, W.unknown) },
            rows(loaded(FinanzasPage.MESES)).rows.map { r -> r.lines.first().value },
        )
    }

    // ── The words themselves, both languages, in the catalogue ─────────────────────────────────────

    private fun catalogue(path: String): Map<String, String> {
        val strings = JSONObject(File(path).readText()).getJSONObject("strings")
        return strings.keys().asSequence().associateWith { strings.getString(it) }
    }

    @Test fun theStatesAndTheColumnsSpeakTheAppsOwnWordsInBothLanguages() {
        val en = catalogue("../i18n/app-strings.json")
        val spanish = catalogue("../i18n/app-strings.es.json")
        val expected = mapOf(
            "finanzas_state_loading" to ("Loading…" to "Cargando…"),
            // F13: the sentence names the REAL row of the Settings screen — `finanzas_title` — and the screen it lives in,
            // in the language of the sentence. `theNoKeySentenceNamesTheRealSettingsRowOfItsOwnLanguage` is the guard that
            // reads those two values from the catalogue, so renaming either one breaks it instead of this pin.
            "finanzas_state_no_key" to (
                "No key saved: go to Settings › Finanzas and save it." to
                    "No hay clave guardada: ve a Ajustes › Finanzas y guarda la tuya."
                ),
            "finanzas_state_key_unreadable" to (
                "The saved key could not be read (it may be temporary). Do not replace it: try again." to
                    "No se pudo leer la clave guardada (puede ser temporal). No la reemplaces: vuelve a intentarlo."
                ),
            "finanzas_state_bad_month" to ("That month is not valid." to "Ese mes no es válido."),
            "finanzas_state_inconsistent" to (
                "The answer does not add up: it says fewer movements than it brings. Nothing is drawn." to
                    "La respuesta no cuadra: dice menos movimientos de los que trae. No se muestra nada."
                ),
            "finanzas_page_movimientos_month" to ("Movements · %1\$s" to "Movimientos · %1\$s"),
            // F16: a count-neutral sentence, so «1 movimientos» cannot be drawn: exactly one `%1$d` and no plural of its own.
            "finanzas_state_more_shown" to (
                "Movements shown: %1\$d. There are more." to "Movimientos mostrados: %1\$d. Hay más."
                ),
            "finanzas_column_count" to ("Counted movements" to "Movimientos contados"),
            // F-labels: the two pages and the dashboard's title-with-month had no catalogue key at all.
            "finanzas_page_plan" to ("Plan" to "Plan"),
            "finanzas_page_dashboard" to ("Dashboard" to "Panel"),
            "finanzas_page_dashboard_month" to ("Dashboard · %1\$s" to "Panel · %1\$s"),
            "finanzas_column_pending" to ("Pending" to "Pendientes"),
            // F10: the account and its bank, each under its own label — the kind column stays what it is.
            "finanzas_column_account_name" to ("Account" to "Cuenta"),
            "finanzas_column_bank" to ("Bank" to "Banco"),
            // F9: what `count` leaves out, in the app's own words: the sentence the months page carries under its list.
            "finanzas_month_count_meaning" to (
                "Counted movements is what adds up in each month: it leaves out transfers, investments and internal " +
                    "movements, so it can be fewer than the month's rows." to
                    "Movimientos contados es lo que suma en cada mes: deja fuera los traspasos, las inversiones y los " +
                    "movimientos internos, por eso puede ser menor que las filas del mes."
                ),
            "finanzas_result_refused" to ("Finanzas refused the request." to "Finanzas rechazó la petición."),
        )
        for ((key, pair) in expected) {
            assertEquals("$key (en)", pair.first, en[key])
            assertEquals("$key (es)", pair.second, spanish[key])
        }
        // The reused sentences of KN-37 are its own keys, not a second copy (R2-001: this once compared a literal with
        // itself). Each key exists in BOTH catalogues and is not blank, and each locale says the three sentences differently.
        val reused = listOf(
            "finanzas_result_offline",
            "finanzas_result_busy",
            "finanzas_result_access",
            "finanzas_result_token",
            "finanzas_result_unreadable",
        )
        for ((name, strings) in listOf("app-strings.json" to en, "app-strings.es.json" to spanish)) {
            for (key in reused) {
                val sentence = strings[key]
                assertTrue("$key is missing from $name", sentence != null)
                assertTrue("$key is blank in $name", sentence!!.isNotBlank())
            }
            val offline = strings.getValue("finanzas_result_offline")
            val noKey = strings.getValue("finanzas_state_no_key")
            val unreadable = strings.getValue("finanzas_state_key_unreadable")
            assertNotEquals("$name: no key and offline are one sentence", noKey, offline)
            assertNotEquals("$name: key unreadable and offline are one sentence", unreadable, offline)
            assertNotEquals("$name: no key and key unreadable are one sentence", noKey, unreadable)
        }
    }

    /**
     * F13: the NoKey sentence sends the owner to a place, and the place is named with the two values the catalogues really
     * have — the row of the Settings screen (`finanzas_title`, KN-37's own entry) and that screen's own name
     * (`settings_title`, the title `SettingsScreens` draws). Read per language, so renaming the row, renaming the screen or
     * translating the sentence without them breaks this test instead of a pin.
     */
    @Test fun theNoKeySentenceNamesTheRealSettingsRowOfItsOwnLanguage() {
        val catalogues = mapOf(
            "app-strings.json" to catalogue("../i18n/app-strings.json"),
            "app-strings.es.json" to catalogue("../i18n/app-strings.es.json"),
        )
        for ((name, strings) in catalogues) {
            val sentence = strings.getValue("finanzas_state_no_key")
            val row = strings.getValue("finanzas_title")
            val screen = strings.getValue("settings_title")
            assertTrue("$name: the NoKey sentence does not name the row «$row»: $sentence", sentence.contains(row))
            assertTrue("$name: the NoKey sentence does not name the screen «$screen»: $sentence", sentence.contains(screen))
            // Neither value is the sentence itself: a sentence that IS the label would pass the two checks above vacuously.
            assertNotEquals("$name: the sentence is just the row", row, sentence)
            assertNotEquals("$name: the sentence is just the screen", screen, sentence)
            // Every sentence of these pages that names a place names THESE two, in the same order (screen › row): a second
            // sentence, now or later, cannot point at a row that does not exist.
            for ((key, text) in strings.filterKeys { it.startsWith("finanzas_") }.filterValues { it.contains("›") }) {
                assertTrue("$name: $key does not name the screen «$screen»: $text", text.contains(screen))
                assertTrue("$name: $key does not name the row «$row»: $text", text.contains(row))
                assertTrue("$name: $key names the row before the screen: $text", text.indexOf(screen) < text.indexOf(row))
            }
        }
        // The two languages say it with their own two values, so neither is a copy of the other (L6: the app's own words).
        val en = catalogues.getValue("app-strings.json")
        val spanish = catalogues.getValue("app-strings.es.json")
        assertNotEquals(en.getValue("finanzas_state_no_key"), spanish.getValue("finanzas_state_no_key"))
        assertNotEquals(en.getValue("settings_title"), spanish.getValue("settings_title"))
    }
}
