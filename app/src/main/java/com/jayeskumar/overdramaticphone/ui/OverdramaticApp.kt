package com.jayeskumar.overdramaticphone.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jayeskumar.overdramaticphone.device.DramaHaptics
import com.jayeskumar.overdramaticphone.device.DramaSpeaker
import com.jayeskumar.overdramaticphone.ui.alibi.AlibiScreen
import com.jayeskumar.overdramaticphone.ui.drama.DramaScreen
import com.jayeskumar.overdramaticphone.ui.forbidden.ForbiddenScreen
import com.jayeskumar.overdramaticphone.ui.liar.LiarScreen
import com.jayeskumar.overdramaticphone.viewmodel.AlibiViewModel
import com.jayeskumar.overdramaticphone.viewmodel.DramaViewModel
import com.jayeskumar.overdramaticphone.viewmodel.ForbiddenViewModel
import com.jayeskumar.overdramaticphone.viewmodel.PolygraphViewModel
import com.jayeskumar.overdramaticphone.viewmodel.SettingsViewModel

private enum class Tab(val label: String, val emoji: String) {
    DRAMA("Drama", "🎭"),
    FORBIDDEN("Forbidden", "🚫"),
    ALIBI("Alibi", "🤥"),
    LIAR("Liar", "🔍"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverdramaticApp() {
    val context = LocalContext.current
    val speaker = remember { DramaSpeaker(context) }
    val haptics = remember { DramaHaptics(context) }
    DisposableEffect(Unit) {
        onDispose {
            speaker.shutdown()
            haptics.cancel()
        }
    }

    val settings: SettingsViewModel = viewModel()
    val muted by settings.muted.collectAsStateWithLifecycle()
    speaker.muted = muted

    var selected by rememberSaveable { mutableStateOf(Tab.DRAMA) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (selected) {
                            Tab.DRAMA -> "🎭 Overdramatic Phone"
                            Tab.FORBIDDEN -> "🚫 Forbidden Button"
                            Tab.ALIBI -> "🤥 Alibi Forge"
                            Tab.LIAR -> "🔍 Liar Detector"
                        },
                        fontWeight = FontWeight.Black,
                    )
                },
                actions = {
                    // Emoji mute toggle (keeps the app free of the extended icon pack).
                    IconButton(onClick = settings::toggleMute) {
                        Text(
                            if (muted) "🔇" else "🔊",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics {
                                contentDescription = if (muted) "Unmute" else "Mute"
                            },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab,
                        onClick = { selected = tab },
                        icon = { Text(tab.emoji, style = MaterialTheme.typography.titleLarge) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        val content = Modifier.padding(padding)
        when (selected) {
            Tab.DRAMA -> {
                val vm: DramaViewModel = viewModel()
                DramaScreen(vm, speaker, haptics, content)
            }
            Tab.FORBIDDEN -> {
                val vm: ForbiddenViewModel = viewModel()
                ForbiddenScreen(vm, speaker, haptics, content)
            }
            Tab.ALIBI -> {
                val vm: AlibiViewModel = viewModel()
                AlibiScreen(vm, speaker, haptics, content)
            }
            Tab.LIAR -> {
                val vm: PolygraphViewModel = viewModel()
                LiarScreen(vm, speaker, haptics, content)
            }
        }
    }
}
