package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicPlayerController
import com.example.audio.PlayerState
import com.example.audio.TrackDownloader
import com.example.data.local.DownloadStatus
import com.example.data.local.MusicDatabase
import com.example.data.local.ThemePreferencesStore
import com.example.data.local.TrackEntity
import com.example.data.remote.WorldLanguagePreset
import com.example.data.remote.WorldLanguagePresets
import com.example.data.remote.WorldwideMusicService
import com.example.data.repository.MusicRepository
import com.example.data.repository.OrderedPlaylist
import com.example.ui.theme.AmbientMotionStyle
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
    DISCOVER("Discover"),
    WORLD("World"),
    PLAYLISTS("Playlists"),
    OFFLINE("Offline"),
    THEMES("Themes"),
}

enum class WorldSourceFilter(val label: String) {
    ALL("All"),
    FULL_TRACKS("Full Songs"),
    CATALOG("Previews"),
    LIVE_RADIO("Live Radio"),
}

data class WorldUiState(
    val query: String = "",
    val selectedLanguage: WorldLanguagePreset = WorldLanguagePresets.first(),
    val sourceFilter: WorldSourceFilter = WorldSourceFilter.ALL,
    val isLoading: Boolean = false,
    val results: List<TrackEntity> = emptyList(),
    val errorMessage: String? = null,
    val hasLoadedOnce: Boolean = false,
)

data class HomeUiState(
    val allTracks: List<TrackEntity> = emptyList(),
    val favoriteTracks: List<TrackEntity> = emptyList(),
    val offlineTracks: List<TrackEntity> = emptyList(),
    val downloadingTracks: List<TrackEntity> = emptyList(),
    val playlists: List<OrderedPlaylist> = emptyList(),
    val themePreferences: ThemePreferences = ThemePreferences(),
    val selectedDestination: AppDestination = AppDestination.DISCOVER,
    val selectedPlaylistId: String? = null,
    val searchQuery: String = "",
    val selectedGenre: String = "All",
    val isNowPlayingExpanded: Boolean = false,
    val isQueueSheetOpen: Boolean = false,
    val trackForPlaylistSheet: TrackEntity? = null,
    val isCreatePlaylistDialogOpen: Boolean = false,
    val totalOfflineBytes: Long = 0L,
) {
    val genres: List<String>
        get() = listOf("All") + allTracks.map { it.genre }.distinct().sorted()

    val filteredDiscoverTracks: List<TrackEntity>
        get() {
            val base = if (themePreferences.offlineOnlyMode) offlineTracks else allTracks
            val byGenre = if (selectedGenre == "All") base else base.filter { it.genre == selectedGenre }
            val q = searchQuery.trim().lowercase()
            return if (q.isEmpty()) byGenre else byGenre.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.genre.lowercase().contains(q)
            }
        }

    val selectedPlaylist: OrderedPlaylist?
        get() = selectedPlaylistId?.let { id -> playlists.firstOrNull { it.playlist.id == id } }

    val featuredTrack: TrackEntity?
        get() = filteredDiscoverTracks.firstOrNull() ?: allTracks.firstOrNull()
}

