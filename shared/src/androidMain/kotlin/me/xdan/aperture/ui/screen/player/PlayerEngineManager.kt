@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package me.xdan.aperture.ui.screen.player

import android.util.Log
import androidx.media3.common.text.CueGroup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import me.xdan.aperture.domain.repository.UserPreferencesRepository

class PlayerEngineManager(
    private val preferences: UserPreferencesRepository,
    private val factory: PlayerEngineFactory
) : PlayerEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val collectorJobs = mutableListOf<Job>()
    private var currentEngine: PlayerEngine? = null
    private val listeners = mutableListOf<PlayerEngine.Listener>()

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackState = MutableStateFlow(1) // STATE_IDLE
    override val playbackState: StateFlow<Int> = _playbackState.asStateFlow()

    override val currentPosition: Long
        get() = currentEngine?.currentPosition ?: 0L

    override val duration: Long
        get() = currentEngine?.duration ?: 0L

    private val _videoDecoderName = MutableStateFlow<String?>(null)
    override val videoDecoderName: StateFlow<String?> = _videoDecoderName.asStateFlow()

    private val _audioDecoderName = MutableStateFlow<String?>(null)
    override val audioDecoderName: StateFlow<String?> = _audioDecoderName.asStateFlow()

    private val _tracks = MutableStateFlow(PlayerTracks.EMPTY)
    override val tracks: StateFlow<PlayerTracks> = _tracks.asStateFlow()

    private val _cues = MutableStateFlow<PlayerCues>(CueGroup.EMPTY_TIME_ZERO)
    override val cues: StateFlow<PlayerCues> = _cues.asStateFlow()

    private val _nativePlayer = MutableStateFlow<Any?>(null)
    override val videoOutput: StateFlow<Any?> = _nativePlayer.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    override val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private var lastMediaUri: String? = null
    private var lastSubtitles: List<ExternalSubtitle> = emptyList()
    private var autoFallbackEnabled = true

    private val engineListener = object : PlayerEngine.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            _playbackState.value = state
            listeners.forEach { it.onPlaybackStateChanged(state) }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            listeners.forEach { it.onIsPlayingChanged(isPlaying) }
        }

        override fun onPlayerError(error: Throwable) {
            Log.e("PlayerEngineManager", "Engine error: ${error.message}", error)
            if (autoFallbackEnabled && shouldFallback(error)) {
                performFallback()
            } else {
                listeners.forEach { it.onPlayerError(error) }
            }
        }

        override fun onPositionDiscontinuity(reason: Int) {
            listeners.forEach { it.onPositionDiscontinuity(reason) }
        }
    }

    private fun shouldFallback(error: Throwable): Boolean {
        // fallback on decoding errors or explicit "green screen" indicators if possible
        val message = error.message?.lowercase() ?: ""
        return message.contains("decoding") || message.contains("codec") || message.contains("renderer")
    }

    private fun attachCollectorsLocked(engine: PlayerEngine) {
        collectorJobs.forEach { it.cancel() }
        collectorJobs.clear()
        collectorJobs += scope.launch { engine.videoDecoderName.collect { name -> _videoDecoderName.value = name } }
        collectorJobs += scope.launch { engine.audioDecoderName.collect { name -> _audioDecoderName.value = name } }
        collectorJobs += scope.launch { engine.tracks.collect { t -> _tracks.value = t } }
        collectorJobs += scope.launch { engine.cues.collect { c -> _cues.value = c } }
        collectorJobs += scope.launch { engine.videoOutput.collect { p -> _nativePlayer.value = p } }
    }

    private fun releaseCurrentEngineLocked() {
        collectorJobs.forEach { it.cancel() }
        collectorJobs.clear()
        val oldEngine = currentEngine
        currentEngine = null
        _nativePlayer.value = null
        _videoDecoderName.value = null
        _audioDecoderName.value = null
        _tracks.value = PlayerTracks.EMPTY
        _cues.value = CueGroup.EMPTY_TIME_ZERO
        oldEngine?.removeListener(engineListener)
        oldEngine?.release()
    }

    private fun performFallback() {
        val position = currentPosition
        val uri = lastMediaUri ?: return
        val subs = lastSubtitles
        autoFallbackEnabled = false // Prevent infinite loops
        
        Log.i("PlayerEngineManager", "Performing fallback to Compatibility Engine at $position")
        
        scope.launch {
            commandMutex.withLock {
                Log.d("PlayerEngineManager", "Fallback lock acquired")
                val resumePosition = currentEngine?.currentPosition ?: position
                releaseCurrentEngineLocked()
                
                val engine = factory.createExoPlayerEngine(forceSoftware = true, forceNoTunneling = true)
                engine.addListener(engineListener)
                attachCollectorsLocked(engine)
                
                currentEngine = engine
                Log.d("PlayerEngineManager", "Compatibility engine created, restarting media")
                
                engine.setMedia(uri, subs)
                engine.seekTo(resumePosition)
                engine.play()
            }
        }
    }

    private val commandMutex = kotlinx.coroutines.sync.Mutex()

    private suspend fun ensureEngineLocked(): PlayerEngine {
        var engine = currentEngine
        if (engine == null) {
            val engineType = preferences.playbackEngine.first()
            Log.i("PlayerEngineManager", "Creating engine of type: $engineType")
            engine = try {
                when (engineType) {
                    "compatibility" -> factory.createExoPlayerEngine(
                        forceSoftware = true, 
                        forceNoTunneling = true,
                        force8Bit = true // Force 8-bit for compatibility mode for testing
                    )
                    else -> factory.createExoPlayerEngine()
                }
            } catch (e: Exception) {
                Log.e("PlayerEngineManager", "Factory failed to create engine", e)
                throw e
            }
            
            engine.also {
                it.addListener(engineListener)
                attachCollectorsLocked(it)
                currentEngine = it
            }
        }
        return engine
    }

    override fun play() {
        scope.launch {
            commandMutex.withLock {
                ensureEngineLocked().play()
            }
        }
    }

    override fun pause() {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.pause()
            }
        }
    }

    override fun stop() {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.stop()
            }
        }
    }

    override fun release() {
        scope.launch {
            commandMutex.withLock {
                releaseCurrentEngineLocked()
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.seekTo(positionMs)
            }
        }
    }

    override fun setMedia(uri: String, subtitles: List<ExternalSubtitle>) {
        lastMediaUri = uri
        lastSubtitles = subtitles
        autoFallbackEnabled = true
        scope.launch {
            commandMutex.withLock {
                ensureEngineLocked().setMedia(uri, subtitles)
            }
        }
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _volume.value = clamped
        if (clamped > 0f && _isMuted.value) _isMuted.value = false
        scope.launch {
            commandMutex.withLock {
                currentEngine?.setVolume(clamped)
            }
        }
    }

    override fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        scope.launch {
            commandMutex.withLock {
                currentEngine?.setMuted(muted)
            }
        }
    }

    override fun setSubtitleDelay(delayMs: Long) {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.setSubtitleDelay(delayMs)
            }
        }
    }

    override fun selectTrack(track: PlayerTrack) {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.selectTrack(track)
            }
        }
    }

    override fun setTrackTypeDisabled(trackType: Int, disabled: Boolean) {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.setTrackTypeDisabled(trackType, disabled)
            }
        }
    }

    override fun clearTrackOverrides(trackType: Int) {
        scope.launch {
            commandMutex.withLock {
                currentEngine?.clearTrackOverrides(trackType)
            }
        }
    }

    override fun setTunnelingEnabled(enabled: Boolean) {
        scope.launch {
            commandMutex.withLock {
                ensureEngineLocked().setTunnelingEnabled(enabled)
            }
        }
    }

    override fun addListener(listener: PlayerEngine.Listener) {
        listeners.add(listener)
    }

    override fun removeListener(listener: PlayerEngine.Listener) {
        listeners.remove(listener)
    }
}
