package com.kenai.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.kenai.android.core.IconKind
import com.kenai.android.core.ChatConversationOption
import com.kenai.android.core.ChatDrawer
import com.kenai.android.core.ChatGroup
import com.kenai.android.core.ChatHeader
import com.kenai.android.core.ChatHeaderAction
import com.kenai.android.core.ChatHeaderPlan
import com.kenai.android.core.DrawerFooter
import com.kenai.android.core.IslandSurface
import com.kenai.android.core.MotionSpec
import com.kenai.android.core.Spacing
import com.kenai.android.core.TypeScale
import java.time.ZoneId
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.kenai.android.R
import com.kenai.android.app.AppModel
import com.kenai.android.core.ChatActions
import com.kenai.android.core.ChatAgain
import com.kenai.android.core.ChatComposer
import com.kenai.android.core.ChatDrafts
import com.kenai.android.core.ChatMessage
import com.kenai.android.core.ChatRetry
import com.kenai.android.core.ChatReasons
import com.kenai.android.core.ChatRowPlan
import com.kenai.android.core.ChatOffline
import com.kenai.android.core.ChatTab
import com.kenai.android.core.ChatTabState
import com.kenai.android.core.DrawerActions
import com.kenai.android.core.Screen
import com.kenai.android.character.BotState
import com.kenai.android.character.CharacterEngine
import com.kenai.android.character.CharacterView
import com.kenai.android.core.ChatRole
import com.kenai.android.core.ChatSession
import com.kenai.android.core.ChatStatus
import com.kenai.android.core.ChatTextSize
import com.kenai.android.core.ComposerHint
import com.kenai.android.core.ComposerNote
import com.kenai.android.core.MarkdownLite
import com.kenai.android.core.MdBlock
import com.kenai.android.core.MdSpan
import com.kenai.android.core.MessageAction
import com.kenai.android.link.Protocol

/** The words for a code the computer (or this app) gives when an answer did not complete. */
@Composable
private fun reasonText(code: String?): String = stringResource(
    when (ChatReasons.key(code)) {
        "off" -> R.string.chat_err_off
        "not_allowed" -> R.string.chat_err_not_allowed
        "busy" -> R.string.chat_err_busy
        "rate" -> R.string.chat_err_rate
        "too_long" -> R.string.chat_err_too_long
        "empty" -> R.string.chat_err_empty
        "no_key" -> R.string.chat_err_no_key
        "unreachable" -> R.string.chat_err_unreachable
        "auth" -> R.string.chat_err_auth
        "provider" -> R.string.chat_err_provider
        "canceled" -> R.string.chat_err_canceled
        "connection" -> R.string.chat_err_connection
        "interrupted" -> R.string.chat_err_interrupted
        else -> R.string.chat_err_internal
    },
)

internal fun chatStateTitle(state: ChatTabState): Int = when (state) {
    ChatTabState.NOT_PAIRED -> R.string.chat_off_not_paired_title
    ChatTabState.NOT_CONNECTED -> R.string.chat_off_offline_title
    ChatTabState.CHAT_OFF -> R.string.chat_off_title
    ChatTabState.NO_MODELS -> R.string.chat_nomodel_title
    ChatTabState.READY -> R.string.chat_title
}

internal fun chatStateBody(state: ChatTabState): Int = when (state) {
    ChatTabState.NOT_PAIRED -> R.string.chat_off_not_paired_body
    ChatTabState.NOT_CONNECTED -> R.string.chat_off_offline_body
    ChatTabState.CHAT_OFF, ChatTabState.NO_MODELS -> R.string.chat_off_hint
    ChatTabState.READY -> R.string.chat_title
}

/**
 * KN-20 S1: the chat's one header. Every state draws it — the empty screen of a phone with nothing to chat with, and the
 * chat itself, ready, offline or with the engine down — so the five screens cannot drift apart again. Which action it
 * offers, whether that action answers and whether the pill is drawn is [ChatHeader.plan]'s call (behaviour-tested in
 * `ChatHeaderPlanTest`); «Conversaciones» is an icon whose words live in its contentDescription, as the artboards draw it,
 * and the model pill sits here rather than in the composer.
 */
@Composable
private fun ChatTopBar(model: AppModel, plan: ChatHeaderPlan, onConversations: () -> Unit, onClear: () -> Unit) {
    val t = tokens()
    ScreenTitle(
        stringResource(R.string.chat_title), null,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // The pill is in the header of every state, as artboards 10-14 draw it; with the link down it reads
                // «Model: —» and is not tappable, because the phone holds no model to pick (ChatHeader.plan).
                if (plan.modelPill) ModelChip(model)
                when (plan.action) {
                    // The artboards' `list` glyph with the words in the contentDescription: the header offers the
                    // conversations by icon, never by a word.
                    ChatHeaderAction.CONVERSATIONS -> {
                        val words = stringResource(R.string.chat_conversations)
                        Box(
                            Modifier.size(Spacing.MIN_TOUCH.dp).clip(CircleShape)
                                .clickable(enabled = plan.actionEnabled, role = Role.Button, onClick = onConversations)
                                .semantics { contentDescription = words },
                            contentAlignment = Alignment.Center,
                        ) { KenaiIcon(IconKind.LIST, tint = t.textDim.c(), size = 22.dp) }
                    }
                    // A desktop of 0.1 keeps Clear, whose sentence is true there (DESIGN Q3).
                    ChatHeaderAction.CLEAR -> Text(
                        stringResource(R.string.chat_clear),
                        Modifier.heightIn(min = Spacing.MIN_TOUCH.dp).clickable(enabled = plan.actionEnabled, role = Role.Button) { onClear() }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        style = TypeScale.LABEL.style(t.textDim.c()), maxLines = 1,
                    )
                    ChatHeaderAction.NONE -> {}
                }
            }
        },
    )
}

