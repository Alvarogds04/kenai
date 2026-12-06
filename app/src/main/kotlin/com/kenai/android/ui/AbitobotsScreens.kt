package com.kenai.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kenai.android.R
import com.kenai.android.core.AbitobotsCard
import com.kenai.android.core.AbitobotsPresenter
import com.kenai.android.core.ApprovalCard
import com.kenai.android.core.BotModelLine
import com.kenai.android.core.BotRow
import com.kenai.android.core.HoyGrant
import com.kenai.android.core.KnownRing
import com.kenai.android.core.RingMark
import com.kenai.android.core.ShelfState
import com.kenai.android.core.Spacing
import com.kenai.android.core.TypeScale
import com.kenai.android.link.HoyItem

/** The family's fixture pages a debuggable build's Gallery opens (S6); they are states of the Gallery, not new [Screen]s. */
enum class AbitobotsPage { LIST, HOY }

/**
 * KN-43 T4b (S1, S5, S6): the bot list from fixtures, in Kenai's own theme and tokens. A row is the whole of what layer 1 draws
 * of a bot — avatar, name, role, its ring, its model, its permissions and its skill count — and an open vocabulary value is
 * drawn as it arrived, never guessed (§2 rule 4). No URL, no image, no colour of the design's assumed palette: the ring's dot is a
 * status colour of this app's. A row the decoder dropped is not here at all, so the frame never closes over one (S1).
 */
@Composable
fun AbitobotsListScreen(bots: List<BotRow>, onBack: () -> Unit, onOpen: (BotRow) -> Unit, modifier: Modifier = Modifier) {
    val t = tokens()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(stringResource(R.string.abitobots_title), onBack) }
        if (bots.isEmpty()) {
            item { Text(stringResource(R.string.abitobots_list_empty), Modifier.padding(Spacing.INSIDE.dp), style = TypeScale.BODY.style(t.textDim.c())) }
        }
        items(bots, key = { it.id }) { bot -> Panel { BotRowCard(bot, onOpen = { onOpen(bot) }) } }
    }
}

/**
 * A bot's chat, layer 1: the HEADER only — avatar, name, ring and model, the same row the list draws. There is no message and no
 * input because the phone sends a bot nothing in this layer (S4): what a chat will say is KN-43's, with an engine behind it.
 */
@Composable
fun AbitobotsChatScreen(bot: BotRow, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = Gutter)) {
        ScreenTitle(stringResource(R.string.abitobots_title), onBack)
        Spacer(Modifier.height(Gap))
        Panel { BotHeader(bot) }
    }
}

/**
 * The «Hoy» shelf (L5): the frame's own rows as cards, and the two sentences of the two states that carry no row. The list is
 * drawn beside the note when a frame has both, because [ShelfState.HAS_UNDRAWABLE] means «something was hidden», never «nothing
 * pending». Tapping a card opens the decision sheet on that row; the shelf itself decides nothing.
 */
@Composable
fun AbitobotsHoyScreen(onRow: (HoyItem) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Gutter)) {
        ScreenTitle(stringResource(R.string.abitobots_hoy_title), onBack)
        Spacer(Modifier.height(Gap))
        AbitobotsHoyShelf(AbitobotsFixtures.shelf, onRow)
        Spacer(Modifier.height(24.dp))
        AbitobotsHoyShelf(AbitobotsFixtures.emptyShelf)
        Spacer(Modifier.height(24.dp))
        AbitobotsHoyShelf(AbitobotsFixtures.undrawableShelf)
        Spacer(Modifier.height(BarClearance))
    }
}

/** One shelf, in whatever state its frame left it: the rows, the note, or the note above the rows (L5). */
@Composable
fun AbitobotsHoyShelf(shelf: AbitobotsPresenter.Shelf, onRow: ((HoyItem) -> Unit)? = null, modifier: Modifier = Modifier) {
    val t = tokens()
    val state = AbitobotsCard.shelfState(shelf)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Gap)) {
        if (state != ShelfState.LIST) {
            Text(
                stringResource(if (state == ShelfState.EMPTY) R.string.abitobots_hoy_empty else R.string.abitobots_hoy_undrawable),
                style = TypeScale.BODY.style(t.textDim.c()),
            )
        }
        for (row in shelf.rows) Panel { ShelfRowCard(row, onRow?.let { open -> { open(row) } }) }
    }
}

/** A bot as the list draws it: one tappable card, 48 dp minimum, announced as a button. */
@OptIn(ExperimentalLayoutApi::class) // R3-002: FlowRow, the wrapping row the chips need (the opt-in is the library's own).
@Composable
private fun BotRowCard(bot: BotRow, onOpen: (() -> Unit)?) {
    val t = tokens()
    Row(
        Modifier.fillMaxWidth().heightIn(min = Spacing.MIN_TOUCH.dp)
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .padding(Spacing.INSIDE.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp),
    ) {
        BotAvatar(bot.avatar)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bot.name, style = TypeScale.HEADLINE.style(t.text.c()).copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            bot.role?.let { Text(it, style = TypeScale.SECONDARY.style(t.textDim.c()), maxLines = 2, overflow = TextOverflow.Ellipsis) }
            RingLine(bot.ring)
            bot.model?.let { Text(modelLine(it), style = TypeScale.LABEL.style(t.textDim.c()), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            // R3-002: a row that wraps, because one line of chips overflows on a narrow screen and with a long unknown
            // permission's own word (an open vocabulary value has no length this build may assume).
            if (bot.permissions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) { bot.permissions.forEach { Chip(permissionLabel(it)) } }
            }
            bot.skillsCount?.let { Text(stringResource(R.string.abitobots_skills, it), style = TypeScale.LABEL.style(t.textDim.c())) }
        }
    }
}

