package com.kebabclicker.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import com.kebabclicker.app.data.Settings
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class Sfx { TAP, BUY, BONUS, ACHIEVEMENT, CHRISTMAS_BELL, GIFT }

/**
 * Sound effects, background music (regular + festive Christmas theme) and haptics.
 * All audio is synthesised in code so the app ships without external audio assets.
 */
class GameAudio(private val context: Context) {
    private val rate = 22050
    private val pool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
    private val ids = HashMap<Sfx, Int>()
    private var normalTrack: AudioTrack? = null
    private var christmasTrack: AudioTrack? = null
    private var activeChristmasMode: Boolean? = null

    @Suppress("DEPRECATION")
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    init {
        runCatching {
            load(Sfx.TAP, listOf(520.0 to 45))
            load(Sfx.BUY, listOf(523.0 to 70, 659.0 to 90))
            load(Sfx.BONUS, listOf(659.0 to 70, 784.0 to 70, 988.0 to 70, 1318.0 to 140))
            load(Sfx.ACHIEVEMENT, listOf(523.0 to 110, 659.0 to 110, 784.0 to 110, 1047.0 to 260))
            load(Sfx.CHRISTMAS_BELL, listOf(1318.5 to 55, 1568.0 to 85))
            load(Sfx.GIFT, listOf(659.3 to 65, 784.0 to 65, 1046.5 to 80, 1318.5 to 150))
        }
    }

    private fun load(sfx: Sfx, notes: List<Pair<Double, Int>>) {
        val f = File(context.cacheDir, "sfx_${sfx.name.lowercase()}.wav")
        f.writeBytes(wav(blips(notes, 0.6), rate))
        ids[sfx] = pool.load(f.absolutePath, 1)
    }

    fun play(sfx: Sfx, s: Settings) {
        if (!s.soundEnabled) return
        if (s.christmasMusicMuted && (sfx == Sfx.CHRISTMAS_BELL || sfx == Sfx.GIFT)) return
        ids[sfx]?.let { pool.play(it, s.soundVolume, s.soundVolume, 1, 0, 1f) }
    }

    fun vibrate(ms: Long, s: Settings) {
        if (!s.vibrationEnabled) return
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    // ---------- music ----------

    fun syncMusic(s: Settings, christmasActive: Boolean) {
        if (!s.musicEnabled || (christmasActive && s.christmasMusicMuted)) {
            pauseMusic()
            return
        }
        startMusic(s.musicVolume, christmasActive)
    }

    fun startMusic(volume: Float, christmasActive: Boolean = false) {
        runCatching {
            if (activeChristmasMode != null && activeChristmasMode != christmasActive) {
                pauseMusic()
            }
            activeChristmasMode = christmasActive
            val t = if (christmasActive) {
                christmasTrack ?: buildChristmasMusicTrack().also { christmasTrack = it }
            } else {
                normalTrack ?: buildNormalMusicTrack().also { normalTrack = it }
            }
            t.setVolume(volume)
            if (t.playState != AudioTrack.PLAYSTATE_PLAYING) t.play()
        }
    }

    fun setMusicVolume(volume: Float) {
        runCatching {
            normalTrack?.setVolume(volume)
            christmasTrack?.setVolume(volume)
        }
    }

    fun pauseMusic() {
        runCatching {
            normalTrack?.takeIf { it.playState == AudioTrack.PLAYSTATE_PLAYING }?.pause()
            christmasTrack?.takeIf { it.playState == AudioTrack.PLAYSTATE_PLAYING }?.pause()
        }
    }

    private fun buildNormalMusicTrack(): AudioTrack {
        val chords = listOf(
            listOf(220.0, 261.6, 329.6), listOf(174.6, 220.0, 261.6),
            listOf(261.6, 329.6, 392.0), listOf(196.0, 246.9, 293.7),
        )
        val pattern = listOf(0, 1, 2, 1, 0, 1, 2, 2)
        val samples = ArrayList<Short>()
        for (chord in chords) for (p in pattern) {
            val f = chord[p] * (if (p == 2) 2.0 else 1.0)
            val n = (rate * 0.32).toInt()
            for (i in 0 until n) {
                val t = i.toDouble() / rate
                val env = (1.0 - i.toDouble() / n).pow(2.0) * min(1.0, i / (rate * 0.01))
                val v = sin(2 * PI * f * t) * 0.8 + sin(2 * PI * f * 2 * t) * 0.15
                samples.add((v * env * 0.35 * Short.MAX_VALUE).toInt().toShort())
            }
        }
        return createLoopTrack(samples.toShortArray())
    }

    /** Synthesised festive winter bell melody for the December 1–31 Christmas Event. */
    private fun buildChristmasMusicTrack(): AudioTrack {
        // Jingle Bells inspired motif (E5-E5-E5, E5-E5-E5, E5-G5-C5-D5-E5, F5-F5-F5-F5-F5-E5-E5-E5-D5-D5-E5-D5-G5)
        val melody = listOf(
            659.25 to 0.24, 659.25 to 0.24, 659.25 to 0.48,
            659.25 to 0.24, 659.25 to 0.24, 659.25 to 0.48,
            659.25 to 0.24, 783.99 to 0.24, 523.25 to 0.32, 587.33 to 0.16, 659.25 to 0.64,
            698.46 to 0.24, 698.46 to 0.24, 698.46 to 0.24, 698.46 to 0.24,
            698.46 to 0.24, 659.25 to 0.24, 659.25 to 0.24, 659.25 to 0.24,
            587.33 to 0.24, 587.33 to 0.24, 659.25 to 0.24, 587.33 to 0.24, 783.99 to 0.64,
        )
        val samples = ArrayList<Short>()
        for ((freq, durSec) in melody) {
            val n = (rate * durSec).toInt()
            for (i in 0 until n) {
                val t = i.toDouble() / rate
                val env = (1.0 - i.toDouble() / n).pow(1.8) * min(1.0, i / (rate * 0.008))
                // Bell-like overtone shimmer
                val v = sin(2 * PI * freq * t) * 0.65 +
                    sin(2 * PI * (freq * 2.0) * t) * 0.25 +
                    sin(2 * PI * (freq * 0.5) * t) * 0.15
                samples.add((v * env * 0.32 * Short.MAX_VALUE).toInt().toShort())
            }
        }
        return createLoopTrack(samples.toShortArray())
    }

    private fun createLoopTrack(data: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
            )
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(data, 0, data.size)
        t.setLoopPoints(0, data.size, -1)
        return t
    }

    // ---------- synthesis helpers ----------

    private fun blips(notes: List<Pair<Double, Int>>, vol: Double): ShortArray {
        val out = ArrayList<Short>()
        for ((f, ms) in notes) {
            val n = rate * ms / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / rate
                val env = (1.0 - i.toDouble() / n).pow(1.5) * min(1.0, i / (rate * 0.004))
                val v = sin(2 * PI * f * t) * 0.7 + sin(4 * PI * f * t) * 0.2
                out.add((v * env * vol * Short.MAX_VALUE).toInt().toShort())
            }
        }
        return out.toShortArray()
    }

    private fun wav(samples: ShortArray, sampleRate: Int): ByteArray {
        val data = ByteArray(samples.size * 2)
        ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)
        val b = ByteBuffer.allocate(44 + data.size).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()); b.putInt(36 + data.size); b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()); b.putInt(16); b.putShort(1); b.putShort(1)
        b.putInt(sampleRate); b.putInt(sampleRate * 2); b.putShort(2); b.putShort(16)
        b.put("data".toByteArray()); b.putInt(data.size); b.put(data)
        return b.array()
    }
}
