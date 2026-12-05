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
 * layer, and they map to the app's own colours ([toneColour], [MessagePanel]): no colour, type step, gap or radius is invented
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
 * finanzas refused (a `400`, which the model turns into [com.kenai.android.core.FinanzasReadResult.ParameterRefused], not into
 * [com.kenai.android.core.FinanzasReadResult.BadMonth] — that one is the model's own answer to a month the app could not validate) or a read on its way must
 * never take away the way to choose another month. What is typed goes to [onChooseMonth] as it is — the model validates it, and
 * the page says so in its own sentence (S7) — and the month the page is about is still on the page twice over: in the view's own
 * title and in the field's value.
 *
 * **One column, and the field is one keyed item of it** (R3-001, the native review's advisory). Every kind of view is drawn
 * into ONE [LazyColumn] — the heading, then the field under [MONTH_FIELD_KEY] when this page chooses a month, then the page's
 * own items, emitted by [rowsOf] or [messageOf]. The field's text is a plain `remember(month)`, deliberately NOT saved, so its
 * composition is the whole of its memory: a column per kind of view re-made it on every Rows→Message switch (a mistyped month
 * answers a message; every read passes through one) and re-seeded the text from a month that had not changed.
 */
@Composable
fun FinanzasListScreen(view: FinanzasPageView, month: FinanzasMonth?, onChooseMonth: ((String) -> Unit)?, onBack: () -> Unit) {
    val title = when (view) {
        is FinanzasPageView.Rows -> view.title
        is FinanzasPageView.Message -> NO_TITLE
    }
    // ONE column for every kind of view, the field ONE item of it under ONE key: the composition holding what the owner typed
    // is the same one when a Rows view becomes a Message view, so its remember(month) is never re-made (R3-001).
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(title, onBack) }
        if (onChooseMonth != null) item(key = MONTH_FIELD_KEY) { FinanzasMonthField(month, onChooseMonth) }
        when (view) {
            is FinanzasPageView.Rows -> rowsOf(view)
            is FinanzasPageView.Message -> messageOf(view)
        }
    }
}

/**
 * The rows page's own items, emitted into that one column: the column names once, one panel per row, and the page's one note.
 * The rows keep the order the answer carried them in (the newest movement first, the months as `/meses` listed them).
 */
private fun LazyListScope.rowsOf(view: FinanzasPageView.Rows) {
    if (view.header.isNotEmpty()) item { ColumnNames(view.header) }
    items(view.rows) { row -> RowPanel(row) }
    view.note?.let { note -> item { NoteSentence(note) } }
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
 * The message page's own item, emitted into that same column: the one sentence the view carries, with the back button the
 * shell draws above it ([FinanzasPageView.Message] holds no title, and none is invented here). A page that chooses its month
 * still draws the field above this sentence, which is exactly what a `BadMonth` needs.
 */
private fun LazyListScope.messageOf(message: FinanzasPageView.Message) {
    item { MessagePanel(message) }
}

/**
 * A page with no rows to draw: one sentence and the severity's own colour. [FinanzasSeverity.PROGRESS] is a read on its way —
 * the app's ordinary text tone with the faint dot the connect page draws when it has nothing to report, because nothing went
 * wrong — and [FinanzasSeverity.WARNING] is every other sentence a page has to say (a missing key, a bad month, an answer that
 * does not add up, a failed read): the palette's busy amber and the app's danger colour, as the connect page writes a failed
 * outcome.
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

/**
 * The key the month field is drawn under in the one column: a saveable value naming its slot, so the composition with the typed
 * text is kept when the items under it change (R3-001). A number, because a key is never drawn and this file types no words;
 * one constant, so the two kinds of view cannot drift into two slots. The text is still only the field's `remember(month)`.
 */
private const val MONTH_FIELD_KEY = 1
