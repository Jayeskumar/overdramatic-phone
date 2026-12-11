package com.jayeskumar.overdramaticphone.ui.drama

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.jayeskumar.overdramaticphone.logic.DramaMood
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private data class FaceSpec(
    val skin: Color,
    val browAngle: Float,      // degrees; positive = inner ends down (angry)
    val browLift: Float,       // fraction of radius; negative raises brows (worried/ecstatic)
    val pupil: Float,          // pupil radius relative to the eye
    val eyeOpen: Float,        // 1 = round eyes, smaller = squinting
    val mouth: Float,          // -1 frown .. +1 smile
    val mouthOpen: Float,      // 0 closed .. 1 screaming
    val sweat: Int,
    val tears: Boolean,
    val flames: Boolean,
    val shake: Float,          // 0..1
    val blush: Boolean,
)

private fun specFor(mood: DramaMood): FaceSpec = when (mood) {
    DramaMood.CHILL -> FaceSpec(Color(0xFFFFD54F), -4f, 0f, 0.45f, 1f, 0.6f, 0f, 0, false, false, 0f, false)
    DramaMood.JUDGY -> FaceSpec(Color(0xFFFFCA3A), 10f, 0.02f, 0.4f, 0.55f, -0.25f, 0f, 0, false, false, 0f, false)
    DramaMood.PANICKING -> FaceSpec(Color(0xFFFFE082), -22f, -0.12f, 0.25f, 1.15f, -0.6f, 0.8f, 2, false, false, 0.6f, false)
    DramaMood.FURIOUS -> FaceSpec(Color(0xFFFF7043), 28f, 0.06f, 0.35f, 0.8f, -1f, 0.6f, 1, false, true, 0.9f, false)
    DramaMood.DRAMATICALLY_DYING -> FaceSpec(Color(0xFFB0BEC5), -26f, -0.16f, 0.3f, 1f, -1f, 0.35f, 0, true, false, 0.25f, false)
    DramaMood.ECSTATIC -> FaceSpec(Color(0xFFFFF176), -14f, -0.1f, 0.5f, 1f, 1f, 0.55f, 0, false, false, 0.35f, true)
}

@Composable
fun DramaFace(
    mood: DramaMood,
    onPoke: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "face")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing)),
        label = "time",
    )
    val blink by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3_100, easing = LinearEasing)),
        label = "blink",
    )
    val spec = specFor(mood)

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(onTap = {
                onPoke()
            })
        },
    ) {
        val r = size.minDimension * 0.36f
        val center = Offset(size.width / 2f, size.height / 2f + r * 0.06f)
        val shakeX = sin(time * 9f) * r * 0.06f * spec.shake
        val shakeRot = sin(time * 11f) * 5f * spec.shake
        val bob = sin(time) * r * 0.03f

        rotate(shakeRot, center) {
            drawFace(spec, center + Offset(shakeX, bob), r, time, blink)
        }
    }
}