/** The chat's header: the same four values, larger, and nothing that could look like a message list or a composer. */
@Composable
private fun BotHeader(bot: BotRow) {
    val t = tokens()
    Row(Modifier.fillMaxWidth().padding(Spacing.INSIDE.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp), verticalAlignment = Alignment.CenterVertically) {
        BotAvatar(bot.avatar)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bot.name, style = TypeScale.TITLE.style(t.text.c()), maxLines = 1, overflow = TextOverflow.Ellipsis)
            RingLine(bot.ring)
            bot.model?.let { Text(modelLine(it), style = TypeScale.LABEL.style(t.textDim.c()), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** Initials or the one emoji the engine sent, inside a tokened circle: the row's name already says who it is, so it is hidden. */
@Composable
private fun BotAvatar(avatar: String) {
    val t = tokens()
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(t.panel2.c()).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (avatar.isNotEmpty()) Text(avatar, style = TypeScale.HEADLINE.style(t.text.c()), maxLines = 1)
    }
}

/** The ring of §3.1: a known ring in its app colour, an unknown word exactly as it arrived beside the catalogue's note. */
@Composable
private fun RingLine(ring: RingMark) {
    val t = tokens()
    val dot: Color
    val label: String
    when (ring) {
        is RingMark.Known -> {
            dot = ringColour(ring.ring)
            label = stringResource(ringLabelResource(ring.ring))
        }
        is RingMark.Unknown -> {
            dot = t.textFaint.c()
            label = ring.word + " · " + stringResource(R.string.abitobots_unknown_ring)
        }
        RingMark.None -> return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StateDot(dot)
        Text(label, style = TypeScale.LABEL.style(t.textDim.c()), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The five known rings in the colours this app already uses for state; nothing of the design's palette is invented here. */
@Composable
private fun ringColour(ring: KnownRing): Color {
    val t = tokens()
    return when (ring) {
        KnownRing.WORKING -> StatusColors.online
        KnownRing.WAITING -> StatusColors.busy
        KnownRing.DONE -> StatusColors.online
        KnownRing.IDLE -> t.textFaint.c()
        KnownRing.ERROR -> t.danger.c()
    }
}

/**
 * The resource a known ring's label is drawn from — the ONE place that turns a ring into an `R.string`. [KnownRing.key] names the
 * catalogue key and `i18n/` holds the words, so the `when` is a resolution and not a second vocabulary; AbitobotsScreensTest walks
 * every ring through this function and compares the resource's own generated name with its key, so a wrong mapping cannot render.
 * Pure and `internal` for exactly that test.
 */
internal fun ringLabelResource(ring: KnownRing): Int = when (ring) {
    KnownRing.WORKING -> R.string.abitobots_ring_working
    KnownRing.WAITING -> R.string.abitobots_ring_waiting
    KnownRing.DONE -> R.string.abitobots_ring_done
    KnownRing.IDLE -> R.string.abitobots_ring_idle
    KnownRing.ERROR -> R.string.abitobots_ring_error
}

/** A permission as ONE chip: its grant's word when this build knows it, the id as it arrived plus the note when it does not. */
@Composable
private fun permissionLabel(id: String): String = when (id) {
    "read" -> stringResource(R.string.abitobots_grant_read)
    "write" -> stringResource(R.string.abitobots_grant_write)
    "network" -> stringResource(R.string.abitobots_grant_network)
    "execute" -> stringResource(R.string.abitobots_permission_execute)
    else -> id + " · " + stringResource(R.string.abitobots_unknown_permission)
}

/** A card's grant as its catalogue word, or nothing when the card carries no grant of the phone's. */
@Composable
internal fun grantLabel(grant: HoyGrant?): String? = when (grant) {
    HoyGrant.READ -> stringResource(R.string.abitobots_grant_read)
    HoyGrant.WRITE -> stringResource(R.string.abitobots_grant_write)
    HoyGrant.NETWORK -> stringResource(R.string.abitobots_grant_network)
    null -> null
}

/** The model line as the row's own parts, never a sentence of Kotlin's: provider and id, whichever arrived. */
private fun modelLine(model: BotModelLine): String = listOf(model.provider, model.id).filter { it.isNotEmpty() }.joinToString(" · ")

/** One «Hoy» row as a card: its tool and its grant (or its text when it has neither), and the sheet on tap. */
@Composable
private fun ShelfRowCard(row: HoyItem, onClick: (() -> Unit)?) {
    val card: ApprovalCard? = AbitobotsCard.cardFor(row)
    ListRow(title = card?.tool ?: row.tool ?: row.kind, hint = card?.let { grantLabel(it.grant) } ?: row.text, onClick = onClick)
}
