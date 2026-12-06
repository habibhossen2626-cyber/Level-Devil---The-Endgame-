package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.AssetEntry
import com.example.model.AssetSlot
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SoundEngine(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var bgmJob: Job? = null
  private var customBgmPlayer: MediaPlayer? = null

  private var musicVolume: Float = 0.6f
  private var sfxVolume: Float = 0.85f
  private var vibrationEnabled: Boolean = true
  private var assets: Map<AssetSlot, AssetEntry> = emptyMap()

  fun updateSettings(
    musicVol: Float,
    sfxVol: Float,
    vibrate: Boolean,
    assetMap: Map<AssetSlot, AssetEntry>,
  ) {
    val wasMuted = musicVolume <= 0.01f
    musicVolume = musicVol.coerceIn(0f, 1f)
    sfxVolume = sfxVol.coerceIn(0f, 1f)
    vibrationEnabled = vibrate
    assets = assetMap
    try {
      customBgmPlayer?.setVolume(musicVolume, musicVolume)
    } catch (_: Exception) {}
    if (musicVolume > 0.01f && (wasMuted || (bgmJob == null && customBgmPlayer == null))) {
      startBgm()
    } else if (musicVolume <= 0.01f) {
      stopBgm()
    }
  }

  fun startBgm() {
    if (musicVolume <= 0.01f) return
    val customPath = assets[AssetSlot.AUDIO_BGM]?.customFilePath
    if (customPath != null && File(customPath).exists()) {
      stopBgm()
      try {
        customBgmPlayer = MediaPlayer().apply {
          setDataSource(customPath)
          isLooping = true
          setVolume(musicVolume, musicVolume)
          prepare()
          start()
        }
        return
      } catch (_: Exception) {
        customBgmPlayer = null
      }
    }
    if (bgmJob?.isActive == true) return
    bgmJob = scope.launch {
      val notes = floatArrayOf(220f, 261.63f, 293.66f, 329.63f, 293.66f, 261.63f, 196f, 220f)
      var idx = 0
      while (isActive) {
        if (musicVolume > 0.01f) {
          playTone(notes[idx % notes.size], durationMs = 170, volume = musicVolume * 0.22f, wave = Wave.SQUARE)
        }
        idx++
        delay(240L)
      }
    }
  }

  fun stopBgm() {
    bgmJob?.cancel()
    bgmJob = null
    try {
      customBgmPlayer?.stop()
      customBgmPlayer?.release()
    } catch (_: Exception) {}
    customBgmPlayer = null
  }

  fun playJump() = playEffect(AssetSlot.AUDIO_JUMP) {
    playSweep(280f, 620f, 95, sfxVolume * 0.55f)
  }

  fun playDeath() {
    vibrate(85L)
    playEffect(AssetSlot.AUDIO_DEATH) {
      playSweep(320f, 75f, 190, sfxVolume * 0.7f)
    }
  }

  fun playTrap() {
    vibrate(35L)
    playEffect(AssetSlot.AUDIO_TRAP) {
      playSweep(480f, 220f, 75, sfxVolume * 0.55f)
    }
  }

  fun playCoin() = playEffect(AssetSlot.AUDIO_COIN) {
    playTone(880f, 65, sfxVolume * 0.5f, Wave.SINE)
    playTone(1318f, 90, sfxVolume * 0.5f, Wave.SINE)
  }

  fun playWin() {
    vibrate(55L)
    playEffect(AssetSlot.AUDIO_WIN) {
      playTone(523.25f, 90, sfxVolume * 0.55f, Wave.SQUARE)
      playTone(659.25f, 90, sfxVolume * 0.55f, Wave.SQUARE)
      playTone(783.99f, 140, sfxVolume * 0.6f, Wave.SQUARE)
    }
  }

  fun playClick() = playEffect(AssetSlot.AUDIO_CLICK) {
    playTone(620f, 32, sfxVolume * 0.3f, Wave.SINE)
  }

  private fun playEffect(slot: AssetSlot, fallbackSynth: suspend () -> Unit) {
    if (sfxVolume <= 0.01f) return
    val customPath = assets[slot]?.customFilePath
    scope.launch {
      if (customPath != null && File(customPath).exists()) {
        val played = playCustomFile(customPath, sfxVolume)
        if (played) return@launch
      }
      fallbackSynth()
    }
  }

  private fun playCustomFile(path: String, volume: Float): Boolean {
    return try {
      val mp = MediaPlayer()
      mp.setDataSource(path)
      mp.setVolume(volume, volume)
      mp.setOnCompletionListener { it.release() }
      mp.prepare()
      mp.start()
      true
    } catch (_: Exception) {
      false
    }
  }

  fun vibrate(durationMs: Long) {
    if (!vibrationEnabled) return
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator?.vibrate(
          VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        )
      } else {
        @Suppress("DEPRECATION")
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          v?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          @Suppress("DEPRECATION")
          v?.vibrate(durationMs)
        }
      }
    } catch (_: Exception) {}
  }

  private enum class Wave { SINE, SQUARE }

  private fun playTone(freqHz: Float, durationMs: Int, volume: Float, wave: Wave) {
    val sampleRate = 22050
    val count = (sampleRate * (durationMs / 1000f)).toInt().coerceAtLeast(1)
    val buffer = ShortArray(count)
    for (i in 0 until count) {
      val env = 1f - (i.toFloat() / count)
      val phase = 2.0 * PI * freqHz * i / sampleRate
      val sample = when (wave) {
        Wave.SINE -> sin(phase)
        Wave.SQUARE -> if (sin(phase) >= 0.0) 0.7 else -0.7
      }
      buffer[i] = (sample * env * volume * Short.MAX_VALUE).toInt().toShort()
    }
    writePcm(sampleRate, buffer)
  }

  private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, volume: Float) {
    val sampleRate = 22050
    val count = (sampleRate * (durationMs / 1000f)).toInt().coerceAtLeast(1)
    val buffer = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = startHz + (endHz - startHz) * t
      val env = 1f - t
      phase += 2.0 * PI * freq / sampleRate
      val sample = if (sin(phase) >= 0.0) 0.7 else -0.7
      buffer[i] = (sample * env * volume * Short.MAX_VALUE).toInt().toShort()
    }
    writePcm(sampleRate, buffer)
  }

  private fun writePcm(sampleRate: Int, samples: ShortArray) {
    try {
      val minBuf = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
      track.write(samples, 0, samples.size)
      track.play()
      Thread.sleep((samples.size * 1000L / sampleRate).coerceAtLeast(15L))
      track.stop()
      track.release()
    } catch (_: Exception) {}
  }

  fun release() {
    stopBgm()
  }
}
