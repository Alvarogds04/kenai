package com.kenai.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.os.SystemClock
import java.time.LocalDate
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import com.kenai.android.core.IslandSurface
import com.kenai.android.core.AbitobotsGate
import com.kenai.android.core.abitobotsApprovalOpen
import com.kenai.android.core.BotRow
import com.kenai.android.core.HoyRequest
import com.kenai.android.ui.SystemBars
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kenai.android.app.AppModel
import com.kenai.android.app.BiometricGate
import com.kenai.android.app.KenaiApp
import com.kenai.android.app.Mode
import com.kenai.android.app.Notifications
import com.kenai.android.core.ApprovalSheetPlan
import com.kenai.android.core.Decision
import com.kenai.android.core.DecisionSlot
import com.kenai.android.core.FinanzasBack
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasPlace
import com.kenai.android.core.HistoryDetail
import com.kenai.android.core.HomeText
import com.kenai.android.core.Nav
import com.kenai.android.core.PendingPlan
import com.kenai.android.core.Pills
import com.kenai.android.core.Screen
import com.kenai.android.core.SecureScreens
import com.kenai.android.core.Tab
import com.kenai.android.link.ApprovalRequest
import com.kenai.android.link.HoyItem
import com.kenai.android.link.QuestionRequest
import com.kenai.android.link.LinkState
import com.kenai.android.link.PairingPayload
import com.kenai.android.character.BotEmote
import com.kenai.android.character.BotState
import com.kenai.android.character.CharacterEngine
import com.kenai.android.character.CharacterView
import com.kenai.android.ui.Panel
import com.kenai.android.ui.c
import com.kenai.android.ui.style
import com.kenai.android.ui.tokens
import com.kenai.android.core.TypeScale
import com.kenai.android.core.Words
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import com.kenai.android.ui.KenaiTheme
import com.kenai.android.core.HomePanel
import com.kenai.android.link.DiscoveryState
import com.kenai.android.ui.AddressSheet
import com.kenai.android.ui.AgentsScreen
import com.kenai.android.ui.BatteryCard
import com.kenai.android.ui.DiagnosticsScreen
import com.kenai.android.ui.FinanzasDashboardPageHost
import com.kenai.android.ui.FinanzasListPageHost
import com.kenai.android.ui.FinanzasPlanPageHost
import com.kenai.android.ui.FinanzasScreen
import com.kenai.android.ui.LicencesScreen
import com.kenai.android.ui.AgentSection
import com.kenai.android.ui.AlsoWaiting
import com.kenai.android.ui.PendingList
import kotlinx.coroutines.launch
import com.kenai.android.ui.CalmHero
import com.kenai.android.ui.OfflineHero
import com.kenai.android.ui.NextUp
import com.kenai.android.ui.RequestHero
import com.kenai.android.ui.ResultHero
import com.kenai.android.ui.showsNext
import com.kenai.android.ui.StatusStrip
import com.kenai.android.link.LinkHealthText
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import com.kenai.android.ui.ApprovalSheet
import com.kenai.android.ui.MessagePanel
import com.kenai.android.ui.PairingScreen
import com.kenai.android.ui.PasteSheet
import com.kenai.android.ui.ScreenSheet
import com.kenai.android.ui.SheetLayer
import com.kenai.android.core.DiffState
import com.kenai.android.ui.DiffSheet
import com.kenai.android.ui.QuestionScreen
import com.kenai.android.core.QuestionFlow
import com.kenai.android.ui.ServicesPanel
import com.kenai.android.ui.UsagePanel
import com.kenai.android.ui.HeroCard
import com.kenai.android.ui.RecentPanel
import com.kenai.android.ui.BarClearance
import com.kenai.android.ui.BottomBar
import com.kenai.android.ui.AbitobotsApprovalSheet
import com.kenai.android.ui.AbitobotsChatScreen
import com.kenai.android.ui.AbitobotsFixtures
import com.kenai.android.ui.AbitobotsHoyScreen
import com.kenai.android.ui.AbitobotsListScreen
import com.kenai.android.ui.AbitobotsPage
import com.kenai.android.ui.ListRow
import com.kenai.android.ui.Panel
import com.kenai.android.ui.RowDivider
import com.kenai.android.ui.PairConfirm
import com.kenai.android.ui.ScanScreen
import com.kenai.android.ui.SessionScreen
import com.kenai.android.ui.ChatScreen
import com.kenai.android.ui.CharacterTouch
import com.kenai.android.ui.HistoryDetailScreen
import com.kenai.android.ui.HistoryScreen
import com.kenai.android.ui.SettingsScreen
import com.kenai.android.ui.StatusColors
import com.kenai.android.ui.Gap
import com.kenai.android.ui.Gutter
import com.kenai.android.ui.ScreenTitle
import com.kenai.android.ui.SectionTitle
import com.kenai.android.ui.linkDotColor
import com.kenai.android.ui.linkStatusText
import com.kenai.android.ui.stateLabel

class MainActivity : ComponentActivity() {
    private val model get() = (application as KenaiApp).model
    private val screenState = mutableStateOf(Screen.HOME)
    /**
     * KN-43 T4b (S6): the one build fact the family's fixture preview trusts — the debuggable flag the system itself reads. `main`
     * uses no `BuildConfig`, so this is where the build type is known, and [AbitobotsGate] is handed the answer, never asks for it.
     */
    private val fixturePreviewBuild: Boolean get() = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    /**
     * The screen on show. Every change also records the tab it belongs to, so the system Back returns to the tab the user
     * came from (KN-22 S5) and a child page keeps its own root to go up to.
     */
    private var screen: Screen
        get() = screenState.value
        set(value) {
            screenState.value = value
            Nav.tabOf(value)?.let { trail = Nav.trail(trail, it) }
        }

