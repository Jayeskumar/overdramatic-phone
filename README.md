# 🎭 Overdramatic Phone

> Your phone has **severe main-character syndrome**, and it will not be subtle about it.

Overdramatic Phone is a (gloriously useless) Android app written in **Kotlin + Jetpack Compose + Material 3**.
It listens to your real battery, feels you shake it, gets poked in the face, talks back with
Text-to-Speech, buzzes dramatically, and hosts three unhinged mini-apps.

<p align="center"><b>“WHOA EXCUSE ME?! I HAVE VERTIGO!!”</b> — your phone, probably</p>

## ✨ The four tabs

### 1. 🎭 Drama Home (Emotional Phone)
- A **live animated face** drawn entirely with Compose `Canvas`: eyebrows, darting pupils, blinks, sweat drops, tears, rage flames, blush and shaking.
- A mood state machine (`DramaEngine`) with six moods: **CHILL, JUDGY, PANICKING, FURIOUS, DRAMATICALLY_DYING, ECSTATIC**.
- A **Drama-O-Meter** from 0% to a frankly irresponsible **1000%**.
- Real **battery listener** (`ACTION_BATTERY_CHANGED`): full = smug, mid = judgy, low = panicking, critical = furious, nearly dead = dramatically dying, charging = ecstatic rebirth.
- Real **accelerometer shake detector** (`TYPE_ACCELEROMETER`) that triggers freakouts such as *"CALLING PHONE PROTECTIVE SERVICES"*.
- **Poke-the-face** counter with escalating rage lines and haptic bursts.
- **TextToSpeech** + **haptics**, with a 🔊/🔇 Mute toggle in the top bar.

### 2. 🚫 Forbidden Button ("DO NOT PRESS")
24 scripted phases of escalating consequences:
- Guilt trips ("Think of the screenshots.")
- The button **shrinks and teleports** to random places
- Fake progress bars: *"Deleting your 2016 selfies… Uploading browser history to mom…"*
- **Six decoy buttons** where only one advances and the rest insult you
- The whole screen **flips upside down**
- A **🏆 Certified Chaos Goblin** trophy card with a Reset button

### 3. 🤥 Alibi Forge (Unhinged Excuse Generator)
- Categories: *Late to Work, Ghosted a Text, Missed Deadline, Cancelled Plans, Broke Prod on Friday*
- Chaos slider: **Semi-Believable → Suspicious → Completely Unhinged**
- Fake **Believability %** and an **HR Risk** badge (`LOW` → `CALL LEGAL`)
- **Copy**, **Share**, and **Speak Dramatically** buttons

### 4. 🔍 Liar Detector (100% Fake Polygraph)
- **Press-and-hold** a glowing fingerprint pad for ~2.5 s
- A live **ECG/polygraph waveform** drawn in `Canvas` that spikes during the scan
- Escalating **heartbeat haptics** while you hold
- Chaotic verdicts like *"PANTS ACTIVELY ON FIRE"*, *"LEGALLY A LIE"*, *"SUSPICIOUSLY TRUE"* announced by TTS
- 🕵️ **Secret prank mode:** tap the tiny version label in the bottom-right corner to cycle
  *Random → Force LIE → Force TRUTH* (a faint dot gives you a discreet hint)

## 🛠 Tech stack
| | |
|---|---|
| Language | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3, Canvas animations |
| Architecture | ViewModel + StateFlow, pure-Kotlin logic classes |
| Build | Gradle 8.11.1 (wrapper), AGP 8.7, version catalog |
| SDK | compileSdk / targetSdk 35, minSdk 26 |
| Tests | JUnit 4 (48 unit tests over the pure logic) |
| CI | GitHub Actions |

## 📁 Project layout
```
app/src/main/java/com/jayeskumar/overdramaticphone/
├── MainActivity.kt
├── logic/        DramaEngine, ShakeDetector, ForbiddenButtonStateMachine, ExcuseGenerator, PolygraphEngine
├── device/       TTS, haptics, battery + accelerometer listeners
├── viewmodel/    StateFlow ViewModels
└── ui/           App shell, theme, and one package per tab (drama, forbidden, alibi, liar)
app/src/test/     JUnit 4 tests for the logic classes
```

## 🚀 Build & run
Requirements: **JDK 17** and the **Android SDK (platform 35)**.

```bash
git clone https://github.com/Jayeskumar/overdramatic-phone.git
cd overdramatic-phone

# Unit tests
./gradlew testDebugUnitTest

# Debug APK  -> app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# Install on a connected device / emulator
./gradlew installDebug
```

Or just download the debug APK from the latest **Android CI** workflow run's artifacts.

## ⚠️ Disclaimer
The Liar Detector is fake, the excuses are terrible, and the button really did say not to press it.
No batteries, thumbs, or feelings were consulted in the making of this app. Use at your own dramatic risk.
