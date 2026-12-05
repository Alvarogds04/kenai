package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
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
 * KN-38 T5, C3b1 (S1, S2, S3, S9, S11): the three LIST pages of finanzas — movimientos, meses and categorías — DRAWN, and
 * nothing else. The page is handed a [FinanzasPageView] that [com.kenai.android.core.FinanzasPageRows] has already decided, and
 * draws every part of it: the title (which carries the month in the owner's language, S11), the column names once, one panel per
 * row with one line per column, and the one note the page has — «hay más» (S3), the page's empty sentence (S2), or the sentence
 * explaining what `/meses`'s count counts (S9). A [FinanzasPageView.Message] — a read on its way, a missing key, a failure —
 * is drawn as its one sentence, in the severity's own colour.
 *
 * **Nothing is decided, computed or formatted here.** Every word on the page comes from the view; a figure arrives already
 * written by [com.kenai.android.core.FinanzasFormat] and is drawn exactly as it arrived, so the drawing layer cannot show a
 * number the pure layer's tests never saw. [FinanzasTone] and [FinanzasSeverity] are the only two hints the view gives this
 * layer, and they map to the app's own colours ([toneColour], [MessagePage]): no colour, type step, gap or radius is invented
 * here — every one comes from [tokens], [TypeScale] and [Spacing], exactly as the connect page and the licences page draw theirs.
 *
 * **Nothing lives here between draws.** The page holds no state: no remembered value, no saved state, no cache, no log, so a
 * rotation keeps nothing and no figure survives the page (S8, Q8). The value of a line is never cut with an ellipsis and never
 * shortened: a figure is drawn whole or not at all (S3, S4). A month of many rows is a list that scrolls ([LazyColumn], one
 * item per row) rather than a table made to fit, and TalkBack reads ONE line as its label and then its value.
 *
 * **The month is chosen on the pages that ask for one, and only there** (S11, Q10). [onChooseMonth] is the whole switch: a
 * page that chooses its month — movimientos, and the dashboard when C4 draws it with this same [FinanzasMonthField] — is handed
 * the callback and draws the field above its rows; meses and categorias are handed `null` and draw no field at all, so no page
 * can pretend it asks finanzas about a month it never sends. The field is drawn on a [FinanzasPageView.Message] too: a month that
 * finanzas refused (a `400` the model turns into [com.kenai.android.core.FinanzasReadResult.BadMonth]) or a read on its way must
 * never take away the way to choose another month. What is typed goes to [onChooseMonth] as it is — the model validates it, and
 * the page says so in its own sentence (S7) — and the month the page is about is still on the page twice over: in the view's own
 * title and in the field's value.
 */
@Composable
fun FinanzasListScreen(view: FinanzasPageView, month: FinanzasMonth?, onChooseMonth: ((String) -> Unit)?, onBack: () -> Unit) {
    when (view) {
        is FinanzasPageView.Rows -> RowsPage(view, month, onChooseMonth, onBack)
        is FinanzasPageView.Message -> MessagePage(view, month, onChooseMonth, onBack)
    }
}

/**
 * The list a page shows: its title and the way back, the month field when this page chooses one, the column names once, one
 * panel per row, and the page's one note under the list when it has one. The rows are drawn in the order the answer carried them
 * (the newest movement first, the months as `/meses` listed them) and are never re-sorted, grouped or reconciled here.
 */
@Composable
private fun RowsPage(view: FinanzasPageView.Rows, month: FinanzasMonth?, onChooseMonth: ((String) -> Unit)?, onBack: () -> Unit) {
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(view.title, onBack) }
        onChooseMonth?.let { choose -> item { FinanzasMonthField(month, choose) } }
        if (view.header.isNotEmpty()) item { ColumnNames(view.header) }
        items(view.rows) { row -> RowPanel(row) }
        view.note?.let { note -> item { NoteSentence(note) } }
    }
}

/** The column names the page's lines use, in the page's own order, in the faint tone: the view's words, joined by a mark. */
@Composable
private fun ColumnNames(header: List<String>) {
    Text(
        header.joinToString(COLUMN_MARK), Modifier.padding(horizontal = Spacing.SCALE[0].dp),
        style = TypeScale.LABEL.style(tokens().textFaint.c()),
    )
}

/** One row of the list: a panel whose lines are that row's, in the order the columns above name them. */
@Composable
private fun RowPanel(row: FinanzasPageRow) {
    Panel {
        Column(Modifier.padding(Spacing.INSIDE.dp), verticalArrangement = Arrangement.spacedBy(Spacing.SCALE[0].dp)) {
            for (line in row.lines) LineRow(line)
        }
    }
}

/**
 * One line of a row: its label, then its value, merged for the screen reader so TalkBack says «Fecha, 2026-03-04» as ONE
 * thing instead of two unrelated fragments. The label keeps the app's dim secondary step, and the value is drawn whole in the
 * body step, so nothing of what the answer said is hidden behind an ellipsis.
 */
@Composable
private fun LineRow(line: FinanzasPageLine) {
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
 * The one sentence a page adds under its list: the view's own words, in the dim secondary step. It is the whole note slot the
 * view has — «hay más», the empty sentence, what the months' count counts — and the page adds nothing to it and nothing after it.
 */
@Composable
private fun NoteSentence(note: String) {
    Text(note, Modifier.padding(horizontal = Spacing.SCALE[0].dp), style = TypeScale.SECONDARY.style(tokens().textDim.c()))
}

/**
 * A page with no rows to draw: one sentence and the severity's own colour. [FinanzasSeverity.PROGRESS] is a read on its way —
 * the app's ordinary text tone with the faint dot the connect page draws when it has nothing to report, because nothing went
 * wrong — and [FinanzasSeverity.WARNING] is every other sentence a page has to say (a missing key, a bad month, an answer that
 * does not add up, a failed read): the palette's busy amber and the app's danger colour, as the connect page writes a failed
 * outcome.
 *
 * This kind of view carries no title ([FinanzasPageView.Message] holds the sentence and its severity and nothing else), so the
 * bar draws the app's own back button without a title rather than a title invented here: leaving a page that has nothing to
 * show is never something the owner has to guess at. The month field IS drawn above the sentence when this page chooses its
 * month: a `BadMonth` sentence is exactly the case where the way to type another month matters most.
 */
@Composable
private fun MessagePage(message: FinanzasPageView.Message, month: FinanzasMonth?, onChooseMonth: ((String) -> Unit)?, onBack: () -> Unit) {
    val t = tokens()
    val warning = message.severity == FinanzasSeverity.WARNING
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(NO_TITLE, onBack) }
        onChooseMonth?.let { choose -> item { FinanzasMonthField(month, choose) } }
        item {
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
    }
}

/**
 * The colour a line's value is written in, from the ONE hint the view gives: the app's ordinary text tone for a plain value,
 * its danger colour for money that went out and its online colour for money that came in. The sign itself is never carried by
 * this colour — the view says it with a word (S1), and this only hints the direction.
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

/** What separates two column names on the one line above a list: a mark, not a word of the page's own. */
private const val COLUMN_MARK = " · "

/** The label's share of a line and the value's: 2 of 5 and 3 of 5, so a value never wraps to a wall of one word per line. */
private const val LABEL_SHARE = 2f

private const val VALUE_SHARE = 3f

/** A page whose view carries no title draws the way back alone, in the app's bar: no title of this layer's own is invented. */
private const val NO_TITLE = ""
