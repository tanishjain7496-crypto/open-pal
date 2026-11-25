package com.openpal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openpal.model.BrainMood
import com.openpal.ui.theme.ApricotGold
import com.openpal.ui.theme.HoneyAmber
import com.openpal.ui.theme.MarigoldOrange
import com.openpal.ui.theme.SunsetOrange
import com.openpal.ui.theme.WarmYellow

/**
 * Custom Warm & Bright vector illustration of the Brain Pal mascot matching the 3 attention tiers:
 * Happy (<100), A Bit Tired (100..200), and Exhausted (>200).
 */
@Composable
fun BrainPalMascot(
  mood: BrainMood,
  modifier: Modifier = Modifier,
  size: Dp = 68.dp,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val cx = w * 0.5f
    val cy = h * 0.52f
    val ink = Color(0xFF4A2511)

    val bodyGradient =
      when (mood) {
        BrainMood.HAPPY -> Brush.verticalGradient(listOf(WarmYellow, HoneyAmber))
        BrainMood.TIRED -> Brush.verticalGradient(listOf(ApricotGold, MarigoldOrange))
        BrainMood.EXHAUSTED -> Brush.verticalGradient(listOf(SunsetOrange, Color(0xFFE0481E)))
      }
    val outlineColor =
      when (mood) {
        BrainMood.HAPPY -> Color(0xFFD98A00)
        BrainMood.TIRED -> Color(0xFFBF5F00)
        BrainMood.EXHAUSTED -> Color(0xFFA83214)
      }

    // Soft warm glow behind mascot
    drawCircle(
      color =
        when (mood) {
          BrainMood.HAPPY -> WarmYellow.copy(alpha = 0.28f)
          BrainMood.TIRED -> HoneyAmber.copy(alpha = 0.22f)
          BrainMood.EXHAUSTED -> SunsetOrange.copy(alpha = 0.18f)
        },
      radius = w * 0.44f,
      center = Offset(cx, cy),
    )

    // Limbs (arms & legs)
    val limbStroke = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (mood) {
      BrainMood.HAPPY -> {
        // Raised cheerful arms
        drawLine(ink, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.09f, h * 0.36f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.78f, h * 0.52f), Offset(w * 0.91f, h * 0.36f), limbStroke.width, StrokeCap.Round)
        // Standing legs
        drawLine(ink, Offset(w * 0.41f, h * 0.76f), Offset(w * 0.40f, h * 0.91f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.59f, h * 0.76f), Offset(w * 0.60f, h * 0.91f), limbStroke.width, StrokeCap.Round)
      }
      BrainMood.TIRED -> {
        // Drooping arms
        drawLine(ink, Offset(w * 0.22f, h * 0.55f), Offset(w * 0.14f, h * 0.70f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.78f, h * 0.55f), Offset(w * 0.86f, h * 0.70f), limbStroke.width, StrokeCap.Round)
        // Standing legs
        drawLine(ink, Offset(w * 0.41f, h * 0.76f), Offset(w * 0.41f, h * 0.91f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.59f, h * 0.76f), Offset(w * 0.59f, h * 0.91f), limbStroke.width, StrokeCap.Round)
      }
      BrainMood.EXHAUSTED -> {
        // Slumped resting arms & sitting legs
        drawLine(ink, Offset(w * 0.20f, h * 0.62f), Offset(w * 0.08f, h * 0.80f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.80f, h * 0.62f), Offset(w * 0.92f, h * 0.80f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.38f, h * 0.78f), Offset(w * 0.28f, h * 0.90f), limbStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.62f, h * 0.78f), Offset(w * 0.72f, h * 0.90f), limbStroke.width, StrokeCap.Round)
      }
    }

    // Brain cloud silhouette (overlapping lobes)
    val lobes =
      listOf(
        Offset(cx - w * 0.17f, cy - h * 0.12f) to w * 0.17f,
        Offset(cx + w * 0.17f, cy - h * 0.12f) to w * 0.17f,
        Offset(cx, cy - h * 0.17f) to w * 0.19f,
        Offset(cx - w * 0.23f, cy + h * 0.03f) to w * 0.16f,
        Offset(cx + w * 0.23f, cy + h * 0.03f) to w * 0.16f,
        Offset(cx - w * 0.12f, cy + h * 0.14f) to w * 0.17f,
        Offset(cx + w * 0.12f, cy + h * 0.14f) to w * 0.17f,
        Offset(cx, cy + h * 0.02f) to w * 0.26f,
      )
    for ((center, radius) in lobes) {
      drawCircle(color = outlineColor, radius = radius + w * 0.022f, center = center)
    }
    for ((center, radius) in lobes) {
      drawCircle(brush = bodyGradient, radius = radius, center = center)
    }

    // Subtle brain crease
    val creasePath =
      Path().apply {
        moveTo(cx, cy - h * 0.22f)
        quadraticTo(cx - w * 0.04f, cy - h * 0.14f, cx + w * 0.02f, cy - h * 0.10f)
      }
    drawPath(creasePath, color = outlineColor.copy(alpha = 0.55f), style = Stroke(w * 0.024f, cap = StrokeCap.Round))

    // Cheeks
    val cheekColor = Color(0xFFFF6B5A).copy(alpha = 0.55f)
    drawOval(
      color = cheekColor,
      topLeft = Offset(cx - w * 0.23f, cy + h * 0.02f),
      size = Size(w * 0.10f, h * 0.055f),
    )
    drawOval(
      color = cheekColor,
      topLeft = Offset(cx + w * 0.13f, cy + h * 0.02f),
      size = Size(w * 0.10f, h * 0.055f),
    )

    // Facial expressions
    val faceStroke = Stroke(width = w * 0.032f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (mood) {
      BrainMood.HAPPY -> {
        // Happy ^ ^ eyes
        val leftEye =
          Path().apply {
            moveTo(cx - w * 0.18f, cy - h * 0.01f)
            quadraticTo(cx - w * 0.12f, cy - h * 0.08f, cx - w * 0.06f, cy - h * 0.01f)
          }
        val rightEye =
          Path().apply {
            moveTo(cx + w * 0.06f, cy - h * 0.01f)
            quadraticTo(cx + w * 0.12f, cy - h * 0.08f, cx + w * 0.18f, cy - h * 0.01f)
          }
        drawPath(leftEye, ink, style = faceStroke)
        drawPath(rightEye, ink, style = faceStroke)

        // Open happy smile
        val smile =
          Path().apply {
            moveTo(cx - w * 0.10f, cy + h * 0.05f)
            lineTo(cx + w * 0.10f, cy + h * 0.05f)
            quadraticTo(cx, cy + h * 0.17f, cx - w * 0.10f, cy + h * 0.05f)
          }
        drawPath(smile, ink)

        // Sparkle stars
        drawCircle(WarmYellow, radius = w * 0.025f, center = Offset(w * 0.14f, h * 0.20f))
        drawCircle(WarmYellow, radius = w * 0.020f, center = Offset(w * 0.86f, h * 0.22f))
      }
      BrainMood.TIRED -> {
        // Half-lidded tired eyes
        drawCircle(Color.White, radius = w * 0.055f, center = Offset(cx - w * 0.12f, cy - h * 0.01f))
        drawCircle(Color.White, radius = w * 0.055f, center = Offset(cx + w * 0.12f, cy - h * 0.01f))
        drawCircle(ink, radius = w * 0.026f, center = Offset(cx - w * 0.12f, cy))
        drawCircle(ink, radius = w * 0.026f, center = Offset(cx + w * 0.12f, cy))
        drawLine(ink, Offset(cx - w * 0.18f, cy - h * 0.03f), Offset(cx - w * 0.06f, cy - h * 0.03f), faceStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(cx + w * 0.06f, cy - h * 0.03f), Offset(cx + w * 0.18f, cy - h * 0.03f), faceStroke.width, StrokeCap.Round)

        // Wavy tired mouth
        val wavy =
          Path().apply {
            moveTo(cx - w * 0.09f, cy + h * 0.09f)
            quadraticTo(cx - w * 0.04f, cy + h * 0.05f, cx, cy + h * 0.09f)
            quadraticTo(cx + w * 0.04f, cy + h * 0.13f, cx + w * 0.09f, cy + h * 0.09f)
          }
        drawPath(wavy, ink, style = faceStroke)

        // Sweat drop
        val drop =
          Path().apply {
            moveTo(cx + w * 0.25f, cy - h * 0.18f)
            quadraticTo(cx + w * 0.31f, cy - h * 0.08f, cx + w * 0.25f, cy - h * 0.06f)
            quadraticTo(cx + w * 0.19f, cy - h * 0.08f, cx + w * 0.25f, cy - h * 0.18f)
          }
        drawPath(drop, Color(0xFFFFD54F))
        drawPath(drop, outlineColor, style = Stroke(w * 0.016f))
      }
      BrainMood.EXHAUSTED -> {
        // X X eyes
        val xSize = w * 0.048f
        drawLine(ink, Offset(cx - w * 0.12f - xSize, cy - h * 0.02f - xSize), Offset(cx - w * 0.12f + xSize, cy - h * 0.02f + xSize), faceStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(cx - w * 0.12f + xSize, cy - h * 0.02f - xSize), Offset(cx - w * 0.12f - xSize, cy - h * 0.02f + xSize), faceStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(cx + w * 0.12f - xSize, cy - h * 0.02f - xSize), Offset(cx + w * 0.12f + xSize, cy - h * 0.02f + xSize), faceStroke.width, StrokeCap.Round)
        drawLine(ink, Offset(cx + w * 0.12f + xSize, cy - h * 0.02f - xSize), Offset(cx + w * 0.12f - xSize, cy - h * 0.02f + xSize), faceStroke.width, StrokeCap.Round)

        // Open exhausted mouth
        drawOval(
          color = ink,
          topLeft = Offset(cx - w * 0.06f, cy + h * 0.06f),
          size = Size(w * 0.12f, h * 0.08f),
        )
      }
    }
  }
}
