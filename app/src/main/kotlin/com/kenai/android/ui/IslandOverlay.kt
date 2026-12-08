package com.kenai.android.ui

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.kenai.android.core.IslandBox
import com.kenai.android.core.IslandGeometry
import com.kenai.android.core.IslandSpec
import com.kenai.android.core.IslandTimeline
import com.kenai.android.core.OverlayPolicy
import com.kenai.android.core.PxRect
import com.kenai.android.core.Spacing
import com.kenai.android.core.Tracked
import com.kenai.android.character.BotState
import com.kenai.android.character.CharacterEngine
import com.kenai.android.character.CharacterView

/**
 * The notch of the desktop, for the phone: a black island hanging from the top of the screen,
 * centred on the camera cut-out, over whatever app is open. It drops while an agent works, shows
 * how it ended for 10 s, then goes back up with the PC's motion (spring when it grows, a 340 ms
 * curve when it shrinks). A permission request or a question keeps it open.
 *
 * When it opens and closes is decided by [IslandTimeline] (pure, tested); this class only draws it
 * and keeps one timer, for the next deadline. Nothing exists while it is hidden: the window is added
 * when it opens and removed when it has gone up, so there is no timer and no frame loop.
 * Needs the user's one-time "display over other apps" permission.
 *
 * A question whose frame is on this phone ([IslandSpec.canAnswerHere]) opens THAT question on a tap; every other tap opens the app.
 * Nothing is answered or allowed here: the island's Allow opens the app's own card, and the app takes the decision only with the
 * phone unlocked (KN-04 S10, KN-45 S3).
 */
