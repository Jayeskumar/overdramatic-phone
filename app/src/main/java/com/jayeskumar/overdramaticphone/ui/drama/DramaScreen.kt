package com.jayeskumar.overdramaticphone.ui.drama

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jayeskumar.overdramaticphone.device.BatteryListener
import com.jayeskumar.overdramaticphone.device.DramaHaptics
import com.jayeskumar.overdramaticphone.device.DramaSpeaker
import com.jayeskumar.overdramaticphone.device.ShakeListener
import com.jayeskumar.overdramaticphone.logic.DramaMood
import com.jayeskumar.overdramaticphone.viewmodel.DramaViewModel
import kotlinx.coroutines.delay

private fun now() = SystemClock.elapsedRealtime()

@Composable
fun DramaScreen(
    vm: DramaViewModel,
    speaker: DramaSpeaker,
    haptics: DramaHaptics,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()

    BatteryListener { percent, charging ->
        val r = vm.onBattery(percent, charging, now())
        haptics.play(r.haptic)
        r.speech?.let { speaker.speak(it) }
    }
    ShakeListener(enabled = true) { intensity ->
        val r = vm.onShake(intensity, now())
        haptics.play(r.haptic)
        r.speech?.let { speaker.speak(it, pitch = 1.6f) }
    }
    // Keep decaying the drama meter and resetting idle counters.
    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            vm.tick(now())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(moodBackdrop(state.mood)),
            contentAlignment = Alignment.Center,
        ) {
            DramaFace(
                mood = state.mood,
                onPoke = {
                    val r = vm.onPoke(now())
                    haptics.play(r.haptic)
                    r.speech?.let { speaker.speak(it, pitch = 1.1f + r.state.pokes * 0.04f) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${state.mood.emoji}  ${state.mood.label}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        AnimatedContent(targetState = state.lineId, label = "line") { _ ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    "“${state.line}”",
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        DramaMeter(state.dramaPercent)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatChip(
                "🔋 Battery",
                state.batteryPercent?.let { "$it%${if (state.charging) " ⚡" else ""}" } ?: "…",
                Modifier.weight(1f),
            )
            StatChip("👉 Pokes", state.pokes.toString(), Modifier.weight(1f))
            StatChip("🫨 Shakes", state.shakes.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Tap my face. Shake me. Watch your battery. I'm feeling everything.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DramaMeter(percent: Int) {
    val progress by animateFloatAsState(percent / 1000f, tween(300), label = "meter")
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("DRAMA-O-METER", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
            Text("$percent%", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = when {
                percent >= 800 -> Color(0xFFFF1744)
                percent >= 500 -> Color(0xFFFF6D00)
                percent >= 250 -> Color(0xFFFFD600)
                else -> Color(0xFF00E676)
            },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0% fine", style = MaterialTheme.typography.labelSmall)
            Text("1000% soap opera", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

private fun moodBackdrop(mood: DramaMood): Brush {
    val (a, b) = when (mood) {
        DramaMood.CHILL -> Color(0xFF1B3A4B) to Color(0xFF243B2E)
        DramaMood.JUDGY -> Color(0xFF3A2A55) to Color(0xFF2A2240)
        DramaMood.PANICKING -> Color(0xFF4A3A10) to Color(0xFF3B2340)
        DramaMood.FURIOUS -> Color(0xFF5A1212) to Color(0xFF2E0C1A)
        DramaMood.DRAMATICALLY_DYING -> Color(0xFF1C2330) to Color(0xFF0E0E14)
        DramaMood.ECSTATIC -> Color(0xFF4A1F5C) to Color(0xFF1E4A5C)
    }
    return Brush.radialGradient(listOf(a, b))
}
