package com.blazeecran.behavioradjustment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Coral = Color(0xFFFF6B4A)     // frames, headings, buttons
val CoralDim = Color(0x99FF6B4A)
val Violet = Color(0xFFB18CFF)    // glowing title + countdown
val Plum = Color(0xFF0E0B14)      // background
val Lilac = Color(0xFFEDE8F5)     // body text

val Display = FontFamily(Font(R.font.monoton))
val Caps = FontFamily(Font(R.font.cinzel))

private val scheme = darkColorScheme(
    primary = Coral, onPrimary = Plum,
    background = Plum, onBackground = Lilac,
    surface = Plum, onSurface = Lilac,
    onSurfaceVariant = CoralDim,
)

@Composable
fun BATheme(content: @Composable () -> Unit) {
    val base = Typography()
    val typo = base.copy(
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Serif),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.Serif),
    )
    MaterialTheme(colorScheme = scheme, typography = typo, content = content)
}

private fun DrawScope.diamond(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
    }
    drawPath(p, color)
}

// Double frame with corner brackets + diamonds
fun Modifier.ornateFrame(color: Color = Coral): Modifier = drawBehind {
    val sw = 1.dp.toPx()
    val inset = 5.dp.toPx()
    val arm = 22.dp.toPx()
    drawRect(color.copy(alpha = 0.7f), style = Stroke(sw))
    drawRect(color.copy(alpha = 0.3f), topLeft = Offset(inset, inset),
        size = Size(size.width - 2 * inset, size.height - 2 * inset), style = Stroke(sw))
    val corners = listOf(
        Offset(0f, 0f) to Offset(1f, 1f),
        Offset(size.width, 0f) to Offset(-1f, 1f),
        Offset(0f, size.height) to Offset(1f, -1f),
        Offset(size.width, size.height) to Offset(-1f, -1f),
    )
    for ((p, d) in corners) {
        drawLine(color, p, Offset(p.x + arm * d.x, p.y), 3 * sw)
        drawLine(color, p, Offset(p.x, p.y + arm * d.y), 3 * sw)
        diamond(Offset(p.x + 2 * inset * d.x, p.y + 2 * inset * d.y), 3.dp.toPx(), color)
    }
}

// ───◆ ◆ ◆─── divider under headings
@Composable
fun Ornament(width: Dp = 200.dp) {
    Canvas(Modifier.width(width).height(14.dp)) {
        val y = size.height / 2
        val cx = size.width / 2
        val r = 5.dp.toPx()
        val sw = 1.dp.toPx()
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Coral), 0f, cx - 2 * r),
            Offset(0f, y), Offset(cx - 2 * r, y), sw)
        drawLine(Brush.horizontalGradient(listOf(Coral, Color.Transparent), cx + 2 * r, size.width),
            Offset(cx + 2 * r, y), Offset(size.width, y), sw)
        diamond(Offset(cx, y), r, Coral)
        diamond(Offset(cx - 2 * r, y), r / 2, Coral)
        diamond(Offset(cx + 2 * r, y), r / 2, Coral)
    }
}

@Composable
fun GlowTitle(text: String, size: TextUnit = 30.sp) {
    Text(text, color = Violet, fontFamily = Display, fontSize = size, textAlign = TextAlign.Center,
        lineHeight = size * 1.1f,
        style = TextStyle(shadow = Shadow(Violet.copy(alpha = 0.8f), Offset.Zero, 28f)))
}

@Composable
fun CapsLine(text: String, color: Color = Violet) {
    Text(text, color = color.copy(alpha = 0.85f), fontFamily = Caps, fontSize = 13.sp,
        letterSpacing = 4.sp, textAlign = TextAlign.Center)
}

@Composable
fun Heading(text: String) {
    Text(text, color = Coral, fontFamily = Caps, fontSize = 20.sp, textAlign = TextAlign.Center,
        style = TextStyle(shadow = Shadow(Coral.copy(alpha = 0.5f), Offset.Zero, 12f)))
}

@Composable
fun AccentButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick, shape = RectangleShape, border = BorderStroke(1.dp, Coral)) {
        Text(text.uppercase(), color = Coral, fontFamily = Caps, letterSpacing = 2.sp)
    }
}