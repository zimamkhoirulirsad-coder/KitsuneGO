package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.anki.DeckAccent
import com.example.data.anki.DeckCategory
import com.example.data.firebase.AdminUserDetail
import com.example.data.firebase.CloudAnnouncement
import com.example.data.firebase.CloudGlobalCard
import com.example.data.firebase.CloudGlobalDeck
import com.example.data.firebase.KitsuneProgressStore
import com.example.data.firebase.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class AdminDashboardSnapshot(
    val users: List<UserProfile>,
    val totalUsers: Int,
    val activeTodayCount: Int,
    val onboardingCompletedCount: Int,
    val totalGlobalXp: Long,
    val averageStreak: Float,
    val todayDateKey: String
)

@Immutable
sealed interface AdminUsersUiState {
    data object Loading : AdminUsersUiState
    data class Success(val snapshot: AdminDashboardSnapshot) : AdminUsersUiState
    data class Error(val message: String) : AdminUsersUiState
}

@Immutable
sealed interface AdminUserDetailUiState {
    data object Idle : AdminUserDetailUiState
    data class Loading(val displayName: String) : AdminUserDetailUiState
    data class Success(val detail: AdminUserDetail) : AdminUserDetailUiState
    data class Error(val message: String) : AdminUserDetailUiState
}

