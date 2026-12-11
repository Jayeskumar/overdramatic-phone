package com.jayeskumar.overdramaticphone.ui.alibi

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jayeskumar.overdramaticphone.device.DramaHaptics
import com.jayeskumar.overdramaticphone.device.DramaSpeaker
import com.jayeskumar.overdramaticphone.logic.AlibiCategory
import com.jayeskumar.overdramaticphone.logic.HapticKind
import com.jayeskumar.overdramaticphone.logic.HrRisk
import com.jayeskumar.overdramaticphone.viewmodel.AlibiViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlibiScreen(
    vm: AlibiViewModel,
    speaker: DramaSpeaker,
    haptics: DramaHaptics,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("What's the situation?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlibiCategory.values().forEach { category ->
                FilterChip(
                    selected = state.category == category,
                    onClick = {
                        haptics.play(HapticKind.TICK)
                        vm.setCategory(category)
                    },
                    label = { Text(category.label) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Chaos level", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(state.chaos.label, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary)
        }
        Slider(
            value = state.slider,
            onValueChange = vm::setSlider,
            onValueChangeFinished = { haptics.play(HapticKind.TICK) },
            valueRange = 1f..3f,
            steps = 1,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Semi-believable", style = MaterialTheme.typography.labelSmall)
            Text("Suspicious", style = MaterialTheme.typography.labelSmall)
            Text("Unhinged", style = MaterialTheme.typography.labelSmall)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                haptics.play(HapticKind.BUMP)
                vm.generate()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(if (state.excuse == null) "✨ Forge my alibi" else "🔁 Another one", fontWeight = FontWeight.Black, fontSize = 18.sp)
        }

        Spacer(Modifier.height(16.dp))
        val excuse = state.excuse
        if (excuse == null) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Text(
                    "Pick a crime, choose your chaos, and let the forge do the lying.",
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "“${excuse.text}”",
                        style = MaterialTheme.typography.titleMedium,
                        fontStyle = FontStyle.Italic,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Believability", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        Text("${excuse.believability}%", fontWeight = FontWeight.Black)
                    }
                    LinearProgressIndicator(
                        progress = { excuse.believability / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        color = when {
                            excuse.believability >= 60 -> Color(0xFF00E676)
                            excuse.believability >= 25 -> Color(0xFFFFD600)
                            else -> Color(0xFFFF1744)
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("HR Risk", style = MaterialTheme.typography.labelLarge)
                        RiskBadge(excuse.hrRisk)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("alibi", excuse.text))
                        haptics.play(HapticKind.TICK)
                        // Android 13+ shows its own clipboard confirmation.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            Toast.makeText(context, "Alibi copied. Use responsibly. Or don't.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("📋 Copy") }
                OutlinedButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, excuse.text)
                        }
                        context.startActivity(Intent.createChooser(send, "Share your alibi"))
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("📤 Share") }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    haptics.play(HapticKind.BUMP)
                    speaker.speak(excuse.text, pitch = 0.8f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("🎭 Speak Dramatically") }
        }
    }
}

@Composable
private fun RiskBadge(risk: HrRisk) {
    val color = when (risk) {
        HrRisk.LOW -> Color(0xFF2E7D32)
        HrRisk.MODERATE -> Color(0xFFF9A825)
        HrRisk.HIGH -> Color(0xFFE65100)
        HrRisk.CALL_LEGAL -> Color(0xFFB71C1C)
    }
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(
            if (risk == HrRisk.CALL_LEGAL) "⚖️ CALL LEGAL" else risk.label,
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = Color.White,
            fontWeight = FontWeight.Black,
        )
    }
}
