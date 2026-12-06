package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kenai.android.R
import com.kenai.android.core.AbitobotsCard
import com.kenai.android.core.CardActions
import com.kenai.android.core.HoySentence
import com.kenai.android.core.IslandSurface
import com.kenai.android.core.TypeScale
import com.kenai.android.core.approveAtTap
import com.kenai.android.core.rejectAtTap
import com.kenai.android.link.HoyItem
import com.kenai.android.core.HoyRequest

/**
 * KN-43 T4b (S2, S3, S4): the approval card as a bottom sheet, in the app's existing sheet style and over its dark surfaces. It
 * draws the card T4a's policy decided from [row] and nothing else: the tool, the grant's word, the host only when the row carries
 * one (`grant.host`, never a parsed `detail`), and `detail`/`text` exactly as they arrived — plain text, no markdown, no link, no
 * linkify. [CardActions] chooses the buttons; `execute` says «aprobalo en la computadora» and offers Rechazar only.
 *
 * Layer 1 sends nothing: the buttons call the callbacks the Gallery passes in, and each answers the request a tap would build
 * from the row [latest] resolves BY ID at that instant, re-decided there (L6 — [approveAtTap]/[rejectAtTap], null when it is
 * gone or no longer pending); [row] is for drawing only. Nothing here names the link, opens a socket or builds a verb of its own; with no engine there is no answer to draw.
 * The page under the sheet is hidden from screenshots by the activity, from this sheet being open [com.kenai.android.core.SecureScreens].
 */
@Composable
fun AbitobotsApprovalSheet(
    row: HoyItem?,
    latest: (String) -> HoyItem?,
    feedback: String?,
    onApprove: (HoyRequest.Approve?) -> Unit,
    onReject: (HoyRequest.Reject?) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = row ?: return
    val card = AbitobotsCard.cardFor(current) ?: return
    val white = Color(IslandSurface.TEXT)
    val dim = Color(IslandSurface.TEXT_DIM)
    BottomSheetHost(onDismiss) {
        Text(stringResource(R.string.abitobots_card_title), style = TypeScale.SECONDARY.style(dim), maxLines = 1)
        card.tool?.let {
            Text(it, Modifier.padding(top = 2.dp), style = TypeScale.TITLE.style(white), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        grantLabel(card.grant)?.let { Text(it, Modifier.padding(top = 6.dp), style = TypeScale.HEADLINE.style(white), maxLines = 1) }
        // The host is a value of its own only when the card carries one; a read or write grant has none to draw.
        card.host?.let { Text(stringResource(R.string.abitobots_host, it), Modifier.padding(top = 4.dp), style = TypeScale.SECONDARY.style(dim), maxLines = 1) }
        card.detail?.let { Text(it, Modifier.padding(top = 8.dp), style = TypeScale.SECONDARY.style(dim)) }
        card.text?.let { Text(it, Modifier.padding(top = 8.dp), style = TypeScale.BODY.style(white)) }
        when (card.sentence) {
            HoySentence.APPROVE_ON_COMPUTER ->
                Text(stringResource(R.string.abitobots_approve_on_computer), Modifier.padding(top = 10.dp), style = TypeScale.HEADLINE.style(white))
            null -> {}
        }
        feedback?.let { Text(it, Modifier.padding(top = 10.dp), style = TypeScale.LABEL.style(dim)) }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(stringResource(R.string.abitobots_reject), { onReject(rejectAtTap(current.id, latest)) }, Modifier.weight(1f), onDark = true)
            if (card.actions == CardActions.APPROVE_AND_REJECT) {
                PillButton(stringResource(R.string.abitobots_approve), { onApprove(approveAtTap(current.id, latest)) }, Modifier.weight(1f), PillKind.PRIMARY, onDark = true)
            }
        }
    }
}
