package com.repforge.core.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

private const val MAX_STREAMS = 4

/**
 * Sounds are loaded when this is created; one asked for before it has loaded is dropped, because a clank
 * that arrives late is worse than none.
 */
class DeviceGymFeedback(context: Context) : GymFeedback {
    private val haptics = Haptics(context.applicationContext)
    private val takes = TakePicker()
    private val loaded = mutableSetOf<Int>()

    // Sonification is heard on the system stream, so silent mode mutes it, and SoundPool never asks for
    // audio focus, so music keeps playing.
    private val pool =
        SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
            .apply { setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded += id } }

    private val samples: Map<Clip, List<Int>> =
        Clip.entries.associateWith { clip -> clip.takes.map { pool.load(context.applicationContext, it, 1) } }

    override fun play(sound: GymSound, audible: Boolean, vibrate: Boolean) {
        if (audible) playSound(sound)
        if (vibrate) haptics.play(sound)
    }

    override fun release() {
        loaded.clear()
        pool.release()
    }

    private fun playSound(sound: GymSound) {
        val clip = clipFor(sound)
        val ids = samples.getValue(clip)
        val id = ids[takes.next(clip, ids.size)]
        if (id !in loaded) return
        val rate =
            when (sound) {
                is GymSound.PlateOn -> plateRate(sound.weight)
                is GymSound.PlateOff -> plateOffRate(sound.weight)
                else -> 1f
            }
        pool.play(id, clip.volume, clip.volume, 1, 0, rate)
    }

    private fun clipFor(sound: GymSound) = when (sound) {
        is GymSound.PlateOn ->
            when (PlateBand.of(sound.weight)) {
                PlateBand.Light -> Clip.PlateLight
                PlateBand.Medium -> Clip.PlateMedium
                PlateBand.Heavy -> Clip.PlateHeavy
            }

        is GymSound.PlateOff -> Clip.PlateOff

        GymSound.Dumbbell -> Clip.Dumbbell

        GymSound.Pin -> Clip.Pin

        GymSound.Chain -> Clip.Chain

        GymSound.Rack -> Clip.Rack

        GymSound.RestOver -> Clip.RestOver
    }

    /** The files are all normalised to one peak; [volume] restores how loud each is next to the others. */
    private enum class Clip(val volume: Float, val takes: List<Int>) {
        PlateHeavy(1f, listOf(R.raw.plate_heavy_1, R.raw.plate_heavy_2, R.raw.plate_heavy_3)),
        PlateMedium(0.9f, listOf(R.raw.plate_medium_1, R.raw.plate_medium_2, R.raw.plate_medium_3)),
        PlateLight(0.8f, listOf(R.raw.plate_light_1, R.raw.plate_light_2, R.raw.plate_light_3)),
        PlateOff(0.5f, listOf(R.raw.plate_off_1, R.raw.plate_off_2, R.raw.plate_off_3)),
        Dumbbell(1f, listOf(R.raw.dumbbell_1, R.raw.dumbbell_2, R.raw.dumbbell_3)),
        Pin(0.7f, listOf(R.raw.pin_1, R.raw.pin_2, R.raw.pin_3)),
        Chain(0.6f, listOf(R.raw.chain_1, R.raw.chain_2, R.raw.chain_3)),
        Rack(1f, listOf(R.raw.rack_1, R.raw.rack_2)),
        RestOver(1f, listOf(R.raw.rest_over_1)),
    }
}