/** The Chat tab with nothing to chat with: a sleeping Kenai, what is wrong in plain words, and the one button that helps (if any). */
@Composable
private fun ChatEmpty(model: AppModel, state: ChatTabState, plan: ChatHeaderPlan, onHome: () -> Unit, onSettings: () -> Unit) {
    val t = tokens()
    val engine = remember { CharacterEngine({ android.os.SystemClock.elapsedRealtimeNanos() / 1e6 }).apply { setState(BotState.SLEEPING, force = true) } }
    Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) {
        // The same header as the chat itself; this state's plan has no action, so there is nothing to call.
        ChatTopBar(model, plan, onConversations = {}, onClear = {})
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            CharacterView(engine, Modifier.size(120.dp))
            Text(
                stringResource(chatStateTitle(state)), Modifier.padding(top = 16.dp),
                style = TypeScale.TITLE.style(t.text.c()).copy(textAlign = TextAlign.Center),
            )
            Text(
                stringResource(chatStateBody(state)), Modifier.padding(top = 8.dp, bottom = 20.dp),
                style = TypeScale.BODY.style(t.textDim.c()).copy(textAlign = TextAlign.Center),
            )
            when (ChatTab.action(state)) {
                Screen.HOME -> PillButton(stringResource(R.string.chat_go_pair), onHome, Modifier.fillMaxWidth(), PillKind.PRIMARY)
                Screen.SETTINGS -> PillButton(stringResource(R.string.chat_go_settings), onSettings, Modifier.fillMaxWidth(), PillKind.PRIMARY)
                else -> {}
            }
        }
    }
}

/**
 * Chat with the computer's AI providers: your messages on the right, the answers as Markdown (headings, lists, tables,
 * code, http(s) links that ask before opening), three dots while waiting, copy / copy code / share as icons on each finished
 * message, ask again and edit beside them, a draft kept per conversation, a search over the conversations the phone holds, the
 * model in the header above the list and the composer below it. The computer's API key is used on the computer; this screen
 * only ever has text.
 */
