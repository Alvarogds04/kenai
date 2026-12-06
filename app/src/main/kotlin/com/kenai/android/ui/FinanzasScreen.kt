package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.kenai.android.R
import com.kenai.android.app.AppModel
import com.kenai.android.core.FinanzasConnectOutcome
import com.kenai.android.core.FinanzasField
import com.kenai.android.core.FinanzasPage
import com.kenai.android.core.FinanzasStatus
import com.kenai.android.core.IconKind
import com.kenai.android.core.Spacing
import com.kenai.android.core.StatusPalette
import com.kenai.android.core.TypeScale

/**
 * Ajustes › Finanzas (KN-37 S1, S3, S4; T2): the owner pastes the Cloudflare Access Client-Id and Client-Secret and the device
 * token, the app asks finanzas who it is and ONLY then saves the three sealed in the Keystore. The page says whether a
 * connection exists and what it is connected to, and «Desconectar» removes all three. There is no address field: the address
 * is the constant `FinanzasConnect.DEFAULT_BASE` and no second piece of state can disagree with the credentials (R1-001, L16).
 *
 * Nothing here keeps a secret. The three fields are plain `remember`, so a rotation or the process dying takes them with them
 * ON PURPOSE: they are never put in a saved state, a Bundle, a navigation argument, a log, a message, a description or the
 * clipboard, they are cleared as soon as the connection exists, and the page stops drawing them while it does. The Keystore
 * and the HTTPS call run in [com.kenai.android.core.FinanzasConnect]'s own thread, never here: this only draws its state.
 *
 * **Once there is a connection, this page is the way into the read half** (KN-38 T5/C3b2b, C4a, C4b): one entry per page the
 * build can draw — movimientos, meses, categorías, the plan and the dashboard, with the catalogue's own words and no word typed
 * for them here (L6) — reporting the page the owner tapped through [onOpenPage]. That is now every page of [FinanzasPage], each
 * with its own host behind it, so no tap leads to a page this build cannot draw. The entries are drawn only while
 * [FinanzasStatus.CONNECTED], because without a connection there is no page to read. Which month a page opens on is not this
 * page's business and no clock is read here: the caller decides, and the two pages that choose a month — movimientos and the
 * dashboard (S11) — open on the phone's calendar month at the tap. The plan takes no month at all (L5).
 */
@Composable
fun FinanzasScreen(model: AppModel, onBack: () -> Unit, onOpenPage: (FinanzasPage) -> Unit) {
    val t = tokens()
    val state = model.finanzasState
    // Not secrets, but close to them: the three pasted values live in plain remembers and go with the screen (S1).
    var clientId by remember { mutableStateOf("") }
    var clientSecret by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { model.finanzas.start() }
    // Connected, now or already: the three values are gone from this page for good, and it does not offer them again.
    LaunchedEffect(state.status) {
        if (state.status == FinanzasStatus.CONNECTED) {
            clientId = ""
            clientSecret = ""
            token = ""
        }
    }
    val refused = (state.outcome as? FinanzasConnectOutcome.Refused)?.fields.orEmpty()
    val outcome = state.outcome
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(stringResource(R.string.finanzas_title), onBack) }
        item {
            Panel {
                Row(
                    Modifier.padding(Spacing.INSIDE.dp), horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StateDot(Color(if (state.status == FinanzasStatus.CONNECTED) StatusPalette.ONLINE else t.textFaint))
                    if (state.status != FinanzasStatus.UNKNOWN) Text(
                        statusText(state.status, state.base), Modifier.weight(1f),
                        style = TypeScale.BODY.style(t.text.c()), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                RowDivider()
                // The form is offered ONLY when the store said there is no connection: an UNKNOWN status — before the first
                // answer, or a Keystore that would not answer — draws no form and no Disconnect, because a save from it could
                // replace credentials that are still stored (R4-001).
                when (state.status) {
                    FinanzasStatus.CONNECTED -> PillButton(
                        stringResource(R.string.finanzas_disconnect), { model.finanzas.disconnect() },
                        Modifier.fillMaxWidth().padding(Spacing.INSIDE.dp), PillKind.DANGER, enabled = !state.busy,
                    )
                    FinanzasStatus.ABSENT -> Column(Modifier.padding(bottom = Spacing.INSIDE.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(
                            stringResource(R.string.finanzas_client_id), clientId, { clientId = it },
                            KeyboardType.Password, FinanzasField.CLIENT_ID in refused, secret = true,
                        )
                        Field(
                            stringResource(R.string.finanzas_client_secret), clientSecret, { clientSecret = it },
                            KeyboardType.Password, FinanzasField.CLIENT_SECRET in refused, secret = true,
                        )
                        Field(
                            stringResource(R.string.finanzas_token), token, { token = it },
                            KeyboardType.Password, FinanzasField.TOKEN in refused, secret = true,
                        )
                        PillButton(
                            stringResource(R.string.finanzas_connect),
                            { model.finanzas.connect(clientId, clientSecret, token) },
                            Modifier.fillMaxWidth().padding(horizontal = Spacing.INSIDE.dp), PillKind.PRIMARY, enabled = !state.busy,
                        )
                    }
                    FinanzasStatus.UNKNOWN -> Unit
                }
            }
        }
        if (outcome != null) item {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(resultText(outcome), style = TypeScale.SECONDARY.style((if (failed(outcome)) t.danger else t.text).c()))
                when (outcome) {
                    // The documented remedy for a Keystore key this app keeps but the platform refuses (R1-002/D1): disconnect
                    // removes the alias, and the next save generates a fresh key with which the three values can be kept.
                    FinanzasConnectOutcome.NotSaved -> PillButton(
                        stringResource(R.string.finanzas_reconnect), { model.finanzas.disconnect() }, enabled = !state.busy,
                    )
                    FinanzasConnectOutcome.DeleteFailed -> PillButton(
                        stringResource(R.string.result_retry), { model.finanzas.disconnect() }, enabled = !state.busy,
                    )
                    // R4-001: the store would not say whether a connection exists, so the page asks it again instead of guessing.
                    FinanzasConnectOutcome.StatusUnavailable -> PillButton(
                        stringResource(R.string.result_retry), { model.finanzas.start() }, enabled = !state.busy,
                    )
                    else -> Unit
                }
            }
        }
        // C3b2b, C4a and C4b: one page per row, one tap each, and only with a connection — without one there is nothing to
        // read and no page to open. Each row says the catalogue's own name and nothing else: no count, no figure, no word
        // typed here (L6), and the plan's and the dashboard's rows are the very same kind of row as the list pages'.
        if (state.status == FinanzasStatus.CONNECTED) item {
            Panel {
                PageRow(R.string.finanzas_page_movimientos, FinanzasPage.MOVIMIENTOS, onOpenPage)
                RowDivider()
                PageRow(R.string.finanzas_page_meses, FinanzasPage.MESES, onOpenPage)
                RowDivider()
                PageRow(R.string.finanzas_page_categorias, FinanzasPage.CATEGORIAS, onOpenPage)
                RowDivider()
                PageRow(R.string.finanzas_page_plan, FinanzasPage.PLAN, onOpenPage)
                RowDivider()
                PageRow(R.string.finanzas_page_dashboard, FinanzasPage.DASHBOARD, onOpenPage)
            }
        }
    }
}

