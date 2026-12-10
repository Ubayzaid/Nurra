package com.nurra.islamic.audio

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.nurra.islamic.R
import com.nurra.islamic.model.Surah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Qari(
    val id: String,
    val name: String,
    val style: String,
    val baseUrl: String
)

val AVAILABLE_QARIS = listOf(
    Qari("misyari", "Misyari Rasyid Al-Afasi", "Murattal Merdu", "https://server8.mp3quran.net/afs/"),
    Qari("juhany", "Abdullah Al-Juhany", "Imam Masjidil Haram", "https://server11.mp3quran.net/jhn/"),
    Qari("sudais", "Abdul Rahman As-Sudais", "Klasik Mesir", "https://server11.mp3quran.net/sds/"),
    Qari("ghamidi", "Sa'ad Al-Ghamidi", "Murattal Khas", "https://server7.mp3quran.net/s_gmd/"),
    Qari("yasser", "Yasser Al-Dosari", "Khusyu & Menyentuh", "https://server11.mp3quran.net/yasser/")
)

@OptIn(UnstableApi::class)
class MurottalPlayerManager private constructor(context: Context) {

    companion object {
        private const val TAG = "MurottalPlayerManager"

        @Volatile
        private var INSTANCE: MurottalPlayerManager? = null

        fun getInstance(context: Context): MurottalPlayerManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MurottalPlayerManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val appContext = context.applicationContext
    private var exoPlayer: ExoPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _currentSurahId = MutableStateFlow<Int?>(null)
    val currentSurahId: StateFlow<Int?> = _currentSurahId.asStateFlow()

    private val _currentSurahName = MutableStateFlow("")
    val currentSurahName: StateFlow<String> = _currentSurahName.asStateFlow()

    private val _selectedQari = MutableStateFlow(AVAILABLE_QARIS[0])
    val selectedQari: StateFlow<Qari> = _selectedQari.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            exoPlayer?.let { player ->
                try {
                    if (player.isPlaying) {
                        _currentPositionMs.value = player.currentPosition.coerceAtLeast(0L)
                        _durationMs.value = player.duration.coerceAtLeast(0L)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating progress: ${e.message}")
                }
            }
            handler.postDelayed(this, 500)
        }
    }

    init {
        initExoPlayer()
    }

    fun getExoPlayer(): ExoPlayer? {
        initExoPlayer()
        return exoPlayer
    }

    private fun initExoPlayer() {
        if (exoPlayer != null) {
            try {
                // Safely test if current instance is active & valid
                val state = exoPlayer!!.playbackState
                return
            } catch (e: Exception) {
                Log.w(TAG, "ExoPlayer instance was released or invalidated. Recreating instance...")
                exoPlayer = null
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        exoPlayer = ExoPlayer.Builder(appContext)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                        if (isPlaying) {
                            handler.post(updateProgressRunnable)
                        } else {
                            handler.removeCallbacks(updateProgressRunnable)
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                _isBuffering.value = true
                                _errorMessage.value = null
                            }
                            Player.STATE_READY -> {
                                _isBuffering.value = false
                                _errorMessage.value = null
                                _durationMs.value = duration.coerceAtLeast(0L)
                            }
                            Player.STATE_ENDED -> {
                                _isBuffering.value = false
                                _isPlaying.value = false
                                _currentPositionMs.value = _durationMs.value
                            }
                            Player.STATE_IDLE -> {
                                _isBuffering.value = false
                            }
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Log.e(TAG, "ExoPlayer Error: ${error.message}")
                        _isBuffering.value = false
                        _isPlaying.value = false
                        _errorMessage.value = "Gagal memutar audio: Periksa koneksi internet."
                    }
                })
            }
    }

    fun playSurah(surahId: Int, surahName: String) {
        initExoPlayer()

        val qari = _selectedQari.value
        val formattedNumber = "%03d".format(surahId)
        val audioUrl = "${qari.baseUrl}$formattedNumber.mp3"

        if (_currentSurahId.value == surahId && exoPlayer?.playbackState != Player.STATE_IDLE) {
            if (_isPlaying.value) {
                pause()
            } else {
                resume()
            }
            return
        }

        _currentSurahId.value = surahId
        _currentSurahName.value = surahName
        _errorMessage.value = null
        _isBuffering.value = true

        val artworkUri = Uri.parse("android.resource://${appContext.packageName}/${R.drawable.ic_nurra_logo}")

        val mediaMetadata = MediaMetadata.Builder()
            .setTitle("Surah $surahName")
            .setArtist(qari.name)
            .setAlbumTitle("Nurra - Teman Ibadah")
            .setDisplayTitle("Surah $surahName")
            .setSubtitle(qari.name)
            .setArtworkUri(artworkUri)
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(audioUrl))
            .setMediaMetadata(mediaMetadata)
            .build()

        exoPlayer?.apply {
            setMediaItem(mediaItem)
            prepare()
            play()
        }
    }

    fun pause() {
        try {
            exoPlayer?.pause()
        } catch (e: Exception) {
            Log.e(TAG, "Error pausing player: ${e.message}")
        }
        _isPlaying.value = false
    }

    fun resume() {
        initExoPlayer()
        try {
            if (exoPlayer?.playbackState == Player.STATE_ENDED) {
                exoPlayer?.seekTo(0)
            }
            exoPlayer?.play()
            _isPlaying.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Error resuming player: ${e.message}")
            _isPlaying.value = false
        }
    }

    fun togglePlayPause(surahId: Int, surahName: String) {
        initExoPlayer()
        if (_currentSurahId.value == surahId && exoPlayer != null && exoPlayer?.playbackState != Player.STATE_IDLE) {
            if (_isPlaying.value) pause() else resume()
        } else {
            playSurah(surahId, surahName)
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            exoPlayer?.seekTo(positionMs)
            _currentPositionMs.value = positionMs
        } catch (e: Exception) {
            Log.e(TAG, "Error seeking player: ${e.message}")
        }
    }

    fun setQari(qari: Qari, surahList: List<Surah> = emptyList()) {
        _selectedQari.value = qari
        val currentId = _currentSurahId.value
        val currentName = _currentSurahName.value
        if (currentId != null && _isPlaying.value) {
            playSurah(currentId, currentName)
        }
    }

    fun playNextSurah(allSurahs: List<Surah>) {
        val currentId = _currentSurahId.value ?: return
        val nextSurah = allSurahs.find { it.id == currentId + 1 } ?: allSurahs.firstOrNull()
        if (nextSurah != null) {
            playSurah(nextSurah.id, nextSurah.nameLatin)
        }
    }

    fun playPreviousSurah(allSurahs: List<Surah>) {
        val currentId = _currentSurahId.value ?: return
        val prevSurah = allSurahs.find { it.id == currentId - 1 } ?: allSurahs.lastOrNull()
        if (prevSurah != null) {
            playSurah(prevSurah.id, prevSurah.nameLatin)
        }
    }

    fun stopAndRelease() {
        handler.removeCallbacks(updateProgressRunnable)
        try {
            exoPlayer?.stop()
            exoPlayer?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing player: ${e.message}")
        }
        exoPlayer = null
        _isPlaying.value = false
        _isBuffering.value = false
        _currentSurahId.value = null
        _currentSurahName.value = ""
    }
}
