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
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPageRows
import com.kenai.android.core.FinanzasReadState

/**
 * KN-38 T5, C4b (S1, S2, S4, S5, S8, S9, S11, L6): the DASHBOARD page wired to its own read model, in the shape of
 * [FinanzasListPageHost] — whose month it shares — with [FinanzasPlanPageHost]'s discipline. This is the seam between the model
 * (T3), the presenter (C2b) and the drawing (C4b): it builds a model, enters the page ONCE, closes it when the page leaves, and
 * hands [FinanzasDashboardScreen] the view the presenter decided. It computes no figure, types no word and decides no sentence
 * (S4, L6).
 *
 * **A fresh model per ENTRY and none anywhere else.** The model is created in a plain `remember` and its state is a plain
 * `mutableStateOf`: no `rememberSaveable`, no `ViewModel`, no `LiveData`, nothing bundled and nothing kept between two entries
 * (S8, Q8). This composable is drawn only for the dashboard page, so its composition IS the entry: the owner goes back and in
 * again, a new model is built and the page reads again — exactly one read per entry and one per explicit month change. `close()`
 * is called from the `DisposableEffect`'s `onDispose`, so the answer, and the month kept waiting for it, are dropped the moment
 * the page leaves (Q8); the executors are the model's caller's and are not shut down here. The model lives in
 * `AppModel.newFinanzasReadModel`, which keeps nothing of it either.
 *
 * **One read per entry, never on a lifecycle event, and never without a month** (S8, F-8/F-12). The entry is ONE
 * `LaunchedEffect(Unit)` and nothing here listens for a resume, a start or any lifecycle event, so coming back to the app never
 * re-reads and no page polls; there is no retry loop either. It is guarded exactly as the list pages' is: `/dashboard` always
 * carries a `mes` (S11), so a `null` month asks NOTHING — the model would answer `BadMonth` for a month nobody asked — and the
 * page is drawn in [FinanzasReadState.NotAsked], with the month field still there to type one.
 *
 * **The month, and where it is learned from** (S11, F-8/F-12): what the owner types goes to the model's own `choose` as the
 * text they typed, and the model validates it; what the page then SHOWS is the model's own answer. That month is read by the
 * SAME helper the list host uses ([shownMonthOf], declared once in `FinanzasPagesHost.kt`), never by a second copy of the rule
 * here: the month in flight comes from [FinanzasReadState.Loading.month], and once an answer is there, from the month the answer
 * carries, re-read with the model's own parser. A state that carries no month falls back to the month the place handed in. When
 * the two differ the move is reported up through [onChooseMonth] — so the place the activity keeps follows the page the owner is
 * looking at, and Back still goes up one level — exactly once per move, in an effect keyed on the month itself, and never at
 * entry, where the two are the same.
 *
 * **The words are the catalogue's, remembered once** (L6): [FinanzasPageRows] gets [ResourcesFinanzasWords] and the three label
 * tables, each looked up from the page's own [android.content.res.Resources] and remembered, so no word of the page is typed here
 * and there is no `getString` in the drawing. The month is said in the phone's own language through the locale the presenter
 * takes, read from those same resources and never from a default.
 */
@Composable
fun FinanzasDashboardPageHost(
    model: AppModel,
    month: FinanzasMonth?,
    onChooseMonth: (FinanzasMonth) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalContext.current.resources
    val words = remember(strings) { ResourcesFinanzasWords.from(strings) }
    val labels = remember(strings) { ResourcesFinanzasLabels.from(strings) }
    val planLabels = remember(strings) { ResourcesFinanzasPlanLabels.from(strings) }
    val dashboardLabels = remember(strings) { ResourcesFinanzasDashboardLabels.from(strings) }
    val locale = strings.configuration.locales[0]

    // One model and one state per ENTRY: nothing saved, nothing shared, nothing kept once this composition is gone (S8, Q8).
    val drawn = remember { mutableStateOf<FinanzasReadState>(FinanzasReadState.NotAsked) }
    val readModel = remember { model.newFinanzasReadModel(FinanzasPage.DASHBOARD) { next -> drawn.value = next } }

    LaunchedEffect(Unit) {
        // F-8/F-12: a month page is never entered without its month, and the dashboard always has one (S11). With none, nothing
        // is asked and the field is still drawn, so the owner can type one.
        if (month != null) readModel.enter(month)
    }
    DisposableEffect(Unit) {
        onDispose { readModel.close() }
    }

    val shownMonth = shownMonthOf(drawn.value) ?: month
    LaunchedEffect(shownMonth) {
        // The month moved (the owner chose one): the place the activity keeps follows it, once per move and never at entry.
        if (shownMonth != null && shownMonth != month) onChooseMonth(shownMonth)
    }

    FinanzasDashboardScreen(
        view = FinanzasPageRows.of(drawn.value, FinanzasPage.DASHBOARD, locale, words, labels, planLabels, dashboardLabels),
        month = shownMonth,
        onChooseMonth = { typed -> readModel.choose(typed) },
        onBack = onBack,
    )
}
