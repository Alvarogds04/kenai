package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kenai.android.R
import com.kenai.android.core.Spacing
import com.kenai.android.core.TypeScale

/**
 * Agents, a tab of its own (KN-22 S4, artboards 35 and 44): the engine does not send its agents' details yet, so the
 * screen says exactly that instead of hiding the tab. It reads nothing — no session, no count, no model field — because
 * the phone holds nothing about them until the engine sends it: the real list is KN-23, and this screen invents no row.
 */
@Composable
fun AgentsScreen() {
    val t = tokens()
    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Gap),
    ) {
        item { ScreenTitle(stringResource(R.string.tab_agents), null) }
        item {
            Column(
                Modifier.fillMaxWidth().padding(top = Gap, start = Spacing.INSIDE.dp, end = Spacing.INSIDE.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.agents_empty_title),
                    style = TypeScale.TITLE.style(t.text.c()).copy(textAlign = TextAlign.Center),
                )
                Text(
                    stringResource(R.string.agents_empty_body), Modifier.padding(top = 8.dp),
                    style = TypeScale.BODY.style(t.textDim.c()).copy(textAlign = TextAlign.Center),
                )
            }
        }
    }
}
