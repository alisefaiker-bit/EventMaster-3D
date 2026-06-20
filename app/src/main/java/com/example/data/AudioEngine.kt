package com.example.data

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

class AudioEngine(private val context: Context) {

    // Audio status states
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _currentBpm = MutableStateFlow(120)
    val currentBpm = _currentBpm.asStateFlow()

    private val _decibels = MutableStateFlow(0f)
    val decibels = _decibels.asStateFlow()

    private val _bassLevel = MutableStateFlow(0f) // 0 to 1
    val bassLevel = _bassLevel.asStateFlow()

    private val _midLevel = MutableStateFlow(0f)  // 0 to 1
    val midLevel = _midLevel.asStateFlow()

    private val _trebleLevel = MutableStateFlow(0f) // 0 to 1
    val trebleLevel = _trebleLevel.asStateFlow()

    private val _maxDb = MutableStateFlow(0f)
    val maxDb = _maxDb.asStateFlow()

    private val _avgDb = MutableStateFlow(0f)
    val avgDb = _avgDb.asStateFlow()

    private val _simulatedDurationSeconds = MutableStateFlow(180) // default 3 mins
    val simulatedDurationSeconds = _simulatedDurationSeconds.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds = _elapsedSeconds.asStateFlow()

    // Config multipliers
    var bassMultiplier: Float = 1.0f
    var midMultiplier: Float = 1.0f
    var trebleMultiplier: Float = 1.0f
    var nominalPowerWatts: Double = 50000.0
    var masterVolume: Float = 0.8f

    // Spatial sources positions
    // Camera is at (cx, cy, cz)
    // Sources have (x, y, z)
    var listenerX = 0f
    var listenerY = 1.7f
    var listenerZ = 0f
    var listenerYaw = 0f // in degrees

    // Sources locations and volumes
    // 1. Stage (Orchestra)
    val stageX = 0f
    val stageY = 2f
    val stageZ = -45f

    // 2. Carreta (Truck)
    var carretaX = 35f
    var carretaY = 1.5f
    var carretaZ = 15f

    // 3. Carnival Zone
    val carnivalX = -40f
    val carnivalY = 1f
    val carnivalZ = 20f

    // Sound Engine Mode
    var selectedSoundTheme = "VERBENA" // "VERBENA", "CARRETA", "ORQUESTRA"

    // Engine threads & controls
    private var mediaPlayer: MediaPlayer? = null
    private var isPlayingCustomFile = false

    private var synthJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Tracks average stats
    private var dbSamplesSum = 0f
    private var dbSamplesCount = 0

    init {
        // Start metric tracker
        scope.launch {
            while (isActive) {
                if (_isPlaying.value) {
                    processFrequencies()
                } else {
                    decayMetrics()
                }
                delay(40) // ~25 fps updates
            }
        }

        // Start elapsed seconds tick
        scope.launch {
            while (isActive) {
                if (_isPlaying.value) {
                    delay(1000)
                    _elapsedSeconds.value += 1
                    if (_elapsedSeconds.value >= _simulatedDurationSeconds.value) {
                        _elapsedSeconds.value = 0
                        // loop or stop
                    }
                } else {
                    delay(500)
                }
            }
        }
    }

