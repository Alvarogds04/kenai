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
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPageRows
import com.kenai.android.core.FinanzasReadState

/**
 * KN-38 T5, C4a (S1, S2, S4, S5, S8, S11, L5, L6): the PLAN page wired to its own read model, in the shape of
 * [FinanzasListPageHost] and with its one difference. This is the seam between the model (T3), the presenter (C2) and the
 * drawing (C4a): it builds a model, enters the page ONCE, closes it when the page leaves, and hands [FinanzasPlanScreen] the
 * view the presenter decided. It computes no figure, types no word and decides no sentence (S4, L6).
 *
 * **A fresh model per ENTRY and none anywhere else.** The model is created in a plain `remember` and its state is a plain
 * `mutableStateOf`: no `rememberSaveable`, no `ViewModel`, no `LiveData`, nothing bundled and nothing kept between two entries
 * (S8, Q8). This composable is drawn only for the plan page, so its composition IS the entry: the owner goes back and in again,
 * a new model is built and the page reads again — exactly one read per entry. `close()` is called from the `DisposableEffect`'s
 * `onDispose`, so the answer is dropped the moment the page leaves (Q8); the executors are the model's caller's and are not
 * shut down here. The model lives in `AppModel.newFinanzasReadModel`, which keeps nothing of it either.
 *
 * **One read per entry, and never on a lifecycle event.** The entry is ONE `LaunchedEffect(Unit)`: it runs when the page is
 * composed and nothing re-fires it — nothing here listens for a resume, a start or any lifecycle event, so coming back to the
 * app never re-reads and no page polls (S8). There is no retry loop either: a `429`, a `503` or no answer is a state the
 * presenter turns into one sentence, and the owner's next action is to open the page again.
 *
 * **No month, ever** (L5, Q11 RESUELTA): `/plan` is asked without `mes` and finanzas answers the month it decides, so this host
 * is entered with `enter()` and nothing else — the month rule of the list pages (`if (month != null) enter(month)`, where a
 * month page is never asked without one) does not apply here and is deliberately absent: this page has no month to carry, none
 * to report up and no field to choose one. The month the page SHOWS is the one the answer carries, and the presenter writes it
 * into the view's own title (S11); nothing is derived, re-parsed or recomputed here.
 *
 * **The words are the catalogue's, remembered once** (L6): [FinanzasPageRows] gets [ResourcesFinanzasWords] and the three label
 * tables, each looked up from the page's own [android.content.res.Resources] and remembered, so no word of a page is typed here
 * and there is no `getString` in the drawing. The month is said in the phone's own language through the locale the presenter
 * takes, read from those same resources and never from a default. The dashboard's table is handed over because the presenter
 * takes all four for the five pages it presents; on this page it decides nothing, and no word of it is drawn.
 */
@Composable
fun FinanzasPlanPageHost(model: AppModel, onBack: () -> Unit) {
    val strings = LocalContext.current.resources
    val words = remember(strings) { ResourcesFinanzasWords.from(strings) }
    val labels = remember(strings) { ResourcesFinanzasLabels.from(strings) }
    val planLabels = remember(strings) { ResourcesFinanzasPlanLabels.from(strings) }
    val dashboardLabels = remember(strings) { ResourcesFinanzasDashboardLabels.from(strings) }
    val locale = strings.configuration.locales[0]

    // One model and one state per ENTRY: nothing saved, nothing shared, nothing kept once this composition is gone (S8, Q8).
    val drawn = remember { mutableStateOf<FinanzasReadState>(FinanzasReadState.NotAsked) }
    val readModel = remember { model.newFinanzasReadModel(FinanzasPage.PLAN) { next -> drawn.value = next } }

    // L5: one entry, unconditional — the plan page carries no month to be guarded on.
    LaunchedEffect(Unit) { readModel.enter() }
    DisposableEffect(Unit) {
        onDispose { readModel.close() }
    }

    FinanzasPlanScreen(
        view = FinanzasPageRows.of(drawn.value, FinanzasPage.PLAN, locale, words, labels, planLabels, dashboardLabels),
        onBack = onBack,
    )
}