class IslandOverlay(
    private val context: Context,
    private val clock: () -> Double,
    private val onAllow: (fingerprint: String) -> Unit,
    private val onDeny: (fingerprint: String) -> Unit,
    private val onOpen: () -> Unit,
    private val onAnswer: (pillId: String) -> Unit,
) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val timeline = IslandTimeline(clock)

    private var view: ComposeView? = null
    private var owner: Owner? = null
    private var box: IslandBox? = null
    private var shownAt = 0.0

    private var spec by mutableStateOf<IslandSpec?>(null)
    private val width = Tracked(0.0)
    private val height = Tracked(0.0)
    private val radius = Tracked(0.0)
    /** Bumped whenever a new target is set, to (re)start the frame loop that only runs while moving. */
    private var motionKey by mutableIntStateOf(0)

    private val deadline = Runnable { safely { timeline.tick(); sync() } }

    fun permitted(): Boolean = Settings.canDrawOverlays(context)

    /** Something is going on right now: an agent works, a question waits, a request waits. Null: nothing. */
    fun setActive(next: IslandSpec?) = safely {
        timeline.setActive(next)
        sync()
    }

    /** An agent finished, failed or hit a limit: shown for 10 s, then the island goes up. */
    fun flash(next: IslandSpec) = safely {
        timeline.flash(next)
        sync()
    }

    /** Close at once, without animation (Kenai came to the front, the switch went off, the link dropped). */
    fun hide() = safely {
        timeline.dismiss()
        removeView()
    }

    /** True when the island is on screen showing a request: the notification can then stay quiet. */
    fun isShowingRequest(): Boolean =
        view != null && timeline.phase == IslandTimeline.Phase.OPEN && timeline.current?.kind == IslandSpec.Kind.APPROVAL &&
            seenByUser()

    /** The island is a window of its own: nobody sees it with the screen off, in a screen saver or behind the lock screen. */
    private fun seenByUser(): Boolean = runCatching {
        context.getSystemService(android.os.PowerManager::class.java).isInteractive &&
            !context.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked
    }.getOrDefault(false)

    /** The island is a nicety on top of the app: nothing that goes wrong with the window may reach the caller. */
    private inline fun safely(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.w(TAG, "island failed: ${e.javaClass.simpleName}")
            runCatching { timeline.dismiss(); removeView() }
        }
    }

    // ── From the timeline to the window ──────────────────────────────────────

    private fun sync() {
        main.removeCallbacks(deadline)
        val phase = timeline.phase
        val current = timeline.current
        Log.d(TAG, "phase=$phase content=${current?.kind}")
        if (phase == IslandTimeline.Phase.HIDDEN || current == null) {
            removeView()
            return
        }
        val opening = view == null
        if (!ensureView()) return
        val b = box ?: return
        if (spec?.kind != current.kind || spec?.fingerprint != current.fingerprint) shownAt = clock()
        spec = current
        val now = clock()
        if (opening) {
            width.jump(b.notchWidth.toDouble()); height.jump(0.0); radius.jump(b.cornerSmall.toDouble())
        }
        val reduced = MotionSpec.isReduced(Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))
        if (phase == IslandTimeline.Phase.OPEN) {
            val (w, h) = IslandGeometry.sizeFor(b, current.kind)
            val corner = (if (current.kind == IslandSpec.Kind.WORKING) b.cornerSmall else b.cornerLarge).toDouble()
            // "Remove animations": no spring, the island simply appears at its size.
            if (reduced) { width.jump(w.toDouble()); height.jump(h.toDouble()); radius.jump(corner) }
            else { width.goTo(w.toDouble(), now); height.goTo(h.toDouble(), now); radius.goTo(corner, now) }
        } else if (reduced) {
            width.jump(b.notchWidth.toDouble()); height.jump(0.0); radius.jump(b.cornerSmall.toDouble())
        } else {
            // Back up into the notch: same curve as the PC.
            width.curveTowards(b.notchWidth.toDouble(), now); height.curveTowards(0.0, now); radius.curveTowards(b.cornerSmall.toDouble(), now)
        }
        motionKey++
        timeline.nextDeadline()?.let { main.postDelayed(deadline, (it - clock()).toLong().coerceAtLeast(0)) }
    }

    private fun removeView() {
        main.removeCallbacks(deadline)
        view?.let { runCatching { wm.removeView(it) } }
        view = null
        owner?.destroy()
        owner = null
        spec = null
    }

    private fun measure(): IslandBox {
        val density = context.resources.displayMetrics.density
        val metrics = wm.currentWindowMetrics
        val insets = metrics.windowInsets
        val cutout = insets.displayCutout?.boundingRectTop?.let { PxRect(it.left, it.top, it.right, it.bottom) }
        val statusBar = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            .takeIf { it > 0 } ?: (24 * density).toInt()
        return IslandGeometry.place(metrics.bounds.width(), density, cutout, statusBar)
    }

    private fun ensureView(): Boolean {
        if (view != null) return true
        val b = measure()
        box = b
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Not focusable and not modal: touches outside the island go to the app underneath. It may
            // extend into the display cut-out so its black merges with the camera hole.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = b.centerOffsetX
            y = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        val lifecycleOwner = Owner()
        val v = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setContent { Island() }
        }
        return try {
            wm.addView(v, params)
            owner = lifecycleOwner
            view = v
            true
        } catch (e: Exception) {
            Log.w(TAG, "cannot add the window: ${e.javaClass.simpleName}") // permission taken away meanwhile
            lifecycleOwner.destroy()
            false
        }
    }

    /** Every tap goes through here: one made in the first moments is ignored (see OverlayPolicy). */
    private fun tap(what: String, action: () -> Unit) {
        if (!OverlayPolicy.tapAccepted(shownAt, clock())) {
            Log.d(TAG, "ignored an early tap on $what")
            return
        }
        action()
    }

    // ── What is drawn ────────────────────────────────────────────────────────

    // The island is black: it is the camera hole grown. Colours are the shared always-dark ones.
    private val ink = Color(IslandSurface.BLACK)
    private val dim = Color(IslandSurface.TEXT_DIM)

    @Composable
    private fun Island() {
        var frame by remember { mutableLongStateOf(0L) }
        // Runs only while something is moving; when it stops, nothing redraws and nothing is scheduled.
        LaunchedEffect(motionKey) {
            var last = 0L
            while (width.animating || height.animating || radius.animating) {
                androidx.compose.runtime.withFrameNanos { ns ->
                    val dt = if (last == 0L) 1.0 / 60 else ((ns - last) / 1e9).coerceIn(0.0, 0.1)
                    last = ns
                    val now = clock()
                    width.step(dt, now); height.step(dt, now); radius.step(dt, now)
                    frame = ns
                }
            }
            if (timeline.phase == IslandTimeline.Phase.RETRACTING) {
                timeline.retractFinished()
                removeView()
            }
        }
        frame // read, so the island redraws as it moves
        val b = box ?: return
        val s = spec ?: return
        val density = LocalDensity.current
        fun px(v: Double): Dp = with(density) { v.toFloat().toDp() }
        val topInset = px(b.topInset.toDouble())
        val (targetW, targetH) = IslandGeometry.sizeFor(b, s.kind)
        // The content fades in as the island opens and out as it goes up.
        val open = ((height.value / targetH.toDouble()) - 0.35) / 0.55
        val corner = px(radius.value)
        val ear = IslandGeometry.EAR_DP.dp
        CompositionLocalProvider(LocalTokens provides Tokens.DARK) {
            // The island plus a concave flare on each side: its top is flush with the screen's edge and
            // merges with the camera hole, instead of hanging as a bar below it.
            Box(Modifier.width(px(width.value) + ear * 2).height(px(height.value))) {
                Canvas(Modifier.matchParentSize()) { drawFlares(ear.toPx().coerceAtMost(size.height), ink) }
                Box(
                    Modifier.align(Alignment.TopCenter).width(px(width.value)).fillMaxHeight()
                        .clip(RoundedCornerShape(bottomStart = corner, bottomEnd = corner)).background(ink),
                ) {
                    Box(
                        Modifier.fillMaxWidth().padding(top = topInset).alpha(open.coerceIn(0.0, 1.0).toFloat()),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(Modifier.requiredWidth(px(targetW.toDouble())).wrapContentHeight(Alignment.Top, unbounded = true)) {
                            when (s.kind) {
                                IslandSpec.Kind.WORKING -> WorkingStrip(s)
                                IslandSpec.Kind.APPROVAL -> RequestCard(s)
                                else -> ResultCard(s)
                            }
                        }
                    }
                }
            }
        }
    }

    /** The two flares: each is the square beside the island minus a quarter circle, so the black curves out to the screen's top edge. */
    private fun DrawScope.drawFlares(e: Float, color: Color) {
        if (e <= 0f) return
        val w = size.width
        val left = Path().apply {
            moveTo(0f, 0f); lineTo(e, 0f); lineTo(e, e)
            arcTo(Rect(Offset(0f, e), e), 0f, -90f, false)
            close()
        }
        val right = Path().apply {
            moveTo(w, 0f); lineTo(w - e, 0f); lineTo(w - e, e)
            arcTo(Rect(Offset(w, e), e), 180f, 90f, false)
            close()
        }
        drawPath(left, color)
        drawPath(right, color)
    }

    @Composable
    private fun WorkingStrip(s: IslandSpec) {
        val engine = remember(s.state) { CharacterEngine(clock).apply { setState(s.state, force = true) } }
        Row(
            Modifier.fillMaxWidth().clickable { tap("the working strip") { onOpen() } }.padding(horizontal = 18.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CharacterView(engine, Modifier.size(34.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.agent, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (s.text.isNotBlank()) Text(s.text, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    @Composable
    private fun ResultCard(s: IslandSpec) {
        val engine = remember(s.state) { CharacterEngine(clock).apply { setState(s.state, force = true) } }
        val label = when (s.kind) {
            IslandSpec.Kind.ERROR -> R.string.notif_error
            IslandSpec.Kind.RATELIMIT -> R.string.notif_ratelimit
            IslandSpec.Kind.QUESTION -> R.string.notif_question
            else -> R.string.notif_finished
        }
        // A question this phone holds opens on itself; anything else opens the app, exactly as before.
        val tapped = {
            if (s.kind == IslandSpec.Kind.QUESTION && s.canAnswerHere) tap("the question card") { onAnswer(s.pillId) }
            else tap("the result card") { onOpen() }
        }
        Row(
            Modifier.fillMaxWidth().clickable { tapped() }.padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CharacterView(engine, Modifier.size(52.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.agent, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(label), color = dim, fontSize = 12.sp, maxLines = 1)
                }
                val text = when {
                    s.kind != IslandSpec.Kind.QUESTION -> s.text
                    // Answered in the app, behind its own lock: the island never answers (S10). No frame here: the old line stays.
                    s.canAnswerHere -> stringResource(R.string.island_answer_here)
                    else -> stringResource(R.string.island_answer_on_pc)
                }
                if (text.isNotBlank()) Text(text, color = Color.White, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    @Composable
    private fun RequestCard(s: IslandSpec) {
        val engine = remember { CharacterEngine(clock).apply { setState(BotState.APPROVAL, force = true) } }
        val fingerprint = s.fingerprint ?: return
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.clickable { tap("the request header") { onOpen() } }, verticalAlignment = Alignment.CenterVertically) {
                CharacterView(engine, Modifier.size(40.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.agent, style = TypeScale.SECONDARY.style(dim), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // What kind of action, never the command: the exact text is on the app's own card, where Allow is decided.
                    Text(stringResource(R.string.approval_wants, s.text), style = TypeScale.HEADLINE.style(Color.White), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(stringResource(R.string.action_deny), { tap("Deny") { onDeny(fingerprint) } }, Modifier.weight(1f), onDark = true)
                if (s.canAllow) {
                    PillButton(
                        stringResource(R.string.action_allow), { tap("Allow") { onAllow(fingerprint) } }, Modifier.weight(1f), PillKind.PRIMARY, onDark = true,
                        icon = { KenaiIcon(IconKind.LOCK, tint = Color(IslandSurface.ON_PRIMARY), size = 18.dp) },
                    )
                }
            }
            Text(stringResource(if (s.canAllow) R.string.approval_hint else R.string.approval_on_computer), style = TypeScale.LABEL.style(dim), maxLines = 2)
        }
    }

    /** A window outside any activity has no lifecycle of its own: Compose needs one to run. */
    private class Owner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        init {
            controller.performAttach()
            controller.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
            viewModelStore.clear()
        }
    }

    private companion object { const val TAG = "KenaiIsland" }
}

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
 * where it was left: it comes back to its place while nothing waits. Same window plumbing and rules as [IslandOverlay]: it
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
            Log.w(TAG, "island failed: ${e.javaClass.simpleName}")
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
        const val TAG = "KenaiIsland"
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
