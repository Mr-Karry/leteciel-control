package com.leteciel.control.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

enum class Glyph {
    Plus, Minus, Tune, Refresh, Check, Close, Chevron, Speaker, SpeakerHigh, Sparkle, Usb, Info, Palette,
}

/**
 * Hand drawn 24x24 outline glyphs: the project ships without material-icons-extended,
 * and custom paths keep the shape language consistent with the rest of the UI.
 */
@Composable
fun GlyphIcon(
    glyph: Glyph,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier.size(size)) {
        val scaleFactor = min(this.size.width, this.size.height) / 24f
        val stroke = Stroke(
            width = strokeWidth.toPx() / scaleFactor,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        scale(scaleFactor, scaleFactor, pivot = Offset.Zero) {
            when (glyph) {
                Glyph.Plus -> {
                    drawLine(tint, Offset(12f, 5f), Offset(12f, 19f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(5f, 12f), Offset(19f, 12f), stroke.width, StrokeCap.Round)
                }

                Glyph.Minus -> drawLine(tint, Offset(5f, 12f), Offset(19f, 12f), stroke.width, StrokeCap.Round)

                Glyph.Tune -> {
                    drawLine(tint, Offset(3f, 7f), Offset(7f, 7f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(11f, 7f), Offset(21f, 7f), stroke.width, StrokeCap.Round)
                    drawCircle(tint, radius = 2.4f, center = Offset(9f, 7f), style = stroke)
                    drawLine(tint, Offset(3f, 12f), Offset(13f, 12f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(17f, 12f), Offset(21f, 12f), stroke.width, StrokeCap.Round)
                    drawCircle(tint, radius = 2.4f, center = Offset(15f, 12f), style = stroke)
                    drawLine(tint, Offset(3f, 17f), Offset(6f, 17f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(10f, 17f), Offset(21f, 17f), stroke.width, StrokeCap.Round)
                    drawCircle(tint, radius = 2.4f, center = Offset(8f, 17f), style = stroke)
                }

                Glyph.Refresh -> {
                    drawArc(
                        color = tint,
                        startAngle = 35f,
                        sweepAngle = 285f,
                        useCenter = false,
                        topLeft = Offset(4f, 4f),
                        size = Size(16f, 16f),
                        style = stroke,
                    )
                    val head = Path().apply {
                        moveTo(18.6f, 3.4f)
                        lineTo(18.6f, 8.6f)
                        lineTo(13.4f, 8.6f)
                    }
                    drawPath(head, tint, style = stroke)
                }

                Glyph.Check -> {
                    val path = Path().apply {
                        moveTo(5f, 12.6f)
                        lineTo(10f, 17.6f)
                        lineTo(19f, 7f)
                    }
                    drawPath(path, tint, style = stroke)
                }

                Glyph.Close -> {
                    drawLine(tint, Offset(6f, 6f), Offset(18f, 18f), stroke.width, StrokeCap.Round)
                    drawLine(tint, Offset(18f, 6f), Offset(6f, 18f), stroke.width, StrokeCap.Round)
                }

                Glyph.Chevron -> {
                    val path = Path().apply {
                        moveTo(9.5f, 5.5f)
                        lineTo(16f, 12f)
                        lineTo(9.5f, 18.5f)
                    }
                    drawPath(path, tint, style = stroke)
                }

                Glyph.Speaker -> {
                    val body = Path().apply {
                        moveTo(4f, 9.5f)
                        lineTo(8f, 9.5f)
                        lineTo(12.5f, 5f)
                        lineTo(12.5f, 19f)
                        lineTo(8f, 14.5f)
                        lineTo(4f, 14.5f)
                        close()
                    }
                    drawPath(body, tint, style = stroke)
                }

                Glyph.SpeakerHigh -> {
                    val body = Path().apply {
                        moveTo(3f, 9.5f)
                        lineTo(6.5f, 9.5f)
                        lineTo(10.5f, 5f)
                        lineTo(10.5f, 19f)
                        lineTo(6.5f, 14.5f)
                        lineTo(3f, 14.5f)
                        close()
                    }
                    drawPath(body, tint, style = stroke)
                    drawArc(tint, -50f, 100f, false, Offset(8f, 7.5f), Size(7f, 9f), style = stroke)
                    drawArc(tint, -55f, 110f, false, Offset(11f, 4.5f), Size(10f, 15f), style = stroke)
                }

                Glyph.Sparkle -> {
                    val path = Path().apply {
                        moveTo(12f, 2.5f)
                        cubicTo(13.2f, 8.4f, 15.6f, 10.8f, 21.5f, 12f)
                        cubicTo(15.6f, 13.2f, 13.2f, 15.6f, 12f, 21.5f)
                        cubicTo(10.8f, 15.6f, 8.4f, 13.2f, 2.5f, 12f)
                        cubicTo(8.4f, 10.8f, 10.8f, 8.4f, 12f, 2.5f)
                        close()
                    }
                    drawPath(path, tint)
                }

                Glyph.Usb -> {
                    drawLine(tint, Offset(12f, 3.5f), Offset(12f, 20f), stroke.width, StrokeCap.Round)
                    drawCircle(tint, radius = 2f, center = Offset(12f, 3.8f), style = stroke)
                    val branch = Path().apply {
                        moveTo(12f, 12f)
                        lineTo(17f, 8f)
                        lineTo(17f, 5f)
                    }
                    drawPath(branch, tint, style = stroke)
                    drawCircle(tint, radius = 1.6f, center = Offset(17f, 4.2f), style = stroke)
                    val branch2 = Path().apply {
                        moveTo(12f, 15f)
                        lineTo(7.5f, 11.5f)
                    }
                    drawPath(branch2, tint, style = stroke)
                    drawRect(tint, topLeft = Offset(6f, 9.5f), size = Size(3f, 3f), style = stroke)
                    val foot = Path().apply {
                        moveTo(9.5f, 20f)
                        lineTo(12f, 22f)
                        lineTo(14.5f, 20f)
                    }
                    drawPath(foot, tint, style = stroke)
                }

                Glyph.Info -> {
                    drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = stroke)
                    drawCircle(tint, radius = 1.1f, center = Offset(12f, 8f))
                    drawLine(tint, Offset(12f, 11f), Offset(12f, 16.5f), stroke.width, StrokeCap.Round)
                }

                Glyph.Palette -> {
                    drawCircle(tint, radius = 8.6f, center = Offset(12f, 12f), style = stroke)
                    drawCircle(tint, radius = 1.6f, center = Offset(8.4f, 9.4f))
                    drawCircle(tint, radius = 1.6f, center = Offset(14.6f, 8.2f))
                    drawCircle(tint, radius = 1.6f, center = Offset(16.4f, 13.6f))
                    drawCircle(tint, radius = 1.6f, center = Offset(10.2f, 16.2f))
                }
            }
        }
    }
}
