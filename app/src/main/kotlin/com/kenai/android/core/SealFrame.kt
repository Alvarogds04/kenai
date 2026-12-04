package com.kenai.android.core

/**
 * What one agent's seal paints, as numbers (KN-36 S1): artboard 20's round tile in the brand's own colour, its hairline, and the
 * box the published glyph is scaled into — all of it in the seat's own units, which is what makes the painting readable by a test
 * that has no screen. It is data and nothing else: no canvas, no colour type and no density, so it can be compared, printed and
 * pinned.
 */
data class SealFrame(
    /** The side of the seat the seal is drawn on. */
    val side: Float,
    /** The tile's fill, ARGB, or 0 when the seat draws the glyph alone (Inicio's request hero). */
    val plate: Long,
    /** The tile's hairline, ARGB, or 0 when there is no tile. */
    val ring: Long,
    /** The hairline's width, in the seat's units; 0 when there is no tile. */
    val ringWidth: Float,
    /** The glyph's colour: the brand's own ink, or the colour the seat already carries. */
    val ink: Long,
    /** The square the mark is scaled into, centred on the seat. */
    val glyphSide: Float,
    /** Where that square starts, from the seat's top-left corner. */
    val left: Float,
    val top: Float,
)

/**
 * The one recipe of a seal (KN-36 S1): the numbers `ui/BrandMark.kt` paints, decided here so the painting can be pinned by a test
 * instead of a screen. Everything drawn on a seat of a given side is these numbers; the composable picks none of its own.
 */
object SealPaint {
    /**
     * The seal of [mark] on a seat of [side] whose hairline is [ringWidth] — both already in the seat's units, so the caller keeps
     * its density to itself. The tile and the hairline belong to the plate, and a [plate] of false is the glyph alone, filling the
     * seat in the brand's ink or in [tint] where the seat carries a colour of its own.
     */
    fun of(mark: BrandMark, side: Float, ringWidth: Float, plate: Boolean = true, tint: Long? = null): SealFrame {
        // KN-21 S1: the mark takes the seat's 58 %, centred on it, so the glyph's margin is half of what is left over.
        val glyph = if (plate) side * SealSize.MARK_RATIO else side
        val corner = (side - glyph) / 2
        return SealFrame(
            side = side,
            plate = if (plate) BrandMarks.plateOf(mark) else 0,
            ring = if (plate) BrandMarks.ringOf(mark) else 0,
            ringWidth = if (plate) ringWidth else 0f,
            ink = tint ?: BrandMarks.inkOf(mark),
            glyphSide = glyph,
            left = corner,
            top = corner,
        )
    }
}