@Composable
fun ChatScreen(model: AppModel, onHome: () -> Unit, onSettings: () -> Unit) {
    // One unsent draft per conversation: switching conversations (or leaving the tab) does not lose what was typed.
    // All of them survive a rotation or the process dying, not only the one of the single chat.
    val drafts = rememberSaveable(saver = androidx.compose.runtime.saveable.Saver<ChatDrafts, List<String>>(
        save = { it.save() }, restore = { ChatDrafts.restore(it) },
    )) { ChatDrafts() }
    var text by remember(model.chatOpenId) { mutableStateOf(drafts.get(model.chatOpenId)) }
    var refusal by remember { mutableStateOf<ChatSession.Refusal?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    // KN-20 S2: open/closed and the search of the drawer, which is ChatDrawer's own state so the screen never decides it.
    var drawer by remember { mutableStateOf(ChatDrawer.State()) }
    var deleteTarget by remember { mutableStateOf<ChatConversationOption?>(null) }
    val listState = rememberLazyListState()
    val messages = model.chatMessages
    // KN-20 S5: the size the user chose for the chat's text, read once here and handed to every surface that draws the
    // conversation's text (the bubble and the Markdown), so one choice moves all of it at once and none keeps a size of its own.
    val chatText = model.settings.chatTextSize

    LaunchedEffect(Unit) { model.chatRefreshModels(); model.chatRefreshConversations() }
    // Follow the answer as it grows.
    val lastLength = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastLength) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.size - 1)
    }

    val tabState = model.chatTabState
    // KN-47: the state, not the phone's cache, decides whose words the reason above a cached conversation uses, so a stale
    // list cannot blame the engine while the link is up.
    val engineDown = ChatOffline.saysEngineDown(tabState, model.chatHasConversations)
    // The header's shape, decided once for every state of this screen (behaviour-tested in ChatTabTest).
    val headerPlan = ChatHeader.plan(tabState, model.chatHasConversations, messages.isNotEmpty())
    // Nothing to chat with and nothing to read: say why, calmly, with the one thing to do about it. With the engine's
    // list on the phone there is always something to read, so the copy of the chat is shown instead (KN-01 AC-2).
    if (tabState != ChatTabState.READY && !model.chatHasConversations && messages.isEmpty()) {
        ChatEmpty(model, tabState, headerPlan, onHome, onSettings)
        return
    }

    Column(Modifier.fillMaxSize().padding(horizontal = Gutter)) {
        // Where it may open is the rule's too: the drawer exists only where the header's action is the list (ChatDrawer.opensOn).
        ChatTopBar(
            model, headerPlan,
            onConversations = { if (ChatDrawer.opensOn(headerPlan.action)) drawer = drawer.opened() },
            onClear = { confirmClear = true },
        )
        if (!model.chatAvailable) {
            // The conversation stays readable; the reason sits above it, in the engine's own words when it has one.
            Panel(Modifier.padding(vertical = 4.dp)) {
                Column(Modifier.padding(Gutter), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(if (engineDown) R.string.chat_engine_down_title else chatStateTitle(tabState)),
                        style = TypeScale.HEADLINE.style(tokens().text.c()),
                    )
                    Text(
                        stringResource(if (engineDown) R.string.chat_engine_down_body else chatStateBody(tabState)),
                        style = TypeScale.SECONDARY.style(tokens().textDim.c()),
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty()) {
                Text(
                    stringResource(R.string.chat_empty), Modifier.align(Alignment.Center).padding(Gutter),
                    style = TypeScale.BODY.style(tokens().textDim.c()).copy(textAlign = TextAlign.Center),
                )
            } else {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(MessageGap)) {
                    items(messages, key = { it.id }) { m ->
                        // One root: a lazy item with several roots stacks them like a Box, so they would overlap.
                        Column(Modifier.fillMaxWidth()) {
                            Bubble(m, chatText)
                            val plan = ChatRowPlan.of(m, messages, canSend = model.chatAvailable && !model.chatBusy)
                            plan.askAgain?.let { again ->
                                // Not a rewrite: the protocol has no frame for that, so this asks the same question as a new turn.
                                Text(
                                    stringResource(R.string.chat_ask_again),
                                    Modifier.heightIn(min = Spacing.MIN_TOUCH.dp).clickable(role = Role.Button) { refusal = model.chatSend(again) }
                                        .padding(horizontal = 8.dp, vertical = 14.dp),
                                    style = TypeScale.LABEL.style(tokens().textDim.c()),
                                )
                            }
                            if (plan.edit) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Text(
                                        stringResource(R.string.chat_edit),
                                        Modifier.heightIn(min = Spacing.MIN_TOUCH.dp)
                                            .clickable(role = Role.Button) {
                                                // Never throws away what is being typed: the message is added below it.
                                                text = ChatComposer.accepted(ChatAgain.editDraft(text, m), Protocol.CHAT_MAX_TEXT)
                                                drafts.set(model.chatOpenId, text); refusal = null
                                            }
                                            .padding(horizontal = 8.dp, vertical = 14.dp),
                                        style = TypeScale.LABEL.style(tokens().textDim.c()),
                                    )
                                }
                            }
                            plan.retry?.let { retry ->
                                Text(
                                    stringResource(R.string.chat_retry),
                                    Modifier.heightIn(min = Spacing.MIN_TOUCH.dp).clickable(role = Role.Button) { refusal = model.chatSend(retry) }
                                        .padding(horizontal = 8.dp, vertical = 14.dp),
                                    style = TypeScale.LABEL.style(tokens().send.c()),
                                )
                            }
                        }
                    }
                }
            }
        }
        Composer(
            model, text, refusal,
            onText = { text = it; refusal = null; drafts.set(model.chatOpenId, it) },
            onSend = {
                val why = model.chatSend(text)
                // Only a turn that really started empties the draft: a refusal keeps the words for when the link is back.
                val kept = ChatComposer.draftAfterSend(text, sent = why == null)
                text = kept; refusal = why; drafts.set(model.chatOpenId, kept)
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.chat_clear_title)) },
            text = { Text(stringResource(R.string.chat_clear_body)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; model.chatClear() }) {
                    Text(stringResource(R.string.chat_clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    // Deleting is the one destructive thing the phone can ask the engine to do (DESIGN Q3), and it says so.
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.chat_conversations_delete_title)) },
            text = { Text(stringResource(R.string.chat_conversations_delete_body)) },
            confirmButton = {
                TextButton(onClick = { deleteTarget = null; model.chatDeleteConversation(target.id) }) {
                    Text(stringResource(R.string.chat_conversations_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    if (drawer.open) {
        ConversationsDrawer(
            model, drawer,
            onSearch = { drawer = drawer.searched(it) },
            onClose = { drawer = drawer.closed() },
            onNew = { model.chatNewConversation(); drawer = drawer.closed() },
            onOpen = { model.chatOpenConversation(it); drawer = drawer.closed() },
            onDelete = { deleteTarget = it },
            onSettings = onSettings,
            // S3: the long press's own state, and the title, which stays on this phone (AppModel.chatRenameConversation).
            onDrawer = { drawer = it },
            onRename = { id, title -> model.chatRenameConversation(id, title) },
        )
    }
}

/** The label of a date group (artboard 10), mapped from the rule's key: the only thing the ui adds to [ChatDrawer]. */
internal fun chatGroupLabel(group: ChatGroup): Int = when (group) {
    ChatGroup.TODAY -> R.string.chat_drawer_today
    ChatGroup.YESTERDAY -> R.string.chat_drawer_yesterday
    ChatGroup.LAST_7_DAYS -> R.string.chat_drawer_last7
    ChatGroup.OLDER -> R.string.chat_drawer_older
}

/**
 * KN-20 S2 and S3 (artboard 10): the conversations as a drawer that enters from the left, opened by the header's one action. It
 * paints what [ChatDrawer] and [com.kenai.android.core.ChatTitles] decide — when it is open, the four date groups of the phone's
 * calendar, the search over what the phone holds, the row the engine has open, whether a row may be deleted, what a long press
 * offers and what a title is — and decides nothing of its own.
 *
 * It replaces the sheet it grew out of, so this screen has one list and not two, and it carries the artboard's menu: keeping a
 * row pressed opens rename and delete in place, with the confirmation delete always asked.
 */
@Composable
private fun ConversationsDrawer(
    model: AppModel,
    state: ChatDrawer.State,
    onSearch: (String) -> Unit,
    onClose: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (ChatConversationOption) -> Unit,
    onSettings: () -> Unit,
    // S3: the menu and the rename are the drawer's own state (ChatDrawer.State) and the title is the phone's own store, so the
    // screen only names the event: a long press, a keystroke, a title kept or given up.
    onDrawer: (ChatDrawer.State) -> Unit,
    onRename: (String, String) -> Unit,
) {
    BackHandler(onBack = onClose)
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    // What is drawn and searched: the engine's rows with this phone's titles for the computer in force laid over them, which
    // is the model's own rule (AppModel.chatTitledConversations -> ChatTitles.applied) and not something decided here.
    val all = model.chatTitledConversations
    // What the open conversation shows is part of the key, so a conversation that gains a message is searched anew; a
    // keystroke only looks words up in the index the rule built.
    val onScreen = model.chatMessages
    val groups = remember(all, onScreen, state.open, state.query) {
        state.rows(all, model.chatCachedMessages(), System.currentTimeMillis(), ZoneId.systemDefault())
    }
    // The row the drawer paints as active (artboard 10). The row a delete may be asked about is another question: it
    // is the engine's own open conversation (model.chatOpenId), because while a turn runs the list holds its flag back
    // (ChatConversations.onList), so the two can differ (ChatDrawerTest).
    val highlighted = remember(all) { ChatDrawer.selected(all) }
    // TalkBack announces the pane the drawer is, in the catalogue's words (artboard 10 labels the aside «Conversaciones»).
    val pane = stringResource(R.string.chat_conversations)
    Box(Modifier.fillMaxSize()) {
        // Tapping beside the drawer closes it, like Back; the scrim never lets a tap reach the chat behind it.
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        )
        AnimatedVisibility(
            visible = shown, modifier = Modifier.align(Alignment.CenterStart),
            enter = if (reducedMotion()) fadeIn(tween(MotionSpec.REDUCED_MS))
            else slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 420f)) { -it } + fadeIn(),
        ) {
            // Artboard 10 draws the panel near-black in both themes, so its content is composed dark: every token read
            // inside here resolves to its dark value, and the title, the group labels, the footer, the ✕ and the search
            // stay readable on the light theme too (the sheet this drawer replaces did the same).
            AlwaysDark {
                val t = tokens()
                val dim = t.textDim.c()
                val shape = RoundedCornerShape(topEnd = 20.dp)
                Column(
                    Modifier.fillMaxHeight().width(292.dp).clip(shape).background(Color(IslandSurface.HERO))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
                        .semantics { paneTitle = pane }
                        // A tap on the panel's own body — its title, its paddings, its divider — must never reach the scrim
                        // behind it and close the drawer under the finger (BottomSheetHost keeps its own the same way).
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(vertical = 8.dp),
                ) {
                    // The drawer's own title and the icon that closes it (artboard 10's «Chats» and its ✕).
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.chat_drawer_title), Modifier.weight(1f),
                            style = TypeScale.TITLE.style(t.text.c()), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        val close = stringResource(R.string.chat_conversations_close)
                        Box(
                            Modifier.size(Spacing.MIN_TOUCH.dp).clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onClose)
                                .semantics { contentDescription = close },
                            contentAlignment = Alignment.Center,
                        ) { KenaiIcon(IconKind.CLOSE, tint = dim, size = 20.dp) }
                    }
                    PillButton(
                        stringResource(R.string.chat_drawer_new), onNew,
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        kind = PillKind.PRIMARY, enabled = model.chatAvailable, onDark = true,
                    )
                    // The search is always here, as artboard 10 draws it, not only once the list grows past three rows.
                    OutlinedTextField(
                        value = state.query, onValueChange = onSearch, singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        placeholder = { Text(stringResource(R.string.chat_search_hint), color = t.textFaint.c()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(IslandSurface.TEXT), unfocusedTextColor = Color(IslandSurface.TEXT),
                            cursorColor = Color(IslandSurface.TEXT),
                            focusedContainerColor = t.panel2.c(), unfocusedContainerColor = t.panel2.c(),
                            focusedBorderColor = dim, unfocusedBorderColor = dim.copy(alpha = 0.4f),
                        ),
                    )
                    if (groups.isEmpty() && state.query.isNotBlank()) {
                        Text(
                            stringResource(R.string.chat_search_none), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = TypeScale.SECONDARY.style(dim),
                        )
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
                        for (g in groups) {
                            item(key = "group-${g.group}") {
                                Text(
                                    stringResource(chatGroupLabel(g.group)),
                                    Modifier.fillMaxWidth().padding(start = 8.dp, top = 10.dp, bottom = 2.dp),
                                    style = TypeScale.LABEL.style(t.textFaint.c()), maxLines = 1,
                                )
                            }
                            items(g.rows, key = { it.id }) { c ->
                                // What this row may offer: rename never leaves the phone, delete is the engine's own frame, offered
                                // only where it can arrive, and never on the conversation that is still answering — judged on the
                                // engine's own open id and not on the highlighted row (ChatDrawer.actions, ChatDrawerTest).
                                // m5: a new title needs a computer to belong to, so rename is gated by model.chatKeepsTitles exactly as
                                // delete is gated by what the engine can do.
                                val actions = ChatDrawer.actions(
                                    c.id, model.chatOpenId, model.chatBusy, model.chatAvailable, model.chatKeepsTitles,
                                )
                                if (state.renaming == c.id) {
                                    // S3: the row itself becomes the field that renames it, in place and with no dialog.
                                    RenameRow(
                                        draft = state.draft,
                                        onDraft = { onDrawer(state.drafted(it)) },
                                        onDone = { onRename(c.id, state.draft); onDrawer(state.doneRenaming()) },
                                        onCancel = { onDrawer(state.doneRenaming()) },
                                    )
                                } else {
                                    DrawerRow(
                                        c, active = c.id == highlighted, actions = actions,
                                        menuOpen = state.menuFor == c.id,
                                        onOpen = { model.chatOpenConversation(c.id); onClose() },
                                        onLongPress = { onDrawer(state.menuOn(c.id)) },
                                        onMenuDismiss = { onDrawer(state.menuOn(null)) },
                                        onRename = { onDrawer(state.renamingFrom(c.id, c.title)) },
                                        // The menu closes before the confirmation opens, so cancelling it does not leave a
                                        // menu behind on a row the user has moved on from.
                                        onDelete = { onDrawer(state.menuOn(null)); onDelete(c) },
                                    )
                                }
                            }
                        }
                    }
                    RowDivider()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        for (row in ChatDrawer.footer()) {
                            val go: () -> Unit = { if (ChatDrawer.target(row) == Screen.SETTINGS) onSettings() }
                            when (row) {
                                DrawerFooter.SETTINGS -> {
                                    val words = stringResource(R.string.settings_title)
                                    Text(
                                        words,
                                        Modifier.fillMaxWidth().heightIn(min = Spacing.MIN_TOUCH.dp).clip(RoundedCornerShape(9.dp))
                                            .clickable(role = Role.Button) { go() }.padding(horizontal = 8.dp, vertical = 14.dp)
                                            .semantics { contentDescription = words },
                                        style = TypeScale.BODY.style(dim), maxLines = 1,
                                    )
                                }
                                // The phone holds no name of the user's: the identity it can name is the paired computer.
                                DrawerFooter.PROFILE -> {
                                    val name = ChatDrawer.identity(model.desktopName)
                                    val shownName = name ?: stringResource(R.string.chat_drawer_no_computer)
                                    val words = stringResource(R.string.chat_drawer_profile, shownName)
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = Spacing.MIN_TOUCH.dp).clip(RoundedCornerShape(9.dp))
                                            .clickable(role = Role.Button) { go() }.semantics { contentDescription = words }
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            shownName, Modifier.weight(1f), style = TypeScale.BODY.style(t.text.c()),
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(Modifier.size(24.dp).clip(CircleShape).background(t.panel2.c()), contentAlignment = Alignment.Center) {
                                            Text(ChatDrawer.initial(name), style = TypeScale.LABEL.style(t.text.c()), maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One row of the drawer: its title on one line with an ellipsis, highlighted while it is the conversation the engine has open,
 * and — on that one only, as artboard 10 draws it — the chevron that says its menu is there. Keeping the row pressed opens
 * that menu in place: «Renombrar», which is this phone's own and always offered, and «Borrar», which is the engine's frame and
 * is offered where the rule allows it. A tap opens the conversation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerRow(
    c: ChatConversationOption,
    active: Boolean,
    actions: DrawerActions,
    menuOpen: Boolean,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onMenuDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val t = tokens()
    val title = c.title.ifBlank { stringResource(R.string.chat_conversations_new) }
    val activeWords = stringResource(R.string.chat_drawer_active)
    val optionsWords = stringResource(R.string.chat_drawer_options)
    val renameWords = stringResource(R.string.chat_drawer_rename)
    val renameRowWords = stringResource(R.string.chat_drawer_rename_row, title)
    val deleteRowWords = stringResource(R.string.chat_drawer_delete_row, title)
    // What TalkBack says a long press will do, before the user keeps the row pressed.
    val holdWords = stringResource(R.string.chat_drawer_row_hold)
    Box {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Spacing.MIN_TOUCH.dp).clip(RoundedCornerShape(9.dp))
                .background(if (active) t.panel2.c() else Color.Transparent)
                .then(if (active) Modifier.semantics { stateDescription = activeWords } else Modifier)
                .combinedClickable(
                    role = Role.Button, onClick = onOpen,
                    onLongClickLabel = holdWords, onLongClick = onLongPress,
                )
                .padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title, Modifier.weight(1f).padding(vertical = 12.dp),
                style = TypeScale.BODY.style((if (active) t.text else t.textDim).c())
                    .copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (active) {
                Box(Modifier.size(24.dp).semantics { contentDescription = optionsWords }, contentAlignment = Alignment.Center) {
                    KenaiIcon(IconKind.CHEVRON, tint = t.textDim.c(), size = 16.dp)
                }
            }
        }
        // The menu is a popup, so it takes the panel's own colour instead of the theme's: inside the dark drawer on the light
        // theme a themed surface would put near-white words on a near-white menu (the drawer's B1, one layer out).
        DropdownMenu(
            expanded = menuOpen, onDismissRequest = onMenuDismiss,
            shape = RoundedCornerShape(12.dp),
            containerColor = t.panel2.c(),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        ) {
            DropdownMenuItem(
                text = { Text(renameWords, Modifier.alpha(if (actions.rename) 1f else 0.4f), style = TypeScale.BODY.style(t.text.c())) },
                modifier = Modifier.semantics { contentDescription = renameRowWords },
                // Dimmed rather than absent where no computer can keep a title: the menu does not move under the finger.
                enabled = actions.rename,
                onClick = onRename,
            )
            val delete = stringResource(R.string.chat_conversations_delete)
            DropdownMenuItem(
                text = { Text(delete, Modifier.alpha(if (actions.delete) 1f else 0.4f), style = TypeScale.BODY.style(t.danger.c())) },
                modifier = Modifier.semantics { contentDescription = deleteRowWords },
                enabled = actions.delete,
                onClick = onDelete,
            )
        }
    }
}

/**
 * S3, artboard 10: a kept-pressed row becomes the field that renames it, in place and without a dialog. The ✕ gives it up and
 * the ✓ (or the keyboard's Done) keeps it. What a title is — one line, trimmed, capped, and blank giving the conversation back
 * the engine's own — is the store's rule and not this field's ([com.kenai.android.core.ChatTitles]).
 */
@Composable
private fun RenameRow(draft: String, onDraft: (String) -> Unit, onDone: () -> Unit, onCancel: () -> Unit) {
    val t = tokens()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val hint = stringResource(R.string.chat_drawer_rename_hint)
    val keep = stringResource(R.string.chat_drawer_rename_done)
    val giveUp = stringResource(R.string.action_cancel)
    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.MIN_TOUCH.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = draft, onValueChange = onDraft, singleLine = true,
            modifier = Modifier.weight(1f).focusRequester(focus),
            placeholder = { Text(hint, color = t.textFaint.c()) },
            shape = RoundedCornerShape(12.dp),
            textStyle = TypeScale.BODY.style(t.text.c()),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(IslandSurface.TEXT), unfocusedTextColor = Color(IslandSurface.TEXT),
                cursorColor = Color(IslandSurface.TEXT),
                focusedContainerColor = t.panel2.c(), unfocusedContainerColor = t.panel2.c(),
                focusedBorderColor = t.textDim.c(), unfocusedBorderColor = t.textDim.c().copy(alpha = 0.4f),
            ),
        )
        Box(
            Modifier.size(Spacing.MIN_TOUCH.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onDone)
                .semantics { contentDescription = keep },
            contentAlignment = Alignment.Center,
        ) { KenaiIcon(IconKind.CHECK, tint = t.send.c(), size = 20.dp) }
        Box(
            Modifier.size(Spacing.MIN_TOUCH.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onCancel)
                .semantics { contentDescription = giveUp },
            contentAlignment = Alignment.Center,
        ) { KenaiIcon(IconKind.CLOSE, tint = t.textDim.c(), size = 20.dp) }
    }
}

/** KN-03: the artboard's 6dp between messages — tighter than the shared [Gap] (12dp), so it is the chat's own, not the scale's. */
private val MessageGap = 6.dp

@Composable
private fun Bubble(m: ChatMessage, size: ChatTextSize) {
    if (m.role == ChatRole.USER) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            SelectionContainer {
                Text(
                    m.text,
                    Modifier.widthIn(max = 300.dp)
                        // KN-03: Koda's bubble — radius 12/12/4/12 with the small 4dp corner at the bottom-end (bottom-right
                        // in LTR, like Koda's CSS `12px 12px 4px 12px`), its translucent `--bubble` fill, the 8/12 padding.
                        .clip(RoundedCornerShape(12.dp, 12.dp, 4.dp, 12.dp))
                        .background(tokens().bubble.c())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = size.body.style(tokens().text.c()),
                )
            }
          }
          MessageActions(m)
        }
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (m.text.isEmpty() && m.status == ChatStatus.STREAMING) TypingDots()
        else if (m.text.isNotEmpty()) SelectionContainer { MarkdownText(m.text, size) }
        if (m.status == ChatStatus.FAILED) {
            Text(reasonText(m.reason), style = TypeScale.SECONDARY.style(tokens().danger.c()))
        }
        MessageActions(m)
    }
}

