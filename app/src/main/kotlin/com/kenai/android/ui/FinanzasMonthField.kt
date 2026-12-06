package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kenai.android.R
import com.kenai.android.core.FinanzasMonth
import com.kenai.android.core.Spacing
import com.kenai.android.core.TypeScale

/**
 * KN-38 T5, C3b1 (S11, Q10, Q11): the ONE control that changes the month a page is about. It is drawn by the pages that choose
 * their month — movimientos now, the dashboard (C4) next — and by no other page, so a page that does not ask for a month cannot
 * carry a field that pretends it does.
 *
 * It draws a text field with the month the page is about and a button, and **it decides nothing**: what the owner types is handed
 * to [onChooseMonth] exactly as it was typed. The month is validated where every other read validates it — in the model, before
 * the call, through `FinanzasMonth.parse` — so a typed «2026-3» comes back as `BadMonth` and the page says so with the sentence
 * it already has (`finanzas_state_bad_month`). Nothing is trimmed, filtered, reformatted, completed or checked here: a field that
 * «fixed» the text could change the month the owner chose, and the answer would then be about a month nobody asked for.
 *
 * The typed text is a **plain** `remember` keyed on [month]: a new month handed in re-seeds it, and a rotation or a process death
 * takes it with them on purpose — this text is never saved, never bundled, never passed as a navigation argument and never logged
 * (S8, Q8). The two words it draws are the catalogue's ([R.string.finanzas_month_hint] and [R.string.finanzas_month_choose]), and
 * the field is not a secret: it is typed with an ordinary keyboard, without autocorrect, and with no password treatment.
 */
@Composable
fun FinanzasMonthField(month: FinanzasMonth?, onChooseMonth: (String) -> Unit) {
    val t = tokens()
    // Plain remember on purpose: the month handed in is the only thing that re-seeds it, and nothing of it is saved anywhere.
    var typed by remember(month) { mutableStateOf(month?.value.orEmpty()) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.SCALE[0].dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.GAP.dp), verticalAlignment = Alignment.Bottom,
    ) {
        OutlinedTextField(
            typed, { typed = it }, Modifier.fillMaxWidth().weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp),
            label = { Text(stringResource(R.string.finanzas_month_hint)) },
            // An ordinary keyboard with no autocorrect and no suggestions: the two things that would edit the month behind the
            // owner's back, exactly as the connect page's fields turn them off for the credentials.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false),
            textStyle = TypeScale.BODY.style(t.text.c()),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = t.text.c(), unfocusedTextColor = t.text.c(), cursorColor = t.text.c(),
                focusedBorderColor = t.text.c(), unfocusedBorderColor = t.line.c(),
            ),
        )
        // The typed text goes over as it is: the model validates it, and a refusal is the view's own sentence.
        PillButton(stringResource(R.string.finanzas_month_choose), { onChooseMonth(typed) })
    }
}
