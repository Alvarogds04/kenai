package com.kenai.android.ui

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.CompositionLocalProvider
import com.kenai.android.core.IconKind
import com.kenai.android.core.MotionSpec
import com.kenai.android.core.IslandSurface
import com.kenai.android.core.Tokens
import com.kenai.android.core.TypeScale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.kenai.android.R
import com.kenai.android.core.CirclePlan
import com.kenai.android.core.PendingPlan
import com.kenai.android.link.ApprovalRequest
import com.kenai.android.link.QuestionRequest
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kenai.android.character.KodaRole
import com.kenai.android.core.OverlayPolicy
import com.kenai.android.core.Spacing
import com.kenai.android.character.BotState
import com.kenai.android.character.CharacterEngine
import com.kenai.android.character.CharacterView

/**
 * Koda's circle (KN-28): ONE round bubble at the edge of the screen carrying the whole total of pendings on its amber badge
 * —never a stack of one bubble per request—, a single list with every pending when the bubble is tapped, and one card per
 * pending. A permission card says what it wants — in the app's own safe words, never the raw command — with ✕ and ✓: ✕ denies
 * through the app's existing path ([onDeny]); ✓ only opens the app, where that card carries the exact command. A question
 * card shows the whole statement and its options; tapping one opens that question in the app ([onAnswer]). «Ver en Kenai» opens
 * the app. Nothing is decided here (KN-04 S10): the app decides Allow and answers with the phone unlocked and nothing else
 * (KN-45 S3).
 *
 * Defaults the human chose: the list follows the order the requests arrive, and the bubble is draggable but never remembers
 * where it was left: it comes back to its place while nothing waits. Same window plumbing and rules as any overlay here: it
 * needs the "display over other apps" permission and draws nothing at all without it, early taps are ignored, and nothing
 * that goes wrong with the window reaches the caller.
 */
