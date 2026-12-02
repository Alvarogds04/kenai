package com.kenai.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kenai.android.core.BrandMarks
import com.kenai.android.core.IconKind
import com.kenai.android.core.IconShape
import com.kenai.android.core.IconSpec
import com.kenai.android.core.MessageAction

/** Draws an icon from core/IconSpec.kt: stroked, round ends and joins, scaled from the 24 grid to [size]. No icon library. */
@Composable
fun KenaiIcon(kind: IconKind, modifier: Modifier = Modifier, tint: Color = tokens().text.c(), size: Dp = 24.dp) {
    Canvas(modifier.size(size)) { drawIcon(kind, tint) }
}

/**
 * KN-20 S4: one of the message row's actions as an icon (artboard 12: `copy`, `codeCopy` and `share` of
 * `design/kenai-pantallas/_ui.mjs`), on the same 24 grid, 1.9 stroke and round ends as every other icon of the app. The words
 * of the icon are the caller's ([MessageAction] names no string): the catalogue's, in the message row.
 */
@Composable
fun MessageActionIcon(action: MessageAction, modifier: Modifier = Modifier, tint: Color = tokens().text.c(), size: Dp = 20.dp) {
    Canvas(modifier.size(size)) { drawShapes(messageActionShapes(action), tint) }
}

/**
 * The geometry of each action, as the artboards draw it. It is pure data, so a test can read it: every glyph stays on
 * core/IconSpec's grid — its own `IconSpec` registry is for the app's chrome icons, and these three belong to the chat's rows.
 */
fun messageActionShapes(action: MessageAction): List<IconShape> = when (action) {
    // Two sheets, one behind the other.
    MessageAction.COPY -> listOf(
        IconShape.RoundRect(9.0, 9.0, 11.0, 11.0, 2.5),
        IconShape.Poly(listOf(15.0, 6.5, 15.0, 5.5, 13.5, 4.0, 5.5, 4.0, 4.0, 5.5, 4.0, 13.5, 5.5, 15.0, 6.5, 15.0)),
    )
    // The code brackets with the slash between them: «copy the code».
    MessageAction.COPY_CODE -> listOf(
        IconShape.Poly(listOf(9.0, 15.5, 5.5, 12.0, 9.0, 8.5)),
        IconShape.Poly(listOf(15.0, 8.5, 18.5, 12.0, 15.0, 15.5)),
        IconShape.Poly(listOf(13.0, 6.5, 11.0, 17.5)),
    )
    // An arrow leaving the tray it came from.
    MessageAction.SHARE -> listOf(
        IconShape.Poly(listOf(12.0, 15.5, 12.0, 4.5)),
        IconShape.Poly(listOf(8.0, 8.0, 12.0, 4.0, 16.0, 8.0)),
        IconShape.Poly(listOf(5.5, 13.5, 5.5, 18.5, 7.0, 20.0, 17.0, 20.0, 18.5, 18.5, 18.5, 13.5)),
    )
}

private fun DrawScope.drawIcon(kind: IconKind, tint: Color) = drawShapes(IconSpec.shapes(kind), tint)

/**
 * KN-21 (S1): one path of core/BrandMarks.kt, scaled from the same 24 grid as the icons and painted filled — a brand mark
 * is a solid glyph, not a stroke, so nothing of the published drawing is altered and no icon library is needed (S2, S3).
 * [sidePx] is the square it is drawn in; the caller centres it when it is smaller than the canvas.
 */
internal fun DrawScope.drawBrandMark(path: Path, ink: Color, sidePx: Float = size.minDimension) {
    val k = sidePx / BrandMarks.GRID.toFloat()
    withTransform({ scale(k, k, pivot = Offset.Zero) }) { drawPath(path, ink) }
}

private fun DrawScope.drawShapes(shapes: List<IconShape>, tint: Color) {
    val k = (size.minDimension / IconSpec.GRID.toFloat())
    val stroke = Stroke(width = IconSpec.STROKE.toFloat() * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(v: Double) = v.toFloat() * k
    for (s in shapes) when (s) {
        is IconShape.Poly -> {
            val path = Path()
            for (i in 0 until s.points.size / 2) {
                val x = p(s.points[2 * i])
                val y = p(s.points[2 * i + 1])
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, tint, style = stroke)
        }
        is IconShape.Circle -> drawCircle(tint, radius = p(s.r), center = Offset(p(s.cx), p(s.cy)), style = stroke)
        is IconShape.RoundRect -> drawRoundRect(
            tint, topLeft = Offset(p(s.x), p(s.y)), size = Size(p(s.w), p(s.h)), cornerRadius = CornerRadius(p(s.r)), style = stroke,
        )
        is IconShape.Arc -> drawArc(
            tint, startAngle = s.start.toFloat(), sweepAngle = s.sweep.toFloat(), useCenter = false,
            topLeft = Offset(p(s.cx - s.r), p(s.cy - s.r)), size = Size(p(2 * s.r), p(2 * s.r)), style = stroke,
        )
    }
}