class AdminViewModel(
    private val repository: KitsuneProgressStore
) : ViewModel() {

    private val _usersState = MutableStateFlow<AdminUsersUiState>(AdminUsersUiState.Loading)
    val usersState: StateFlow<AdminUsersUiState> = _usersState.asStateFlow()

    private val _detailState = MutableStateFlow<AdminUserDetailUiState>(AdminUserDetailUiState.Idle)
    val detailState: StateFlow<AdminUserDetailUiState> = _detailState.asStateFlow()

    private val _announcements = MutableStateFlow<List<CloudAnnouncement>>(emptyList())
    val announcements: StateFlow<List<CloudAnnouncement>> = _announcements.asStateFlow()

    private val _globalDecks = MutableStateFlow<List<CloudGlobalDeck>>(emptyList())
    val globalDecks: StateFlow<List<CloudGlobalDeck>> = _globalDecks.asStateFlow()

    private val _globalCards = MutableStateFlow<List<CloudGlobalCard>>(emptyList())
    val globalCards: StateFlow<List<CloudGlobalCard>> = _globalCards.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var observeJob: Job? = null
    private var contentJob: Job? = null
    private var detailJob: Job? = null

    init {
        startObserving()
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun startObserving() {
        observeJob?.cancel()
        contentJob?.cancel()
        if (!repository.isCurrentUserAdmin()) {
            _usersState.value = AdminUsersUiState.Error(
                "Akses ditolak. Hanya akun admin terverifikasi yang dapat membuka Dashboard Admin."
            )
            return
        }
        observeJob = viewModelScope.launch {
            _usersState.value = AdminUsersUiState.Loading
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            repository.observeAllUsersForAdmin()
                .catch { e ->
                    if (e is CancellationException) throw e
                    _usersState.value = AdminUsersUiState.Error(
                        e.localizedMessage ?: "Gagal memuat database pengguna."
                    )
                }
                .collect { users ->
                    val activeToday = users.count { it.lastStudyDate == today }
                    val onboarded = users.count { it.onboardingCompleted }
                    val totalXp = users.sumOf { it.xp.toLong() }
                    val avgStreak = if (users.isNotEmpty()) {
                        users.sumOf { it.streakCount }.toFloat() / users.size
                    } else 0f
                    _usersState.value = AdminUsersUiState.Success(
                        AdminDashboardSnapshot(
                            users = users,
                            totalUsers = users.size,
                            activeTodayCount = activeToday,
                            onboardingCompletedCount = onboarded,
                            totalGlobalXp = totalXp,
                            averageStreak = avgStreak,
                            todayDateKey = today
                        )
                    )
                }
        }

        contentJob = viewModelScope.launch {
            launch {
                repository.observeAllAnnouncementsForAdmin()
                    .onStart { emit(emptyList()) }
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { _announcements.value = it }
            }
            launch {
                repository.observeGlobalDecks()
                    .onStart { emit(emptyList()) }
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { _globalDecks.value = it }
            }
            launch {
                repository.observeGlobalCards()
                    .onStart { emit(emptyList()) }
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { _globalCards.value = it }
            }
        }
    }

    fun inspectUser(profile: UserProfile) {
        val targetUid = profile.userId.ifBlank { profile.id }
        if (targetUid.isBlank()) return
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _detailState.value = AdminUserDetailUiState.Loading(profile.displayName.ifBlank { targetUid })
            val res = repository.fetchAdminUserDetail(targetUid)
            _detailState.value = res.fold(
                onSuccess = { AdminUserDetailUiState.Success(it) },
                onFailure = {
                    AdminUserDetailUiState.Error(
                        it.localizedMessage ?: "Gagal memuat rincian progres pengguna."
                    )
                }
            )
        }
    }

    fun closeUserInspector() {
        detailJob?.cancel()
        _detailState.value = AdminUserDetailUiState.Idle
    }

    // --- Broadcast Announcements ---

    fun publishAnnouncement(title: String, message: String, accent: DeckAccent) {
        if (title.isBlank() || message.isBlank()) {
            _statusMessage.value = "Judul dan isi pengumuman tidak boleh kosong."
            return
        }
        viewModelScope.launch {
            val res = repository.createAnnouncement(
                title = title,
                message = message,
                accent = accent.name
            )
            _statusMessage.value = if (res.isSuccess) {
                "Pengumuman dipublikasikan ke lobi semua pengguna!"
            } else {
                "Gagal mempublikasikan pengumuman."
            }
        }
    }

    fun toggleAnnouncementActive(announcement: CloudAnnouncement) {
        val id = announcement.announcementId.ifBlank { announcement.id }
        if (id.isBlank()) return
        viewModelScope.launch {
            val next = !announcement.active
            val res = repository.setAnnouncementActive(id, next)
            _statusMessage.value = if (res.isSuccess) {
                if (next) "Pengumuman diaktifkan." else "Pengumuman disembunyikan."
            } else {
                "Gagal mengubah status pengumuman."
            }
        }
    }

    fun deleteAnnouncement(announcementId: String) {
        if (announcementId.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteAnnouncement(announcementId)
            _statusMessage.value = if (res.isSuccess) {
                "Pengumuman dihapus."
            } else {
                "Gagal menghapus pengumuman."
            }
        }
    }

    // --- Official Global Decks & Cards ---

    fun createGlobalDeck(
        title: String,
        subtitle: String,
        category: DeckCategory,
        levelBadge: String,
        accent: DeckAccent
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Judul deck global wajib diisi."
            return
        }
        viewModelScope.launch {
            val res = repository.saveGlobalDeck(
                deckId = null,
                title = title,
                subtitle = subtitle.ifBlank { "Deck resmi dari Admin KitsuneGo" },
                category = category.name,
                levelBadge = levelBadge.ifBlank { "Resmi" },
                accent = accent.name
            )
            _statusMessage.value = if (res.isSuccess) {
                "Deck Global \"$title\" langsung tayang ke semua pengguna!"
            } else {
                "Gagal membuat Deck Global."
            }
        }
    }

    fun deleteGlobalDeck(deckId: String) {
        if (deckId.isBlank()) return
        val childCardIds = _globalCards.value
            .filter { it.deckId == deckId }
            .map { it.cardId.ifBlank { it.id } }
        viewModelScope.launch {
            childCardIds.forEach { cardId ->
                repository.deleteGlobalCard(cardId)
            }
            val res = repository.deleteGlobalDeck(deckId)
            _statusMessage.value = if (res.isSuccess) {
                "Deck Global & seluruh kartunya berhasil dihapus."
            } else {
                "Gagal menghapus Deck Global."
            }
        }
    }

    fun addGlobalCard(
        deckId: String,
        category: DeckCategory,
        front: String,
        reading: String,
        romaji: String,
        meaningId: String,
        exampleJp: String,
        exampleId: String,
        noteId: String
    ) {
        if (front.isBlank() || meaningId.isBlank()) {
            _statusMessage.value = "Teks Jepang dan arti Indonesia wajib diisi."
            return
        }
        viewModelScope.launch {
            val res = repository.saveGlobalCard(
                cardId = null,
                deckId = deckId,
                category = category.name,
                front = front,
                reading = reading,
                romaji = romaji,
                meaningId = meaningId,
                exampleJp = exampleJp,
                exampleId = exampleId,
                noteId = noteId
            )
            _statusMessage.value = if (res.isSuccess) {
                "Kartu resmi \"$front\" ditambahkan ke Deck Global!"
            } else {
                "Gagal menambahkan kartu global."
            }
        }
    }

    fun deleteGlobalCard(cardId: String) {
        if (cardId.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteGlobalCard(cardId)
            _statusMessage.value = if (res.isSuccess) {
                "Kartu global dihapus."
            } else {
                "Gagal menghapus kartu global."
            }
        }
    }
}
