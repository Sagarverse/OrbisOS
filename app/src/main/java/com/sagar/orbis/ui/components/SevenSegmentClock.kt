package com.sagar.orbis.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun SevenSegmentClock(
    time: String, // HH:mm or mm:ss
    activeColors: List<Color>, // Colors for each digit
    inactiveColor: Color = Color.White.copy(alpha = 0.05f),
    digitWidth: Dp = 40.dp,
    digitHeight: Dp = 70.dp
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.wrapContentSize()
    ) {
        var digitIndex = 0
        time.forEach { char ->
            if (char == ':') {
                // Determine colon color (use color of next digit or average)
                val colonColor = activeColors.getOrNull(digitIndex) ?: Color.White
                Colon(digitHeight, colonColor)
            } else {
                val digitColor = activeColors.getOrNull(digitIndex) ?: Color.White
                SevenSegmentDigit(
                    digit = char.toString().toIntOrNull() ?: 0,
                    activeColor = digitColor,
                    inactiveColor = inactiveColor,
                    width = digitWidth,
                    height = digitHeight
                )
                digitIndex++
            }
        }
    }
}

@Composable
fun Colon(height: Dp, color: Color) {
    Column(
        modifier = Modifier.height(height).width(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
    }
}

@Composable
fun SevenSegmentDigit(
    digit: Int,
    activeColor: Color,
    inactiveColor: Color,
    width: Dp,
    height: Dp
) {
    val segments = getSegmentsForDigit(digit)
    
    Canvas(modifier = Modifier.size(width, height)) {
        val w = size.width
        val h = size.height
        val thickness = w * 0.15f
        val spacing = w * 0.02f

        drawSegment(0, segments.contains('a'), activeColor, inactiveColor, w, h, thickness, spacing)
        drawSegment(1, segments.contains('b'), activeColor, inactiveColor, w, h, thickness, spacing)
        drawSegment(2, segments.contains('c'), activeColor, inactiveColor, w, h, thickness, spacing)
        drawSegment(3, segments.contains('d'), activeColor, inactiveColor, w, h, thickness, spacing)
        drawSegment(4, segments.contains('e'), activeColor, inactiveColor, w, h, thickness, spacing)
        drawSegment(5, segments.contains('f'), activeColor, inactiveColor, w, h, thickness, spacing)
        drawSegment(6, segments.contains('g'), activeColor, inactiveColor, w, h, thickness, spacing)
    }
}

private fun DrawScope.drawSegment(
    index: Int,
    isActive: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    w: Float,
    h: Float,
    t: Float,
    s: Float
) {
    val color = if (isActive) activeColor else inactiveColor
    val path = Path()
    
    when (index) {
        0 -> { // a (top)
            path.moveTo(s + t/2, s)
            path.lineTo(w - s - t/2, s)
            path.lineTo(w - s - t, s + t)
            path.lineTo(s + t, s + t)
            path.close()
        }
        1 -> { // b (top right)
            path.moveTo(w - s, s + t/2)
            path.lineTo(w - s, h/2 - s - t/4)
            path.lineTo(w - s - t, h/2 - s - t/2)
            path.lineTo(w - s - t, s + t)
            path.close()
        }
        2 -> { // c (bottom right)
            path.moveTo(w - s, h/2 + s + t/4)
            path.lineTo(w - s, h - s - t/2)
            path.lineTo(w - s - t, h - s - t)
            path.lineTo(w - s - t, h/2 + s + t/2)
            path.close()
        }
        3 -> { // d (bottom)
            path.moveTo(s + t/2, h - s)
            path.lineTo(w - s - t/2, h - s)
            path.lineTo(w - s - t, h - s - t)
            path.lineTo(s + t, h - s - t)
            path.close()
        }
        4 -> { // e (bottom left)
            path.moveTo(s, h/2 + s + t/4)
            path.lineTo(s, h - s - t/2)
            path.lineTo(s + t, h - s - t)
            path.lineTo(s + t, h/2 + s + t/2)
            path.close()
        }
        5 -> { // f (top left)
            path.moveTo(s, s + t/2)
            path.lineTo(s, h/2 - s - t/4)
            path.lineTo(s + t, h/2 - s - t/2)
            path.lineTo(s + t, s + t)
            path.close()
        }
        6 -> { // g (middle)
            path.moveTo(s + t, h/2 - t/2)
            path.lineTo(w - s - t, h/2 - t/2)
            path.lineTo(w - s - t/2, h/2)
            path.lineTo(w - s - t, h/2 + t/2)
            path.lineTo(s + t, h/2 + t/2)
            path.lineTo(s + t/2, h/2)
            path.close()
        }
    }
    drawPath(path, color)
}

private fun getSegmentsForDigit(digit: Int): Set<Char> {
    return when (digit) {
        0 -> setOf('a', 'b', 'c', 'd', 'e', 'f')
        1 -> setOf('b', 'c')
        2 -> setOf('a', 'b', 'g', 'e', 'd')
        3 -> setOf('a', 'b', 'g', 'c', 'd')
        4 -> setOf('f', 'g', 'b', 'c')
        5 -> setOf('a', 'f', 'g', 'c', 'd')
        6 -> setOf('a', 'f', 'g', 'e', 'c', 'd')
        7 -> setOf('a', 'b', 'c')
        8 -> setOf('a', 'b', 'c', 'd', 'e', 'f', 'g')
        9 -> setOf('a', 'b', 'c', 'd', 'f', 'g')
        else -> emptySet()
    }
}