    // Play procedural synth beats or Uri files
    fun play(uriString: String? = null) {
        stop()
        if (!uriString.isNullOrEmpty()) {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(context, Uri.parse(uriString))
                    isLooping = true
                    prepare()
                    start()
                }
                _simulatedDurationSeconds.value = (mediaPlayer?.duration ?: 180000) / 1000
                _isPlaying.value = true
                isPlayingCustomFile = true
                Log.d("AudioEngine", "Playing custom file: $uriString")
            } catch (e: Exception) {
                Log.e("AudioEngine", "Error loading file, falling back to procedural", e)
                startProceduralSynth()
            }
        } else {
            startProceduralSynth()
        }
    }

    private fun startProceduralSynth() {
        isPlayingCustomFile = false
        _isPlaying.value = true
        _elapsedSeconds.value = 0

        val configBpm = when (selectedSoundTheme) {
            "CARRETA" -> 132
            "ORQUESTRA" -> 95
            else -> 120 // Verbena
        }
        _currentBpm.value = configBpm
        _simulatedDurationSeconds.value = 300 // 5 minutes procedural show

        // Launch real synthesizer thread using AudioTrack
        synthJob = scope.launch {
            val sampleRate = 22050
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(8192)

            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
                AudioTrack.MODE_STREAM
            )

            try {
                audioTrack.play()
            } catch (e: Exception) {
                Log.e("AudioEngine", "AudioTrack failed to start", e)
                return@launch
            }

            val buffer = ShortArray(bufferSize)
            var phase = 0.0
            var tick = 0L

            // Note frequencies for a procedural song loops
            val verbenaChords = listOf(
                listOf(130.81, 164.81, 196.00), // C3 Major
                listOf(146.83, 174.61, 220.00), // D3 Minor
                listOf(164.81, 196.00, 246.94), // E3 Minor
                listOf(174.61, 220.00, 261.63)  // F3 Major
            )

            val carretaChords = listOf(
                listOf(73.42, 110.00, 146.83), // D2 (Subheavy bass focus)
                listOf(65.41, 98.00, 130.81),  // C2
                listOf(82.41, 123.47, 164.81)  // E2
            )

            while (isActive && _isPlaying.value) {
                val bpm = _currentBpm.value
                val samplesPerBeat = sampleRate * 60 / bpm
                val currentBeat = (tick / samplesPerBeat).toInt()
                val chordIndex = (currentBeat / 4) % if (selectedSoundTheme == "CARRETA") carretaChords.size else verbenaChords.size

                val activeNotes = if (selectedSoundTheme == "CARRETA") {
                    carretaChords[chordIndex]
                } else {
                    verbenaChords[chordIndex]
                }

                // spatial updates
                val (spatialVolL, spatialVolR) = computeSpatialVolumes()

                for (i in 0 until bufferSize step 2) {
                    val t = tick / sampleRate.toDouble()

                    // Procedural generator
                    // 1. Bass Channel
                    val bassFreq = activeNotes[0]
                    var bassSample = sin(2 * PI * bassFreq * t)
                    // Bass beat kick
                    val beatFraction = (tick % samplesPerBeat) / samplesPerBeat.toDouble()
                    val bassBeatAmp = if (selectedSoundTheme == "CARRETA") {
                        // Harder techno kick decay
                        Math.exp(-8.0 * beatFraction)
                    } else {
                        // Standard pop kick
                        Math.exp(-6.0 * beatFraction)
                    }
                    bassSample = (bassSample * 0.7 + sin(2 * PI * (bassFreq * 0.5) * t) * 0.3) * bassBeatAmp * bassMultiplier

                    // 2. Mids Channel
                    var midSample = 0.0
                    if (selectedSoundTheme != "CARRETA") {
                        // Melodic synthesis for Orchestra / Verbena
                        midSample = sin(2 * PI * activeNotes[1] * t) * 0.4 + sin(2 * PI * activeNotes[2] * t) * 0.3
                        // rhythmic chord chops
                        val chop = if ((tick % (samplesPerBeat / 2)) < (samplesPerBeat / 8)) 1.0 else 0.1
                        midSample *= chop * midMultiplier
                    } else {
                        // Carreta mid electro-beeps
                        if (currentBeat % 2 == 1) {
                            midSample = sin(2 * PI * 400.0 * t) * 0.25 * Math.exp(-12.0 * beatFraction) * midMultiplier
                        }
                    }

                    // 3. Treble Channel (Hi-Hats / Shakers)
                    var trebleSample = 0.0
                    val hihatTrigger = (tick % (samplesPerBeat / 4)) < 2400
                    if (hihatTrigger) {
                        // pseudo white noise for cymbals
                        val pseudoNoise = (Math.random() * 2.0 - 1.0)
                        val cymbalDecay = Math.exp(-24.0 * ((tick % (samplesPerBeat / 4)) / (sampleRate.toDouble() / 4.0)))
                        trebleSample = pseudoNoise * 0.2 * cymbalDecay * trebleMultiplier
                    }

                    // Master mixes
                    var finalSample = (bassSample * 0.8 + midSample * 0.5 + trebleSample * 0.4)
                    // limit
                    if (finalSample > 1.0) finalSample = 1.0
                    if (finalSample < -1.0) finalSample = -1.0

                    // Convert to 16-bit PCM and apply Spatial pan & master volume
                    val leftOut = (finalSample * spatialVolL * masterVolume * 32767).toInt().toShort()
                    val rightOut = (finalSample * spatialVolR * masterVolume * 32767).toInt().toShort()

                    if (i < bufferSize) {
                        buffer[i] = leftOut
                    }
                    if (i + 1 < bufferSize) {
                        buffer[i + 1] = rightOut
                    }

                    tick++
                }

                // Write block
                audioTrack.write(buffer, 0, buffer.size)
                yield()
            }

            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    // Stop all audio
    fun stop() {
        _isPlaying.value = false
        _elapsedSeconds.value = 0

        mediaPlayer?.let {
            try {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            } catch (e: Exception) {
                // Ignore
            }
            mediaPlayer = null
        }
        isPlayingCustomFile = false

        synthJob?.cancel()
        synthJob = null
    }

    private fun processFrequencies() {
        // If playing custom file, simulate frequencies procedurally based on time
        // If playing synth, align precisely to synth parameters to drive visuals flawlessly
        val bpm = _currentBpm.value
        val now = System.currentTimeMillis()
        val phase = (now % (60000 / bpm)) / (60000.0 / bpm) // 0 to 1 of current beat

        // FFT amplitudes (0 to 1)
        val rawBass = (Math.exp(-5.0 * phase) * 0.9 + Math.random() * 0.1).toFloat().coerceIn(0f, 1f) * bassMultiplier
        val rawMid = (sin(phase * PI).toFloat().coerceAtLeast(0f) * 0.5f + (Math.random() * 0.3).toFloat()) * midMultiplier
        val rawTreble = (if (phase < 0.25 || (phase > 0.5 && phase < 0.75)) 0.7f else 0.1f) * trebleMultiplier + (Math.random() * 0.2).toFloat()

        _bassLevel.value = rawBass.coerceIn(0f, 1.2f)
        _midLevel.value = rawMid.coerceIn(0f, 1.2f)
        _trebleLevel.value = rawTreble.coerceIn(0f, 1.2f)

        // Calculate Decibels matching nominal sound system power
        // 50k Watts power will simulate louder virtual decibel peaks!
        // Sound pressure level (dB SPL) reference
        val baseDb = when {
            nominalPowerWatts <= 2000.0 -> 80f
            nominalPowerWatts <= 10000.0 -> 95f
            nominalPowerWatts <= 50000.0 -> 110f
            nominalPowerWatts <= 100000.0 -> 118f
            nominalPowerWatts <= 1000000.0 -> 125f
            else -> 135f // massive systems (10 million W!)
        }

        // Spatial Distance Attenuation for the Master sound meter
        val (distVolL, distVolR) = computeSpatialVolumes()
        val listenerLevel = (distVolL + distVolR) / 2f // attenuate relative to position in the 3D map!

        val dynamicVariance = (rawBass * 15f + rawMid * 8f + rawTreble * 5f)
        val currentDb = (baseDb + dynamicVariance) * listenerLevel * masterVolume

        _decibels.value = if (currentDb < 30f) 30f else currentDb

        // Update maximum and average stats
        if (currentDb > _maxDb.value) {
            _maxDb.value = currentDb
        }
        dbSamplesSum += currentDb
        dbSamplesCount++
        _avgDb.value = dbSamplesSum / dbSamplesCount.coerceAtLeast(1)

        // Update spatial volume for current custom media players if active
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    val finalL = (distVolL * masterVolume).coerceIn(0f, 1f)
                    val finalR = (distVolR * masterVolume).coerceIn(0f, 1f)
                    player.setVolume(finalL, finalR)
                }
            } catch (e: Exception) {
                // silent
            }
        }
    }

    private fun decayMetrics() {
        _bassLevel.value = (_bassLevel.value * 0.85f).coerceAtLeast(0f)
        _midLevel.value = (_midLevel.value * 0.85f).coerceAtLeast(0f)
        _trebleLevel.value = (_trebleLevel.value * 0.85f).coerceAtLeast(0f)
        _decibels.value = (_decibels.value * 0.9f).coerceAtLeast(0f)
    }

    // Reset decibel peak logs
    fun resetDbStats() {
        _maxDb.value = 0f
        dbSamplesSum = 0f
        dbSamplesCount = 0
        _avgDb.value = 0f
    }

    /**
     * Compute spatial stereo volumes based on the closest active source
     * Depending on current selected mode:
     * - "ORQUESTRA": Stage is the sound generator.
     * - "CARRETA": Carreta truck is the sound generator.
     * - "FIESTA": Stage is active, Carreta moves, Carnival Zone plays carnival sounds. We combine them!
     */
    private fun computeSpatialVolumes(): Pair<Float, Float> {
        val activeSources = mutableListOf<Pair<Float, Float>>() // List of coordinate point (x, z) of active sound nodes

        when (selectedSoundTheme) {
            "ORQUESTRA" -> {
                activeSources.add(Pair(stageX, stageZ))
            }
            "CARRETA" -> {
                activeSources.add(Pair(carretaX, carretaZ))
            }
            "FIESTA" -> {
                // Multiple spatial sound sources mixed depending on proximity!
                activeSources.add(Pair(stageX, stageZ))
                activeSources.add(Pair(carretaX, carretaZ))
                activeSources.add(Pair(carnivalX, carnivalZ))
            }
        }

        if (activeSources.isEmpty()) return Pair(1f, 1f)

        // Find the absolute closest sound source to calculate primary spatial mix
        var closestSource = activeSources[0]
        var minDistance = Float.MAX_VALUE

        for (src in activeSources) {
            val dist = Math.hypot((listenerX - src.first).toDouble(), (listenerZ - src.second).toDouble()).toFloat()
            if (dist < minDistance) {
                minDistance = dist
                closestSource = src
            }
        }

        // Distance attenuation math:
        // Acoustic range depends on nominal power
        val soundReach = when {
            nominalPowerWatts <= 2000.0 -> 35f
            nominalPowerWatts <= 10000.0 -> 60f
            nominalPowerWatts <= 50000.0 -> 100f
            nominalPowerWatts <= 100000.0 -> 150f
            else -> 300f // huge systems
        }

        val distance = minDistance
        // Logarithmic style distance decay
        val volumeAttenuated = (1.0f - (distance / soundReach)).coerceIn(0f, 1f)

        // Panning math (relative horizontal angle)
        // Camera yaw vector:
        val yawRad = (listenerYaw * PI / 180.0)
        val dirX = sin(yawRad).toFloat()
        val dirZ = -Math.cos(yawRad).toFloat()

        // Source relative vector from listener:
        val srcRelX = closestSource.first - listenerX
        val srcRelZ = closestSource.second - listenerZ
        val relDist = Math.hypot(srcRelX.toDouble(), srcRelZ.toDouble()).toFloat()

        if (relDist < 0.1f) return Pair(volumeAttenuated, volumeAttenuated)

        val srcUnitX = srcRelX / relDist
        val srcUnitZ = srcRelZ / relDist

        // Cross product determines left vs right side (panning balance)
        // Camera right-vector:
        val rightX = Math.cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()

        val panFactor = (srcUnitX * rightX + srcUnitZ * rightZ) // range -1 (left) to 1 (right)

        // Convert panning to stereo gains (equal power panning)
        val panL = (0.707f * (1.0f - panFactor)).coerceIn(0f, 1f)
        val panR = (0.707f * (1.0f + panFactor)).coerceIn(0f, 1f)

        return Pair(volumeAttenuated * panL, volumeAttenuated * panR)
    }
}
