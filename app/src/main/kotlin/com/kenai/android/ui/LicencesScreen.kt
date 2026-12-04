package com.kenai.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kenai.android.Attribution
import com.kenai.android.R
import com.kenai.android.core.IconKind
import com.kenai.android.core.IslandSurface
import com.kenai.android.core.Licences
import com.kenai.android.core.Spacing
import com.kenai.android.core.StatusPalette
import com.kenai.android.core.TypeScale

/**
 * Settings > About > Licences, as artboard 31 draws it: the MIT notice with the holder NOTICES.txt names, «Código abierto» with
 * the repository and how to contribute, and the «Bibliotecas · licencia» table (S1). Every row of the table opens the full text
 * of the licence it declares (S3); a library that declares none says so and opens nothing. The words are legal texts in files
 * under assets/licenses, read from the bundle as they are — nothing here is translated, downloaded or rewritten (S4).
 */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    val t = tokens()
    val assets = LocalContext.current.assets
    val uri = LocalUriHandler.current
    val texts = remember {
        Licences.FILES.associateWith { name ->
            runCatching { assets.open("licenses/$name").bufferedReader().use { it.readText() } }.getOrDefault("")
        }
    }
    val notice = texts["NOTICES.txt"].orEmpty()
    // The MIT notice (S1): its holder is whatever NOTICES.txt's section 1 says, shown beside the MIT text it introduces.
    val holder = remember(notice) { Licences.section(notice, 1) }
    val mit = remember(texts) { Licences.paragraphs(texts["MIT.txt"].orEmpty()) }
    // The rest of the file (S4): section 1 (the MIT notice above) and the machine-readable library list are left out, the first by
    // its position in the file and the second because the table below is that list as data (KN-36 S2).
    val rest = remember(notice) { Licences.readable(Licences.withoutSection(notice, 1)) }
    val apache = remember(texts) { Licences.paragraphs(texts["Apache-2.0.txt"].orEmpty()) }
    var opened by remember { mutableStateOf<Licences.Library?>(null) }

    LazyColumn(
        Modifier.padding(horizontal = Gutter), contentPadding = PaddingValues(bottom = BarClearance),
        verticalArrangement = Arrangement.spacedBy(Spacing.SCALE[1].dp),
    ) {
        item { ScreenTitle(stringResource(R.string.licences_title), onBack) }
        item {
            Panel(wash = Color(StatusPalette.ONLINE)) {
                Column(Modifier.padding(Spacing.INSIDE.dp), verticalArrangement = Arrangement.spacedBy(Spacing.SCALE[1].dp)) {
                    Text(stringResource(R.string.licences_mit_title), style = TypeScale.HEADLINE.style(t.text.c()))
                    for (block in holder + mit) Text(block, style = TypeScale.SECONDARY.style(t.textDim.c()))
                }
            }
        }

        item { SectionHeading(stringResource(R.string.licences_section_open)) }
        item {
            Panel {
                ListRow(
                    Attribution.REPO_URL, hint = stringResource(R.string.licences_contribute),
                    onClick = { runCatching { uri.openUri(Attribution.REPO_URL) } },
                    trailing = { KenaiIcon(IconKind.CHEVRON, tint = t.textDim.c(), size = 20.dp) },
                )
            }
        }

        item { SectionHeading(stringResource(R.string.licences_section_libraries)) }
        item {
            Panel {
                val rows = remember(notice) { Licences.table(notice) }
                for ((index, row) in rows.withIndex()) {
                    if (index > 0) RowDivider()
                    LibraryRow(row) { opened = it }
                }
            }
        }

        item { SectionHeading(stringResource(R.string.licences_section_notices)) }
        items(rest + apache) { block ->
            Text(block, Modifier.padding(horizontal = 4.dp), style = TypeScale.SECONDARY.style(t.textDim.c()))
        }
        item { Spacer(Modifier.height(Gutter)) }
    }

    opened?.let { row -> LicenceTextSheet(row, texts) { opened = null } }
}

/**
 * One row of the «Bibliotecas · licencia» table (S3): the library, the version Gradle resolves and the SPDX identifier it
 * declares. Tapping it opens the full text of that licence; a library that declares no licence has no text to open, says so
 * through the catalogue and shows no guessed identifier (S2).
 */
@Composable
private fun LibraryRow(row: Licences.Library, onOpen: (Licences.Library) -> Unit) {
    val t = tokens()
    // core/Licences.kt: a library that declares no licence points at no file, and that null is what closes this row.
    val open = row.text
    ListRow(
        row.coordinate, hint = stringResource(R.string.licences_version, row.version),
        onClick = open?.let { { onOpen(row) } },
        trailing = {
            Text(
                if (open == null) stringResource(R.string.licences_unknown) else row.spdx,
                style = TypeScale.MONO.style(t.textDim.c()), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (open != null) KenaiIcon(IconKind.CHEVRON, tint = t.textDim.c(), size = 20.dp)
        },
    )
}

/** The full text the row points at, read from the bundle it ships in: the sheet shows the file, it does not copy its words. */
@Composable
private fun LicenceTextSheet(row: Licences.Library, texts: Map<String, String>, onClose: () -> Unit) {
    val name = row.text ?: return
    BottomSheetHost(onDismiss = onClose) {
        Text(
            row.coordinate, style = TypeScale.TITLE.style(Color(IslandSurface.TEXT)), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.licences_version, row.version) + " · " + row.spdx,
            Modifier.padding(top = 2.dp, bottom = Spacing.SCALE[2].dp),
            style = TypeScale.SECONDARY.style(Color(IslandSurface.TEXT_DIM)),
        )
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            items(Licences.paragraphs(texts[name].orEmpty())) { block ->
                Text(block, Modifier.padding(bottom = Spacing.SCALE[1].dp), style = TypeScale.SECONDARY.style(Color(IslandSurface.TEXT_DIM)))
            }
        }
        PillButton(stringResource(R.string.action_close), onClose, Modifier.fillMaxWidth().padding(top = Spacing.GAP.dp), onDark = true)
    }
}