    /** The tabs walked through, oldest first, ending with the tab on screen: what Back returns to (KN-22 S5). */
    private var trail by mutableStateOf(listOf(Tab.HOME))
    /** The session whose details are open. */
    private var detailPill by mutableStateOf<String?>(null)
    /**
     * The decision whose detail is open, as its place in the log — its time and which row of that time (KN-24 T4) — looked up again
     * on every frame, never taken on trust. The time alone is not an identity: two decisions can share a millisecond (R3-001).
     */
    private var historySlot by mutableStateOf<DecisionSlot?>(null)
    /** The approval the user closed without deciding (the sheet stays down for it), and the session whose question is open (Screen.QUESTION). */
    private var closedApproval by mutableStateOf<String?>(null)
    /** A request other than the one on Home's hero that the user asked to see ("Revisar", or its notification): its sheet rises over Home. */
    private var reviewApproval by mutableStateOf<String?>(null)
    private var questionPill by mutableStateOf<String?>(null)
    /** Home's list shows its black hero under the status bar (the bar icons stay light then). */
    private var heroOnTop by mutableStateOf(true)
    /**
     * The place open over Ajustes — the connect page KN-37 added, or one of its pages (KN-38 T5/C3b2b). It is a field of the
     * activity and not a saved one: a recreated activity comes back to Ajustes, which is where the connect page's fields — plain
     * remembers, by design — would be empty anyway, and where a page would have to read again what it may not cache.
     * It is read through `Nav.placeBelow`, so it counts only while Ajustes is the screen and every other screen clears it.
     */
    private var finanzasPlace by mutableStateOf<FinanzasPlace?>(null)
    private var confirming = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Recreated (light/dark switch, rotation, language, or the process ended in the background): the same screen and sheets.
        savedInstanceState?.let { saved ->
            detailPill = saved.getString(KEY_SESSION)
            historySlot = DecisionSlot.read(saved.getString(KEY_HISTORY))
            closedApproval = saved.getString(KEY_CLOSED_APPROVAL)
            questionPill = saved.getString(KEY_QUESTION)
            screen = Nav.restore(saved.getString(KEY_SCREEN), detailPill, questionPending = questionPill?.let(::questionWaits) == true)
            // The decision the detail was showing must still be in the log, or the list is what comes back (KN-24 S1).
            screen = Nav.detailOrList(screen, decisionPresent = selectedDecision() != null)
            trail = Nav.restoreTrail(saved.getString(KEY_TRAIL), screen)
            if (screen != Screen.QUESTION) questionPill = null
            if (screen != Screen.HISTORY_DETAIL) historySlot = null
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        model.resume()
        setContent {
            KenaiTheme {
                // The theme follows the system. Light bar icons over anything dark: the dark theme, the camera, the Home hero.
                // Read here, in composition: a SideEffect does not re-run when state read only inside it changes.
                val dark = isSystemInDarkTheme()
                val darkStatus = SystemBars.darkStatusIcons(dark, screen, paired = model.mode != Mode.NONE, heroOnTop = heroOnTop)
                val darkNav = SystemBars.darkNavigationIcons(dark, screen)
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = darkStatus
                        isAppearanceLightNavigationBars = darkNav
                    }
                }
                // The camera screen is black to the bottom edge, in both themes.
                Surface(Modifier.fillMaxSize(), color = if (screen == Screen.SCAN) Color(IslandSurface.BLACK) else MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        // A screen's own sheet (Pairing's paste, Home's address) is held here and drawn in the sheet layer, over the bar.
                        var screenSheetOpen by rememberSaveable { mutableStateOf<ScreenSheet?>(null) }
                        // The Abitobots fixture sheet (KN-43 T4b) lives here too: S3's flag and the bar are decided on this side. The
                        // activity owns the ROW and not a copy of its open state, so the sheet draws this value and FLAG_SECURE is
                        // computed from it in the SAME composition: no first frame of the card is ever visible unsecured (R1-001).
                        var abitobotsSheetRow by remember { mutableStateOf<HoyItem?>(null) }
                        LaunchedEffect(screen) { if (screen != Screen.GALLERY) abitobotsSheetRow = null }
                        // S6's gate, read once: the rows, the pages and the sheet are all hidden by it, and a gated-off family
                        // draws no card for the security rule to hide either.
                        val abitobotsVisible = AbitobotsGate.visible(emptySet(), debugFixturePreview = fixturePreviewBuild)
                        val abitobotsApproval = abitobotsApprovalOpen(abitobotsSheetRow, cardAvailable = abitobotsVisible)
                        // History's list keeps the place the user was reading on the way back from a decision (KN-24 S4). It lives here,
                        // above the branch that goes away, and it is a rememberSaveable inside, so a rotation keeps it too.
                        val historyListState = rememberLazyListState()
                        val screenSheet = SheetLayer.shown(screenSheetOpen, screen, pairing = model.mode == Mode.NONE)
                        // Its screen went away (paired or unpaired meanwhile): it must not rise again later by itself.
                        LaunchedEffect(screenSheet) { if (screenSheet == null) screenSheetOpen = null }
                        // A request for permission rises over whatever is on screen until it is decided or closed; on Home the first one
                        // is the hero itself (kenai-0.1 S9), so the sheet only rises there for another request the user asked to review.
                        val homeHero = screen == Screen.HOME && model.mode != Mode.NONE && model.approvals.isNotEmpty()
                        val pending = ApprovalSheetPlan.next(model.approvals, closedApproval, heroShown = homeHero, review = reviewApproval)
                        // Not over the camera, and not over a question: its strip offers the request instead (kenai-0.1 S9, screen 4).
                        val approvalSheet = pending != null && screen != Screen.SCAN && screen != Screen.QUESTION
                        val anySheet = approvalSheet || model.diffState !is DiffState.Idle || screenSheet != null || abitobotsApproval
                        // Ajustes › Finanzas is a PLACE below Ajustes, and it means something only while Ajustes is the screen:
                        // every other screen ignores it and clears it (R2-002, R3-001, R4-003), so a tab switch can never leave
                        // the bar hidden, Back eating the press or a page reopening by itself. One gated value feeds the bar, Back,
                        // the host that draws a page and the secure flag, so no two of them can disagree.
                        val finanzasPlaceNow = Nav.placeBelow(screen, finanzasPlace)
                        LaunchedEffect(screen, finanzasPlaceNow) { if (finanzasPlaceNow == null) finanzasPlace = null }
                        // A page of figures is on screen (decision A): a screenshot, a recording or the recents card would be a copy
                        // of the owner's money. The connect page is KN-37's and stays as it is, so only a page raises this.
                        val finanzasFigures = Nav.finanzasFigures(finanzasPlaceNow)
                        Box(Modifier.fillMaxSize().windowInsetsPadding(if (screen == Screen.HOME || screen == Screen.SCAN) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom) else WindowInsets.safeDrawing)) {
                        val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                        // Hidden while a sheet is up, like while the keyboard is open: a sheet's buttons sit where the bar would be.
                        // A place below Ajustes hides it too, exactly like any page below a tab.
                        val barVisible = SheetLayer.barVisible(screen, keyboardOpen, sheetOpen = anySheet) &&
                            Nav.barVisible(screen, keyboardOpen, finanzasPlaceNow)
                        // Back goes up one level: a child page to its own root, a tab to the tab the user came from (KN-22 S5).
                        // A finanzas place is one level per press — a page to the connect page, the connect page to Ajustes — and
                        // nothing of it ever leaves the app, so Nav.back (whose null means exactly that) is only reached with no place
                        // open.
                        val placeBack = Nav.finanzasBack(finanzasPlaceNow)
                        val back = if (placeBack == FinanzasBack.NotAPlace) Nav.back(screen, trail) else null
                        BackHandler(enabled = back != null) { back?.let { screen = it } }
                        BackHandler(enabled = placeBack is FinanzasBack.Stays) { finanzasUp(finanzasPlaceNow) }
                        // Chat keeps its message box above the bar; Home and Settings scroll under it (their own bottom padding).
                        Box(Modifier.fillMaxSize().padding(bottom = if (barVisible && screen == Screen.CHAT) BarClearance else 0.dp)) {
                        when (screen) {
                            Screen.SCAN -> ScanScreen(
                                onBack = { screen = Screen.HOME },
                                // True if it was a pairing code: the camera is released and the user is asked to confirm.
                                onText = { text -> model.requestPairing(text).also { if (it) screen = Screen.HOME } },
                            )
                            Screen.CHAT -> ChatScreen(model, onHome = { screen = Screen.HOME }, onSettings = { screen = Screen.SETTINGS })
                            Screen.SESSION -> SessionScreen(model, detailPill.orEmpty(), onBack = { screen = Screen.HOME })
                            Screen.GALLERY -> Gallery(
                                onBack = { screen = Screen.SETTINGS },
                                abitobotsVisible = abitobotsVisible,
                                // The sheet's open state is the activity's: the same row feeds FLAG_SECURE (S3, R1-001).
                                sheetRow = abitobotsSheetRow,
                                onOpenSheet = { abitobotsSheetRow = it },
                                onDismissSheet = { abitobotsSheetRow = null },
                            )
                            // Ajustes › Finanzas (KN-37 T2, KN-38 T5): the connect page it added, then the pages that page opens.
                            // The three list pages share one host; the plan is C4a's and has a host of its own, entered with no
                            // month (L5); the dashboard is C4b's, with the month the place carries (S11). Every page the connect
                            // page offers has a host behind its place, so no place leads to a page this build cannot draw.
                            Screen.SETTINGS -> when (val place = finanzasPlaceNow) {
                                null -> SettingsScreen(
                                    model, onHistory = { screen = Screen.HISTORY },
                                    onGallery = { screen = Screen.GALLERY }, onOverlay = ::setOverlay,
                                    onDiagnostics = { screen = Screen.DIAGNOSTICS }, onLicences = { screen = Screen.LICENCES },
                                    onFinanzas = { finanzasPlace = Nav.openFinanzas() },
                                )
                                FinanzasPlace.Connect -> FinanzasScreen(model, onBack = { finanzasUp(place) }, onOpenPage = ::openFinanzasPage)
                                is FinanzasPlace.Page -> when (place.page) {
                                    // C4a: the plan page draws figures of its own through a host of its own, and the month it
                                    // shows is the one finanzas answered — no month travels with this place (L5, S11).
                                    FinanzasPage.PLAN -> FinanzasPlanPageHost(model, onBack = { finanzasUp(place) })
                                    // C4b: the dashboard chooses its month the way movimientos does (S11), so its host is
                                    // handed the month the place carries and reports a move back through the same rule.
                                    FinanzasPage.DASHBOARD -> FinanzasDashboardPageHost(
                                        model, place.month,
                                        onChooseMonth = { month -> finanzasPlace = Nav.finanzasMonth(place, month) },
                                        onBack = { finanzasUp(place) },
                                    )
                                    else -> FinanzasListPageHost(
                                        model, place.page, place.month,
                                        onChooseMonth = { month -> finanzasPlace = Nav.finanzasMonth(place, month) },
                                        onBack = { finanzasUp(place) },
                                    )
                                }
                            }
                            // Agents (KN-22 S4): its own tab, and it says what the engine does not send yet instead of hiding.
                            Screen.AGENTS -> AgentsScreen()
                            Screen.LICENCES -> LicencesScreen(onBack = { screen = Screen.SETTINGS })
                            // An agent's question, full screen (kenai-0.1 S9, screen 4): the strip on top offers the request that waits too.
                            Screen.QUESTION -> questionPill?.let { pill ->
                                val review = ApprovalSheetPlan.hero(model.approvals)?.fingerprint
                                QuestionScreen(
                                    model, pill, strip = QuestionFlow.strip(model.approvals, model::agentName) ?: normalStrip(),
                                    onStrip = review?.let { fp -> { reviewFromQuestion(fp) } },
                                    onBack = ::leaveQuestion, onSend = ::sendAnswer,
                                    onGone = { model.answered(getString(R.string.question_gone)); leaveQuestion() },
                                )
                            } ?: LaunchedEffect(Unit) { leaveQuestion() }
                            Screen.DIAGNOSTICS -> DiagnosticsScreen(model, onBack = { screen = Screen.SETTINGS })
                            Screen.HISTORY -> HistoryScreen(
                                model, state = historyListState, onBack = { screen = Screen.SETTINGS },
                                // A row opens the detail of its own decision (KN-24 S1): the row is the target, not a chevron. It hands
                                // over its place in the log, so two decisions at the same millisecond still open their own (R3-001).
                                onOpen = { d -> historySlot = DecisionSlot.of(model.decisions, d); screen = Screen.HISTORY_DETAIL },
                            )
                            // The detail of one decision, under the list. Back goes to the list, and the list to its own root.
                            // The decision is read from the log again: if it is no longer there (cleared meanwhile), the list shows,
                            // never a card of nothing.
                            Screen.HISTORY_DETAIL -> selectedDecision()?.let { d -> HistoryDetailScreen(d, onBack = { screen = Screen.HISTORY }) }
                                ?: LaunchedEffect(Unit) { historySlot = null; screen = Screen.HISTORY }
                            Screen.HOME -> if (model.mode == Mode.NONE) PairingScreen(
                                model, onScan = { screen = Screen.SCAN }, onAbout = { screen = Screen.SETTINGS },
                                onPaste = { screenSheetOpen = ScreenSheet.PASTE },
                            ) else Home(
                                model, onApprove = ::approve, onOverlay = ::setOverlay,
                                onSession = { detailPill = it; screen = Screen.SESSION },
                                onScan = { screen = Screen.SCAN }, onReview = { fp -> reviewApproval = fp; closedApproval = null }, onQuestion = ::openQuestion,
                                onHistory = { screen = Screen.HISTORY }, onDiagnostics = { screen = Screen.DIAGNOSTICS },
                                onAddress = { screenSheetOpen = ScreenSheet.ADDRESS }, onHeroOnTop = { heroOnTop = it },
                            )
                        }
                        }
                        if (barVisible) {
                            BottomBar(
                                Nav.tabOf(screen), onSelect = { screen = Nav.screenOf(it) },
                                waiting = HomePanel.waitingCount(model.approvals.size, model.sessions), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                            )
                        }
                        }
                        // The sheet layer: after the screens and the bar, so it draws over both, and outside their inset padding, so a
                        // dark sheet reaches the bottom edge (it keeps its own content above the navigation bar and the keyboard).
                        if (approvalSheet && pending != null) ApprovalSheet(model, pending, onAllow = ::approve, onDismiss = { closedApproval = pending.fingerprint; reviewApproval = null })
                        DiffSheet(model)
                        when (screenSheet) {
                            ScreenSheet.PASTE -> PasteSheet(model, onDismiss = { screenSheetOpen = null })
                            ScreenSheet.ADDRESS -> AddressSheet(model) { screenSheetOpen = null }
                            null -> {}
                        }
                        // Pairing, chat, an approval (its sheet, and Home while one waits: the hero shows the exact command) and a question
                        // (its screen) never show in screenshots or in the recent-apps card.
                        val secure = SecureScreens.needed(
                            screen, pairing = model.mode == Mode.NONE, approvalSheetShown = approvalSheet,
                            pairConfirmShown = model.pairRequest != null,
                            approvalPending = model.approvals.isNotEmpty(),
                            finanzasFigures = finanzasFigures,
                            abitobotsApproval = abitobotsApproval,
                        )
                        SideEffect {
                            if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                        // A scanned code or a link from the camera app: the user decides before anything is paired.
                        model.pairRequest?.let { PairConfirm(model, it) }
                    }
                }
            }
        }
        handle(intent)
    }

    /**
     * Back while a finanzas place is open, for the system's Back and for the arrow a page draws: both go through the one rule
     * ([Nav.finanzasBack]) — a page up to the connect page, the connect page closes the place — so the screen's arrow and the
     * system's Back can never disagree, and neither of them can leave the app.
     */
    private fun finanzasUp(place: FinanzasPlace?) {
        finanzasPlace = (Nav.finanzasBack(place) as? FinanzasBack.Stays)?.place
    }

    /**
     * A page chosen on the connect page, opened through the one rule (KN-38 T5/C3b2b, option 1 of 4 Dec). The two pages that
     * choose a month — movimientos and the dashboard (S11) — carry the PHONE'S CALENDAR MONTH, read here at the tap and nowhere
     * else — `minSdk` is 30, so `java.time` is the platform's own and no desugaring is involved — in the phone's default zone and
     * with the calendar's own numbers. The month goes to [Nav.finanzasMonthOf], which validates it with the same parser every read
     * call uses, and from there into the place; it is kept in no field, so the page reopened tomorrow opens on tomorrow's month.
     * A `null` from either rule (a month the parser refuses, or a month page without a month) opens nothing rather than a page
     * that would ask finanzas about nothing.
     */
    private fun openFinanzasPage(page: FinanzasPage) {
        val today = LocalDate.now()
        val month = if (page.choosesTheMonth) Nav.finanzasMonthOf(today.year, today.monthValue) else null
        val place = Nav.finanzasPage(page, month)
        if (place != null) finanzasPlace = place
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Only names and fingerprints: nothing about a command or an answer is kept here.
        outState.putString(KEY_SCREEN, screen.name)
        outState.putString(KEY_SESSION, detailPill)
        outState.putString(KEY_HISTORY, historySlot?.stored())
        outState.putString(KEY_CLOSED_APPROVAL, closedApproval)
        outState.putString(KEY_QUESTION, questionPill)
        outState.putString(KEY_TRAIL, Nav.trailOf(trail))
    }

    override fun onStart() {
        super.onStart()
        model.inForeground = true
        model.ensureLinkService() // Android allows starting the foreground service from here, not from a background receiver
        model.refreshOverlayPermission() // maybe granted meanwhile, from this app's switch or Android's settings
        model.refreshBattery() // the battery setting may have been changed in Android's screen
    }

    override fun onStop() {
        model.inForeground = false
        super.onStop()
    }

    /**
     * The pill over other apps needs a one-time system permission. The choice is saved first: even if
     * Android recreates the app while the user is in Settings, it is remembered, and the pill works as
     * soon as the permission is there.
     */
    private fun setOverlay(on: Boolean) {
        model.useOverlay(on)
        if (on && !model.overlayPermitted()) {
            model.message = getString(R.string.msg_overlay_permission)
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    /** A abito://pair link (from the camera app or a browser) or a tap on an approval notification. */
    private fun handle(i: Intent?) {
        i ?: return
        Log.d("KenaiLaunch", "MainActivity intent: action=${i.action} data=${i.data != null}")
        i.data?.let { uri ->
            if (uri.scheme == "abito") {
                // Opened from the camera app or a browser: never paired without the user's OK.
                if (!model.requestPairing(uri.toString())) model.message = getString(R.string.msg_bad_link)
                i.data = null // handled once: a rotation must not ask again
            }
        }
        // Never read from the intent: this activity is exported, any app could send these extras. The requests come
        // from LaunchActivity (ours, not exported) through the model, once.
        model.launch.takeSession()?.let { pill ->
            // A tap on a widget row. The session screen says so itself if it has ended, and fills in when the link is back.
            if (model.isPaired || model.mode != Mode.NONE) { detailPill = pill; screen = Screen.SESSION }
        }
        // A tap on a widget button: a screen of the closed list ([LaunchScreen]), even when the app is locked, not connected or not paired.
        model.launch.takeScreen()?.let { screen = it.screen }
        // A tap on the quick-settings tile or «Responder» on a question's notification: its screen, where the answer still goes behind
        // the screen lock. The question may be gone meanwhile (answered on the computer, expired): Home then, not a card of nothing.
        model.launch.takeQuestion()?.let { pill ->
            if (model.questionFor(pill) != null) openQuestion(pill) else { questionPill = null; screen = Screen.HOME }
        }
        val launch = model.launch.take() ?: return
        val fp = launch.fingerprint
        val request = model.approvals.firstOrNull { it.fingerprint == fp }
        if (!launch.allow) {
            // «Revisar el pedido» on a request's notification, the widget or the tile: Home, from whatever screen is open
            // (kenai-0.1 S9, T17; L26), with THAT request: the hero when it is the first one, else its sheet over Home.
            if (request != null) {
                questionPill = null
                screen = Screen.HOME
                closedApproval = null
                if (ApprovalSheetPlan.hero(model.approvals)?.fingerprint == fp) {
                    reviewApproval = null
                    // A result or an answer still on Home gives way to the request the user asked to see (kenai-0.1 S9, T19).
                    model.dismissOutcome()
                    model.dismissAnswer()
                } else {
                    reviewApproval = fp
                }
            }
            return
        }
        when {
            request != null -> approve(request)
            // The app was closed: the desktop offers the request again once the link is back.
            model.linkState != LinkState.CONNECTED -> model.wantAllow = fp
            // Already decided here or on the computer, or expired: Home, in its own words. Nothing is sent for a request that is
            // not here, and the allow is not kept for whatever arrives next (KN-04 T4: no stale allow).
            else -> {
                questionPill = null
                screen = Screen.HOME
                model.message = getString(R.string.msg_not_pending)
            }
        }
    }

    /** An agent's question, on its own screen (kenai-0.1 S9, screen 4): Home's «Responder», «Lo siguiente», the tile. */
    private fun openQuestion(pillId: String) {
        questionPill = pillId
        screen = Screen.QUESTION
    }

    /** Out of the question screen, back to Home (its back, Back, a question gone meanwhile). */
    private fun leaveQuestion() {
        questionPill = null
        if (screen == Screen.QUESTION) screen = Screen.HOME
    }

    /** The strip over a question: Home with that request (Home's hero for the first one, its sheet for another). */
    private fun reviewFromQuestion(fingerprint: String) {
        questionPill = null
        reviewApproval = fingerprint
        closedApproval = null
        screen = Screen.HOME
    }

    /**
     * The decision whose detail is open, read from the log again by its own place (KN-24 S1, T4): null when it left meanwhile — the
     * history was cleared, or newer rows pushed it out — so the detail is never drawn from a selection the phone no longer holds, and
     * never from the decision next to it at the same millisecond (R3-001).
     */
    private fun selectedDecision(): Decision? = HistoryDetail.select(model.decisions, historySlot)

    /** The question still waits: here to answer, or its agent still asks (answered on the computer, without `answers`). */
    private fun questionWaits(pillId: String): Boolean =
        model.questionFor(pillId) != null || model.sessions.any { it.pillId == pillId && it.state == BotState.QUESTION }

    /** Home's strip, for the question screen when no request waits. */
    private fun normalStrip(): HomePanel.Strip {
        val scene = HomePanel.scene(
            model.mode == Mode.PAIRED, model.linkState == LinkState.CONNECTED, model.approvals.size, model.sessions,
            result = model.outcome, newestArrivalMs = model.arrivals.values.maxOrNull(),
        )
        return HomePanel.strip(
            scene, HomeText.computer(model.desktopName, demo = model.mode == Mode.DEMO), model.sessions, model.approvals, model::agentName,
            lostAtMs = model.health.lostAtMs, connecting = model.linkState == LinkState.CONNECTING, nowMs = System.currentTimeMillis(), result = model.outcome,
        )
    }

    /**
     * An answer to a question: only after the same screen-lock check as Allow. The prompt says «Confirmá que sos vos», who and where
     * («Responder a Claude Code en Alvaro PC») and repeats what is about to be sent (the labels picked) as its description; nothing about
     * it is logged or stored. Then Home says «Respuesta enviada» (or that it could not be sent).
     */
    private fun sendAnswer(request: QuestionRequest, picks: List<List<String>>) {
        if (confirming) return
        confirming = true
        val agent = model.agentName(request.pillId)
        val computer = HomeText.computer(model.desktopName, demo = model.mode == Mode.DEMO)
        BiometricGate.confirm(
            this, getString(R.string.confirm_title), getString(R.string.confirm_answer, agent, computer), getString(R.string.msg_need_lock),
            onSuccess = {
                confirming = false
                questionPill = null
                screen = Screen.HOME
                model.answered(getString(if (model.answerQuestion(request.fingerprint, picks)) R.string.question_sent else R.string.question_not_sent))
            },
            onFail = { confirming = false; if (it.isNotBlank()) model.message = it },
            description = picks.joinToString("; ") { it.joinToString(", ") },
        )
    }

    /**
     * Allow: only after the biometric / screen-lock check. The system prompt says «Confirmá que sos vos», who and where
     * («Permitir que Claude Code ejecute un comando en Alvaro PC») and repeats the exact command as its description (kenai-0.1 S9).
     */
    private fun approve(r: ApprovalRequest) {
        if (confirming) return // a second tap must not open a second prompt
        if (!ApprovalSheetPlan.canAllowHere(r)) { model.message = getString(R.string.approval_on_computer); return }
        confirming = true
        val agent = model.agentName(r.pillId)
        val computer = HomeText.computer(model.desktopName, demo = model.mode == Mode.DEMO)
        val subtitle = if (HomeText.isCommand(r.tool)) getString(R.string.confirm_command, agent, computer)
        else getString(R.string.confirm_action, agent, ApprovalSheetPlan.action(r.tool), computer)
        BiometricGate.confirm(
            this, getString(R.string.confirm_title), subtitle, getString(R.string.msg_need_lock),
            onSuccess = { confirming = false; model.decide(r.fingerprint, allow = true) },
            onFail = { confirming = false; if (it.isNotBlank()) model.message = it },
            description = r.command,
        )
    }

    private companion object {
        const val KEY_SCREEN = "screen"
        const val KEY_SESSION = "session"
        const val KEY_HISTORY = "history"
        const val KEY_CLOSED_APPROVAL = "closedApproval"
        const val KEY_QUESTION = "question"
        const val KEY_TRAIL = "trail"
    }
}

@Composable
private fun Home(
    model: AppModel, onApprove: (ApprovalRequest) -> Unit, onOverlay: (Boolean) -> Unit, onSession: (String) -> Unit,
    onScan: () -> Unit, onHistory: () -> Unit, onReview: (String?) -> Unit, onQuestion: (String) -> Unit, onDiagnostics: () -> Unit,
    onAddress: () -> Unit, onHeroOnTop: (Boolean) -> Unit = {},
) {
    val engines = remember { HashMap<String, CharacterEngine>() }
    val touches = remember { HashMap<String, CharacterTouch>() }
    val clock = remember { { SystemClock.elapsedRealtimeNanos() / 1e6 } }
    val listState = rememberLazyListState()
    // The hero is the list's first item: while it is the first one visible, it is what sits under the status bar.
    LaunchedEffect(listState) { snapshotFlow { listState.firstVisibleItemIndex == 0 }.collect { onHeroOnTop(it) } }

    // Allow tapped on a notification before the link was back: open the prompt once the request is here.
    LaunchedEffect(model.approvals, model.wantAllow) {
        val fp = model.wantAllow ?: return@LaunchedEffect
        model.approvals.firstOrNull { it.fingerprint == fp }?.let {
            model.wantAllow = null
            onApprove(it)
        }
    }

    // Inicio, «Decidí en un toque» (kenai-0.1 S9): a request is the hero; else a question in the agent card; else calm; or the computer is away.
    val paired = model.mode == Mode.PAIRED
    val connected = model.linkState == LinkState.CONNECTED
    // Right after a decision its result is the hero (T14), until dismissed, two minutes old, or a request arrives after it.
    val result = model.outcome
    // One «what just happened» card only (kenai-0.1 S9, T19; L29 a): the model keeps one slot, and core picks the newest, so Home
    // never draws the result and the answer to a question at once with two «Cerrar».
    val card = HomePanel.card(result, model.answerNote)
    val scene = HomePanel.scene(paired, connected, model.approvals.size, model.sessions, result = result, newestArrivalMs = model.arrivals.values.maxOrNull())
    val hero = ApprovalSheetPlan.hero(model.approvals)
    // «Lo siguiente»: once nothing is in flight, the next request (not the one just decided) or the first question.
    val next = if (scene == HomePanel.Scene.RESULT && result != null && showsNext(result)) HomePanel.next(model.approvals, model.sessions, exclude = setOf(result.fingerprint)) else null
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(15_000)
            value = System.currentTimeMillis()
        }
    }
    val computer = HomeText.computer(model.desktopName, demo = model.mode == Mode.DEMO)
    val strip = HomePanel.strip(
        scene, computer, model.sessions, model.approvals, model::agentName,
        lostAtMs = model.health.lostAtMs, connecting = model.linkState == LinkState.CONNECTING, nowMs = now, result = result,
    )
    val stripView: @Composable () -> Unit = { StatusStrip(strip) }

    // While only questions wait, the agent card holds the first agent with a question; its own Kenai in its colour.
    val focus = if (scene == HomePanel.Scene.WAITING) HomePanel.focus(model.sessions.filter { it.state == BotState.QUESTION }, null) else null
    val key = focus?.pillId ?: HOME_KEY
    val engine = engines.getOrPut(key) { CharacterEngine(clock, sound = model.sounds) }
    val touch = touches.getOrPut(key) { CharacterTouch(engine, model.sounds) { model.sessions.firstOrNull { it.pillId == key }?.state ?: BotState.IDLE } }
    // Calm: Koda rests while an agent works and sleeps when nothing runs.
    val state = if (focus != null) focus.state else if (HomeText.running(model.sessions) > 0) BotState.IDLE else BotState.SLEEPING
    if (engine.state != state && !touch.dizzy) engine.setState(state)
    engine.bodyColor = focus?.let { HomePanel.colorHex(it) }?.let { HomePanel.rgb(it) }

    val questionPills = model.questions.map { it.pillId }.toSet()
    val groups = HomePanel.groups(
        model.sessions, heroPillId = if (scene == HomePanel.Scene.RESULT) next?.pillId else focus?.pillId ?: hero?.pillId,
        requestPills = model.approvals.map { it.pillId }.toSet(),
    )
    val pair = HomePanel.link(model.isPaired, model.mode == Mode.DEMO, hasApproval = model.approvals.isNotEmpty())
    // The agent of the request on show also asks (kenai-0.1 S9, T17; L24): its question gets a row of its own, it is left out above.
    val asks = HomePanel.heroAsks(
        model.sessions,
        requestPillId = when (scene) {
            HomePanel.Scene.REQUEST -> hero?.pillId
            HomePanel.Scene.RESULT -> next?.takeIf { it.kind == HomePanel.NextKind.APPROVAL }?.pillId
            else -> null
        },
        questionPills = questionPills,
    )
    val pendingItems = PendingPlan.build(model.approvals, model.questions, now, model::agentName)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item {
            when (scene) {
                HomePanel.Scene.REQUEST -> if (hero != null) RequestHero(model, hero, stripView, onAllow = onApprove)
                HomePanel.Scene.RESULT -> if (result != null && card is HomePanel.HomeCard.Result) ResultHero(
                    result, model.agentName(result.pillId), model.sessions.firstOrNull { it.pillId == result.pillId }?.project, stripView,
                    onClose = { model.dismissOutcome() },
                    // Allow goes through the lock again; Deny is sent again. Without the request, the link is retried and it comes back.
                    onRetry = { model.retryDecision()?.let { (r, allow) -> if (allow) onApprove(r) else model.decide(r.fingerprint, allow = false) } },
                    onHelp = onDiagnostics,
                )
                HomePanel.Scene.OFFLINE -> OfflineHero(
                    why = LinkHealthText.lines(connected, model.health, now)?.second,
                    // The saved address failed and a search found nothing: the two ways out of the discovery hint.
                    notFound = model.discovery == DiscoveryState.NOT_FOUND,
                    strip = stripView, onRetry = { model.retryNow() }, onHelp = onDiagnostics, onPairAgain = onScan, onAddress = onAddress,
                )
                HomePanel.Scene.CALM -> CalmHero(engine, touch.modifier, HomeText.calm(model.sessions, model::agentName), stripView)
                HomePanel.Scene.WAITING -> HeroCard(
                    focus, engine, touch.modifier, pair, HomeText.running(model.sessions),
                    linkDot = linkDotColor(model), linkText = linkStatusText(model),
                    onDetails = if (focus != null && HomePanel.hasDetails(focus)) ({ onSession(focus.pillId) }) else null,
                    onQuestion = if (focus != null && HomePanel.canAnswer(focus, questionPills)) ({ onQuestion(focus.pillId) }) else null,
                    waitingForRequest = focus != null && focus.state == BotState.QUESTION && !HomePanel.canAnswer(focus, questionPills),
                    onLink = {
                        when (pair) {
                            HomePanel.Link.PAIR -> onScan() // not reachable on Home (no computer shows the pairing screen), harmless
                            HomePanel.Link.APPROVAL -> onReview(null)
                            HomePanel.Link.NONE -> {}
                        }
                    },
                    strip = stripView,
                )
            }
        }
        // «Pendientes» (KN-11): all that waits, in one list. A row only opens the existing sheet or screen.
        if (scene != HomePanel.Scene.OFFLINE && pendingItems.isNotEmpty()) item {
            Box(Modifier.padding(horizontal = Gutter)) {
                PendingList(pendingItems) { row ->
                    when (val o = PendingPlan.opens(row, model.approvals, model.sessions.firstOrNull { it.pillId == row.pillId }?.let { HomePanel.canAnswer(it, questionPills) } ?: false)) {
                        is PendingPlan.Opens.Question -> onQuestion(o.pillId)
                        is PendingPlan.Opens.Sheet -> onReview(o.fingerprint)
                        PendingPlan.Opens.Hero -> { model.dismissOutcome(); scope.launch { listState.animateScrollToItem(0) } }
                        PendingPlan.Opens.Nothing -> {}
                    }
                }
            }
        }
        if (next != null) item {
            Box(Modifier.padding(horizontal = Gutter)) {
                NextUp(
                    model, next, onQuestion = onQuestion,
                    // The request that is Home's hero once the result goes needs no sheet: closing the result shows it.
                    onReview = { fp -> if (hero?.fingerprint == fp) model.dismissOutcome() else onReview(fp) },
                )
            }
        }
        if (model.batteryHintVisible) item { Box(Modifier.padding(horizontal = Gutter)) { BatteryCard(model) } }
        // The other card: what became of the answer to a question («Respuesta enviada», or why it did not go). It shares the slot with
        // the result above, and its «Cerrar» clears it.
        (card as? HomePanel.HomeCard.Note)?.let { note ->
            item { Box(Modifier.padding(horizontal = Gutter)) { MessagePanel(note.text) { model.dismissAnswer() } } }
        }
        model.message?.let { msg ->
            item { Box(Modifier.padding(horizontal = Gutter)) { MessagePanel(msg) { model.message = null } } }
        }

        val open: (com.kenai.android.link.SessionInfo) -> Unit = { onSession(it.pillId) }
        if (scene == HomePanel.Scene.OFFLINE) {
            // What the phone last heard, marked as not confirmed: nothing on it is current.
            if (model.sessions.isNotEmpty()) item {
                val heading = model.health.lostAtMs?.let { Words.current().lastKnown(LinkHealthText.ago(now - it)) }
                    ?: stringResource(R.string.home_others_title)
                Box(Modifier.padding(horizontal = Gutter)) { AgentSection(heading, model.sessions, unconfirmed = true, onOpen = open) }
            }
        } else {
            if (groups.waiting.isNotEmpty() || asks != null) item {
                Box(Modifier.padding(horizontal = Gutter)) {
                    AlsoWaiting(
                        groups.waiting,
                        reviewFor = { s -> model.approvals.drop(1).firstOrNull { it.pillId == s.pillId }?.fingerprint },
                        onQuestion = onQuestion, onReview = { onReview(it) },
                        asks = asks, canAnswer = { HomePanel.canAnswer(it, questionPills) },
                        asksLine = asks?.let { HomeText.nextLine(model.questionFor(it.pillId)?.questions?.firstOrNull()?.question, it) }.orEmpty(),
                    )
                }
            }
            if (groups.running.isNotEmpty()) item {
                Box(Modifier.padding(horizontal = Gutter)) {
                    AgentSection(stringResource(R.string.home_running_title, groups.running.size), groups.running, unconfirmed = false, onOpen = open)
                }
            }
            if (groups.rest.isNotEmpty()) item {
                Box(Modifier.padding(horizontal = Gutter)) {
                    AgentSection(stringResource(R.string.home_others_title), groups.rest, unconfirmed = false, onOpen = open)
                }
            }
        }

        if (model.usage != null) item { Box(Modifier.padding(horizontal = Gutter)) { UsagePanel(model.usage) } }
        if (model.services.isNotEmpty()) item { Box(Modifier.padding(horizontal = Gutter)) { ServicesPanel(model.services) } }
        item { Box(Modifier.padding(horizontal = Gutter)) { RecentPanel(model.decisions, onHistory) } }

        // Only when the switch is on but Android still refuses: the one thing Home must say about it.
        if (model.overlayWished && !model.overlayPermission) item { Box(Modifier.padding(horizontal = Gutter)) { OverlayHint(onOverlay) } }
        item { Spacer(Modifier.height(Gutter)) }
    }
}