private fun DrawScope.drawFace(spec: FaceSpec, c: Offset, r: Float, time: Float, blink: Float) {
    val ink = Color(0xFF2B1A10)
    val outline = Stroke(width = r * 0.045f)

    if (spec.flames) drawFlames(c, r, time)

    // Head
    drawCircle(spec.skin, r, c)
    drawCircle(ink, r, c, style = outline)

    if (spec.blush) {
        drawOval(Color(0x66FF4081), Offset(c.x - r * 0.78f, c.y + r * 0.08f), Size(r * 0.32f, r * 0.18f))
        drawOval(Color(0x66FF4081), Offset(c.x + r * 0.46f, c.y + r * 0.08f), Size(r * 0.32f, r * 0.18f))
    }

    // Blink: close briefly near the end of the cycle.
    val blinking = blink > 0.93f
    val eyeR = r * 0.17f
    val eyeY = c.y - r * 0.12f
    val leftEye = Offset(c.x - r * 0.36f, eyeY)
    val rightEye = Offset(c.x + r * 0.36f, eyeY)
    val open = if (blinking) 0.08f else spec.eyeOpen
    for (eye in listOf(leftEye, rightEye)) {
        drawOval(
            Color.White,
            Offset(eye.x - eyeR, eye.y - eyeR * open),
            Size(eyeR * 2, eyeR * 2 * open),
        )
        drawOval(
            ink,
            Offset(eye.x - eyeR, eye.y - eyeR * open),
            Size(eyeR * 2, eyeR * 2 * open),
            style = Stroke(r * 0.03f),
        )
        if (!blinking) {
            val pr = eyeR * spec.pupil
            // Pupils dart around when panicking.
            val dart = if (spec.shake > 0.5f) sin(time * 7f) * eyeR * 0.25f else 0f
            drawCircle(ink, pr, eye + Offset(dart, 0f))
            drawCircle(Color.White, pr * 0.35f, eye + Offset(dart - pr * 0.3f, -pr * 0.3f))
        }
    }

    // Eyebrows
    val browY = eyeY - r * 0.32f + r * spec.browLift
    val browLen = r * 0.36f
    val rise = (kotlin.math.tan(Math.toRadians(spec.browAngle.toDouble())) * browLen * 0.5).toFloat().coerceIn(-r * 0.25f, r * 0.25f)
    // left brow: outer (left) -> inner (right). Positive angle lowers inner end.
    drawLine(ink, Offset(leftEye.x - browLen / 2, browY - rise), Offset(leftEye.x + browLen / 2, browY + rise), r * 0.06f, StrokeCap.Round)
    drawLine(ink, Offset(rightEye.x + browLen / 2, browY - rise), Offset(rightEye.x - browLen / 2, browY + rise), r * 0.06f, StrokeCap.Round)

    // Mouth
    val mouthY = c.y + r * 0.38f
    val mouthW = r * 0.5f
    if (spec.mouthOpen > 0.05f) {
        val h = r * (0.08f + 0.3f * spec.mouthOpen)
        val top = mouthY - h / 2 + (if (spec.mouth < 0) h * 0.1f else 0f)
        drawRoundRect(
            Color(0xFF5D1A1A),
            Offset(c.x - mouthW / 2, top),
            Size(mouthW, h),
            CornerRadius(h / 2, h / 2),
        )
        // Tongue/teeth hints
        if (spec.mouth > 0.5f) {
            drawRoundRect(Color(0xFFFF8A80), Offset(c.x - mouthW * 0.3f, top + h * 0.55f), Size(mouthW * 0.6f, h * 0.4f), CornerRadius(h / 3))
        }
        drawRoundRect(ink, Offset(c.x - mouthW / 2, top), Size(mouthW, h), CornerRadius(h / 2, h / 2), style = Stroke(r * 0.035f))
    } else {
        val path = Path().apply {
            moveTo(c.x - mouthW / 2, mouthY)
            quadraticTo(c.x, mouthY + spec.mouth * r * 0.45f, c.x + mouthW / 2, mouthY)
        }
        drawPath(path, ink, style = Stroke(r * 0.06f, cap = StrokeCap.Round))
    }

    // Sweat drops
    repeat(spec.sweat) { i ->
        val phase = (time / (2 * PI).toFloat() + i * 0.5f) % 1f
        val side = if (i % 2 == 0) 1f else -1f
        val x = c.x + side * r * 0.85f
        val y = c.y - r * 0.55f + phase * r * 0.5f
        drawDrop(Offset(x, y), r * 0.11f, Color(0xFF4FC3F7).copy(alpha = 1f - phase * 0.6f))
    }

    // Tears
    if (spec.tears) {
        for (eye in listOf(leftEye, rightEye)) {
            val stream = ((time / (2 * PI).toFloat()) % 1f)
            drawRoundRect(
                Color(0xFF4FC3F7),
                Offset(eye.x - r * 0.05f, eye.y + eyeR * 0.6f),
                Size(r * 0.1f, r * 0.45f),
                CornerRadius(r * 0.05f),
            )
            drawDrop(Offset(eye.x, eye.y + r * 0.55f + stream * r * 0.35f), r * 0.09f, Color(0xFF29B6F6))
        }
    }

    // Ecstatic sparkles
    if (spec.mouth > 0.9f && spec.blush) {
        val s = r * 0.1f * (0.7f + 0.3f * abs(sin(time * 2f)))
        drawSparkle(Offset(c.x - r * 1.15f, c.y - r * 0.9f), s)
        drawSparkle(Offset(c.x + r * 1.2f, c.y - r * 0.7f), s * 0.8f)
    }
}

private fun DrawScope.drawDrop(at: Offset, s: Float, color: Color) {
    val path = Path().apply {
        moveTo(at.x, at.y - s * 1.4f)
        quadraticTo(at.x + s * 1.1f, at.y + s * 0.4f, at.x, at.y + s)
        quadraticTo(at.x - s * 1.1f, at.y + s * 0.4f, at.x, at.y - s * 1.4f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawFlames(c: Offset, r: Float, time: Float) {
    val flicker = 1f + 0.12f * sin(time * 8f)
    for (i in -2..2) {
        val x = c.x + i * r * 0.38f
        val base = c.y - r * 0.7f
        val height = r * (0.75f - abs(i) * 0.12f) * flicker
        val outer = Path().apply {
            moveTo(x - r * 0.22f, base)
            quadraticTo(x - r * 0.1f, base - height * 0.5f, x + sin(time * 5f + i) * r * 0.08f, base - height)
            quadraticTo(x + r * 0.12f, base - height * 0.5f, x + r * 0.22f, base)
            close()
        }
        drawPath(outer, Color(0xFFFF6D00))
        val inner = Path().apply {
            moveTo(x - r * 0.1f, base)
            quadraticTo(x, base - height * 0.4f, x, base - height * 0.6f)
            quadraticTo(x + r * 0.06f, base - height * 0.3f, x + r * 0.1f, base)
            close()
        }
        drawPath(inner, Color(0xFFFFEB3B))
    }
}

private fun DrawScope.drawSparkle(at: Offset, s: Float) {
    val p = Path().apply {
        moveTo(at.x, at.y - s * 1.6f)
        lineTo(at.x + s * 0.4f, at.y - s * 0.4f)
        lineTo(at.x + s * 1.6f, at.y)
        lineTo(at.x + s * 0.4f, at.y + s * 0.4f)
        lineTo(at.x, at.y + s * 1.6f)
        lineTo(at.x - s * 0.4f, at.y + s * 0.4f)
        lineTo(at.x - s * 1.6f, at.y)
        lineTo(at.x - s * 0.4f, at.y - s * 0.4f)
        close()
    }
    drawPath(p, Color(0xFFFFF59D))
}
