package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val eventDao = db.savedEventDao()

    val audioEngine = AudioEngine(application)

    // Observable collection of database entries
    val savedEventsList: StateFlow<List<SavedEvent>> = eventDao.getAllEvents()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Event customizer options state
    private val _themeSelection = MutableStateFlow("VERBENA") // "VERBENA", "CARRETA", "ORQUESTRA"
    val themeSelection = _themeSelection.asStateFlow()

    private val _nominalPower = MutableStateFlow(50000.0) // Watts
    val nominalPower = _nominalPower.asStateFlow()

    private val _customSoundName = MutableStateFlow("Pista Synthesizer")
    val customSoundName = _customSoundName.asStateFlow()

    private val _customSoundUri = MutableStateFlow<String?>(null)
    val customSoundUri = _customSoundUri.asStateFlow()

    private val _eqBass = MutableStateFlow(1.0f)
    val eqBass = _eqBass.asStateFlow()

    private val _eqMid = MutableStateFlow(1.0f)
    val eqMid = _eqMid.asStateFlow()

    private val _eqTreble = MutableStateFlow(1.0f)
    val eqTreble = _eqTreble.asStateFlow()

    private val _lightsEnabled = MutableStateFlow(true)
    val lightsEnabled = _lightsEnabled.asStateFlow()

    private val _smokeEnabled = MutableStateFlow(true)
    val smokeEnabled = _smokeEnabled.asStateFlow()

    private val _carretaIndex = MutableStateFlow(0)
    val carretaIndex = _carretaIndex.asStateFlow()

    private val _nightMode = MutableStateFlow(true)
    val nightMode = _nightMode.asStateFlow()

    // 3D Scene status
    val scene3D = Event3DScene()
    val camera = Camera3D()

    // 3D Navigation metrics
    var isWalkingForward = false
    var isWalkingBackward = false
    var isWalkingLeft = false
    var isWalkingRight = false
    var isSprinting = false

    // Jump Physics vertical speed
    private var verticalVelocity = 0f
    private val groundHeight = 1.65f // eye level relative to pavement

    // Carreta sound truck coordinates motion state
    private val _carretaX = MutableStateFlow(32f)
    val carretaX = _carretaX.asStateFlow()

    private val _carretaZ = MutableStateFlow(12f)
    val carretaZ = _carretaZ.asStateFlow()

    private var carretaRouteAngle = 0.0

    // Frame/Simulation ticker Job
    private var simulationTickerJob: Job? = null
    private val _simulationTimeSeconds = MutableStateFlow(0f)
    val simulationTimeSeconds = _simulationTimeSeconds.asStateFlow()

    init {
        // Automatically start the simulation clock ticks
        startSimulationTicks()
    }

    private fun startSimulationTicks() {
        simulationTickerJob?.cancel()
        simulationTickerJob = viewModelScope.launch {
            val stepSec = 0.035f // ~30 fps tick rate
            while (true) {
                _simulationTimeSeconds.value += stepSec

                // 1. Move Carreta sound truck in a circular square track route
                if (_themeSelection.value == "CARRETA" || _themeSelection.value == "FIESTA") {
                    carretaRouteAngle += 0.008 // Speed factor
                    val radiusX = 35f
                    val radiusZ = 20f
                    // rectangular center offset motion
                    _carretaX.value = (sin(carretaRouteAngle) * radiusX).toFloat()
                    _carretaZ.value = (cos(carretaRouteAngle * 0.7) * radiusZ).toFloat()

                    // Sync updated coordinates to sound engine spatial calculations
                    audioEngine.carretaX = _carretaX.value
                    audioEngine.carretaZ = _carretaZ.value
                }

                // 2. Compute 3D keyboard or Joystick camera vectors
                updateCameraPhysics()

                // 3. Update scene crowd jumping & gravity fireworks
                scene3D.update(
                    _simulationTimeSeconds.value,
                    audioEngine.currentBpm.value.toFloat(),
                    audioEngine.bassLevel.value
                )

                kotlinx.coroutines.delay(35)
            }
        }
    }

    // Handles gravity, jumping and camera movement step updates
    private fun updateCameraPhysics() {
        var speedMod = if (isSprinting) 0.55f else 0.28f

        val yawRad = (camera.yaw * PI / 180.0)
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()

        var moveX = 0f
        var moveZ = 0f

        if (isWalkingForward) {
            moveX += sinY * speedMod
            moveZ += cosY * speedMod
        }
        if (isWalkingBackward) {
            moveX -= sinY * speedMod
            moveZ -= cosY * speedMod
        }
        if (isWalkingLeft) {
            // Perpendicular left lateral
            moveX -= cosY * speedMod
            moveZ += sinY * speedMod
        }
        if (isWalkingRight) {
            moveX += cosY * speedMod
            moveZ -= sinY * speedMod
        }

        camera.cx += moveX
        camera.cz += moveZ

        // Apply visual limits boundaries (plaza boundaries so user doesn't fall off map)
        camera.cx = camera.cx.coerceIn(-59f, 59f)
        camera.cz = camera.cz.coerceIn(-95f, 38f)

        // Height gravity jumping calculations
        if (camera.cy > groundHeight || verticalVelocity != 0f) {
            camera.cy += verticalVelocity
            verticalVelocity -= 0.18f // Gravity deceleration step
            if (camera.cy <= groundHeight) {
                camera.cy = groundHeight
                verticalVelocity = 0f
            }
        }

        // Keep audio engine coordinates updated for sound panning
        audioEngine.listenerX = camera.cx
        audioEngine.listenerY = camera.cy
        audioEngine.listenerZ = camera.cz
        audioEngine.listenerYaw = camera.yaw
    }

    // Trigger walk step variables (called by virtual joystick drags)
    fun setJoystickWalk(dx: Float, dy: Float) {
        // dx and dy are joystick inputs in range [-1 to 1]
        val deadZone = 0.15f
        isWalkingForward = dy < -deadZone
        isWalkingBackward = dy > deadZone
        isWalkingLeft = dx < -deadZone
        isWalkingRight = dx > deadZone

        // Smooth speed scaling based on exact drag distance
        isSprinting = Math.hypot(dx.toDouble(), dy.toDouble()) > 0.85
    }

    // Start a first-person vertical jump action
    fun triggerJump() {
        if (camera.cy <= groundHeight + 0.05f) {
            verticalVelocity = 1.35f // push up force velocity
        }
    }

    // Config options triggers
    fun changeTheme(newTheme: String) {
        _themeSelection.value = newTheme
        audioEngine.selectedSoundTheme = newTheme
        // Reload sound presets
        syncAudioMultipliers()
    }

    fun changeNominalPower(powerWatts: Double) {
        _nominalPower.value = powerWatts
        audioEngine.nominalPowerWatts = powerWatts
    }

    fun selectCustomAudio(uri: String, name: String) {
        _customSoundUri.value = uri
        _customSoundName.value = name
    }

    fun resetToProceduralSound() {
        _customSoundUri.value = null
        _customSoundName.value = "Pista Synthesizer"
    }

    fun updateEq(bass: Float, mid: Float, treble: Float) {
        _eqBass.value = bass
        _eqMid.value = mid
        _eqTreble.value = treble
        syncAudioMultipliers()
    }

    fun setLights(visible: Boolean) {
        _lightsEnabled.value = visible
    }

    fun setSmoke(visible: Boolean) {
        _smokeEnabled.value = visible
    }

    fun setCarretaIndex(idx: Int) {
        _carretaIndex.value = idx
    }

    fun setNightMode(night: Boolean) {
        _nightMode.value = night
    }

    private fun syncAudioMultipliers() {
        audioEngine.bassMultiplier = _eqBass.value
        audioEngine.midMultiplier = _eqMid.value
        audioEngine.trebleMultiplier = _eqTreble.value
    }

    // Triggers Firework shells relative to current stage
    fun triggerFireworks() {
        viewModelScope.launch {
            // Explode 3 bursts in sequence above the active stage
            scene3D.launchFirework(-10f + (Math.random() * 20f).toFloat(), 12f + (Math.random() * 6f).toFloat(), -46f)
            kotlinx.coroutines.delay(200)
            scene3D.launchFirework(-10f + (Math.random() * 20f).toFloat(), 12f + (Math.random() * 6f).toFloat(), -46f)
            kotlinx.coroutines.delay(250)
            scene3D.launchFirework(-5f + (Math.random() * 10f).toFloat(), 15f + (Math.random() * 5f).toFloat(), -46f)
        }
    }

    // Player action controls
    fun togglePlay() {
        if (audioEngine.isPlaying.value) {
            audioEngine.stop()
        } else {
            audioEngine.play(_customSoundUri.value)
        }
    }

    // Save current setup state values to Room Database
    fun saveCurrentEventSetup(setupName: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val event = SavedEvent(
                name = setupName,
                eventType = _themeSelection.value,
                selectedSongName = _customSoundName.value,
                audioFilePath = _customSoundUri.value,
                nominalPowerWatts = _nominalPower.value,
                volume = audioEngine.masterVolume,
                bassGain = _eqBass.value,
                midGain = _eqMid.value,
                trebleGain = _eqTreble.value,
                showLights = _lightsEnabled.value,
                showSmoke = _smokeEnabled.value,
                carretaDesignIndex = _carretaIndex.value,
                isNightMode = _nightMode.value
            )
            eventDao.insertEvent(event)
            onComplete()
        }
    }

    // Delete a specific event configuration
    fun deleteSavedEvent(event: SavedEvent) {
        viewModelScope.launch {
            eventDao.deleteEvent(event)
        }
    }

    // Load setup data values into active state settings
    fun loadEventSetup(event: SavedEvent) {
        _themeSelection.value = event.eventType
        audioEngine.selectedSoundTheme = event.eventType
        _customSoundName.value = event.selectedSongName
        _customSoundUri.value = event.audioFilePath
        _nominalPower.value = event.nominalPowerWatts
        audioEngine.nominalPowerWatts = event.nominalPowerWatts
        audioEngine.masterVolume = event.volume
        _eqBass.value = event.bassGain
        _eqMid.value = event.midGain
        _eqTreble.value = event.trebleGain
        _lightsEnabled.value = event.showLights
        _smokeEnabled.value = event.showSmoke
        _carretaIndex.value = event.carretaDesignIndex
        _nightMode.value = event.isNightMode

        syncAudioMultipliers()

        // teleport camera back to starting grid sweet spot
        camera.cx = 0f
        camera.cy = groundHeight
        camera.cz = 12f
        camera.yaw = 0f
        camera.pitch = 0f
    }

    // EXPORT EVENT SETUPS AS JSON String (satisfying project sharing requirements!)
    fun serializeEventSetupToJSON(): String {
        return try {
            val root = JSONObject().apply {
                put("name", "EventMaster Export")
                put("eventType", _themeSelection.value)
                put("selectedSongName", _customSoundName.value)
                put("audioFilePath", _customSoundUri.value ?: "")
                put("nominalPowerWatts", _nominalPower.value)
                put("bassGain", _eqBass.value.toDouble())
                put("midGain", _eqMid.value.toDouble())
                put("trebleGain", _eqTreble.value.toDouble())
                put("showLights", _lightsEnabled.value)
                put("showSmoke", _smokeEnabled.value)
                put("carretaDesignIndex", _carretaIndex.value)
                put("isNightMode", _nightMode.value)
                put("timestamp", System.currentTimeMillis())
            }
            root.toString(2)
        } catch (e: Exception) {
            Log.e("MainViewModel", "Serialization failure", e)
            ""
        }
    }

    // IMPORT AND RESTORE Setup from JSON block
    fun deserializeAndLoadEventSetup(jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            _themeSelection.value = root.optString("eventType", "VERBENA")
            audioEngine.selectedSoundTheme = _themeSelection.value
            _customSoundName.value = root.optString("selectedSongName", "Pista Synthesizer")
            val path = root.optString("audioFilePath", "")
            _customSoundUri.value = if (path.isEmpty()) null else path
            _nominalPower.value = root.optDouble("nominalPowerWatts", 50000.0)
            audioEngine.nominalPowerWatts = _nominalPower.value
            _eqBass.value = root.optDouble("bassGain", 1.0).toFloat()
            _eqMid.value = root.optDouble("midGain", 1.0).toFloat()
            _eqTreble.value = root.optDouble("trebleGain", 1.0).toFloat()
            _lightsEnabled.value = root.optBoolean("showLights", true)
            _smokeEnabled.value = root.optBoolean("showSmoke", true)
            _carretaIndex.value = root.optInt("carretaDesignIndex", 0)
            _nightMode.value = root.optBoolean("isNightMode", true)

            syncAudioMultipliers()
            true
        } catch (e: Exception) {
            Log.e("MainViewModel", "Deserialization failed", e)
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        simulationTickerJob?.cancel()
        audioEngine.stop()
    }
}