private const val HOME_KEY = "home"

@Composable
private fun OverlayHint(onOverlay: (Boolean) -> Unit) {
    Panel {
        Row(Modifier.padding(start = Gutter), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.overlay_missing), Modifier.weight(1f).padding(vertical = 12.dp), style = TypeScale.SECONDARY.style(tokens().textDim.c()))
            Text(
                stringResource(R.string.overlay_allow),
                Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { onOverlay(true) }.padding(horizontal = 16.dp, vertical = 14.dp),
                style = TypeScale.LABEL.style(tokens().text.c()), maxLines = 1,
            )
        }
    }
}

/**
 * Every state and emote, drawn live — handy to check the port by eye. In a DEBUGGABLE build it also holds the Abitobot family's
 * fixture pages (KN-43 T4b, S6): the bot list, a bot's chat header and the «Hoy» shelf, whose rows open the approval card.
 * The section exists only when [abitobotsVisible], which the caller computes through [AbitobotsGate], so a release build has no row and
 * no page of the family. The sheet's open state is NOT held here (S3, R1-001): the activity owns the row it draws, because that same
 * value raises FLAG_SECURE and the bar — held here it could only reach them one composition late, leaving the card's first visible
 * frame capturable.
 */
@Composable
private fun Gallery(
    onBack: () -> Unit,
    abitobotsVisible: Boolean,
    sheetRow: HoyItem?,
    onOpenSheet: (HoyItem) -> Unit,
    onDismissSheet: () -> Unit,
) {
    val clock = remember { { SystemClock.elapsedRealtimeNanos() / 1e6 } }
    val states = remember { BotState.entries.map { s -> s to CharacterEngine(clock).apply { setState(s, force = true) } } }
    val emotes = remember { BotEmote.entries.map { e -> e to CharacterEngine(clock).apply { setPermanentEmote(e) } } }
    var page by remember { mutableStateOf<AbitobotsPage?>(null) }
    var chat by remember { mutableStateOf<BotRow?>(null) }
    // The shelf the frames write: a tap resolves its row from HERE at tap time, never from the row captured when the sheet opened
    // (L6, R1-001). The preview writes nothing, so it starts at the fixture shelf and the sheet still decides from the latest row.
    var shelf by remember { mutableStateOf(AbitobotsFixtures.shelf) }
    var feedback by remember { mutableStateOf<String?>(null) }
    // The preview sends nothing: the card's answer is what this build WOULD send, decided from the row at tap time (L6).
    val decision = stringResource(R.string.abitobots_fixture_decision)
    val nothing = stringResource(R.string.abitobots_fixture_none)
    fun answer(request: HoyRequest?) { feedback = decision.format(request?.toString() ?: nothing) }
    val openBot = chat
    Box(Modifier.fillMaxSize()) {
        when {
            openBot != null -> AbitobotsChatScreen(openBot, onBack = { chat = null })
            page == AbitobotsPage.LIST -> AbitobotsListScreen(AbitobotsFixtures.bots, onBack = { page = null }, onOpen = { chat = it })
            page == AbitobotsPage.HOY -> AbitobotsHoyScreen(onBack = { page = null }, onRow = { onOpenSheet(it); feedback = null })
            else -> Column(Modifier.padding(horizontal = Gutter)) {
                ScreenTitle(stringResource(R.string.gallery), onBack)
                Spacer(Modifier.height(Gap))
                if (abitobotsVisible) {
                    Panel {
                        ListRow(stringResource(R.string.abitobots_title), onClick = { page = AbitobotsPage.LIST })
                        RowDivider()
                        ListRow(stringResource(R.string.abitobots_hoy_title), onClick = { page = AbitobotsPage.HOY })
                    }
                    Spacer(Modifier.height(Gap))
                }
                LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(Gap), verticalArrangement = Arrangement.spacedBy(Gap)) {
                    gridItems(states) { (s, e) -> GalleryCell(stringResource(stateLabel(s)), e) }
                    gridItems(emotes) { (m, e) -> GalleryCell(stringResource(emoteLabel(m)), e) }
                }
            }
        }
        // No row, no sheet: the card returns before drawing anything when the row is gone (S2, S3).
        AbitobotsApprovalSheet(
            row = sheetRow, feedback = feedback,
            latest = { id -> shelf.rows.firstOrNull { it.id == id } },
            onApprove = ::answer, onReject = ::answer,
            onDismiss = onDismissSheet,
        )
    }
}

/** The Gallery's name for an emote, in the phone's language. */
private fun emoteLabel(e: BotEmote): Int = when (e) {
    BotEmote.LOVE -> R.string.emote_love
    BotEmote.SURPRISED -> R.string.emote_surprised
    BotEmote.PROUD -> R.string.emote_proud
    BotEmote.WINK -> R.string.emote_wink
    BotEmote.YAWN -> R.string.emote_yawn
    BotEmote.HAPPY -> R.string.emote_happy
    BotEmote.ANNOYED -> R.string.emote_annoyed
}

@Composable
private fun GalleryCell(label: String, engine: CharacterEngine) {
    Box(Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CharacterView(engine, Modifier.fillMaxWidth().aspectRatio(1f))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
