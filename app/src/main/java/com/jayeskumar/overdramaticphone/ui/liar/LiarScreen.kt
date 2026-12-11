package com.jayeskumar.overdramaticphone.ui.liar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jayeskumar.overdramaticphone.device.DramaHaptics
import com.jayeskumar.overdramaticphone.device.DramaSpeaker
import com.jayeskumar.overdramaticphone.logic.HapticKind
import com.jayeskumar.overdramaticphone.logic.PolygraphEngine
import com.jayeskumar.overdramaticphone.logic.RigMode
import com.jayeskumar.overdramaticphone.viewmodel.PolygraphViewModel
import com.jayeskumar.overdramaticphone.viewmodel.ScanStage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private const val VERSION_LABEL = "v1.0.0 · certified nonsense"

@Composable
fun LiarScreen(
    vm: PolygraphViewModel,
    speaker: DramaSpeaker,
    haptics: DramaHaptics,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scanning = state.stage == ScanStage.SCANNING

    // Suspenseful heartbeat while holding.
    LaunchedEffect(scanning) {
        if (scanning) {
            while (vm.state.value.stage == ScanStage.SCANNING) {
                haptics.play(HapticKind.HEARTBEAT)
                delay(PolygraphEngine.heartbeatIntervalMs(vm.state.value.progress))
            }
        }
    }

    // Dramatic analysis pause, then the verdict.
    LaunchedEffect(state.stage) {
        if (state.stage == ScanStage.ANALYZING) {
            speaker.speak("Analyzing your soul.", pitch = 0.8f)
            delay(1_400)
            val verdict = vm.reveal()
            haptics.play(if (verdict.isLie) HapticKind.FREAKOUT else HapticKind.BURST)
            speaker.speak(PolygraphEngine.speechFor(verdict), pitch = if (verdict.isLie) 1.4f else 0.9f)
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "100% fake polygraph. Place one finger on the pad, hold your breath, and lie to my face.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            PolygraphWave(
                active = scanning || state.stage == ScanStage.ANALYZING,
                intensity = state.progress,
                verdictLie = state.verdict?.isLie,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(16.dp))

            when (state.stage) {
                ScanStage.VERDICT -> VerdictCard(
                    headline = state.verdict?.headline.orEmpty(),
                    detail = state.verdict?.detail.orEmpty(),
                    confidence = state.verdict?.confidence ?: 0,
                    isLie = state.verdict?.isLie == true,
                )
                ScanStage.ANALYZING -> Text("🔬 Analyzing your soul…", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                else -> Text(
                    if (scanning) "Hold it… ${(state.progress * 100).roundToInt()}%" else "Hold the fingerprint to begin",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(16.dp))
            if (state.stage == ScanStage.VERDICT) {
                Button(onClick = { vm.reset() }) { Text("Scan again 🔁", fontWeight = FontWeight.Bold) }
            } else {
                FingerprintPad(
                    enabled = state.stage == ScanStage.IDLE || scanning,
                    progress = state.progress,
                    scanning = scanning,
                    onPress = { vm.startScan() },
                    onProgress = { vm.updateProgress(it) },
                    onComplete = { vm.scanComplete() },
                    onReleaseEarly = {
                        vm.cancelScan()
                        speaker.speak("Hey! You let go. Suspicious.", pitch = 1.3f)
                    },
                )
            }

            if (state.history.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("Recent verdicts", style = MaterialTheme.typography.labelLarge)
                state.history.forEach {
                    Text(
                        "${if (it.isLie) "🔥" else "✅"} ${it.headline}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(40.dp))
        }

        // Secret prank control: tap the subtle version label to cycle the rig mode.
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .clickable { vm.cycleRig() }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dot = when (state.rig) {
                RigMode.RANDOM -> Color.Transparent
                RigMode.FORCE_LIE -> Color(0x55FF5252)
                RigMode.FORCE_TRUTH -> Color(0x5569F0AE)
            }
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dot),
            )
            Spacer(Modifier.size(4.dp))
            Text(
                VERSION_LABEL,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            )
        }
    }
}

@Composable
private fun FingerprintPad(
    enabled: Boolean,
    progress: Float,
    scanning: Boolean,
    onPress: () -> Unit,
    onProgress: (Float) -> Unit,
    onComplete: () -> Unit,
    onReleaseEarly: () -> Unit,
) {
    val press by rememberUpdatedState(onPress)
    val prog by rememberUpdatedState(onProgress)
    val complete by rememberUpdatedState(onComplete)
    val release by rememberUpdatedState(onReleaseEarly)
    val enabledNow by rememberUpdatedState(enabled)
    var holding by remember { mutableStateOf(false) }

    LaunchedEffect(holding) {
        if (holding) {
            val start = System.currentTimeMillis()
            while (holding) {
                val p = PolygraphEngine.scanProgress(System.currentTimeMillis() - start)
                prog(p)
                if (p >= 1f) {
                    holding = false
                    complete()
                    break
                }
                delay(30)
            }
        }
    }

    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.9f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(800), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "glowScale",
    )
    val scale = if (scanning) glow else 1f

    Box(
        Modifier
            .size(190.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    if (scanning) listOf(Color(0xFFFF80AB), Color(0xFFD500F9), Color(0xFF4A148C))
                    else listOf(Color(0xFF4A3560), Color(0xFF2A1B3D), Color(0xFF1A1026)),
                ),
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!enabledNow) return@awaitEachGesture
                    press()
                    holding = true
                    waitForUpOrCancellation()
                    if (holding) {
                        holding = false
                        release()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // Scan progress ring
            drawArc(
                color = Color(0xFFFFD54F),
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(size.width * 0.04f, size.height * 0.04f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.92f, size.height * 0.92f),
                style = Stroke(width = size.width * 0.035f, cap = StrokeCap.Round),
            )
            // Fingerprint ridges
            val c = Offset(size.width / 2, size.height / 2 + size.height * 0.04f)
            for (i in 1..6) {
                val w = size.width * 0.09f * i
                val h = size.height * 0.12f * i
                drawArc(
                    color = Color.White.copy(alpha = 0.75f),
                    startAngle = 200f - i * 4f,
                    sweepAngle = 320f - i * 6f,
                    useCenter = false,
                    topLeft = Offset(c.x - w / 2, c.y - h / 2),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    style = Stroke(width = size.width * 0.018f, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            if (scanning) "SCANNING" else "HOLD",
            Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun PolygraphWave(
    active: Boolean,
    intensity: Float,
    verdictLie: Boolean?,
    modifier: Modifier = Modifier,
) {
    val t by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_000, easing = LinearEasing)),
        label = "waveT",
    )
    val lineColor = when {
        verdictLie == true -> Color(0xFFFF5252)
        verdictLie == false -> Color(0xFF69F0AE)
        else -> Color(0xFF00E676)
    }
    Canvas(modifier.background(Color(0xFF07120C))) {
        // Grid
        val step = size.width / 20f
        for (i in 0..20) {
            drawLine(Color(0x2200FF66), Offset(i * step, 0f), Offset(i * step, size.height), 1f)
        }
        for (i in 0..6) {
            val y = i * size.height / 6f
            drawLine(Color(0x2200FF66), Offset(0f, y), Offset(size.width, y), 1f)
        }
        val mid = size.height / 2f
        val amp = size.height * 0.42f
        val path = Path()
        val points = 240
        val beatsAcross = 4f
        val noise = if (active) 0.04f + intensity * 0.08f else 0.01f
        val spikeBoost = if (active) intensity else 0f
        for (i in 0..points) {
            val x = size.width * i / points
            val phase = ((i.toFloat() / points) * beatsAcross + (if (active) t * beatsAcross else 0f)) % 1f
            val jitter = (Random(i * 31 + (t * 50).toInt()).nextFloat() - 0.5f) * noise * 2f
            val y = mid - (PolygraphEngine.ecgSample(phase, spikeBoost) + jitter) * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

@Composable
private fun VerdictCard(headline: String, detail: String, confidence: Int, isLie: Boolean) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLie) Color(0xFF4A0E0E) else Color(0xFF0E3A22)),
    ) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (isLie) "🔥🚨🔥" else "😇", fontSize = 40.sp)
            Text(
                headline,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                color = if (isLie) Color(0xFFFF8A80) else Color(0xFFB9F6CA),
            )
            Spacer(Modifier.height(6.dp))
            Text(detail, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Confidence: $confidence% (made up)", style = MaterialTheme.typography.labelMedium)
        }
    }
}