/** The words of one message action (artboard 12 draws only the glyph): the ui's only part of [ChatActions]' rule. */
internal fun messageActionWords(action: MessageAction): Int = when (action) {
    MessageAction.COPY -> R.string.chat_copy
    MessageAction.COPY_CODE -> R.string.chat_copy_code
    MessageAction.SHARE -> R.string.chat_share
}

/** Android's share sheet, or the catalogue's sentence when the phone has no app to share with. */
private fun shareMessage(context: android.content.Context, m: ChatMessage) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, ChatActions.copyText(m))
    try {
        context.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, R.string.chat_no_app, android.widget.Toast.LENGTH_SHORT).show()
    }
}

/**
 * KN-20 S4 (artboard 12): the actions of a finished message, as round icon buttons in its own row — copy, copy the code
 * (only where there is code) and share — each with its words in the `contentDescription` and a full 48 dp target under the
 * 20 dp glyph. Which actions the message offers, in what order, is [ChatActions.actions] and nothing here decides it; selecting
 * is not a button because the text itself is the [SelectionContainer] around it. No text button is left.
 */
@Composable
private fun MessageActions(m: ChatMessage) {
    val actions = ChatActions.actions(m)
    if (actions.isEmpty()) return
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val t = tokens()
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (action in actions) {
            val words = stringResource(messageActionWords(action))
            Box(
                Modifier.size(Spacing.MIN_TOUCH.dp).clip(CircleShape)
                    .clickable(role = Role.Button) {
                        when (action) {
                            MessageAction.COPY -> clipboard.setText(AnnotatedString(ChatActions.copyText(m)))
                            MessageAction.COPY_CODE -> clipboard.setText(AnnotatedString(ChatActions.allCode(m.text)))
                            MessageAction.SHARE -> shareMessage(context, m)
                        }
                    }
                    .semantics { contentDescription = words },
                contentAlignment = Alignment.Center,
            ) { MessageActionIcon(action, tint = t.textDim.c(), size = 20.dp) }
        }
    }
}

