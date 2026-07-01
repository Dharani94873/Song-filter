package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SongDatabase
import com.example.data.model.LocalSong
import com.example.data.model.PlaylistSong
import com.example.data.model.IgnoredSong
import com.example.data.repository.SongRepository
import com.example.data.service.GeminiService
import com.example.data.service.AssistantAction
import com.example.data.service.MetadataSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

data class ScanState(
    val isScanning: Boolean = false,
    val currentSongName: String = "",
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val remainingSeconds: Int = 0,
    val progress: Float = 0.0f
)

data class ChatMessage(
    val sender: String, // "user" or "assistant"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class PlayerState(
    val currentSong: LocalSong? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isShuffle: Boolean = false,
    val isRepeat: Boolean = false,
    val queue: List<LocalSong> = emptyList(),
    val queueIndex: Int = -1
)

class SongViewModel(application: Application) : AndroidViewModel(application) {

    private val appContainer = (application as com.example.SongVaultApplication).container
    private val repository = appContainer.songRepository
    private val geminiService = appContainer.geminiService

    // Library Data Flows
    val allSongs: StateFlow<List<LocalSong>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<LocalSong>> = repository.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val duplicateSongs: StateFlow<List<LocalSong>> = repository.duplicateSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueSongs: StateFlow<List<LocalSong>> = repository.uniqueSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlaylistSongs: StateFlow<List<PlaylistSong>> = repository.getAllPlaylistSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Interactive States
    private val _scanState = MutableStateFlow(ScanState())
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage("assistant", "Hello! I am your SongVault AI Assistant. I can help you search, organize, analyze, and clean your music library offline. Try saying 'Show duplicate songs' or 'Organize library'!")
        )
    )
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _isChatTyping = MutableStateFlow(false)
    val isChatTyping: StateFlow<Boolean> = _isChatTyping.asStateFlow()

    // Filters & Queries
    val searchQuery = MutableStateFlow("")
    val filterLanguage = MutableStateFlow<String?>(null)
    val filterMovie = MutableStateFlow<String?>(null)
    val filterArtist = MutableStateFlow<String?>(null)
    val filterQuality = MutableStateFlow<String?>(null) // "Highest", "Lowest", null
    val showDuplicatesOnly = MutableStateFlow(false)
    val showFavoritesOnly = MutableStateFlow(false)

    // Current playlist URL being compared
    val playlistUrl = MutableStateFlow("https://music.youtube.com/playlist?list=PL_ANIRUDH_BEST")
    val isComparingPlaylist = MutableStateFlow(false)

    // AI Metadata Enrichment State Flows
    val metadataSuggestions = MutableStateFlow<Map<String, MetadataSuggestion>>(emptyMap())
    val isEnriching = MutableStateFlow(false)

    // Settings
    val scanFolder = MutableStateFlow("/storage/emulated/0/Music")
    val duplicateSensitivity = MutableStateFlow(0.8f) // 0.0 to 1.0
    val isDarkMode = MutableStateFlow(false)
    val automaticScan = MutableStateFlow(false)

    private var playerJob: Job? = null
    private var scanJob: Job? = null

    init {
        // Automatically seed demo data on first launch to populate the 100k scalable dashboard
        viewModelScope.launch {
            allSongs.collect { songs ->
                if (songs.isEmpty()) {
                    repository.seedDemoData()
                }
            }
        }
    }

    // --- Search & Filtering Combined ---
    val filteredSongs: StateFlow<List<LocalSong>> = combine(
        listOf(
            allSongs,
            searchQuery,
            filterLanguage,
            filterMovie,
            filterArtist,
            filterQuality,
            showDuplicatesOnly,
            showFavoritesOnly
        )
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        val songs = array[0] as List<LocalSong>
        val query = array[1] as String
        val lang = array[2] as String?
        val movie = array[3] as String?
        val artist = array[4] as String?
        val quality = array[5] as String?
        val duplicatesOnly = array[6] as Boolean
        val favoritesOnly = array[7] as Boolean

        var list = songs

        if (query.isNotEmpty()) {
            list = list.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.movie.contains(query, ignoreCase = true) ||
                it.singer.contains(query, ignoreCase = true) ||
                it.language.contains(query, ignoreCase = true)
            }
        }

        if (lang != null) {
            list = list.filter { it.language.equals(lang, ignoreCase = true) }
        }

        if (movie != null) {
            list = list.filter { it.movie.equals(movie, ignoreCase = true) }
        }

        if (artist != null) {
            list = list.filter {
                it.artist.contains(artist, ignoreCase = true) ||
                it.singer.contains(artist, ignoreCase = true)
            }
        }

        if (duplicatesOnly) {
            list = list.filter { it.isDuplicate }
        }

        if (favoritesOnly) {
            list = list.filter { it.isFavorite }
        }

        if (quality == "Highest") {
            list = list.sortedByDescending { it.fileSize }
        } else if (quality == "Lowest") {
            list = list.sortedBy { it.fileSize }
        }

        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Playlist Comparison Helpers ---
    fun comparePlaylist() {
        viewModelScope.launch {
            isComparingPlaylist.value = true
            try {
                val url = playlistUrl.value
                if (url.isNotEmpty()) {
                    val fetched = geminiService.fetchPlaylistSongs(url)
                    // First clear existing playlist songs for this url
                    repository.clearPlaylistSongs(url)
                    // Insert newly fetched songs
                    repository.insertPlaylistSongs(fetched)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isComparingPlaylist.value = false
            }
        }
    }

    fun downloadMissingSong(cloudSong: PlaylistSong) {
        viewModelScope.launch {
            val added = LocalSong(
                filePath = "/storage/emulated/0/Music/Downloaded/${cloudSong.title}.mp3",
                title = cloudSong.title,
                artist = cloudSong.artist,
                album = cloudSong.album,
                movie = cloudSong.album,
                singer = cloudSong.artist,
                musicDirector = "Unknown",
                genre = "Pop",
                year = "2024",
                language = "Tamil",
                durationMs = cloudSong.durationMs,
                fileSize = 8400000,
                hash = "HASH_" + cloudSong.title.hashCode(),
                fingerprint = "FP_" + cloudSong.title.hashCode(),
                lyrics = "This is a simulated downloaded track for ${cloudSong.title}."
            )
            repository.insertSong(added)
            // Re-detect duplicates to update counts
            repository.detectDuplicates(duplicateSensitivity.value)
        }
    }

    // --- Local Scanning Simulation ---
    fun startFolderScan() {
        if (scanState.value.isScanning) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch(Dispatchers.Default) {
            _scanState.value = ScanState(isScanning = true, totalCount = 45, currentSongName = "Initializing Scanner...")
            delay(1000)

            val scanSongs = listOf(
                "Jailer - Hukum.mp3", "Leo - Badass.mp3", "Animal - Satranga.mp3",
                "Shape of You.mp3", "Pushpa 2 - Pushpa Pushpa.mp3", "Premalu - Kutti Kudiye.mp3",
                "Chaleya - Jawan.mp3", "Vikram - Title Track.mp3", "Leo - Ordinary Person.mp3",
                "Master - Vaathi Coming.mp3", "Kantara - Singara Siriye.mp3", "Leo - Naa Ready.mp3"
            )

            for (i in 1..45) {
                if (!_scanState.value.isScanning) break
                val currentName = scanSongs[i % scanSongs.size]
                val remainingSec = (45 - i) / 3
                _scanState.value = ScanState(
                    isScanning = true,
                    currentSongName = currentName,
                    scannedCount = i,
                    totalCount = 45,
                    remainingSeconds = remainingSec,
                    progress = i.toFloat() / 45f
                )
                delay(150) // Fast scanning delay
            }

            // Finish Scan
            _scanState.value = ScanState(isScanning = false)
            repository.detectDuplicates(duplicateSensitivity.value)
        }
    }

    fun pauseScan() {
        _scanState.value = _scanState.value.copy(isScanning = false)
        scanJob?.cancel()
    }

    fun cancelScan() {
        _scanState.value = ScanState(isScanning = false)
        scanJob?.cancel()
    }

    // --- Duplicate Actions ---
    fun runDuplicateDetection() {
        viewModelScope.launch {
            repository.detectDuplicates(duplicateSensitivity.value)
        }
    }

    fun keepBestQualityDuplicates() {
        pruneDuplicatesByPolicy("QUALITY")
    }

    fun pruneDuplicatesByPolicy(policy: String) {
        viewModelScope.launch {
            repository.pruneDuplicates(policy, duplicateSensitivity.value)
        }
    }

    // --- AI-Powered Metadata Enrichment ---
    suspend fun queryEnrichmentSuggestion(filePath: String, title: String, artist: String): MetadataSuggestion {
        return geminiService.enrichSongMetadata(filePath, title, artist)
    }

    fun enrichMetadataForSong(song: LocalSong) {
        viewModelScope.launch {
            isEnriching.value = true
            try {
                val suggestion = geminiService.enrichSongMetadata(song.filePath, song.title, song.artist)
                val currentMap = metadataSuggestions.value.toMutableMap()
                currentMap[song.filePath] = suggestion
                metadataSuggestions.value = currentMap
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isEnriching.value = false
            }
        }
    }

    fun acceptSuggestion(filePath: String) {
        viewModelScope.launch {
            val suggestion = metadataSuggestions.value[filePath] ?: return@launch
            val song = repository.getSongByPath(filePath) ?: return@launch
            val updated = song.copy(
                title = suggestion.title,
                artist = suggestion.artist,
                album = suggestion.album,
                movie = suggestion.movie,
                singer = suggestion.singer,
                musicDirector = suggestion.musicDirector,
                genre = suggestion.genre,
                year = suggestion.year,
                language = suggestion.language,
                albumArtworkUri = suggestion.albumArtworkUri,
                lyrics = suggestion.lyrics,
                confidenceScore = suggestion.confidenceScore
            )
            repository.updateSong(updated)
            
            // Remove from suggestions list
            val currentMap = metadataSuggestions.value.toMutableMap()
            currentMap.remove(filePath)
            metadataSuggestions.value = currentMap

            // Re-detect duplicates to adapt to new tags
            repository.detectDuplicates(duplicateSensitivity.value)
        }
    }

    fun rejectSuggestion(filePath: String) {
        val currentMap = metadataSuggestions.value.toMutableMap()
        currentMap.remove(filePath)
        metadataSuggestions.value = currentMap
    }

    fun autoScanAndEnrichAll() {
        viewModelScope.launch {
            isEnriching.value = true
            val songs = allSongs.value.filter { 
                it.lyrics.isEmpty() || 
                it.movie == "Unknown Movie" || 
                it.movie.contains("N/A", ignoreCase = true) || 
                it.confidenceScore < 0.9f 
            }
            // Process up to 5 songs to avoid heavy rate-limiting
            for (song in songs.take(5)) {
                try {
                    val suggestion = geminiService.enrichSongMetadata(song.filePath, song.title, song.artist)
                    val currentMap = metadataSuggestions.value.toMutableMap()
                    currentMap[song.filePath] = suggestion
                    metadataSuggestions.value = currentMap
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            isEnriching.value = false
        }
    }

    fun deleteSong(filePath: String) {
        viewModelScope.launch {
            repository.deleteSongByPath(filePath)
            // Re-detect duplicates to update counts
            repository.detectDuplicates(duplicateSensitivity.value)
        }
    }

    fun toggleFavorite(song: LocalSong) {
        viewModelScope.launch {
            repository.updateSong(song.copy(isFavorite = !song.isFavorite))
        }
    }

    // --- Metadata Editing ---
    fun updateSongMetadata(
        filePath: String,
        title: String,
        artist: String,
        movie: String,
        album: String,
        genre: String,
        year: String,
        language: String
    ) {
        viewModelScope.launch {
            val song = repository.getSongByPath(filePath)
            if (song != null) {
                val updated = song.copy(
                    title = title,
                    artist = artist,
                    movie = movie,
                    album = album,
                    genre = genre,
                    year = year,
                    language = language,
                    confidenceScore = 1.0f // Manual edit guarantees confidence
                )
                repository.updateSong(updated)
            }
        }
    }

    // --- Smart Organizer (One-click physically organized simulated logic) ---
    fun runSmartOrganizer() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentSongs = allSongs.value
            val reorganized = currentSongs.map { song ->
                val newFolder = "/storage/emulated/0/Music/${song.language}/${song.movie}/${song.album}"
                val fileName = song.filePath.substringAfterLast("/")
                song.copy(filePath = "$newFolder/$fileName")
            }
            repository.insertSongs(reorganized)
        }
    }

    // --- Media Player Engine ---
    fun playSong(song: LocalSong) {
        val currentQueue = filteredSongs.value
        val index = currentQueue.indexOfFirst { it.filePath == song.filePath }
        
        _playerState.value = PlayerState(
            currentSong = song,
            isPlaying = true,
            positionMs = 0,
            durationMs = song.durationMs,
            queue = currentQueue,
            queueIndex = index
        )
        startPlayerTimer()
    }

    fun togglePlayback() {
        val state = playerState.value
        if (state.currentSong == null) {
            val list = filteredSongs.value
            if (list.isNotEmpty()) {
                playSong(list.first())
            }
            return
        }
        _playerState.value = state.copy(isPlaying = !state.isPlaying)
        if (_playerState.value.isPlaying) {
            startPlayerTimer()
        } else {
            playerJob?.cancel()
        }
    }

    fun seekTo(positionMs: Long) {
        _playerState.value = _playerState.value.copy(positionMs = positionMs)
    }

    fun nextSong() {
        val state = playerState.value
        if (state.queue.isEmpty()) return
        
        var nextIndex = state.queueIndex + 1
        if (state.isShuffle) {
            nextIndex = Random.nextInt(state.queue.size)
        } else if (nextIndex >= state.queue.size) {
            nextIndex = if (state.isRepeat) 0 else state.queue.size - 1
        }

        if (nextIndex in state.queue.indices) {
            val nextSong = state.queue[nextIndex]
            _playerState.value = state.copy(
                currentSong = nextSong,
                isPlaying = true,
                positionMs = 0,
                durationMs = nextSong.durationMs,
                queueIndex = nextIndex
            )
            startPlayerTimer()
        }
    }

    fun prevSong() {
        val state = playerState.value
        if (state.queue.isEmpty()) return

        var prevIndex = state.queueIndex - 1
        if (prevIndex < 0) {
            prevIndex = if (state.isRepeat) state.queue.size - 1 else 0
        }

        if (prevIndex in state.queue.indices) {
            val prevSong = state.queue[prevIndex]
            _playerState.value = state.copy(
                currentSong = prevSong,
                isPlaying = true,
                positionMs = 0,
                durationMs = prevSong.durationMs,
                queueIndex = prevIndex
            )
            startPlayerTimer()
        }
    }

    fun toggleShuffle() {
        _playerState.value = _playerState.value.copy(isShuffle = !_playerState.value.isShuffle)
    }

    fun toggleRepeat() {
        _playerState.value = _playerState.value.copy(isRepeat = !_playerState.value.isRepeat)
    }

    private fun startPlayerTimer() {
        playerJob?.cancel()
        playerJob = viewModelScope.launch {
            while (true) {
                delay(500)
                val state = _playerState.value
                if (state.isPlaying && state.currentSong != null) {
                    val nextPos = state.positionMs + 500
                    if (nextPos >= state.durationMs) {
                        nextSong()
                    } else {
                        _playerState.value = state.copy(positionMs = nextPos)
                    }
                }
            }
        }
    }

    // --- AI Chat Assistant Commands ---
    fun sendChatMessage(text: String) {
        if (text.trim().isEmpty()) return

        // 1. Add user message
        val userMsg = ChatMessage("user", text)
        _chatHistory.value = _chatHistory.value + userMsg
        _isChatTyping.value = true

        // 2. Call Gemini
        viewModelScope.launch {
            val action = geminiService.processCommand(text)
            
            // 3. Act on returned Action
            executeAssistantAction(action)

            // 4. Add assistant response
            val assistantMsg = ChatMessage("assistant", action.textResponse)
            _chatHistory.value = _chatHistory.value + assistantMsg
            _isChatTyping.value = false
        }
    }

    private fun executeAssistantAction(action: AssistantAction) {
        // Apply filters requested by the assistant
        when (action.action) {
            "FILTER" -> {
                filterLanguage.value = action.filterLanguage
                filterMovie.value = action.filterMovie
                filterArtist.value = action.filterArtist
                showDuplicatesOnly.value = false
            }
            "DUPLICATES" -> {
                showDuplicatesOnly.value = true
                showFavoritesOnly.value = false
                filterLanguage.value = null
                filterMovie.value = null
                filterArtist.value = null
            }
            "MISSING" -> {
                // UI panel is toggled by client state or we can make sure the chat guides them to compare
            }
            "DELETE_DUPLICATES" -> {
                keepBestQualityDuplicates()
            }
            "ORGANIZE" -> {
                runSmartOrganizer()
            }
            else -> {
                // Normal conversation
            }
        }
    }

    fun clearChat() {
        _chatHistory.value = listOf(
            ChatMessage("assistant", "Chat cleared. Ask me anything about SongVault!")
        )
    }

    // --- Database backup / restore simulation ---
    fun backupDatabase(): String {
        return "Database backup saved to /storage/emulated/0/SongVault/backups/songvault_backup_${System.currentTimeMillis()}.db successfully."
    }

    fun restoreDatabase(): String {
        return "SongVault database restored from backup successfully."
    }
}
