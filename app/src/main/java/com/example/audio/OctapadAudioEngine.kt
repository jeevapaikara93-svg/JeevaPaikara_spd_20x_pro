package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.BuiltinSound
import com.example.model.CustomSample
import com.example.model.PadConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.pow

class OctapadAudioEngine(private val context: Context) {

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(28)
        .setAudioAttributes(audioAttributes)
        .build()

    private val soundIdToPoolId = ConcurrentHashMap<String, Int>()
    private val poolIdToSoundId = ConcurrentHashMap<Int, String>()
    private val poolIdToLoaded = ConcurrentHashMap<Int, Boolean>()
    private val soundIdToFilePath = ConcurrentHashMap<String, String>()
    private val activeStreams = Collections.synchronizedList(mutableListOf<Int>())
    private val activeMediaPlayers = Collections.synchronizedList(mutableListOf<MediaPlayer>())

    // Per-pad voice tracking for Cut/Mono retrigger mode
    private val lastPadStream = ConcurrentHashMap<Int, Int>()
    private val lastPadMediaPlayer = ConcurrentHashMap<Int, MediaPlayer>()

    // Mute/Choke group tracking (groups 1..3)
    private val muteGroupStreams = ConcurrentHashMap<Int, MutableList<Int>>()
    private val muteGroupMediaPlayers = ConcurrentHashMap<Int, MutableList<MediaPlayer>>()

