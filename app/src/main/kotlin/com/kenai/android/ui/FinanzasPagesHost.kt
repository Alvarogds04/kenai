package com.kenai.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.kenai.android.app.AppModel
import com.kenai.android.app.ResourcesFinanzasDashboardLabels
import com.kenai.android.app.ResourcesFinanzasLabels
import com.kenai.android.app.ResourcesFinanzasPlanLabels
import com.kenai.android.app.ResourcesFinanzasWords
import com.kenai.android.core.FinanzasAnswer
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPageRows
import com.kenai.android.core.FinanzasReadState

/**
 * KN-38 T5, C3b2a (S1, S2, S3, S5, S8, S9, S11, L5, L17): the three LIST pages of finanzas — movimientos, meses and categorías —
 * wired to their own read model, and nothing else. This is the seam between the model (T3), the presenter (C1) and the drawing
 * (C3b1): it builds a model, enters the page ONCE, closes it when the page leaves, and hands [FinanzasListScreen] the view the
 * presenter decided. It computes no figure, types no word and decides no sentence (S4, L6).
 *
 * **A fresh model per ENTRY and none anywhere else.** The model is created in a plain `remember(page)` and its state is a plain
 * `mutableStateOf`: no `rememberSaveable`, no `ViewModel`, no `LiveData`, nothing bundled and nothing kept between two entries
 * (S8, Q8). A page entered again — the owner goes back and in again — builds a new model and reads again, which is exactly one
 * read per entry and one per explicit month change. `close()` is called from the `DisposableEffect`'s `onDispose`, so the
 * answer, and the month kept waiting for it, are dropped the moment the page leaves (Q8); the executors are the model's
 * caller's and are not shut down here. The model lives in `AppModel.newFinanzasReadModel`, which keeps nothing of it either.
 *
 * **One read per entry, and never on a lifecycle event.** The entry is ONE `LaunchedEffect(page)`: it runs when the page is
 * composed and, being keyed on the page, does NOT run again when the month the activity carries changes — that month arrives
 * already read, by the choice that caused it. Nothing here listens for a resume, a start or any lifecycle event, so coming back
 * to the app never re-fires a read and no page polls (S8).
 *
 * **The month, and where it is learned from** (S11, F-8/F-12): a page that chooses its month is NEVER entered without one — a
 * `null` month asks nothing at all and the page is drawn as it was before it was asked, with the month field still there to
 * type one — and the other two pages are entered without a month because `/meses` and `/categorias` take none (L5, Q10). This
 * rule is written ONCE for both kinds of month page: [shownMonthOf] and [askedMonthOf] at the bottom of this file are what the
 * dashboard's host (C4b) reads too, so movimientos and the dashboard cannot drift into two readings of the same state. The
 * month the owner chooses goes to [FinanzasReadModel.choose] as the text they typed, and the model validates and reads it. What
 * the page then SHOWS is the model's own answer: the month in flight comes from [FinanzasReadState.Loading.month] and, once an
 * answer is there, from the month the server echoed in it, re-read with the same [FinanzasMonth.parse] the model itself uses.
 * Nothing else is derived, re-parsed or recomputed here. When that month differs from the one the activity handed in, the move
 * is reported up through [onChooseMonth] so the place the activity keeps follows the page the owner is looking at; that report
 * happens once per move, in an effect keyed on the month itself, and never at entry.
 *
 * **The plan, the dashboard and anything else are not drawn here.** The two of them have hosts of their own (C4a, C4b), and this
 * host is the three list pages: any other page is a programming error, so it returns before a model is built, before a read
 * leaves the phone and before a single element is drawn — a blank area rather than a crash for the owner, and a caller cannot
 * reach it through `Nav.finanzasPage`, which only ever offers these three plus the two C4 owns. Saying which page it was would
 * take a sentence this file may not type (L6), so it says nothing.
 *
 * **The words are the catalogue's, remembered once** (L6): [FinanzasPageRows] gets [ResourcesFinanzasWords] and the three
 * label tables, each looked up from the page's own [android.content.res.Resources] and remembered, so no word of a page is
 * typed here and there is no `getString` in the drawing. The month is said in the phone's own language through the locale the
 * presenter takes, read from those same resources and never from a default. The month field is handed over for movimientos
 * only: meses and categorías draw no field, because they never send a month.
 */
