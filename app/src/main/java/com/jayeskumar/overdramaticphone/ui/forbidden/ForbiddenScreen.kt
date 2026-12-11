package com.jayeskumar.overdramaticphone.ui.forbidden

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jayeskumar.overdramaticphone.device.DramaHaptics
import com.jayeskumar.overdramaticphone.device.DramaSpeaker
import com.jayeskumar.overdramaticphone.logic.HapticKind
import com.jayeskumar.overdramaticphone.logic.PhaseKind
import com.jayeskumar.overdramaticphone.viewmodel.ForbiddenViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ForbiddenScreen(
    vm: ForbiddenViewModel,
    speaker: DramaSpeaker,
    haptics: DramaHaptics,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()

    // Speak when a new phase begins.
    LaunchedEffect(state.phaseIndex) {
        state.phase.speech?.let { speaker.speak(it, pitch = 0.95f) }
        if (state.finished) haptics.play(HapticKind.FREAKOUT)
    }

    // Fake progress bars fill by themselves.
    LaunchedEffect(state.phaseIndex, state.phase.kind) {
        if (state.phase.kind == PhaseKind.PROGRESS) {
            while (vm.state.value.phase.kind == PhaseKind.PROGRESS && vm.state.value.phaseIndex == state.phaseIndex) {
                delay(60)
                vm.tickProgress(0.012f)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(rotationZ = if (state.flipped) 180f else 0f)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Phase ${state.phaseIndex + 1} / ${state.phaseCount}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { (state.phaseIndex + 1f) / state.phaseCount },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )
        AnimatedContent(targetState = state.phaseIndex, label = "phase") { _ ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    state.phase.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    state.phase.message,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        when (state.phase.kind) {
            PhaseKind.MESSAGE -> BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val density = LocalDensity.current
                val base = 190.dp * state.phase.buttonScale
                val buttonSize = if (base < 56.dp) 56.dp else base
                val freeW = with(density) { (maxWidth - buttonSize).coerceAtLeast(0.dp).toPx() }
                val freeH = with(density) { (maxHeight - buttonSize).coerceAtLeast(0.dp).toPx() }
                GlossyRedButton(
                    label = state.phase.buttonLabel,
                    modifier = Modifier
                        .offset {
                            IntOffset((freeW * state.buttonX).roundToInt(), (freeH * state.buttonY).roundToInt())
                        }
                        .size(buttonSize),
                    onClick = {
                        haptics.play(HapticKind.BUMP)
                        vm.press()
                    },
                )
            }

            PhaseKind.PROGRESS -> Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("⚠️", fontSize = 64.sp)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(11.dp)),
                    color = Color(0xFFFF1744),
                )
                Spacer(Modifier.height(12.dp))
                Text("${(state.progress * 100).roundToInt()}%", fontWeight = FontWeight.Black, fontSize = 28.sp)
                Text(state.progressLabel, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Please do not unplug anything. It won't help.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PhaseKind.DECOYS -> Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                state.insult?.let {
                    Text(
                        "🗣️ “$it”",
                        color = Color(0xFFFF8A80),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(state.decoys) { index, decoy ->
                        Button(
                            onClick = {
                                val wrongBefore = vm.state.value.wrongDecoys
                                val after = vm.pressDecoy(index)
                                if (after.wrongDecoys > wrongBefore) {
                                    haptics.play(HapticKind.TICK)
                                    after.insult?.let { speaker.speak(it, pitch = 1.4f) }
                                } else if (after.phase.kind != PhaseKind.DECOYS) {
                                    haptics.play(HapticKind.BURST)
                                }
                            },
                            enabled = !decoy.burned,
                            modifier = Modifier.height(96.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (decoy.burned) Color(0xFF3A2A3A) else Color(0xFFD32F2F),
                                disabledContainerColor = Color(0xFF3A2A3A),
                            ),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Text(
                                if (decoy.burned) "💀 burned" else decoy.label,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            PhaseKind.FINISH -> TrophyCard(
                presses = state.presses,
                teleports = state.teleports,
                wrongDecoys = state.wrongDecoys,
                onReset = {
                    haptics.play(HapticKind.BUMP)
                    vm.reset()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        if (!state.finished) {
            Text(
                "Presses: ${state.presses}   ·   Wrong guesses: ${state.wrongDecoys}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GlossyRedButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseScale",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .graphicsLayer(scaleX = pulse, scaleY = pulse)
            .shadow(18.dp, CircleShape, ambientColor = Color.Red, spotColor = Color.Red)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFF8A80), Color(0xFFE53935), Color(0xFF8B0000)),
                ),
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Gloss highlight
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 10.dp)
                .graphicsLayer(scaleX = 0.7f, scaleY = 0.35f, translationY = -40f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x00FFFFFF)))),
        )
        Text(
            label,
            color = Color.White,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            fontSize = 16.sp,
            modifier = Modifier.padding(6.dp),
        )
    }
}

@Composable
private fun TrophyCard(
    presses: Int,
    teleports: Int,
    wrongDecoys: Int,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AnimatedContent(targetState = true, label = "trophy", transitionSpec = { scaleIn() + fadeIn() togetherWith fadeOut() }) { _ ->
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2A08)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF5D4308), Color(0xFF2A1E05))))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🏆", fontSize = 84.sp)
                    Text(
                        "CERTIFIED CHAOS GOBLIN",
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        color = Color(0xFFFFD54F),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "Awarded for pressing a button that explicitly said not to, repeatedly, with enthusiasm.",
                        textAlign = TextAlign.Center,
                        color = Color(0xFFFFF3C4),
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        TrophyStat("Presses", presses)
                        TrophyStat("Escapes", teleports)
                        TrophyStat("Insults taken", wrongDecoys)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Goblin rank: ${if (wrongDecoys == 0) "Legendary" else if (wrongDecoys < 4) "Menace" else "Determined"}", color = Color(0xFFFFD54F))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onReset, contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp)) {
            Text("Reset the chaos 🔁", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TrophyStat(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", fontWeight = FontWeight.Black, fontSize = 26.sp, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFFF3C4))
    }
}
