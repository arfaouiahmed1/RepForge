package com.repforge.core.sound

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** One knock of a composed effect, [delayMs] after the one before it ends. */
private class Knock(val primitive: Int, val scale: Float, val delayMs: Int = 0)

internal class Haptics(context: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }

    fun play(sound: GymSound) {
        val target = vibrator?.takeIf { it.hasVibrator() } ?: return
        // Rest ends while the phone may be in a pocket with the screen off, and only alarm vibrations are
        // let through from the background. The rest are touch feedback and follow that setting.
        vibrate(target, effect(target, sound), alarm = sound == GymSound.RestOver)
    }

    private fun effect(target: Vibrator, sound: GymSound) = composed(target, sound) ?: oneShot(sound)

    /** Null before Android 11 or when the motor lacks a primitive, since Android then plays nothing at all. */
    private fun composed(target: Vibrator, sound: GymSound): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        val tick = VibrationEffect.Composition.PRIMITIVE_TICK
        val thud =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) VibrationEffect.Composition.PRIMITIVE_THUD else click
        val knocks =
            when (sound) {
                is GymSound.PlateOn ->
                    when (PlateBand.of(sound.weight)) {
                        PlateBand.Light -> listOf(Knock(click, 0.4f))
                        PlateBand.Medium -> listOf(Knock(click, 0.7f))
                        PlateBand.Heavy -> listOf(Knock(thud, 1f))
                    }

                is GymSound.PlateOff ->
                    listOf(Knock(tick, if (PlateBand.of(sound.weight) == PlateBand.Heavy) 1f else 0.6f))

                GymSound.Dumbbell -> listOf(Knock(click, 0.8f))

                GymSound.Pin -> listOf(Knock(click, 0.6f), Knock(tick, 0.8f, 60))

                GymSound.Chain -> List(4) { Knock(tick, 0.5f, 30) }

                GymSound.Rack -> listOf(Knock(thud, 1f), Knock(click, 0.8f, 80))

                GymSound.RestOver -> listOf(Knock(click, 1f), Knock(click, 1f, 150), Knock(click, 1f, 150))
            }
        val primitives = IntArray(knocks.size) { knocks[it].primitive }
        if (!target.areAllPrimitivesSupported(*primitives)) return null
        val composition = VibrationEffect.startComposition()
        knocks.forEach { composition.addPrimitive(it.primitive, it.scale, it.delayMs) }
        return composition.compose()
    }

    private fun oneShot(sound: GymSound): VibrationEffect {
        val (durationMs, amplitude) =
            when (sound) {
                is GymSound.PlateOn ->
                    when (PlateBand.of(sound.weight)) {
                        PlateBand.Light -> 15L to 90
                        PlateBand.Medium -> 25L to 160
                        PlateBand.Heavy -> 40L to 255
                    }

                is GymSound.PlateOff -> 12L to 90

                GymSound.Dumbbell -> 25L to 180

                GymSound.Pin -> 15L to 140

                GymSound.Chain -> 60L to 70

                GymSound.Rack -> 70L to 255

                GymSound.RestOver -> 500L to 255
            }
        return VibrationEffect.createOneShot(durationMs, amplitude)
    }

    private fun vibrate(target: Vibrator, effect: VibrationEffect, alarm: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val usage = if (alarm) VibrationAttributes.USAGE_ALARM else VibrationAttributes.USAGE_TOUCH
            target.vibrate(effect, VibrationAttributes.createForUsage(usage))
        } else {
            val usage =
                if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
            @Suppress("DEPRECATION")
            target.vibrate(effect, AudioAttributes.Builder().setUsage(usage).build())
        }
    }
}
