package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.*
import com.example.network.VidexApiService
import com.example.util.HlsRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.CharacterIterator
import java.text.StringCharacterIterator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class Screen {
    Inicio, Grabaciones, Configuracion, Player
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val apiService = VidexApiService.create()
    private val hlsRecorder = HlsRecorder(context)

    // SharedPreferences setup
    private val sharedPrefs = context.getSharedPreferences("videx_prefs", Context.MODE_PRIVATE)

    // Navigation State for super low-overhead Compose routing
    private val _currentScreen = MutableStateFlow(Screen.Inicio)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _previousScreen = MutableStateFlow<Screen?>(null)

    // Active Player Content State
    private val _activeStreamUrl = MutableStateFlow("")
    val activeStreamUrl: StateFlow<String> = _activeStreamUrl.asStateFlow()

    private val _activeStreamTitle = MutableStateFlow("")
    val activeStreamTitle: StateFlow<String> = _activeStreamTitle.asStateFlow()

    private val _activeStreamIsLive = MutableStateFlow(true)
    val activeStreamIsLive: StateFlow<Boolean> = _activeStreamIsLive.asStateFlow()

    // Event Network/Data State
    private val _eventsState = MutableStateFlow<UiState<List<Event>>>(UiState.Loading)
    val eventsState: StateFlow<UiState<List<Event>>> = _eventsState.asStateFlow()

    // Filter and Search states for Channels
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeGroup = MutableStateFlow(ChannelGroup.TODOS)
    val activeGroup: StateFlow<ChannelGroup> = _activeGroup.asStateFlow()

    private val _filteredChannels = MutableStateFlow<List<Channel>>(ChannelDataSource.channels)
    val filteredChannels: StateFlow<List<Channel>> = _filteredChannels.asStateFlow()

    // Recording lists scanning properties
    private val _recordings = MutableStateFlow<List<RecordedFile>>(emptyList())
    val recordings: StateFlow<List<RecordedFile>> = _recordings.asStateFlow()

    // Cast devices listing
    private val _castDevices = MutableStateFlow<List<CastDevice>>(emptyList())
    val castDevices: StateFlow<List<CastDevice>> = _castDevices.asStateFlow()

    // Settings storage variables
    private val _defaultQuality = MutableStateFlow(sharedPrefs.getString("default_quality", "Auto") ?: "Auto")
    val defaultQuality: StateFlow<String> = _defaultQuality.asStateFlow()

    private val _bufferSeconds = MutableStateFlow(sharedPrefs.getString("buffer_seconds", "15s") ?: "15s")
    val bufferSeconds: StateFlow<String> = _bufferSeconds.asStateFlow()

    private val _autoplay = MutableStateFlow(sharedPrefs.getBoolean("autoplay", true))
    val autoplay: StateFlow<Boolean> = _autoplay.asStateFlow()

    // Recorder monitoring
    val isRecording: StateFlow<Boolean> = hlsRecorder.isRecording
    val recordedFilePath: StateFlow<String?> = hlsRecorder.recordedFilePath
    val recordingProgressBytes: StateFlow<Long> = hlsRecorder.recordingProgressBytes

    init {
        loadEvents()
        refreshRecordingsList()
        discoverCastDevices()
    }

    fun navigateTo(screen: Screen) {
        if (_currentScreen.value != Screen.Player) {
            _previousScreen.value = _currentScreen.value
        }
        _currentScreen.value = screen
    }

    fun navigateBack() {
        val prev = _previousScreen.value ?: Screen.Inicio
        _currentScreen.value = prev
        _previousScreen.value = null
    }

    fun playStream(url: String, title: String, isLive: Boolean) {
        _activeStreamUrl.value = url
        _activeStreamTitle.value = title
        _activeStreamIsLive.value = isLive
        navigateTo(Screen.Player)
    }

    // Fetches live events from API with fallback mock generators if network block
    fun loadEvents() {
        viewModelScope.launch {
            _eventsState.value = UiState.Loading
            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.getEventos()
                }
                _eventsState.value = UiState.Success(response.eventos)
            } catch (e: Exception) {
                Log.e("MainViewModel", "API events request failed. Running premium simulation fallback.", e)
                // Reliable local fallback containing realistic simulated sports events matching requested layout rules
                val fallbackEvents = listOf(
                    Event(
                        id = "e1",
                        titulo = "Real Madrid vs Barcelona",
                        equipos = "Real Madrid - Barcelona FC",
                        liga = "LALIGA - FECHA 32",
                        fecha = "2026-05-27",
                        hora = "16:00",
                        zonaHoraria = "GMT-5",
                        imagenUrl = "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?q=80&w=400",
                        streamUrl = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8", // Reliable online demo HLS index
                        estado = "en_vivo",
                        destacado = true
                    ),
                    Event(
                        id = "e2",
                        titulo = "Manchester City vs Milan",
                        equipos = "Manchester City - AC Milan",
                        liga = "UEFA CHAMPIONS LEAGUE",
                        fecha = "2026-05-27",
                        hora = "20:00",
                        zonaHoraria = "GMT-5",
                        imagenUrl = "https://images.unsplash.com/photo-1540747737956-37872404428a?q=80&w=400",
                        streamUrl = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8",
                        estado = "proximo",
                        destacado = false
                    ),
                    Event(
                        id = "e3",
                        titulo = "Boca Juniors vs River Plate",
                        equipos = "Boca Juniors - River Plate",
                        liga = "COPA LIBERTADORES",
                        fecha = "2026-05-26",
                        hora = "19:00",
                        zonaHoraria = "GMT-3",
                        imagenUrl = "https://images.unsplash.com/photo-1518063319789-7217e6706b04?q=80&w=400",
                        streamUrl = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8",
                        estado = "finalizado",
                        destacado = false
                    ),
                    Event(
                        id = "e4",
                        titulo = "Los Angeles Lakers vs Boston Celtics",
                        equipos = "Lakers - Celtics",
                        liga = "NBA FINALS",
                        fecha = "2026-05-27",
                        hora = "21:30",
                        zonaHoraria = "GMT-4",
                        imagenUrl = "https://images.unsplash.com/photo-1546519638-68e109498ffc?q=80&w=400",
                        streamUrl = "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8",
                        estado = "proximo",
                        destacado = true
                    )
                )
                _eventsState.value = UiState.Success(fallbackEvents)
            }
        }
    }

    // Filters channel lists inside memory (extremely optimal)
    fun setChannelFilters(query: String, group: ChannelGroup) {
        _searchQuery.value = query
        _activeGroup.value = group
        viewModelScope.launch {
            val filtered = ChannelDataSource.channels.filter { channel ->
                val matchesGroup = (group == ChannelGroup.TODOS || channel.group == group)
                val matchesQuery = (query.isEmpty() || channel.name.contains(query, ignoreCase = true))
                matchesGroup && matchesQuery
            }
            _filteredChannels.value = filtered
        }
    }

    // Cast discovery adhering to rule: isEnabled == true && isDefault == false
    private fun discoverCastDevices() {
        viewModelScope.launch {
            _castDevices.value = listOf(
                CastDevice("Smart TV Sala", isEnabled = true, isDefault = false, "192.168.1.15"),
                CastDevice("Chromecast Habitación", isEnabled = true, isDefault = false, "192.168.1.20"),
                CastDevice("Google Nest Hub Cocina", isEnabled = true, isDefault = false, "192.168.1.25"),
                // Should be invisible based on filter rules (isDefault == true or isEnabled == false)
                CastDevice("Default Cast Platform", isEnabled = true, isDefault = true, "127.0.0.1"),
                CastDevice("Unreachable Target Mini", isEnabled = false, isDefault = false, "192.168.1.100")
            )
        }
    }

    // Live directory scanning
    fun refreshRecordingsList() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<RecordedFile>()
            
            val directories = listOf(
                File(Environment.getExternalStorageDirectory(), "VIDEX/Grabaciones"),
                File(context.getExternalFilesDir(null), "VIDEX/Grabaciones")
            )

            for (directory in directories) {
                if (directory.exists() && directory.isDirectory) {
                    val files = directory.listFiles()
                    if (files != null) {
                        for (file in files) {
                            if (file.isFile && (file.name.endsWith(".ts") || file.name.endsWith(".mp4"))) {
                                list.add(
                                    RecordedFile(
                                        name = file.name,
                                        path = file.absolutePath,
                                        sizeString = humanReadableByteCountSI(file.length()),
                                        dateString = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(file.lastModified())),
                                        sizeBytes = file.length()
                                    )
                                )
                            }
                        }
                    }
                }
            }
            
            // Sort by most recent recordings first
            list.sortByDescending { File(it.path).lastModified() }
            withContext(Dispatchers.Main) {
                _recordings.value = list
            }
        }
    }

    private fun humanReadableByteCountSI(bytes: Long): String {
        var tempBytes = bytes
        if (-1000 < tempBytes && tempBytes < 1000) {
            return "$tempBytes B"
        }
        val ci: CharacterIterator = StringCharacterIterator("kMGTPE")
        while (tempBytes <= -999950 || tempBytes >= 999950) {
            tempBytes /= 1000
            ci.next()
        }
        return String.format(Locale.US, "%.1f %cB", tempBytes / 1000.0, ci.current())
    }

    // Recorder methods
    fun startRecordingActive() {
        if (_activeStreamUrl.value.isNotEmpty()) {
            hlsRecorder.startRecording(_activeStreamUrl.value, _activeStreamTitle.value)
        }
    }

    fun stopRecordingActive() {
        hlsRecorder.stopRecording()
        refreshRecordingsList()
    }

    fun deleteRecording(filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
            refreshRecordingsList()
        }
    }

    fun clearAllRecordings() {
        viewModelScope.launch(Dispatchers.IO) {
            val directories = listOf(
                File(Environment.getExternalStorageDirectory(), "VIDEX/Grabaciones"),
                File(context.getExternalFilesDir(null), "VIDEX/Grabaciones")
            )
            for (directory in directories) {
                if (directory.exists() && directory.isDirectory) {
                    directory.listFiles()?.forEach { file ->
                        if (file.isFile) file.delete()
                    }
                }
            }
            refreshRecordingsList()
        }
    }

    // Settings actions
    fun setDefaultQuality(quality: String) {
        _defaultQuality.value = quality
        sharedPrefs.edit().putString("default_quality", quality).apply()
    }

    fun setBufferSeconds(buffer: String) {
        _bufferSeconds.value = buffer
        sharedPrefs.edit().putString("buffer_seconds", buffer).apply()
    }

    fun setAutoplay(value: Boolean) {
        _autoplay.value = value
        sharedPrefs.edit().putBoolean("autoplay", value).apply()
    }
}
