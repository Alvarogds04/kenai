package com.kenai.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kenai.android.core.BrandMarks
import com.kenai.android.core.SealPaint
import com.kenai.android.core.SealSize

/**
 * KN-21 (S1, S4, S5): the seat of an agent's brand mark — the round tile the artboards draw (20, 24, 40-45) with the
 * product's own glyph filled on it, in that product's colour. The glyph is a single path inside the app
 * (core/BrandMarks.kt, Simple Icons' CC0 artwork as its owners publish it) painted by the app's own drawing machinery
 * (ui/DesignIcons.kt): no icon library, and no screen fetches an icon (S2).
 *
 * An agent whose mark no one has reviewed draws **nothing** here — no tile, no initials and no Koda standing in for it
 * (S5, S4) — so the row simply starts where the seat would have been: nothing is reserved and no existing row, chip or
 * state colour moves. Koda keeps the places where he is Kenai himself: Inicio's hero and its state strips.
 *
 * Decorative: every row says the agent's name in words, so the mark is not announced a second time (no content description
 * and no string of its own). [tint] and [plate] are for the one seat that already carries the agent's colour — Inicio's
 * request hero, which keeps the colour it reads and draws the glyph alone.
 */
@Composable
fun AgentSeal(
    pillId: String,
    modifier: Modifier = Modifier,
    size: Dp = SealSize.ROW.dp,
    /** The glyph's colour instead of the brand's own. */
    tint: Color? = null,
    /** The round tinted tile of artboard 20, with its hairline; off it is the glyph alone. */
    plate: Boolean = true,
) {
    val mark = BrandMarks.markOf(pillId) ?: return
    val path: Path = remember(mark) { PathParser().parsePathString(mark.path).toPath() }
    // What a seal paints is core/SealFrame.kt's, so a test can read it without a screen (KN-36 S1): the tile, its hairline and the
    // box the glyph is scaled into, all worked out in the seat's own units. This draws that frame and picks no number of its own.
    val density = LocalDensity.current
    val ringWidth = with(density) { SealSize.RING.dp.toPx() }
    Canvas(modifier.size(size)) {
        // KN-36 R3-001: the side is the one the canvas measured, not the one the seat asked for, so a parent that hands it less
        // or more still gets a centred glyph inside the tile. Nil per draw: the recipe is pure numbers.
        val seal = SealPaint.of(mark, this.size.minDimension, ringWidth, plate, tint?.toArgb()?.toLong())
        if (seal.plate != 0L) {
            drawCircle(Color(seal.plate))
            drawCircle(Color(seal.ring), style = Stroke(width = seal.ringWidth))
        }
        translate(seal.left, seal.top) { drawBrandMark(path, Color(seal.ink), seal.glyphSide) }
    }
}
