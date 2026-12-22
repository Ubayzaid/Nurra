package com.nurra.islamic.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.nurra.islamic.R
import com.nurra.islamic.model.Ayah
import com.nurra.islamic.model.Surah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Qari(
    val id: String,
    val name: String,
    val style: String,
    val baseUrl: String,
    val verseBaseUrl: String
)

val AVAILABLE_QARIS = listOf(
    Qari(
        id = "misyari",
        name = "Misyari Rasyid Al-Afasi",
        style = "Murattal Merdu",
        baseUrl = "https://server8.mp3quran.net/afs/",
        verseBaseUrl = "https://everyayah.com/data/Alafasy_128kbps/"
    ),
    Qari(
        id = "juhany",
        name = "Abdullah Al-Juhany",
        style = "Imam Masjidil Haram",
        baseUrl = "https://server11.mp3quran.net/jhn/",
        verseBaseUrl = "https://everyayah.com/data/Juhany_128kbps/"
    ),
    Qari(
        id = "sudais",
        name = "Abdul Rahman As-Sudais",
        style = "Klasik Mesir",
        baseUrl = "https://server11.mp3quran.net/sds/",
        verseBaseUrl = "https://everyayah.com/data/Abdurrahmaan_As-Sudais_192kbps/"
    ),
    Qari(
        id = "ghamidi",
        name = "Sa'ad Al-Ghamidi",
        style = "Murattal Khas",
        baseUrl = "https://server7.mp3quran.net/s_gmd/",
        verseBaseUrl = "https://everyayah.com/data/Ghamadi_40kbps/"
    ),
    Qari(
        id = "yasser",
        name = "Yasser Al-Dosari",
        style = "Khusyu & Menyentuh",
        baseUrl = "https://server11.mp3quran.net/yasser/",
        verseBaseUrl = "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/"
    )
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
    private var mediaController: MediaController? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _currentSurahId = MutableStateFlow<Int?>(null)
    val currentSurahId: StateFlow<Int?> = _currentSurahId.asStateFlow()

    private val _currentSurahName = MutableStateFlow("")
    val currentSurahName: StateFlow<String> = _currentSurahName.asStateFlow()

    private val _currentAyahNumber = MutableStateFlow(1)
    val currentAyahNumber: StateFlow<Int> = _currentAyahNumber.asStateFlow()

    private val _selectedQari = MutableStateFlow(AVAILABLE_QARIS[0])
    val selectedQari: StateFlow<Qari> = _selectedQari.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isFollowTilawah = MutableStateFlow(true)
    val isFollowTilawah: StateFlow<Boolean> = _isFollowTilawah.asStateFlow()

    private val _isAutoAdvance = MutableStateFlow(true)
    val isAutoAdvance: StateFlow<Boolean> = _isAutoAdvance.asStateFlow()

    private val _isAyahMode = MutableStateFlow(false)
    val isAyahMode: StateFlow<Boolean> = _isAyahMode.asStateFlow()

    private var currentAyahsList: List<Ayah> = emptyList()
    var onSurahEndedListener: ((Int) -> Unit)? = null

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
            handler.postDelayed(this, 300)
        }
    }

    init {
        initExoPlayer()
    }

    fun getExoPlayer(): ExoPlayer? {
        initExoPlayer()
        return exoPlayer
    }

    private fun ensureAudioServiceStarted() {
        try {
            val intent = Intent(appContext, MurottalAudioService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting MurottalAudioService: ${e.message}")
        }
    }

    private fun connectMediaController() {
        if (mediaController != null) return
        try {
            val sessionToken = SessionToken(appContext, ComponentName(appContext, MurottalAudioService::class.java))
            val controllerFuture = MediaController.Builder(appContext, sessionToken).buildAsync()
            controllerFuture.addListener({
                try {
                    mediaController = controllerFuture.get()
                    Log.d(TAG, "MediaController successfully connected to MurottalAudioService")
                } catch (e: Exception) {
                    Log.e(TAG, "Error getting MediaController: ${e.message}")
                }
            }, ContextCompat.getMainExecutor(appContext))
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting MediaController: ${e.message}")
        }
    }

    private fun initExoPlayer() {
        if (exoPlayer != null) {
            try {
                val state = exoPlayer!!.playbackState
                ensureAudioServiceStarted()
                connectMediaController()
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

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        mediaItem?.mediaId?.let { id ->
                            val parts = id.split("_")
                            if (parts.size == 2) {
                                val sId = parts[0].toIntOrNull()
                                val aNum = parts[1].toIntOrNull()
                                if (sId != null && aNum != null) {
                                    _currentSurahId.value = sId
                                    _currentAyahNumber.value = aNum
                                }
                            }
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
                                if (_isAutoAdvance.value && _currentSurahId.value != null) {
                                    onSurahEndedListener?.invoke(_currentSurahId.value!!)
                                }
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

        ensureAudioServiceStarted()
        connectMediaController()
    }

    fun playAyahPlaylist(surahId: Int, surahName: String, ayahs: List<Ayah>, startVerse: Int = 1) {
        initExoPlayer()
        if (ayahs.isEmpty()) return

        _isAyahMode.value = true
        _currentSurahId.value = surahId
        _currentSurahName.value = surahName
        _currentAyahNumber.value = startVerse
        _errorMessage.value = null
        _isBuffering.value = true
        currentAyahsList = ayahs

        val qari = _selectedQari.value
        val artworkUri = Uri.parse("android.resource://${appContext.packageName}/${R.mipmap.ic_launcher}")

        val mediaItems = ayahs.map { ayah ->
            val formattedSurah = "%03d".format(surahId)
            val formattedAyah = "%03d".format(ayah.verseNumber)
            val audioUrl = "${qari.verseBaseUrl}$formattedSurah$formattedAyah.mp3"

            val mediaMetadata = MediaMetadata.Builder()
                .setTitle("Surah $surahName • Ayat ${ayah.verseNumber}")
                .setArtist(qari.name)
                .setAlbumTitle("Nurra - Tilawah Al-Qur'an")
                .setDisplayTitle("Surah $surahName • Ayat ${ayah.verseNumber}")
                .setSubtitle(qari.name)
                .setArtworkUri(artworkUri)
                .build()

            MediaItem.Builder()
                .setMediaId("${surahId}_${ayah.verseNumber}")
                .setUri(Uri.parse(audioUrl))
                .setMediaMetadata(mediaMetadata)
                .build()
        }

        val targetIndex = (startVerse - 1).coerceIn(0, mediaItems.size - 1)

        exoPlayer?.apply {
            setMediaItems(mediaItems, targetIndex, 0L)
            prepare()
            play()
        }
    }

    fun playSurah(surahId: Int, surahName: String) {
        initExoPlayer()
        _isAyahMode.value = false

        val qari = _selectedQari.value
        val formattedNumber = "%03d".format(surahId)
        val audioUrl = "${qari.baseUrl}$formattedNumber.mp3"

        if (_currentSurahId.value == surahId && !_isAyahMode.value && exoPlayer?.playbackState != Player.STATE_IDLE) {
            if (_isPlaying.value) {
                pause()
            } else {
                resume()
            }
            return
        }

        _currentSurahId.value = surahId
        _currentSurahName.value = surahName
        _currentAyahNumber.value = 1
        _errorMessage.value = null
        _isBuffering.value = true

        val artworkUri = Uri.parse("android.resource://${appContext.packageName}/${R.mipmap.ic_launcher}")

        val mediaMetadata = MediaMetadata.Builder()
            .setTitle("Surah $surahName")
            .setArtist(qari.name)
            .setAlbumTitle("Nurra - Teman Ibadah")
            .setDisplayTitle("Surah $surahName")
            .setSubtitle(qari.name)
            .setArtworkUri(artworkUri)
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId("${surahId}_1")
            .setUri(Uri.parse(audioUrl))
            .setMediaMetadata(mediaMetadata)
            .build()

        exoPlayer?.apply {
            setMediaItem(mediaItem)
            prepare()
            play()
        }
    }

    fun seekToAyah(verseNumber: Int) {
        initExoPlayer()
        if (_isAyahMode.value && exoPlayer != null) {
            val targetIndex = verseNumber - 1
            if (targetIndex in 0 until (exoPlayer?.mediaItemCount ?: 0)) {
                exoPlayer?.seekTo(targetIndex, 0L)
                _currentAyahNumber.value = verseNumber
                if (!_isPlaying.value) resume()
            }
        }
    }

    fun playNextAyah() {
        initExoPlayer()
        if (_isAyahMode.value && exoPlayer?.hasNextMediaItem() == true) {
            exoPlayer?.seekToNextMediaItem()
        }
    }

    fun playPreviousAyah() {
        initExoPlayer()
        if (_isAyahMode.value && exoPlayer?.hasPreviousMediaItem() == true) {
            exoPlayer?.seekToPreviousMediaItem()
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
        val wasPlaying = _isPlaying.value
        _selectedQari.value = qari
        val currentId = _currentSurahId.value
        val currentName = _currentSurahName.value

        if (currentId != null && currentAyahsList.isNotEmpty() && _isAyahMode.value) {
            val currentAyahNum = _currentAyahNumber.value
            val currentPos = exoPlayer?.currentPosition ?: 0L
            val artworkUri = Uri.parse("android.resource://${appContext.packageName}/${R.mipmap.ic_launcher}")

            val mediaItems = currentAyahsList.map { ayah ->
                val formattedSurah = "%03d".format(currentId)
                val formattedAyah = "%03d".format(ayah.verseNumber)
                val audioUrl = "${qari.verseBaseUrl}$formattedSurah$formattedAyah.mp3"

                val mediaMetadata = MediaMetadata.Builder()
                    .setTitle("Surah $currentName • Ayat ${ayah.verseNumber}")
                    .setArtist(qari.name)
                    .setAlbumTitle("Nurra - Tilawah Al-Qur'an")
                    .setDisplayTitle("$currentName • Ayat ${ayah.verseNumber}")
                    .setSubtitle(qari.name)
                    .setArtworkUri(artworkUri)
                    .build()

                MediaItem.Builder()
                    .setMediaId("${currentId}_${ayah.verseNumber}")
                    .setUri(Uri.parse(audioUrl))
                    .setMediaMetadata(mediaMetadata)
                    .build()
            }

            val targetIndex = (currentAyahNum - 1).coerceIn(0, mediaItems.size - 1)
            exoPlayer?.setMediaItems(mediaItems, targetIndex, currentPos)
            exoPlayer?.prepare()
            if (wasPlaying) {
                exoPlayer?.play()
            }
        } else if (currentId != null && wasPlaying) {
            playSurah(currentId, currentName)
        }
    }

    fun setFollowTilawah(enabled: Boolean) {
        _isFollowTilawah.value = enabled
    }

    fun setAutoAdvance(enabled: Boolean) {
        _isAutoAdvance.value = enabled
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
            mediaController?.release()
            mediaController = null
            exoPlayer?.stop()
            exoPlayer?.release()
            appContext.stopService(Intent(appContext, MurottalAudioService::class.java))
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