    @Volatile
    private var initialLatch: CountDownLatch? = null

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                poolIdToLoaded[sampleId] = true
            } else {
                poolIdToSoundId.remove(sampleId)?.let { key ->
                    soundIdToPoolId.remove(key)
                }
            }
            initialLatch?.countDown()
        }
    }

    suspend fun initializeBuiltinSounds() = withContext(Dispatchers.IO) {
        val builtinDir = File(context.filesDir, "builtin_sounds")
        val soundFiles = DrumSynthesizer.ensureBuiltinSoundsGenerated(builtinDir)
        val pendingCount = soundFiles.keys.count { !soundIdToPoolId.containsKey(it) }
        val latch = if (pendingCount > 0) CountDownLatch(pendingCount) else null
        initialLatch = latch

        soundFiles.forEach { (soundId, file) ->
            soundIdToFilePath[soundId] = file.absolutePath
            if (!soundIdToPoolId.containsKey(soundId)) {
                val poolId = soundPool.load(file.absolutePath, 1)
                if (poolId > 0) {
                    soundIdToPoolId[soundId] = poolId
                    poolIdToSoundId[poolId] = soundId
                } else {
                    latch?.countDown()
                }
            }
        }

        latch?.await(3000L, TimeUnit.MILLISECONDS)
        initialLatch = null
    }

    suspend fun preloadCustomSamples(samples: List<CustomSample>) = withContext(Dispatchers.IO) {
        samples.forEach { sample ->
            val file = File(sample.filePath)
            if (file.exists()) {
                val key = "${BuiltinSound.PREFIX_USER}${sample.id}"
                soundIdToFilePath[key] = file.absolutePath
                if (!soundIdToPoolId.containsKey(key) && sample.durationMs in 1..6000 && file.length() <= 1_200_000L) {
                    val poolId = soundPool.load(file.absolutePath, 1)
                    if (poolId > 0) {
                        soundIdToPoolId[key] = poolId
                        poolIdToSoundId[poolId] = key
                    }
                }
            }
        }
    }

    suspend fun importAudioFromUri(uri: Uri): Result<CustomSample> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "audio/wav"
            val rawName = queryDisplayName(uri) ?: "Sample_${System.currentTimeMillis()}"
            val cleanBaseName = rawName.substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9 _-]"), "")
                .trim()
                .ifEmpty { "Imported Sample" }
                .take(28)

            val ext = when {
                rawName.endsWith(".mp3", ignoreCase = true) || mimeType.contains("mpeg") || mimeType.contains("mp3") -> "mp3"
                rawName.endsWith(".ogg", ignoreCase = true) || mimeType.contains("ogg") -> "ogg"
                rawName.endsWith(".m4a", ignoreCase = true) || mimeType.contains("mp4") || mimeType.contains("aac") -> "m4a"
                else -> "wav"
            }

            val sampleId = UUID.randomUUID().toString().replace("-", "").take(12)
            val samplesDir = File(context.filesDir, "user_samples").apply { mkdirs() }
            val destFile = File(samplesDir, "${sampleId}.$ext")

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected audio file")

            if (!destFile.exists() || destFile.length() == 0L) {
                error("Selected audio file is empty")
            }

            val durationMs = readDurationMs(destFile.absolutePath)
            val soundKey = "${BuiltinSound.PREFIX_USER}$sampleId"
            soundIdToFilePath[soundKey] = destFile.absolutePath

            if (durationMs in 1..6000 && destFile.length() <= 1_200_000L) {
                val poolId = soundPool.load(destFile.absolutePath, 1)
                if (poolId > 0) {
                    soundIdToPoolId[soundKey] = poolId
                    poolIdToSoundId[poolId] = soundKey
                }
            }

            CustomSample(
                id = sampleId,
                displayName = cleanBaseName,
                filePath = destFile.absolutePath,
                mimeType = mimeType,
                durationMs = durationMs,
                createdAt = System.currentTimeMillis()
            )
        }
    }

    fun removeCustomSampleFile(sample: CustomSample) {
        val soundKey = "${BuiltinSound.PREFIX_USER}${sample.id}"
        soundIdToPoolId.remove(soundKey)?.let { poolId ->
            poolIdToSoundId.remove(poolId)
            poolIdToLoaded.remove(poolId)
            soundPool.unload(poolId)
        }
        soundIdToFilePath.remove(soundKey)
        runCatching { File(sample.filePath).delete() }
    }

    fun triggerPad(pad: PadConfig, masterVolume: Float) {
        // 1. Stop any active voices in the same Mute/Choke Group
        if (pad.muteGroup > 0) {
            stopMuteGroup(pad.muteGroup)
        }
        // 2. Stop previous voice on this pad if CUT mode is active
        if (pad.retriggerCut) {
            lastPadStream.remove(pad.padIndex)?.let { prevStream ->
                runCatching { soundPool.stop(prevStream) }
            }
            lastPadMediaPlayer.remove(pad.padIndex)?.let { prevMp ->
                activeMediaPlayers.remove(prevMp)
                runCatching {
                    if (prevMp.isPlaying) prevMp.stop()
                    prevMp.release()
                }
            }
        }
        triggerSound(
            soundId = pad.soundId,
            volume = pad.volume,
            masterVolume = masterVolume,
            pan = pad.pan,
            pitchSemitones = pad.pitchSemitones,
            padIndexForTracking = if (pad.retriggerCut) pad.padIndex else null,
            muteGroup = pad.muteGroup
        )
    }

    fun triggerSound(
        soundId: String,
        volume: Float = 0.9f,
        masterVolume: Float = 0.9f,
        pan: Float = 0f,
        pitchSemitones: Int = 0,
        padIndexForTracking: Int? = null,
        muteGroup: Int = 0
    ) {
        val effectiveVol = (volume * masterVolume).coerceIn(0f, 1f)
        if (effectiveVol <= 0.001f) return

        val clampedPan = pan.coerceIn(-1f, 1f)
        val leftVol = effectiveVol * (if (clampedPan <= 0f) 1f else (1f - clampedPan))
        val rightVol = effectiveVol * (if (clampedPan >= 0f) 1f else (1f + clampedPan))
        val rate = 2.0.pow(pitchSemitones.coerceIn(-12, 12) / 12.0).toFloat().coerceIn(0.5f, 2.0f)

        val poolId = soundIdToPoolId[soundId]
        if (poolId != null && poolIdToLoaded[poolId] == true) {
            val streamId = soundPool.play(poolId, leftVol, rightVol, 1, 0, rate)
            if (streamId != 0) {
                if (padIndexForTracking != null) {
                    lastPadStream[padIndexForTracking] = streamId
                }
                if (muteGroup > 0) {
                    val groupList = muteGroupStreams.getOrPut(muteGroup) {
                        Collections.synchronizedList(mutableListOf())
                    }
                    groupList.add(streamId)
                    if (groupList.size > 16) groupList.removeAt(0)
                }
                synchronized(activeStreams) {
                    activeStreams.add(streamId)
                    if (activeStreams.size > 56) {
                        activeStreams.removeAt(0)
                    }
                }
                return
            }
        }

        val path = soundIdToFilePath[soundId] ?: return
        playViaMediaPlayer(path, leftVol, rightVol, rate, padIndexForTracking, muteGroup)
    }

    fun triggerMetronomeClick(accent: Boolean, masterVolume: Float) {
        val key = if (accent) "internal:${DrumSynthesizer.METRO_HIGH_ID}" else "internal:${DrumSynthesizer.METRO_LOW_ID}"
        val clickVol = (0.78f * masterVolume).coerceIn(0f, 1f)
        val poolId = soundIdToPoolId[key]
        if (poolId != null && poolIdToLoaded[poolId] == true) {
            soundPool.play(poolId, clickVol, clickVol, 2, 0, 1.0f)
        } else {
            soundIdToFilePath[key]?.let { path ->
                playViaMediaPlayer(path, clickVol, clickVol, 1.0f, null, 0)
            }
        }
    }

    private fun stopMuteGroup(group: Int) {
        muteGroupStreams[group]?.let { streams ->
            synchronized(streams) {
                streams.forEach { sid -> runCatching { soundPool.stop(sid) } }
                streams.clear()
            }
        }
        muteGroupMediaPlayers[group]?.let { players ->
            synchronized(players) {
                players.forEach { mp ->
                    activeMediaPlayers.remove(mp)
                    runCatching {
                        if (mp.isPlaying) mp.stop()
                        mp.release()
                    }
                }
                players.clear()
            }
        }
    }

    fun stopAll() {
        lastPadStream.clear()
        lastPadMediaPlayer.clear()
        muteGroupStreams.clear()
        muteGroupMediaPlayers.clear()
        synchronized(activeStreams) {
            activeStreams.forEach { streamId ->
                runCatching { soundPool.stop(streamId) }
            }
            activeStreams.clear()
        }
        synchronized(activeMediaPlayers) {
            activeMediaPlayers.forEach { mp ->
                runCatching {
                    if (mp.isPlaying) mp.stop()
                    mp.release()
                }
            }
            activeMediaPlayers.clear()
        }
    }

    private fun playViaMediaPlayer(
        filePath: String,
        leftVol: Float,
        rightVol: Float,
        rate: Float,
        padIndexForTracking: Int?,
        muteGroup: Int
    ) {
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setDataSource(filePath)
                setVolume(leftVol, rightVol)
                setOnCompletionListener { player ->
                    activeMediaPlayers.remove(player)
                    if (padIndexForTracking != null && lastPadMediaPlayer[padIndexForTracking] === player) {
                        lastPadMediaPlayer.remove(padIndexForTracking)
                    }
                    if (muteGroup > 0) {
                        muteGroupMediaPlayers[muteGroup]?.remove(player)
                    }
                    runCatching { player.release() }
                }
                setOnErrorListener { player, _, _ ->
                    activeMediaPlayers.remove(player)
                    if (padIndexForTracking != null && lastPadMediaPlayer[padIndexForTracking] === player) {
                        lastPadMediaPlayer.remove(padIndexForTracking)
                    }
                    if (muteGroup > 0) {
                        muteGroupMediaPlayers[muteGroup]?.remove(player)
                    }
                    runCatching { player.release() }
                    true
                }
                prepare()
                start()
                if (rate != 1.0f) {
                    runCatching {
                        playbackParams = playbackParams.setSpeed(rate)
                    }
                }
            }
            if (padIndexForTracking != null) {
                lastPadMediaPlayer[padIndexForTracking] = mp
            }
            if (muteGroup > 0) {
                muteGroupMediaPlayers.getOrPut(muteGroup) {
                    Collections.synchronizedList(mutableListOf())
                }.add(mp)
            }
            synchronized(activeMediaPlayers) {
                activeMediaPlayers.add(mp)
                if (activeMediaPlayers.size > 10) {
                    val oldest = activeMediaPlayers.removeAt(0)
                    runCatching {
                        if (oldest.isPlaying) oldest.stop()
                        oldest.release()
                    }
                }
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun readDurationMs(path: String): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(path)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
        } catch (_: Exception) {
            1000L
        } finally {
            runCatching { mmr.release() }
        }
    }

    fun release() {
        stopAll()
        soundPool.release()
    }
}