@Composable
fun FinanzasListPageHost(
    model: AppModel,
    page: FinanzasPage,
    month: FinanzasMonth?,
    onChooseMonth: (FinanzasMonth) -> Unit,
    onBack: () -> Unit,
) {
    if (page != FinanzasPage.MOVIMIENTOS && page != FinanzasPage.MESES && page != FinanzasPage.CATEGORIAS) return

    val strings = LocalContext.current.resources
    val words = remember(strings) { ResourcesFinanzasWords.from(strings) }
    val labels = remember(strings) { ResourcesFinanzasLabels.from(strings) }
    val planLabels = remember(strings) { ResourcesFinanzasPlanLabels.from(strings) }
    val dashboardLabels = remember(strings) { ResourcesFinanzasDashboardLabels.from(strings) }
    val locale = strings.configuration.locales[0]

    // One model and one state per ENTRY: nothing saved, nothing shared, nothing kept once this composition is gone (S8, Q8).
    val drawn = remember(page) { mutableStateOf<FinanzasReadState>(FinanzasReadState.NotAsked) }
    val readModel = remember(page) { model.newFinanzasReadModel(page) { next -> drawn.value = next } }

    LaunchedEffect(page) {
        // A month page is never entered without its month (F-8/F-12): the model would answer BadMonth and, worse, the page
        // would claim a month nobody asked for. The month field is still drawn, so the owner can type one.
        // The model's own `choosesTheMonth` decides what a read carries (movimientos and the dashboard alone, S11); after the
        // guard above it is true for MOVIMIENTOS only, which is also the only page the month field is drawn for.
        if (page.choosesTheMonth) {
            if (month != null) readModel.enter(month)
        } else {
            readModel.enter()
        }
    }
    DisposableEffect(page) {
        onDispose { readModel.close() }
    }

    val shownMonth = shownMonthOf(drawn.value) ?: month
    LaunchedEffect(shownMonth) {
        // The model moved to another month (the owner chose one): the place the activity keeps follows it, so Back still goes
        // to the connect page and the title, the field and the answer are about the same month. Once per move, never at entry.
        if (shownMonth != null && shownMonth != month) onChooseMonth(shownMonth)
    }

    FinanzasListScreen(
        view = FinanzasPageRows.of(drawn.value, page, locale, words, labels, planLabels, dashboardLabels),
        month = shownMonth,
        onChooseMonth = if (page == FinanzasPage.MOVIMIENTOS) { typed -> readModel.choose(typed) } else null,
        onBack = onBack,
    )
}

/**
 * The month a page is about, as the MODEL says it and never as a host would work it out: the month a read in flight carries
 * ([FinanzasReadState.Loading.month]) and, once an answer is there, the month the answer carries — re-read with the same
 * [FinanzasMonth.parse] the model uses, because a month is a value class and `"2026-13"` is not one. A state that carries
 * neither — nothing asked yet, no key, an unreadable key, a failure — says no month, and the caller falls back to the month the
 * place handed in.
 *
 * It is `internal` and lives here, beside the list host that uses it, for the ONE other host that has a month page: the
 * dashboard's (C4b) calls it too, so the two pages share one reading of one state instead of two copies that could drift (S11).
 */
internal fun shownMonthOf(state: FinanzasReadState): FinanzasMonth? = when (state) {
    is FinanzasReadState.Loading -> state.month
    is FinanzasReadState.Loaded -> askedMonthOf(state.answer)
    is FinanzasReadState.Empty -> askedMonthOf(state.answer)
    is FinanzasReadState.MoreThanShown -> askedMonthOf(state.answer)
    is FinanzasReadState.Inconsistent -> askedMonthOf(state.answer)
    FinanzasReadState.NotAsked,
    FinanzasReadState.NoKey,
    FinanzasReadState.KeyUnreadable,
    is FinanzasReadState.Unavailable,
    -> null
}

/**
 * The month an answer is about, out of the only two answers that carry one: `/movimientos` echoes its `month`, which may be
 * `null` when no month was asked, and `/dashboard` always carries the month it answered about (S11). `/meses` and `/categorias`
 * are not about a month at all and answer none, and `/plan`'s month is the server's own — the plan page has no field and no
 * place that carries one (L5). No other figure of the answer is touched here.
 */
internal fun askedMonthOf(answer: FinanzasAnswer): FinanzasMonth? = when (answer) {
    is FinanzasAnswer.Movements -> answer.answer.month?.let(FinanzasMonth::parse)
    is FinanzasAnswer.Dashboard -> FinanzasMonth.parse(answer.answer.month)
    is FinanzasAnswer.Months, is FinanzasAnswer.Categories, is FinanzasAnswer.Plan -> null
}