class CircleOverlay(
    private val context: Context,
    private val clock: () -> Double,
    private val onDeny: (fingerprint: String) -> Unit,
    private val onAllow: (fingerprint: String) -> Unit,
    private val onAnswer: (pillId: String) -> Unit,
    private val onOpen: () -> Unit,
) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private var view: ComposeView? = null
    private var owner: LifecycleHolder? = null
    private var params: WindowManager.LayoutParams? = null
    private var shownAt = 0.0

    private var items by mutableStateOf<List<PendingPlan.Item>>(emptyList())
    private var approvals by mutableStateOf<List<ApprovalRequest>>(emptyList())
    private var questions by mutableStateOf<List<QuestionRequest>>(emptyList())
    /** The bubble opened its single list. */
    private var listOpen by mutableStateOf(false)
    /** The fingerprint of the card on screen; null: the list, or the bubble while the list is closed. */
    private var openCard by mutableStateOf<String?>(null)
    private var reduced by mutableStateOf(false)

    /**
     * Every change of what waits comes here. Nothing pending, or no permission to draw over other apps, takes the bubble
     * away completely: the pendings keep arriving as their normal notifications (S6).
     */
    fun setPending(
        items: List<PendingPlan.Item>, approvals: List<ApprovalRequest>, questions: List<QuestionRequest>,
    ) = safely {
        val rows = CirclePlan.list(items)
        if (rows.isEmpty() || !permitted()) { hide(); return@safely }
        reduced = MotionSpec.isReduced(Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))
        this.items = items
        this.approvals = approvals
        this.questions = questions
        // A card whose pending is gone (denied, answered, expired) falls back to the single list.
        if (openCard != null && rows.none { it.fingerprint == openCard }) openCard = null
        if (view == null) { if (!add()) return@safely; shownAt = clock() }
    }

    /** The system permission "display over other apps": without it the bubble cannot exist. */
    fun permitted(): Boolean = Settings.canDrawOverlays(context)

    fun hide() = safely { removeView() }

    private inline fun safely(block: () -> Unit) {
        try { block() } catch (e: Exception) {
            Log.w(TAG, "the bubble failed: ${e.javaClass.simpleName}")
            runCatching { removeView() }
        }
    }

    private fun removeView() {
        view?.let { runCatching { wm.removeView(it) } }
        view = null
        params = null
        owner?.destroy()
        owner = null
        listOpen = false
        openCard = null
        items = emptyList()
        approvals = emptyList()
        questions = emptyList()
    }

    private fun add(): Boolean {
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = (EDGE_DP * context.resources.displayMetrics.density).toInt()
            y = 0
        }
        val holder = LifecycleHolder()
        val v = ComposeView(context).apply {
            setViewTreeLifecycleOwner(holder)
            setViewTreeSavedStateRegistryOwner(holder)
            setViewTreeViewModelStoreOwner(holder)
            setContent { Circle() }
        }
        return try {
            wm.addView(v, p)
            owner = holder
            view = v
            params = p
            true
        } catch (e: Exception) {
            Log.w(TAG, "cannot add the window: ${e.javaClass.simpleName}")
            holder.destroy()
            false
        }
    }

    private fun tap(what: String, action: () -> Unit) {
        if (!OverlayPolicy.tapAccepted(shownAt, clock())) { Log.d(TAG, "ignored an early tap on $what"); return }
        action()
    }

    /** The bubble follows the finger; the list always opens back in its place (KN-28: the drag is never remembered). */
    private fun dragBy(dx: Float, dy: Float) {
        val p = params ?: return
        val v = view ?: return
        val density = context.resources.displayMetrics.density
        val bounds = wm.currentWindowMetrics.bounds
        val bubble = (BUBBLE_DP * density).toInt()
        // gravity END: x counts leftwards from the right edge, so dragging right subtracts.
        p.x = (p.x - dx.toInt()).coerceIn(0, (bounds.width() - bubble).coerceAtLeast(0))
        p.y = (p.y + dy.toInt()).coerceIn(-bounds.height() / 2, bounds.height() / 2)
        runCatching { wm.updateViewLayout(v, p) }
    }

    /** Back to the edge, centred: the list and the cards open where the bubble stands today. */
    private fun resetPlace() {
        val p = params ?: return
        val v = view ?: return
        p.x = (EDGE_DP * context.resources.displayMetrics.density).toInt()
        p.y = 0
        runCatching { wm.updateViewLayout(v, p) }
    }

    /** Opens the card of the pending at [index] of the single list (the arrows use it to move between cards). */
    private fun openAt(index: Int) {
        CirclePlan.list(items).getOrNull(index)?.let { openCard = it.fingerprint }
        resetPlace()
    }

    /** Allow, an answer and «Ver en Kenai» all leave the overlay: they open Kenai and its own lock. */
    private fun handoff(h: CirclePlan.Handoff) {
        hide()
        when (h) {
            is CirclePlan.Handoff.Allow -> onAllow(h.fingerprint)
            is CirclePlan.Handoff.Question -> onAnswer(h.pillId)
            CirclePlan.Handoff.App -> onOpen()
        }
    }

    private val ink = Color(IslandSurface.BLACK)
    private val dim = Color(IslandSurface.TEXT_DIM)
    /** Koda's own waiting colour: the badge and the permission chip, never a state grey. */
    private val amber = Color(KodaRole.SUN)
    private val onAmber = Color(KodaRole.ON_ROLE)
    private val blue = Color(KodaRole.LIVE)

    @Composable
    private fun Circle() {
        val rows = CirclePlan.list(items)
        val index = openCard?.let { fp -> rows.indexOfFirst { it.fingerprint == fp } }?.takeIf { it >= 0 }
        val card = index?.let { CirclePlan.card(items, approvals, questions, it) }
        CompositionLocalProvider(LocalTokens provides Tokens.DARK) {
            when {
                card is CirclePlan.Card.Approval -> Panel { ApprovalCard(card) }
                card is CirclePlan.Card.Question -> Panel { QuestionCard(card) }
                listOpen -> Panel { PendingList(rows) }
                else -> Bubble()
            }
        }
    }

    /** The list and every card share one size, so the window does not jump when a card opens. */
    @Composable
    private fun Panel(content: @Composable () -> Unit) {
        Column(Modifier.width(PANEL_WIDTH_DP.dp).clip(RoundedCornerShape(20.dp)).background(ink).padding(12.dp)) { content() }
    }

    @Composable
    private fun Bubble() {
        val plan = CirclePlan.bubble(items, reduced)
        var scale by remember { mutableStateOf(1f) }
        // The pulse frame loop runs only while there is something to pulse: nothing pending or reduced motion means no frames.
        LaunchedEffect(plan.pulses) {
            if (!plan.pulses) { scale = 1f; return@LaunchedEffect }
            val start = clock()
            while (true) {
                androidx.compose.runtime.withFrameNanos { scale = CirclePlan.pulseScale((clock() - start).toLong()).toFloat() }
            }
        }
        val cd = stringResource(R.string.circle_cd, plan.count)
        Box(
            Modifier.size(BUBBLE_DP.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                .semantics { contentDescription = cd }
                .pointerInput(Unit) { detectDragGestures { _, drag -> dragBy(drag.x, drag.y) } }
                .clip(CircleShape).background(ink)
                .clickable { tap("the bubble") { listOpen = true; resetPlace() } },
            contentAlignment = Alignment.Center,
        ) {
            val engine = remember { CharacterEngine(clock).apply { setState(BotState.APPROVAL, force = true) } }
            CharacterView(engine, Modifier.size(40.dp))
            // One badge with the whole total, in amber: Koda's waiting colour, and the ink reads on it.
            Text(
                plan.badge, color = onAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).clip(CircleShape).background(amber).padding(horizontal = 5.dp),
            )
        }
    }

    @Composable
    private fun PendingList(rows: List<CirclePlan.Row>) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    CirclePlan.badge(rows.size), color = onAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).background(amber).padding(horizontal = 7.dp, vertical = 2.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.circle_pending), color = Color(IslandSurface.TEXT),
                    style = TypeScale.HEADLINE.style(Color(IslandSurface.TEXT)), modifier = Modifier.weight(1f),
                )
                IconTap(R.string.circle_view, IconKind.CHAT, blue) { tap("open the app") { handoff(CirclePlan.Handoff.App) } }
                IconTap(R.string.circle_close, IconKind.CLOSE, dim) { tap("close") { listOpen = false } }
            }
            // Every pending, with no cap: a long list scrolls instead of hiding one.
            Column(
                Modifier.fillMaxWidth().heightIn(max = LIST_MAX_DP.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                rows.forEach { row -> PendingRow(row) }
            }
            Text(stringResource(R.string.circle_foot), style = TypeScale.LABEL.style(dim), maxLines = 2)
        }
    }

    @Composable
    private fun PendingRow(row: CirclePlan.Row) {
        val question = row.kind == PendingPlan.Kind.QUESTION
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .clickable { tap("a pending") { openCard = row.fingerprint; resetPlace() } }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    row.agent, color = Color(IslandSurface.TEXT), style = TypeScale.BODY.style(Color(IslandSurface.TEXT)),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (question) R.string.pending_question else R.string.pending_approval),
                        color = if (question) blue else amber, style = TypeScale.LABEL.style(if (question) blue else amber), maxLines = 1,
                        modifier = Modifier.clip(CircleShape).background((if (question) blue else amber).copy(alpha = 0.16f)).padding(horizontal = 8.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.pending_left, (row.leftMs / 1000).coerceAtLeast(0)), style = TypeScale.LABEL.style(dim), maxLines = 1)
                }
            }
            KenaiIcon(IconKind.CHEVRON, tint = dim, size = 16.dp)
        }
    }

    @Composable
    private fun ApprovalCard(card: CirclePlan.Card.Approval) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Header(card)
            val label = card.label
            if (label != null) {
                // What it wants, in the app's own safe words: the exact command stays behind Kenai's «Show exact command» tap.
                Text(label, color = Color(IslandSurface.TEXT), style = TypeScale.BODY.style(Color(IslandSurface.TEXT)))
            } else {
                Text(stringResource(R.string.approval_on_computer), style = TypeScale.SECONDARY.style(dim))
            }
            val deny = card.deny
            val allow = card.allow as? CirclePlan.Handoff.Allow
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (deny != null) {
                    PillButton(
                        stringResource(R.string.action_deny), { tap("Deny") { openCard = null; onDeny(deny) } },
                        Modifier.weight(1f), PillKind.DANGER, onDark = true,
                    )
                }
                if (allow != null) {
                    PillButton(
                        stringResource(R.string.action_allow), { tap("Allow") { handoff(allow) } }, Modifier.weight(1f), PillKind.PRIMARY, onDark = true,
                        icon = { KenaiIcon(IconKind.LOCK, tint = Color(IslandSurface.ON_PRIMARY), size = 18.dp) },
                    )
                }
            }
            Text(
                stringResource(if (allow != null) R.string.approval_hint else R.string.approval_on_computer),
                style = TypeScale.LABEL.style(dim), maxLines = 2,
            )
        }
    }

    @Composable
    private fun QuestionCard(card: CirclePlan.Card.Question) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Header(card)
            if (card.asked.isEmpty()) Text(stringResource(R.string.island_answer_on_pc), style = TypeScale.SECONDARY.style(dim))
            card.asked.forEach { asked ->
                // The statement is never cut: the card grows with it. Only the options are what scrolls (S4).
                Text(asked.statement, color = Color(IslandSurface.TEXT), style = TypeScale.BODY.style(Color(IslandSurface.TEXT)))
                Column(
                    Modifier.fillMaxWidth().heightIn(max = OPTIONS_MAX_DP.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    asked.options.forEach { option ->
                        // Choosing is not done here: a tap opens that question in Kenai (S3, KN-04 S10).
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { tap("an option") { handoff(card.view) } }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(blue.copy(alpha = 0.3f)))
                            Spacer(Modifier.width(8.dp))
                            Text(option, color = Color(IslandSurface.TEXT), style = TypeScale.SECONDARY.style(Color(IslandSurface.TEXT)), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Text(stringResource(R.string.circle_answer), style = TypeScale.LABEL.style(dim), maxLines = 2)
        }
    }

    /** The card's header: back to the list, who asks and what it is, «1 de 3», the two steps and «Ver en Kenai». */
    @Composable
    private fun Header(card: CirclePlan.Card) {
        val position = CirclePlan.position(card.index, card.total)
        val previous = CirclePlan.previous(card.index, card.total)
        val next = CirclePlan.next(card.index, card.total)
        val question = card.kind == PendingPlan.Kind.QUESTION
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTap(R.string.circle_back, IconKind.BACK, dim) { tap("back") { openCard = null } }
                Text(
                    card.agent, color = Color(IslandSurface.TEXT), style = TypeScale.HEADLINE.style(Color(IslandSurface.TEXT)),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(if (question) R.string.pending_question else R.string.pending_approval),
                    color = if (question) blue else amber, style = TypeScale.LABEL.style(if (question) blue else amber), maxLines = 1,
                    modifier = Modifier.clip(CircleShape).background((if (question) blue else amber).copy(alpha = 0.16f)).padding(horizontal = 8.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.circle_position, position.shown, position.total), style = TypeScale.LABEL.style(dim), maxLines = 1)
                Spacer(Modifier.weight(1f))
                IconTap(R.string.circle_previous, IconKind.CHEVRON, dim, rotation = -90f) { tap("previous") { openAt(previous) } }
                IconTap(R.string.circle_next, IconKind.CHEVRON, dim, rotation = 90f) { tap("next") { openAt(next) } }
                IconTap(R.string.circle_view, IconKind.CHAT, blue) { tap("view in Kenai") { handoff(card.view) } }
            }
        }
    }

    /** A square tap target with a drawn icon and a spoken label. */
    @Composable
    private fun IconTap(label: Int, kind: IconKind, tint: Color, rotation: Float = 0f, onClick: () -> Unit) {
        val cd = stringResource(label)
        Box(
            Modifier.size(Spacing.MIN_TOUCH.dp).semantics { contentDescription = cd }.clip(CircleShape).clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            KenaiIcon(kind, tint = tint, size = 18.dp, modifier = Modifier.rotate(rotation))
        }
    }

    private class LifecycleHolder : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry
        init { controller.performAttach(); controller.performRestore(null); registry.currentState = Lifecycle.State.RESUMED }
        fun destroy() { registry.currentState = Lifecycle.State.DESTROYED; viewModelStore.clear() }
    }

    private companion object {
        const val TAG = "KenaiBubble"
        /** The bubble's side and the margin it keeps from the edge, as it is today. */
        const val BUBBLE_DP = 52
        const val EDGE_DP = 8
        /** The list and the cards, the same width the panel had. */
        const val PANEL_WIDTH_DP = 300
        /** A pending's list scrolls past this; the statement never does, because the card grows with it. */
        const val LIST_MAX_DP = 360
        const val OPTIONS_MAX_DP = 190
    }
}
