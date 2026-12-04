package com.kenai.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kenai.android.R
import com.kenai.android.app.AppModel
import com.kenai.android.core.Decision
import com.kenai.android.core.DetailOutcome
import com.kenai.android.core.HistoryDays
import com.kenai.android.core.HistoryDetail
import com.kenai.android.core.HistoryPlace
import com.kenai.android.core.HomeText
import com.kenai.android.core.IconKind
import com.kenai.android.core.Spacing
import com.kenai.android.core.TypeScale
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * What you allowed or denied, in sentences (never the command or a path), grouped by day. Kept only on the
 * phone. The same list as Home's "Recent", in full; every row opens the detail of its decision (KN-24 S1).
 *
 * [state] is handed in, not remembered here (KN-24 S4): this screen leaves composition while the detail is on show, so a state it owned
 * would be thrown away and the list would come back at the top. MainActivity keeps it, and with it the row the user was reading.
 */
@Composable
fun HistoryScreen(model: AppModel, state: LazyListState, onBack: () -> Unit, onOpen: (Decision) -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val now = System.currentTimeMillis()
    val groups = HistoryDays.group(model.decisions, now, zone)
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val timeFormat = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val t = tokens()
    // The log may have changed while the detail was open (a decision made, or the history cleared): the place kept is clamped to the
    // rows that exist now, so the list never asks for a row that is gone and never goes back to the wrong one (S4).
    LaunchedEffect(state) {
        snapshotFlow { state.layoutInfo.totalItemsCount }.collect { rows ->
            // A list that has not measured itself yet counts no rows, and that is not «the first row»: it keeps the place it was
            // handed instead of scrolling to the top of a list that has nothing laid out yet (KN-36 S3).
            val place = HistoryPlace.of(state.firstVisibleItemIndex, rows) ?: return@collect
            if (place != state.firstVisibleItemIndex) state.scrollToItem(place)
        }
    }
    LazyColumn(state = state, modifier = Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(Gap)) {
        item { ScreenTitle(stringResource(R.string.history_title), onBack) }
        item { Text(stringResource(R.string.history_note), Modifier.padding(horizontal = 4.dp), style = TypeScale.SECONDARY.style(t.textDim.c())) }
        if (groups.isEmpty()) {
            item { Panel { Text(stringResource(R.string.history_empty), Modifier.padding(Gutter), style = TypeScale.BODY.style(t.textDim.c())) } }
        }
        for ((key, list) in groups) {
            val (day, date) = key
            item {
                SectionHeading(
                    when (day) {
                        HistoryDays.Day.TODAY -> stringResource(R.string.history_today)
                        HistoryDays.Day.YESTERDAY -> stringResource(R.string.history_yesterday)
                        HistoryDays.Day.OTHER -> dateFormat.format(date)
                    },
                )
            }
            item {
                Panel {
                    list.forEachIndexed { i, d ->
                        if (i > 0) RowDivider()
                        HistoryRow(d, timeFormat.format(java.time.Instant.ofEpochMilli(d.atMs).atZone(zone).toLocalTime()), onOpen)
                    }
                }
            }
        }
        if (groups.isNotEmpty()) {
            item { PillButton(stringResource(R.string.history_clear), { model.clearDecisions() }, Modifier.fillMaxWidth(), PillKind.DANGER) }
        }
        item { Spacer(Modifier.height(Gutter)) }
    }
}

/**
 * One decision of a day (artboard 27): the sentence, its hour, and the chevron that says the row opens. The whole row is the
 * target — its own height, which is over the app's [Spacing.MIN_TOUCH] — and not a few dp of it.
 */
@Composable
private fun HistoryRow(d: Decision, time: String, onOpen: (Decision) -> Unit) {
    val t = tokens()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { onOpen(d) }
            .padding(horizontal = Spacing.INSIDE.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        StateDot(if (d.allowed) StatusColors.online else t.danger.c())
        Text(HomeText.decision(d.allowed, d.agent, d.tool), Modifier.weight(1f), style = TypeScale.BODY.style(t.text.c()), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(time, style = TypeScale.SECONDARY.style(t.textDim.c()), maxLines = 1)
        KenaiIcon(IconKind.CHEVRON, tint = t.textFaint.c(), size = 18.dp)
    }
}

/**
 * The detail of one stored decision (KN-24 S1, S2, artboard 27b): who asked, at what time, what became of it and the request text
 * the phone kept. Everything is drawn from [HistoryDetail.of], and every field the phone no longer holds says «desconocido»: no
 * box is left empty and nothing is filled in with a guess (S3). It shows the request, so it hides from screenshots like the other
 * screens that do (core/SecureScreens.kt).
 */
@Composable
fun HistoryDetailScreen(d: Decision, onBack: () -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val plan = remember(d, zone) { HistoryDetail.of(d, zone) }
    val unknown = stringResource(R.string.history_unknown)
    val t = tokens()
    LazyColumn(Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance), verticalArrangement = Arrangement.spacedBy(Gap)) {
        item { ScreenTitle(stringResource(R.string.history_detail_title), onBack) }
        item {
            Panel {
                Row(Modifier.padding(Spacing.INSIDE.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            plan.agent ?: unknown, style = TypeScale.BODY.style(t.text.c()).copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(plan.hour ?: unknown, style = TypeScale.SECONDARY.style(t.textDim.c()), maxLines = 1)
                    }
                    Chip(stringResource(outcomeLabel(plan.outcome)), tint = outcomeTint(plan.outcome))
                }
            }
        }
        item { SectionHeading(stringResource(R.string.history_detail_request)) }
        item { Panel { Text(plan.request ?: unknown, Modifier.padding(Spacing.INSIDE.dp), style = TypeScale.BODY.style(t.text.c())) } }
        item { Spacer(Modifier.height(Gutter)) }
    }
}

/**
 * The colour of an outcome, from the tokens: the connected green when the request was allowed, red when it was denied, and the
 * dim ink for everything the phone cannot place — an expired request, a reserved word, or one it never stored, which is never
 * painted as a decision (S3).
 */
@Composable
private fun outcomeTint(outcome: DetailOutcome): Color = when (outcome) {
    DetailOutcome.ALLOWED -> StatusColors.online
    DetailOutcome.DENIED -> tokens().danger.c()
    DetailOutcome.CHOSEN, DetailOutcome.EXPIRED, DetailOutcome.UNKNOWN -> tokens().textDim.c()
}

/** The word of an outcome in the phone's language; [DetailOutcome.UNKNOWN] is the same «desconocido» a missing field says (S3). */
internal fun outcomeLabel(outcome: DetailOutcome): Int = when (outcome) {
    DetailOutcome.ALLOWED -> R.string.history_outcome_allowed
    DetailOutcome.DENIED -> R.string.history_outcome_denied
    DetailOutcome.CHOSEN -> R.string.history_outcome_chosen
    DetailOutcome.EXPIRED -> R.string.history_outcome_expired
    DetailOutcome.UNKNOWN -> R.string.history_unknown
}
