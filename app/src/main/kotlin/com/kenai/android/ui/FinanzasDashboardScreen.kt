package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.FinanzasPageLine
import com.kenai.android.core.FinanzasPageRow
import com.kenai.android.core.FinanzasPageView
import com.kenai.android.core.FinanzasSeverity
import com.kenai.android.core.FinanzasTone
import com.kenai.android.core.Spacing
import com.kenai.android.core.StatusPalette
import com.kenai.android.core.TypeScale

/**
 * KN-38 T5, C4b (S1, S2, S4, S5, S9, S11, L6): the DASHBOARD page DRAWN, and nothing else. The page is handed the
 * [FinanzasPageView] that [com.kenai.android.core.FinanzasDashboardRows] has already decided — through
 * [com.kenai.android.core.FinanzasPageRows], which owns the states and their sentences — and draws every part of it: the title
 * (which carries the month finanzas ANSWERED, in the owner's language, S11), the month field on top, the two column names once,
 * one panel per figure with its app label and its value, and the one note the page has.
 *
 * **The month is this page's own, and it is chosen here** (S11, F-8/F-12): `/dashboard` is always asked about a `YYYY-MM`, so the
 * page draws the ONE month control the read half has, [FinanzasMonthField], exactly as movimientos draws it — above the rows and
 * above the ONE sentence of a page that has no rows, so a refusal or a read on its way never takes away the way to choose another
 * month. What is typed goes to [onChooseMonth] as it is: the model validates it before the call and answers `BadMonth`, whose
 * sentence the view already carries (S7). The month the page is ABOUT is the one it was handed, and its own text lives in the
 * field's plain `remember` — never here, never saved, never bundled, never passed as an argument (S8, Q8).
 *
 * **The plan block inside the dashboard is the presenter's, and this file never relabels it** (S11, the central rule): `plan.*`
 * follows the server's clock and not the requested month, so [com.kenai.android.core.FinanzasDashboardLabels.planHeading] labels
 * it «el plan de ahora», with the plan's own month beside it, and the presenter adds its sentence when the two months differ.
 * Both arrive as the label and the value of a row like any other, and the drawing has no access to the block at all: it draws
 * rows. Its only words are the view's — a title, two column names, a line's label and value, one note, one sentence.
 *
 * **Nothing is decided, computed or formatted here.** Every figure arrives already written by
 * [com.kenai.android.core.FinanzasFormat] through the presenter, so the drawing cannot show a number the pure layer's tests never
 * saw (S4). [FinanzasTone] and [FinanzasSeverity] are the only two hints the view gives this layer, and they map to the app's own
 * colours: no colour, type step, gap or radius is invented here — every one comes from [tokens], [TypeScale] and [Spacing],
 * exactly as the list pages and the plan page draw theirs. The month field is one keyed item of the ONE column (R3-001): the
 * typed text is never recomposed away by a Rows→Message switch, because the composition holding it is the same one.
 *
 * The drawing is deliberately its own file, as the plan page's is, rather than a call into [FinanzasListScreen]: the two pages
 * are two pages, and this is the one that carries both the rows and the month they are about.
 */
@Composable
fun FinanzasDashboardScreen(view: FinanzasPageView, month: FinanzasMonth?, onChooseMonth: (String) -> Unit, onBack: () -> Unit) {
    val title = when (view) {
        is FinanzasPageView.Rows -> view.title
        is FinanzasPageView.Message -> NO_TITLE
    }
    // ONE column for every kind of view — the heading, the field under ONE key, then the page's own items — so the composition
    // holding what the owner typed is the same one when a Rows view becomes a Message view (R3-001).
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(title, onBack) }
        item(key = MONTH_FIELD_KEY) { FinanzasMonthField(month, onChooseMonth) }
        when (view) {
            is FinanzasPageView.Rows -> panelsOf(view)
            is FinanzasPageView.Message -> sentenceOf(view)
        }
    }
}

/** The dashboard's own items, emitted into that one column: the two column names once, one panel per figure, and the one note. */
private fun LazyListScope.panelsOf(view: FinanzasPageView.Rows) {
    if (view.header.isNotEmpty()) item { ColumnNames(view.header) }
    items(view.rows) { row -> FigurePanel(row) }
    view.note?.let { note -> item { NoteSentence(note) } }
}

