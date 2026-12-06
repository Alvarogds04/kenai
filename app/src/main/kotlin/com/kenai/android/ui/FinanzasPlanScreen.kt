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
import com.kenai.android.core.FinanzasPageLine
import com.kenai.android.core.FinanzasPageRow
import com.kenai.android.core.FinanzasPageView
import com.kenai.android.core.FinanzasSeverity
import com.kenai.android.core.FinanzasTone
import com.kenai.android.core.Spacing
import com.kenai.android.core.StatusPalette
import com.kenai.android.core.TypeScale

/**
 * KN-38 T5, C4a (S1, S2, S4, S5, S9, S11, L5, L6): the PLAN page DRAWN, and nothing else. The page is handed the
 * [FinanzasPageView] that [com.kenai.android.core.FinanzasPlanRows] has already decided — through
 * [com.kenai.android.core.FinanzasPageRows], which owns the states and their sentences — and draws every part of it: the title
 * (which carries the month finanzas ANSWERED, in the owner's language, S11/L5), the two column names once, one panel per
 * figure with its app label and its value, and the one note the page has: the app's own sentence when the answer carried
 * finanzas' prose, which is never drawn (L6). A [FinanzasPageView.Message] — a read on its way, a missing key, a refusal, a
 * failure — is drawn as its one sentence, in the severity's own colour.
 *
 * **Nothing is decided, computed or formatted here.** Every word arrives in the view; a figure arrives already written by
 * [com.kenai.android.core.FinanzasFormat] through the presenter, so the drawing cannot show a number the pure layer's tests
 * never saw (S4). No figure of the plan is recomputed, no value is defaulted and no `null` becomes a `0` (S2): the unknown word
 * is the formatter's, and it arrives as a value like any other. [FinanzasTone] and [FinanzasSeverity] are the only two hints the
 * view gives this layer, and they map to the app's own colours: no colour, type step, gap or radius is invented here — every one
 * comes from [tokens], [TypeScale] and [Spacing], exactly as the three list pages draw theirs.
 *
 * **This page has no month of its own** (L5, Q11 RESUELTA): `/plan` is asked WITHOUT `mes`, so there is nothing to choose, no
 * field to type in and no month to report up — the page shows the month finanzas answered, and only inside the title the
 * presenter wrote. That is why this screen takes no month and no callback, and why it remembers nothing: no state, no saved
 * state, no cache, no log, so a rotation keeps nothing and no figure survives the page (S8, Q8).
 *
 * A value is drawn whole and never cut with an ellipsis (S4), a plan of many rows is a list that scrolls ([LazyColumn], one
 * item per row) rather than a table squeezed to fit, and TalkBack reads ONE line as its label and then its value. The drawing is
 * deliberately its own file rather than a call into [FinanzasListScreen]: the two pages are two pages, and the list screen also
 * carries the month field this one may not have.
 */
@Composable
fun FinanzasPlanScreen(view: FinanzasPageView, onBack: () -> Unit) {
    val title = when (view) {
        is FinanzasPageView.Rows -> view.title
        is FinanzasPageView.Message -> NO_TITLE
    }
    // ONE column for every kind of view: the presenter's rows and the presenter's one sentence are emitted into it.
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(title, onBack) }
        when (view) {
            is FinanzasPageView.Rows -> planOf(view)
            is FinanzasPageView.Message -> sentenceOf(view)
        }
    }
}

/**
 * The plan's own items, emitted into that one column: the two column names once, one panel per figure, and the page's one note.
 * The rows keep the order the presenter decided them in, which is the order of the answer's own blocks.
 */
private fun LazyListScope.planOf(view: FinanzasPageView.Rows) {
    if (view.header.isNotEmpty()) item { ColumnNames(view.header) }
    items(view.rows) { row -> FigurePanel(row) }
    view.note?.let { note -> item { NoteSentence(note) } }
}

/** The column names the plan's lines use, in the page's own order, in the faint tone: the view's words, joined by a mark. */
@Composable
private fun ColumnNames(header: List<String>) {
    Text(
        header.joinToString(COLUMN_MARK), Modifier.padding(horizontal = Spacing.SCALE[0].dp),
        style = TypeScale.LABEL.style(tokens().textFaint.c()),
    )
}

/** One figure of the plan: a panel whose lines are that figure's, in the order the columns above name them. */
@Composable
private fun FigurePanel(row: FinanzasPageRow) {
    Panel {
        Column(Modifier.padding(Spacing.INSIDE.dp), verticalArrangement = Arrangement.spacedBy(Spacing.SCALE[0].dp)) {
            for (line in row.lines) FigureLine(line)
        }
    }
}

/**
 * One line of a figure: its label, then its value, merged for the screen reader so TalkBack says «Meta, 1.200,00 €» as ONE
 * thing instead of two unrelated fragments. The label keeps the app's dim secondary step, and the value is drawn whole in the
 * body step, so nothing of what the answer said is hidden behind an ellipsis.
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

/**
 * The one sentence a plan adds under its figures: the view's own words — the app's notice about the prose it does not draw
 * (L6) — in the dim secondary step. It is the whole note slot the view has, and the page adds nothing to it and nothing after it.
 */
@Composable
private fun NoteSentence(note: String) {
    Text(note, Modifier.padding(horizontal = Spacing.SCALE[0].dp), style = TypeScale.SECONDARY.style(tokens().textDim.c()))
}

/**
 * The message page's own item, emitted into that same column: the one sentence the view carries, with the back button the shell
 * draws above it. [FinanzasPageView.Message] holds no title, and none is invented here.
 */
private fun LazyListScope.sentenceOf(message: FinanzasPageView.Message) {
    item { MessagePanel(message) }
}

/**
 * A plan with no figures to draw: one sentence and the severity's own colour. [FinanzasSeverity.PROGRESS] is a read on its way —
 * the app's ordinary text tone with the faint dot the connect page draws when it has nothing to report, because nothing went
 * wrong — and [FinanzasSeverity.WARNING] is every other sentence the page has to say (a missing key, a refusal, a failed read):
 * the palette's busy amber and the app's danger colour, as the connect page writes a failed outcome.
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
 * The colour a figure is written in, from the ONE hint the view gives: the app's ordinary text tone for a plain value, its
 * danger colour for money that went out and its online colour for money that came in. The sign itself is never carried by this
 * colour — the plan says it with the figure's own minus, or by not having one — and this only hints a direction.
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