/** The three dots of the PC's chat; they only move while this is on screen. */
@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "dots",
    )
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            val on = phase.toInt() == i
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(tokens().textDim.c().copy(alpha = if (on) 1f else 0.35f)),
            )
        }
    }
}

@Composable
private fun MarkdownText(text: String, size: ChatTextSize) {
    val blocks = remember(text) { MarkdownLite.parse(text) }
    val t = tokens()
    val code = t.panel2.c()
    // One token for the chat's text (KN-20 S5): the body every block reads and the code step its code reads, one sp below it.
    val body = size.body.style(t.text.c())
    val codeStyle = size.code.style(t.text.c()).copy(fontFamily = FontFamily.Monospace)
    val codeSize = size.code.sizeSp.sp
    val linkColor = t.send.c()
    // A link is never opened by itself: a tap shows the address first and opens it only on a second, explicit tap.
    var pending by remember { mutableStateOf<String?>(null) }
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val onLink: (String) -> Unit = { if (MarkdownLite.isWebAddress(it)) pending = it }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (b in blocks) {
            when (b) {
                is MdBlock.Para -> Text(styled(b.spans, code, linkColor, onLink, codeSize), style = body)
                is MdBlock.Heading -> Text(styled(b.spans, code, linkColor, onLink, codeSize), style = body.copy(fontWeight = FontWeight.Bold))
                is MdBlock.Bullet -> Row(Modifier.padding(start = (16 * b.depth).dp)) {
                    Text(if (b.depth == 0) "•  " else "◦  ", style = body)
                    Text(styled(b.spans, code, linkColor, onLink, codeSize), Modifier.weight(1f), style = body)
                }
                is MdBlock.Numbered -> Row(Modifier.padding(start = (16 * b.depth).dp)) {
                    Text("${b.number}.  ", style = body)
                    Text(styled(b.spans, code, linkColor, onLink, codeSize), Modifier.weight(1f), style = body)
                }
                is MdBlock.Table -> Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, t.line.c(), RoundedCornerShape(12.dp)),
                ) {
                    TableRow(b.header, code, linkColor, onLink, codeSize, body.copy(fontWeight = FontWeight.Bold), Modifier.background(code))
                    for (r in b.rows) TableRow(r, code, linkColor, onLink, codeSize, body, Modifier)
                }
                is MdBlock.Code -> Text(
                    b.text,
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(code)
                        .border(1.dp, t.line.c(), RoundedCornerShape(12.dp)).padding(12.dp),
                    style = codeStyle,
                )
            }
        }
    }
    pending?.let { target ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.chat_link_title)) },
            text = { Text(target) },
            confirmButton = { TextButton(onClick = {
                pending = null
                try { uri.openUri(MarkdownLite.normalizedAddress(target)) }
                catch (_: IllegalArgumentException) { android.widget.Toast.makeText(context, R.string.chat_no_app, android.widget.Toast.LENGTH_SHORT).show() }
            }) { Text(stringResource(R.string.chat_link_open)) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.chat_link_cancel)) } },
        )
    }
}