private data class NavUiFlags(
    val destination: AppDestination = AppDestination.DISCOVER,
    val selectedPlaylistId: String? = null,
    val searchQuery: String = "",
    val selectedGenre: String = "All",
    val isNowPlayingExpanded: Boolean = false,
    val isQueueSheetOpen: Boolean = false,
    val trackForPlaylistSheet: TrackEntity? = null,
    val isCreatePlaylistDialogOpen: Boolean = false,
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MusicDatabase.getInstance(application)
    private val prefsStore = ThemePreferencesStore(application)
    private val repository = MusicRepository(application, database.musicDao(), prefsStore)
    private val worldService = WorldwideMusicService()
    private val navFlags = MutableStateFlow(NavUiFlags())
    private val _worldState = MutableStateFlow(WorldUiState())
    val worldState: StateFlow<WorldUiState> = _worldState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val playerController = MusicPlayerController(
        context = application,
        scope = viewModelScope,
        onTrackStarted = { trackId -> viewModelScope.launch { repository.recordPlay(trackId) } },
        onErrorMessage = { msg -> _messages.tryEmit(msg) },
    )

    private val downloader = TrackDownloader(
        context = application,
        repository = repository,
        scope = viewModelScope,
    )

    val playerState: StateFlow<PlayerState> = playerController.state

    val uiState: StateFlow<HomeUiState> = combine(
        repository.allTracks,
        repository.orderedPlaylists,
        repository.themePreferences,
        navFlags,
    ) { tracks, playlists, themePrefs, flags ->
        playerController.syncTrackMetadata(tracks)
        val favorites = tracks.filter { it.isFavorite }
        val offline = tracks.filter { it.isAvailableOffline }
        val downloading = tracks.filter { it.status == DownloadStatus.DOWNLOADING }
        val totalBytes = offline.sumOf { it.fileSizeBytes }
        HomeUiState(
            allTracks = tracks,
            favoriteTracks = favorites,
            offlineTracks = offline,
            downloadingTracks = downloading,
            playlists = playlists,
            themePreferences = themePrefs,
            selectedDestination = flags.destination,
            selectedPlaylistId = flags.selectedPlaylistId,
            searchQuery = flags.searchQuery,
            selectedGenre = flags.selectedGenre,
            isNowPlayingExpanded = flags.isNowPlayingExpanded,
            isQueueSheetOpen = flags.isQueueSheetOpen,
            trackForPlaylistSheet = flags.trackForPlaylistSheet,
            isCreatePlaylistDialogOpen = flags.isCreatePlaylistDialogOpen,
            totalOfflineBytes = totalBytes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectDestination(destination: AppDestination) {
        navFlags.update {
            it.copy(
                destination = destination,
                selectedPlaylistId = if (destination == AppDestination.PLAYLISTS) it.selectedPlaylistId else null,
            )
        }
        if (destination == AppDestination.WORLD && !_worldState.value.hasLoadedOnce) {
            searchWorldMusic()
        }
    }

    fun updateWorldQuery(query: String) {
        _worldState.update { it.copy(query = query) }
    }

    fun selectWorldLanguage(preset: WorldLanguagePreset) {
        _worldState.update { it.copy(selectedLanguage = preset, query = "") }
        searchWorldMusic(customQuery = preset.songQuery, preset = preset)
    }

    fun selectWorldSourceFilter(filter: WorldSourceFilter) {
        _worldState.update { it.copy(sourceFilter = filter) }
        searchWorldMusic()
    }

    fun searchWorldMusic(
        customQuery: String? = null,
        preset: WorldLanguagePreset = _worldState.value.selectedLanguage,
    ) {
        val current = _worldState.value
        val activeQuery = (customQuery ?: current.query).trim().ifBlank { preset.songQuery }
        val userTypedQuery = (customQuery == null && current.query.isNotBlank())
        val filter = current.sourceFilter

        viewModelScope.launch {
            _worldState.update { it.copy(isLoading = true, errorMessage = null, hasLoadedOnce = true) }
            try {
                val combined = coroutineScope {
                    val audiusDeferred = if (filter == WorldSourceFilter.ALL || filter == WorldSourceFilter.FULL_TRACKS) {
                        async { worldService.searchAudiusTracks(activeQuery, limit = 16) }
                    } else null
                    val itunesDeferred = if (filter == WorldSourceFilter.ALL || filter == WorldSourceFilter.CATALOG) {
                        async {
                            worldService.searchItunesSongs(
                                query = activeQuery,
                                country = if (userTypedQuery) "US" else preset.itunesCountry,
                                limit = 18,
                            )
                        }
                    } else null
                    val radioDeferred = if (filter == WorldSourceFilter.ALL || filter == WorldSourceFilter.LIVE_RADIO) {
                        async {
                            worldService.searchRadioStations(
                                query = if (userTypedQuery) activeQuery else null,
                                language = if (userTypedQuery) null else preset.radioLanguage,
                                limit = 14,
                            )
                        }
                    } else null

                    val audiusRes = audiusDeferred?.await()?.getOrNull().orEmpty()
                    val itunesRes = itunesDeferred?.await()?.getOrNull().orEmpty()
                    val radioRes = radioDeferred?.await()?.getOrNull().orEmpty()

                    val savedMap = uiState.value.allTracks.associateBy { it.id }
                    val merged = buildList {
                        when (filter) {
                            WorldSourceFilter.ALL -> {
                                addAll(itunesRes.take(10))
                                addAll(audiusRes.take(10))
                                addAll(radioRes.take(8))
                            }
                            WorldSourceFilter.FULL_TRACKS -> addAll(audiusRes)
                            WorldSourceFilter.CATALOG -> addAll(itunesRes)
                            WorldSourceFilter.LIVE_RADIO -> addAll(radioRes)
                        }
                    }
                    // Preserve local favorite / offline status if user already saved this track.
                    merged.map { remote ->
                        val local = savedMap[remote.id]
                        if (local != null) {
                            remote.copy(
                                isFavorite = local.isFavorite,
                                localFilePath = local.localFilePath,
                                downloadStatus = local.downloadStatus,
                                downloadProgress = local.downloadProgress,
                                fileSizeBytes = local.fileSizeBytes,
                            )
                        } else {
                            remote
                        }
                    }
                }

                _worldState.update {
                    it.copy(
                        isLoading = false,
                        results = combined,
                        errorMessage = if (combined.isEmpty()) {
                            "No matches found. Try another song, artist, or language."
                        } else null,
                    )
                }
            } catch (e: Exception) {
                _worldState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Couldn't reach worldwide catalog. Check your internet connection.",
                    )
                }
            }
        }
    }

    fun openPlaylist(playlistId: String) {
        navFlags.update { it.copy(destination = AppDestination.PLAYLISTS, selectedPlaylistId = playlistId) }
    }

    fun closePlaylistDetail() {
        navFlags.update { it.copy(selectedPlaylistId = null) }
    }

    fun updateSearchQuery(query: String) {
        navFlags.update { it.copy(searchQuery = query) }
    }

    fun selectGenre(genre: String) {
        navFlags.update { it.copy(selectedGenre = genre) }
    }

    fun setNowPlayingExpanded(expanded: Boolean) {
        navFlags.update { it.copy(isNowPlayingExpanded = expanded) }
    }

    fun setQueueSheetOpen(open: Boolean) {
        navFlags.update { it.copy(isQueueSheetOpen = open) }
    }

    fun openAddToPlaylistSheet(track: TrackEntity?) {
        navFlags.update { it.copy(trackForPlaylistSheet = track) }
    }

    fun setCreatePlaylistDialogOpen(open: Boolean) {
        navFlags.update { it.copy(isCreatePlaylistDialogOpen = open) }
    }

    // Playback actions
    fun playTrack(track: TrackEntity, queue: List<TrackEntity> = uiState.value.filteredDiscoverTracks) {
        val effectiveQueue = if (queue.isNotEmpty()) queue else uiState.value.allTracks
        playerController.playTrack(track, effectiveQueue, uiState.value.themePreferences.offlineOnlyMode)
    }

    fun playShuffled(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) {
            _messages.tryEmit("No tracks available to shuffle.")
            return
        }
        val pool = if (uiState.value.themePreferences.offlineOnlyMode) {
            tracks.filter { it.isAvailableOffline }
        } else {
            tracks
        }
        if (pool.isEmpty()) {
            _messages.tryEmit("No offline tracks in this list yet.")
            return
        }
        val shuffled = pool.shuffled()
        if (!playerState.value.shuffleEnabled) playerController.toggleShuffle()
        playerController.playTrack(shuffled.first(), shuffled, uiState.value.themePreferences.offlineOnlyMode)
    }

    fun playNext(track: TrackEntity) {
        if (playerState.value.currentTrack == null) {
            playTrack(track)
        } else {
            playerController.addToQueueNext(track)
            _messages.tryEmit("Added \"${track.title}\" to play next")
        }
    }

    fun togglePlayPause() = playerController.togglePlayPause(uiState.value.themePreferences.offlineOnlyMode)
    fun skipNext() = playerController.skipNext(uiState.value.themePreferences.offlineOnlyMode)
    fun skipPrevious() = playerController.skipPrevious(uiState.value.themePreferences.offlineOnlyMode)
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()

    // Favorites
    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(track)
            val msg = if (!track.isFavorite) "Added to Favorites" else "Removed from Favorites"
            _messages.tryEmit(msg)
        }
    }

    // Downloads & offline files
    fun toggleDownload(track: TrackEntity) {
        when {
            track.status == DownloadStatus.DOWNLOADING -> {
                downloader.cancelDownload(track.id)
                _messages.tryEmit("Canceled download for \"${track.title}\"")
            }
            track.isAvailableOffline -> {
                viewModelScope.launch {
                    repository.removeDownloadedCopy(track)
                    _messages.tryEmit(
                        if (track.isLocalImport) "Removed local track \"${track.title}\""
                        else "Removed offline copy of \"${track.title}\""
                    )
                }
            }
            else -> {
                downloader.startDownload(track) { _, msg -> _messages.tryEmit(msg) }
            }
        }
    }

    fun downloadPlaylistOffline(playlist: OrderedPlaylist) {
        val pending = playlist.tracks.filter { !it.isAvailableOffline && it.status != DownloadStatus.DOWNLOADING }
        if (pending.isEmpty()) {
            _messages.tryEmit("All songs in \"${playlist.playlist.name}\" are already saved offline.")
            return
        }
        _messages.tryEmit("Downloading ${pending.size} songs for offline listening…")
        pending.forEach { track ->
            downloader.startDownload(track) { ok, msg ->
                if (!ok) _messages.tryEmit(msg)
            }
        }
    }

    fun cancelDownload(trackId: String) {
        downloader.cancelDownload(trackId)
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            val result = repository.importLocalAudio(uri)
            result.onSuccess { track ->
                _messages.tryEmit("Imported \"${track.title}\" for offline playback")
            }.onFailure { err ->
                _messages.tryEmit("Import failed: ${err.localizedMessage ?: "Unsupported file"}")
            }
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            repository.clearAllDownloads(uiState.value.allTracks)
            _messages.tryEmit("Offline download cache cleared")
        }
    }

    // Playlists
    fun createPlaylist(name: String, description: String, moodTag: String, coverKey: String) {
        if (name.isBlank()) {
            _messages.tryEmit("Please enter a playlist name.")
            return
        }
        viewModelScope.launch {
            val created = repository.createPlaylist(name, description, moodTag, coverKey)
            navFlags.update { it.copy(isCreatePlaylistDialogOpen = false) }
            _messages.tryEmit("Created playlist \"${created.name}\"")
        }
    }

    fun updatePlaylist(playlistId: String, name: String, description: String, moodTag: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updatePlaylist(playlistId, name, description, moodTag)
            _messages.tryEmit("Playlist updated")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            navFlags.update {
                if (it.selectedPlaylistId == playlistId) it.copy(selectedPlaylistId = null) else it
            }
            _messages.tryEmit("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: TrackEntity, playlistName: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            _messages.tryEmit("Added \"${track.title}\" to $playlistName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, track: TrackEntity) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, track.id)
            _messages.tryEmit("Removed \"${track.title}\" from playlist")
        }
    }

    fun moveTrackInPlaylist(playlistId: String, currentOrder: List<TrackEntity>, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.moveTrackInPlaylist(playlistId, currentOrder, fromIndex, toIndex)
        }
    }

    // Theme customization
    fun selectThemePreset(presetId: String) {
        viewModelScope.launch { repository.selectThemePreset(presetId) }
    }

    fun setCustomPrimary(argb: Long?) {
        viewModelScope.launch { repository.setCustomPrimary(argb) }
    }

    fun setCustomSecondary(argb: Long?) {
        viewModelScope.launch { repository.setCustomSecondary(argb) }
    }

    fun setMotionStyle(style: AmbientMotionStyle) {
        viewModelScope.launch { repository.setMotionStyle(style) }
    }

    fun setBackgroundPhotoUri(uri: Uri?) {
        viewModelScope.launch {
            if (uri != null) {
                runCatching {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            repository.setBackgroundPhotoUri(uri?.toString())
        }
    }

    fun setBackdropDimming(dimming: Float) {
        viewModelScope.launch { repository.setBackdropDimming(dimming) }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setOfflineOnlyMode(enabled)
            _messages.tryEmit(
                if (enabled) "Offline Only mode enabled" else "Streaming & offline mode enabled"
            )
        }
    }

    override fun onCleared() {
        downloader.cancelAll()
        playerController.release()
        super.onCleared()
    }
}
