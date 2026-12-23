package moe.rgsekai.sekaitune.eq

import android.content.Context
import androidx.core.content.edit
import moe.rgsekai.sekaitune.constants.EqualizerBandLevelsMbKey
import moe.rgsekai.sekaitune.constants.EqualizerCustomProfilesJsonKey
import moe.rgsekai.sekaitune.constants.EqualizerEnabledKey
import moe.rgsekai.sekaitune.eq.audio.Biquad
import moe.rgsekai.sekaitune.eq.audio.PeakLimiter
import moe.rgsekai.sekaitune.eq.audio.ResponseCurve
import moe.rgsekai.sekaitune.eq.data.FilterType
import moe.rgsekai.sekaitune.eq.data.ParametricEQ
import moe.rgsekai.sekaitune.eq.data.ParametricEQBand
import moe.rgsekai.sekaitune.playback.EqProfilesPayload
import moe.rgsekai.sekaitune.playback.EqualizerJson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import moe.rgsekai.sekaitune.models.ActiveOutputDevice
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

@Singleton
class EqualizerStore @Inject constructor(
    @ApplicationContext context: Context,
    private val equalizerService: EqualizerService,
) {
    private val prefs = context.getSharedPreferences("equalizer_store", Context.MODE_PRIVATE)
    private val appPrefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saveJob: Job? = null
    private val headroomCurve = ResponseCurve(ResponseCurve.logSpaced(160))
    private val boostRoom = headroomCurve.frequencies.map(PeakLimiter::boostRoomDb).toDoubleArray()

    private val _eq = MutableStateFlow(load("eq") ?: EqSettings())
    val eq: StateFlow<EqSettings> = _eq.asStateFlow()

    private val _presets = MutableStateFlow(load<List<EqPreset>>("presets") ?: emptyList())
    val presets: StateFlow<List<EqPreset>> = _presets.asStateFlow()

    private val _deviceAutoSwitch = MutableStateFlow(prefs.getBoolean("device_auto_switch", false))
    val deviceAutoSwitch: StateFlow<Boolean> = _deviceAutoSwitch.asStateFlow()

    private val _activeDevice = MutableStateFlow<ActiveOutputDevice?>(null)
    val activeDevice: StateFlow<ActiveOutputDevice?> = _activeDevice.asStateFlow()

    private val _deviceProfiles = MutableStateFlow(load<Map<String, EqSettings>>("device_profiles") ?: emptyMap())
    val deviceProfiles: StateFlow<Map<String, EqSettings>> = _deviceProfiles.asStateFlow()

    private var defaultEq: EqSettings = _eq.value

    init {
        migrateLegacyEqualizer()
        defaultEq = _eq.value
        pushEq()
    }

    fun updateEq(transform: (EqSettings) -> EqSettings) {
        _eq.update(transform)
        val updated = _eq.value
        if (_deviceAutoSwitch.value) {
            _activeDevice.value?.let { device ->
                val key = profileKeyFor(device)
                _deviceProfiles.update { it + (key to updated) }
            }
        } else {
            defaultEq = updated
        }
        pushEq()
        scheduleSave()
    }

    fun setDeviceAutoSwitch(enabled: Boolean) {
        if (_deviceAutoSwitch.value == enabled) return
        _deviceAutoSwitch.value = enabled
        prefs.edit { putBoolean("device_auto_switch", enabled) }
        val device = _activeDevice.value
        if (enabled && device != null) {
            val key = profileKeyFor(device)
            val existing = _deviceProfiles.value[key]
            if (existing != null) {
                _eq.value = existing
                pushEq()
            } else {
                _deviceProfiles.update { it + (key to _eq.value) }
                scheduleSave()
            }
        } else if (!enabled) {
            defaultEq = _eq.value
            scheduleSave()
        }
    }

    fun onActiveOutputDeviceChanged(device: ActiveOutputDevice) {
        if (_activeDevice.value == device) return
        _activeDevice.value = device
        if (!_deviceAutoSwitch.value) return
        val key = profileKeyFor(device)
        val target = _deviceProfiles.value[key] ?: defaultEq
        if (_eq.value != target) {
            _eq.value = target
            pushEq()
        }
    }

    fun clearDeviceProfile(key: String) {
        _deviceProfiles.update { it - key }
        val activeKey = _activeDevice.value?.let(::profileKeyFor)
        if (_deviceAutoSwitch.value && activeKey == key) {
            _eq.value = defaultEq
            pushEq()
        }
        scheduleSave()
    }

    fun profileKeyFor(device: ActiveOutputDevice): String =
        if (device.type.isProduct) {
            "${device.type.name}:${device.name.trim().lowercase()}"
        } else {
            device.type.name
        }

    fun savePreset(name: String) {
        val current = _eq.value
        val preset = EqPreset("user_${System.currentTimeMillis()}", name.trim(), current.nodes, current.preamp)
        _presets.update { it + preset }
        updateEq { it.copy(presetId = preset.id) }
    }

    fun deletePreset(id: String) {
        _presets.update { list -> list.filterNot { it.id == id } }
        if (_eq.value.presetId == id) updateEq { it.copy(presetId = null) } else scheduleSave()
    }

    fun autoHeadroom(settings: EqSettings = _eq.value): Double = synchronized(headroomCurve) {
        val response = headroomCurve.response(audibleBands(settings))
        var over = 0.0
        for (i in response.indices) over = max(over, response[i] - boostRoom[i])
        -over
    }

    fun design(settings: EqSettings): ParametricEQ? {
        if (!settings.enabled) return null
        val bands = audibleBands(settings)
        val correctionOn = settings.correctionEnabled && settings.correction != null
        val headroom = when {
            settings.autoPreamp -> autoHeadroom(settings)
            correctionOn -> settings.correction!!.preamp
            else -> 0.0
        }
        val preamp = settings.preamp + headroom
        if (bands.isEmpty() && preamp == 0.0) return null
        return ParametricEQ(preamp = preamp, bands = bands)
    }

    private fun audibleBands(settings: EqSettings): List<ParametricEQBand> {
        val own = settings.nodes.filter(Biquad::isAudible)
        val correction = if (settings.correctionEnabled) settings.correction?.filters.orEmpty() else emptyList()
        return own + correction.filter(Biquad::isAudible)
    }

    private fun pushEq() = equalizerService.apply(design(_eq.value))

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(400)
            prefs.edit {
                putString("eq", json.encodeToString(EqSettings.serializer(), if (_deviceAutoSwitch.value) defaultEq else _eq.value))
                putString(
                    "presets",
                    json.encodeToString(kotlinx.serialization.builtins.ListSerializer(EqPreset.serializer()), _presets.value),
                )
                putString(
                    "device_profiles",
                    json.encodeToString(MapSerializer(String.serializer(), EqSettings.serializer()), _deviceProfiles.value),
                )
            }
        }
    }

    private inline fun <reified T> load(key: String): T? = prefs.getString(key, null)?.let {
        runCatching { json.decodeFromString<T>(it) }.getOrNull()
    }

    private fun migrateLegacyEqualizer() {
        if (prefs.getBoolean("migrated_legacy_eq", false)) return
        runCatching {
            val legacyJson = appPrefs.getString(EqualizerCustomProfilesJsonKey.name, null)
            if (!legacyJson.isNullOrBlank()) {
                val payload = runCatching {
                    EqualizerJson.json.decodeFromString<EqProfilesPayload>(legacyJson)
                }.getOrNull()
                val converted = payload?.profiles?.mapNotNull { profile ->
                    if (profile.bandCenterFreqHz.isEmpty() || profile.bandLevelsMb.isEmpty()) return@mapNotNull null
                    val bands = profile.bandCenterFreqHz.mapIndexed { i, freq ->
                        val levelMb = profile.bandLevelsMb.getOrElse(i) { 0 }
                        val gainDb = levelMb / 100.0
                        ParametricEQBand(
                            frequency = freq.toDouble(),
                            gain = gainDb,
                            q = 1.41,
                            filterType = FilterType.PK,
                        )
                    }
                    val preampDb = profile.outputGainMb / 100.0
                    EqPreset(
                        id = "legacy_${profile.id}",
                        name = profile.name,
                        nodes = bands,
                        preamp = preampDb,
                    )
                }.orEmpty()
                if (converted.isNotEmpty()) {
                    _presets.update { it + converted }
                }
            }

            val legacyEnabled = appPrefs.getBoolean(EqualizerEnabledKey.name, false)
            val legacyLevelsRaw = appPrefs.getString(EqualizerBandLevelsMbKey.name, null)
            if (prefs.getString("eq", null) == null && !legacyLevelsRaw.isNullOrBlank()) {
                val levels = runCatching {
                    EqualizerJson.json.decodeFromString<List<Int>>(legacyLevelsRaw)
                }.getOrNull()
                if (!levels.isNullOrEmpty()) {
                    val nodes = EqPresets.Frequencies.mapIndexed { i, freq ->
                        val levelMb = levels.getOrElse(i) { 0 }
                        ParametricEQBand(
                            frequency = freq,
                            gain = levelMb / 100.0,
                            q = 1.41,
                            filterType = FilterType.PK,
                        )
                    }
                    _eq.value = EqSettings(
                        enabled = legacyEnabled,
                        nodes = nodes,
                        presetId = null,
                    )
                }
            }
        }
        prefs.edit { putBoolean("migrated_legacy_eq", true) }
        scheduleSave()
    }
}