@Composable
private fun TableRow(
    cells: List<List<MdSpan>>, codeBackground: Color, linkColor: Color, onLink: (String) -> Unit, codeSize: TextUnit,
    style: androidx.compose.ui.text.TextStyle, modifier: Modifier,
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in cells) Text(styled(c, codeBackground, linkColor, onLink, codeSize), Modifier.weight(1f), style = style)
    }
}

private fun styled(spans: List<MdSpan>, codeBackground: Color, linkColor: Color, onLink: (String) -> Unit, codeSize: TextUnit): AnnotatedString = buildAnnotatedString {
    for (s in spans) {
        val style = SpanStyle(
            // Inline code reads the chat's code step, as the artboards draw it (`.md code`), and the body's size everywhere else.
            fontSize = if (s.code) codeSize else TextUnit.Unspecified,
            fontWeight = if (s.bold) FontWeight.Bold else null,
            fontFamily = if (s.code) FontFamily.Monospace else null,
            background = if (s.code) codeBackground else Color.Unspecified,
        )
        val target = s.link
        if (target != null) {
            val link = androidx.compose.ui.text.LinkAnnotation.Clickable(
                tag = target,
                styles = androidx.compose.ui.text.TextLinkStyles(
                    SpanStyle(color = linkColor, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                ),
                linkInteractionListener = { onLink(target) },
            )
            withLink(link) { withStyle(style) { append(s.text) } }
        } else withStyle(style) { append(s.text) }
    }
}

/**
 * KN-20 S1: the chat's one composer — the field, the circle that sends and the Stop that replaces it — drawn by every state
 * that can show one (the ready chat, the offline copy, the engine-down copy and a cached conversation are the same column).
 * What answers here, what the field hints and what is said underneath is [ChatComposer.plan]'s decision, so this draws and
 * never decides; its words are mapped from the rule's keys, which is the only thing the ui adds.
 */
@Composable
private fun Composer(model: AppModel, text: String, refusal: ChatSession.Refusal?, onText: (String) -> Unit, onSend: () -> Unit) {
    val limit = Protocol.CHAT_MAX_TEXT
    val plan = ChatComposer.plan(model.chatTabState, model.chatBusy, text, limit, refusal)
    val t = tokens()
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                // The field grows past the backend's limit on purpose: the note says so and the user trims their own words.
                value = text, onValueChange = { onText(ChatComposer.accepted(it, limit)) }, modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        when (plan.hint) {
                            ComposerHint.ASK -> stringResource(R.string.chat_placeholder)
                        },
                        color = t.textFaint.c(),
                    )
                },
                maxLines = 4, shape = RoundedCornerShape(26.dp), enabled = plan.fieldEnabled,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = t.panel.c(), unfocusedContainerColor = t.panel.c(), disabledContainerColor = t.panel.c(),
                    focusedBorderColor = t.textDim.c(), unfocusedBorderColor = t.line.c(), disabledBorderColor = t.line.c(),
                    focusedTextColor = t.text.c(), unfocusedTextColor = t.text.c(), cursorColor = t.text.c(),
                ),
            )
            if (plan.stop) {
                PillButton(stringResource(R.string.chat_stop), { model.chatCancel() }, Modifier.height(56.dp))
            } else {
                val send = stringResource(R.string.chat_send)
                Box(
                    Modifier.alpha(if (plan.send) 1f else 0.4f).size(56.dp).clip(CircleShape).background(t.send.c())
                        .clickable(enabled = plan.send, role = Role.Button, onClick = onSend)
                        .semantics { contentDescription = send },
                    contentAlignment = Alignment.Center,
                ) { KenaiIcon(IconKind.SEND, tint = t.onSend.c(), size = 22.dp) }
            }
        }
        val note = when (plan.note) {
            ComposerNote.TOO_LONG -> stringResource(R.string.chat_ref_too_long)
            ComposerNote.NO_MODEL -> stringResource(R.string.chat_ref_no_model)
            ComposerNote.BUSY -> stringResource(R.string.chat_ref_busy)
            ComposerNote.OFFLINE -> stringResource(R.string.chat_ref_offline)
            ComposerNote.COUNT -> stringResource(R.string.chat_count, text.trim().length, limit)
            null -> null
        }
        if (note != null) {
            // The count that approaches the limit is not an error: it is the same dim grey it always was.
            val colour = if (plan.note == ComposerNote.COUNT) t.textDim.c() else t.danger.c()
            Text(note, style = TypeScale.SECONDARY.style(colour))
        }
    }
}

/** The model in the header: tap to pick another of the ones the computer allows. Bounded so a long name cannot eat the title. */
@Composable
private fun ModelChip(model: AppModel) {
    var open by remember { mutableStateOf(false) }
    val models = model.chatModels
    val current = models.firstOrNull { it.id == model.chatModel }
    val t = tokens()
    Box {
        Row(
            Modifier.widthIn(max = 140.dp).heightIn(min = Spacing.MIN_TOUCH.dp).clip(CircleShape).background(t.panel2.c())
                .clickable(enabled = models.size > 1, role = Role.Button) { open = true }.padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.chat_model, current?.label ?: "—"), style = TypeScale.LABEL.style(t.text.c()), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (models.size > 1) KenaiIcon(IconKind.CHEVRON, tint = t.textDim.c(), size = 16.dp, modifier = Modifier.rotate(90f))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (m in models) {
                DropdownMenuItem(
                    text = { Text(m.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = { model.chatSelect(m.id); open = false },
                )
            }
        }
    }
}
