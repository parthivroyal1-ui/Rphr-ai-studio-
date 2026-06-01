package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiService
import com.example.data.database.AppDatabase
import com.example.data.model.UserProfile
import com.example.data.model.VideoGeneration
import com.example.data.repository.VideoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VideoViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "VideoViewModel"
    private val repository: VideoRepository

    val activeUser: StateFlow<UserProfile?>
    val allUsers: StateFlow<List<UserProfile>>
    val allVideos: StateFlow<List<VideoGeneration>>

    // UI Interactive States
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generationProgress = MutableStateFlow(0f)
    val generationProgress: StateFlow<Float> = _generationProgress.asStateFlow()

    private val _generationPhase = MutableStateFlow("")
    val generationPhase: StateFlow<String> = _generationPhase.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _activeLanguage = MutableStateFlow("en") // "en" or "te"
    val activeLanguage: StateFlow<String> = _activeLanguage.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true) // Start with premium modern dark vibe
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _lastGeneratedId = MutableSharedFlow<Long>()
    val lastGeneratedId: SharedFlow<Long> = _lastGeneratedId.asSharedFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = VideoRepository(database.videoDao())

        activeUser = repository.activeUserFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        allUsers = repository.allUsersFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allVideos = repository.allVideosFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Preseed defaults
        viewModelScope.launch {
            repository.preseedUsers()
        }
    }

    fun setLanguage(lang: String) {
        _activeLanguage.value = lang
    }

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun loginUser(email: String, name: String, role: String = "user") {
        viewModelScope.launch {
            repository.login(email, name, role)
        }
    }

    fun switchUserAccount(email: String) {
        viewModelScope.launch {
            repository.selectUser(email)
        }
    }

    fun handleLogout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun addCreditsToUser(email: String, amount: Int) {
        viewModelScope.launch {
            repository.addCredits(email, amount)
        }
    }

    fun resetUserCredits(email: String) {
        viewModelScope.launch {
            repository.setCredits(email, 100)
        }
    }

    fun changeUserRole(email: String, role: String) {
        viewModelScope.launch {
            repository.setUserRole(email, role)
        }
    }

    fun deleteVideoRecord(video: VideoGeneration) {
        viewModelScope.launch {
            repository.deleteVideo(video)
        }
    }

    fun deleteVideoRecordById(id: Long) {
        viewModelScope.launch {
            repository.deleteVideoById(id)
        }
    }

    fun generateVideo(
        prompt: String,
        style: String,
        durationSeconds: Int,
        backgroundMusic: String,
        voiceName: String
    ) {
        if (prompt.trim().isEmpty()) {
            _errorMessage.value = "prompt_required"
            return
        }

        val user = activeUser.value
        if (user == null) {
            _errorMessage.value = "User not logged in!"
            return
        }

        val cost = 10
        if (user.credits < cost) {
            _errorMessage.value = "credits_shortage"
            return
        }

        viewModelScope.launch {
            _isGenerating.value = true
            _generationProgress.value = 0.05f
            _generationPhase.value = "Deducting studio credits..."

            // 1. Deduct credits
            val success = repository.deductCredits(user.email, cost)
            if (!success) {
                _errorMessage.value = "credits_shortage"
                _isGenerating.value = false
                return@launch
            }

            delay(600)
            _generationProgress.value = 0.15f
            _generationPhase.value = "Connecting to Google Flow Director engine..."

            // 2. Start storyboard generation with Gemini API asynchronously
            var geminiResult: com.example.api.StoryboardResult? = null
            val geminiJob = launch {
                try {
                    geminiResult = GeminiService.generateVideoStoryboard(
                        prompt = prompt,
                        style = style,
                        durationSeconds = durationSeconds,
                        musicStyle = backgroundMusic,
                        language = _activeLanguage.value
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini call crashed, using safe offline rendering", e)
                }
            }

            // Simulated steps in parallel while waiting for Gemini
            val stages = listOf(
                "Parsing lighting directions & cinematic geometry..." to 0.30f,
                "Rendering procedural scene frames & physics vectors..." to 0.50f,
                "Polishing stylistic textures..." to 0.70f,
                "Compiling audio synthesized sound cues..." to 0.85f,
                "Adding narrator vocal tracks..." to 0.95f
            )

            for (stage in stages) {
                if (_generationProgress.value < stage.second) {
                    _generationPhase.value = stage.first
                    val stepDiff = stage.second - _generationProgress.value
                    val iterations = 5
                    for (step in 1..iterations) {
                        _generationProgress.value += stepDiff / iterations
                        delay(400)
                    }
                }
            }

            // Wait for Gemini API response to complete
            geminiJob.join()

            _generationPhase.value = "Writing video file elements..."
            _generationProgress.value = 0.99f
            delay(500)

            val result = geminiResult ?: com.example.api.StoryboardResult(
                scenes = listOf("Scene 1 (Intro): $prompt"),
                voiceoverText = "Visual rendering complete.",
                musicCue = "Background music",
                isLocalFallback = true
            )

            // 3. Assemble and save the final VideoGeneration in Room
            val textToVoice = result.voiceoverText
            val scenelistString = result.scenes.joinToString("\n---\n")

            val finalVideoObj = VideoGeneration(
                prompt = prompt,
                style = style,
                durationSeconds = durationSeconds,
                backgroundMusic = backgroundMusic,
                voiceoverText = textToVoice,
                voiceName = voiceName,
                language = _activeLanguage.value,
                creditsUsed = cost,
                status = "completed",
                sceneDescription = scenelistString
            )

            val generatedId = repository.insertVideo(finalVideoObj)
            Log.d(TAG, "Video saved with Room ID: $generatedId")

            _generationProgress.value = 1.0f
            _isGenerating.value = false
            _generationPhase.value = ""

            // Notify UI to navigate to the preview page
            _lastGeneratedId.emit(generatedId)
        }
    }

    fun getVideoFlowById(id: Long): Flow<VideoGeneration?> {
        return repository.getVideoFlowById(id)
    }
}