/** The column names the dashboard's lines use, in the page's own order, in the faint tone: the view's words, joined by a mark. */
@Composable
private fun ColumnNames(header: List<String>) {
    Text(
        header.joinToString(COLUMN_MARK), Modifier.padding(horizontal = Spacing.SCALE[0].dp),
        style = TypeScale.LABEL.style(tokens().textFaint.c()),
    )
}

/**
 * One figure of the dashboard — a series point, a category, a debt, a card, a progress line, the plan's own head figures — a
 * panel whose lines are that figure's, in the order the columns above name them.
 */
@Composable
private fun FigurePanel(row: FinanzasPageRow) {
    Panel {
        Column(Modifier.padding(Spacing.INSIDE.dp), verticalArrangement = Arrangement.spacedBy(Spacing.SCALE[0].dp)) {
            for (line in row.lines) FigureLine(line)
        }
    }
}

/**
 * One line of a figure: its label, then its value, merged for the screen reader so TalkBack says «Disponible, 1.200,00 €» as ONE
 * thing instead of two unrelated fragments. The label keeps the app's dim secondary step, and the value is drawn whole in the
 * body step, so nothing of what the answer said is hidden behind an ellipsis — and nothing of it is renamed here.
 */
@Composable
private fun FigureLine(line: FinanzasPageLine) {
    val t = tokens()
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp), verticalAlignment = Alignment.Top,
    ) {
        Text(line.label, Modifier.weight(LABEL_SHARE), style = TypeScale.SECONDARY.style(t.textDim.c()))
        Text(line.value, Modifier.weight(VALUE_SHARE), style = TypeScale.BODY.style(toneColour(line.tone)))
    }
}

/** The one sentence the dashboard adds under its figures, in the dim secondary step. The page adds nothing to it and after it. */
@Composable
private fun NoteSentence(note: String) {
    Text(note, Modifier.padding(horizontal = Spacing.SCALE[0].dp), style = TypeScale.SECONDARY.style(tokens().textDim.c()))
}

/**
 * The message page's own item, emitted into that same column, under the month field: the one sentence the view carries, with the
 * back button the shell draws above it. [FinanzasPageView.Message] holds no title, and none is invented here.
 */
private fun LazyListScope.sentenceOf(message: FinanzasPageView.Message) {
    item { MessagePanel(message) }
}

/**
 * A dashboard with no figures to draw: one sentence and the severity's own colour. [FinanzasSeverity.PROGRESS] is a read on its
 * way — the app's ordinary text tone with the faint dot the connect page draws when it has nothing to report, because nothing
 * went wrong — and [FinanzasSeverity.WARNING] is every other sentence the page has to say (a missing key, a month finanzas
 * refused, a failed read): the palette's busy amber and the app's danger colour, as the connect page writes a failed outcome.
 */
@Composable
private fun MessagePanel(message: FinanzasPageView.Message) {
    val t = tokens()
    val warning = message.severity == FinanzasSeverity.WARNING
    Panel {
        Row(
            Modifier.padding(Spacing.INSIDE.dp).semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            StateDot(Color(if (warning) StatusPalette.BUSY else t.textFaint))
            Text(message.text, Modifier.weight(1f), style = TypeScale.BODY.style((if (warning) t.danger else t.text).c()))
        }
    }
}

/**
 * The colour a figure is written in, from the ONE hint the view gives: the app's ordinary text tone for a plain value, its danger
 * colour for money that went out and its online colour for money that came in. The sign itself is never carried by this colour —
 * the view says it with the figure's own minus, or by not having one — and this only hints a direction.
 */
@Composable
private fun toneColour(tone: FinanzasTone): Color {
    val t = tokens()
    return when (tone) {
        FinanzasTone.PLAIN -> t.text.c()
        FinanzasTone.OUT -> t.danger.c()
        FinanzasTone.IN -> t.online.c()
    }
}

/** What separates two column names on the one line above the figures: a mark, not a word of the page's own. */
private const val COLUMN_MARK = " · "

/** The label's share of a line and the value's: 2 of 5 and 3 of 5, so a figure never wraps to a wall of one word per line. */
private const val LABEL_SHARE = 2f

private const val VALUE_SHARE = 3f

/** A page whose view carries no title draws the way back alone, in the app's bar: no title of this layer's own is invented. */
private const val NO_TITLE = ""

/**
 * The key the month field is drawn under in the one column: a saveable value naming its slot, so the composition with the typed
 * text is kept when the items under it change (R3-001). A number, because a key is never drawn and this file types no words. The
 * text is still only the field's own `remember(month)`.
 */
private const val MONTH_FIELD_KEY = 1