/** One page of the read half, as a row of the connect page: its own catalogue word and the chevron of a link, like Ajustes'. */
@Composable
private fun PageRow(label: Int, page: FinanzasPage, onOpenPage: (FinanzasPage) -> Unit) {
    ListRow(stringResource(label), onClick = { onOpenPage(page) }, trailing = { KenaiIcon(IconKind.CHEVRON, tint = tokens().textDim.c(), size = 20.dp) })
}

/** «Conectado a …» or «Sin conexión configurada»: whether a connection exists, and the address a connection uses. */
@Composable
private fun statusText(status: FinanzasStatus, base: String): String = when (status) {
    FinanzasStatus.CONNECTED -> stringResource(R.string.finanzas_status_connected, base)
    FinanzasStatus.ABSENT -> stringResource(R.string.finanzas_status_absent)
    FinanzasStatus.UNKNOWN -> ""
}

/** The one sentence an answer gets; a refusal of a field has its own generic one, and never says which character or how long. */
@Composable
private fun resultText(outcome: FinanzasConnectOutcome): String = when (outcome) {
    is FinanzasConnectOutcome.Connected -> stringResource(R.string.finanzas_result_connected)
    FinanzasConnectOutcome.AccessNotAuthorised -> stringResource(R.string.finanzas_result_access)
    FinanzasConnectOutcome.NotRecognised -> stringResource(R.string.finanzas_result_token)
    FinanzasConnectOutcome.Offline -> stringResource(R.string.finanzas_result_offline)
    is FinanzasConnectOutcome.Busy -> stringResource(R.string.finanzas_result_busy, outcome.waitSeconds)
    FinanzasConnectOutcome.Unreadable -> stringResource(R.string.finanzas_result_unreadable)
    is FinanzasConnectOutcome.Refused -> stringResource(R.string.finanzas_check_field)
    FinanzasConnectOutcome.NotSaved -> stringResource(R.string.finanzas_result_not_saved)
    FinanzasConnectOutcome.Disconnected -> stringResource(R.string.finanzas_result_disconnected)
    FinanzasConnectOutcome.DeleteFailed -> stringResource(R.string.finanzas_result_delete_failed)
    // D-B: the model refuses a second connection by itself, and the sentence is the remedy that follows it.
    FinanzasConnectOutcome.NotAbsent -> stringResource(R.string.finanzas_result_not_absent)
    FinanzasConnectOutcome.StatusUnavailable -> stringResource(R.string.finanzas_status_unavailable)
}

/** What the owner has to look at again: a refusal and a failure are written in the warning colour, a success is not. */
private fun failed(outcome: FinanzasConnectOutcome): Boolean =
    outcome !is FinanzasConnectOutcome.Connected && outcome !is FinanzasConnectOutcome.Disconnected

/**
 * One field of the page. [secret] is what makes the difference: a pasted credential is drawn as dots, typed with the password
 * keyboard, and never autocorrected, suggested or learned by the keyboard — and its refusal is one generic sentence.
 */
@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, keyboard: KeyboardType, refused: Boolean, secret: Boolean) {
    val t = tokens()
    Column(Modifier.padding(horizontal = Spacing.INSIDE.dp)) {
        OutlinedTextField(
            value, onChange, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
            enabled = true,
            label = { Text(label) },
            isError = refused,
            visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard, autoCorrectEnabled = false),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = t.text.c(), unfocusedTextColor = t.text.c(), cursorColor = t.text.c(),
                focusedBorderColor = t.text.c(), unfocusedBorderColor = t.line.c(),
            ),
        )
        if (refused) Text(
            stringResource(R.string.finanzas_check_field), Modifier.padding(top = 4.dp, start = 4.dp),
            style = TypeScale.SECONDARY.style(Color(t.danger)),
        )
    }
}
