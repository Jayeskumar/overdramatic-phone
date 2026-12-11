package com.jayeskumar.overdramaticphone.device

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.jayeskumar.overdramaticphone.logic.HapticKind
import java.util.Locale

/** Gives the phone a voice. Dramatically. */
class DramaSpeaker(context: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.let { engine ->
                    val result = engine.setLanguage(Locale.getDefault())
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.language = Locale.US
                    }
                    engine.setPitch(1.25f)
                    engine.setSpeechRate(1.05f)
                }
                ready = true
            }
        }
    }

    var muted: Boolean = false
        set(value) {
            field = value
            if (value) tts?.stop()
        }

    fun speak(text: String, pitch: Float = 1.25f) {
        if (muted || !ready) return
        tts?.let {
            it.setPitch(pitch)
            it.speak(text, TextToSpeech.QUEUE_FLUSH, null, "drama-${System.currentTimeMillis()}")
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

/** Translates [HapticKind] into real vibrations. */
class DramaHaptics(context: Context) {

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: RuntimeException) {
        null
    }

    fun play(kind: HapticKind) {
        if (kind == HapticKind.NONE) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(effectFor(kind))
        } catch (e: RuntimeException) {
            // Some devices throw if vibration is disabled by the system. Ignore; drama continues silently.
        }
    }

    fun cancel() {
        vibrator?.cancel()
    }

    private fun effectFor(kind: HapticKind): VibrationEffect = when (kind) {
        HapticKind.NONE -> VibrationEffect.createOneShot(1, 1)
        HapticKind.TICK -> VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
        HapticKind.BUMP -> VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)
        HapticKind.BURST -> VibrationEffect.createWaveform(
            longArrayOf(0, 40, 50, 40, 50, 90),
            intArrayOf(0, 180, 0, 220, 0, 255),
            -1,
        )
        HapticKind.FREAKOUT -> VibrationEffect.createWaveform(
            longArrayOf(0, 80, 40, 80, 40, 80, 40, 250),
            intArrayOf(0, 255, 0, 200, 0, 255, 0, 255),
            -1,
        )
        HapticKind.HEARTBEAT -> VibrationEffect.createWaveform(
            longArrayOf(0, 35, 60, 50),
            intArrayOf(0, 200, 0, 255),
            -1,
        )
    }
}
