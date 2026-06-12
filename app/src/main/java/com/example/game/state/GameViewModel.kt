package com.example.game.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.SynthAudioPlayer
import com.example.game.levels.LevelGenerator
import com.example.game.models.Level
import com.example.game.models.DifficultyGroup
import com.example.game.theme.GameTheme
import com.example.game.theme.ThemeRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = GameManager(
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            application.createAttributionContext("default")
        } else {
            application
        }
    )
    val audioPlayer = SynthAudioPlayer()

    // Loaded Levels
    private val allLevels = LevelGenerator.generateLevels()

    // State flows
    private val _coins = MutableStateFlow(manager.getCoins())
    val coins: StateFlow<Int> = _coins.asStateFlow()

    private val _currentLevelIdx = MutableStateFlow(manager.getMaxUnlockedLevel().coerceAtMost(allLevels.size))
    val currentLevelIdx: StateFlow<Int> = _currentLevelIdx.asStateFlow()

    private val _activeLevel = MutableStateFlow(getLevelById(_currentLevelIdx.value))
    val activeLevel: StateFlow<Level> = _activeLevel.asStateFlow()

    private val _activeTheme = MutableStateFlow(ThemeRegistry.getThemeById(manager.getCurrentThemeId()))
    val activeTheme: StateFlow<GameTheme> = _activeTheme.asStateFlow()

    private val _unlockedThemes = MutableStateFlow(manager.getUnlockedThemes())
    val unlockedThemes: StateFlow<Set<String>> = _unlockedThemes.asStateFlow()

    private val _soundEnabled = MutableStateFlow(manager.isSoundEnabled())
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _musicEnabled = MutableStateFlow(manager.isMusicEnabled())
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _vibrationEnabled = MutableStateFlow(manager.isVibrationEnabled())
    val vibrationEnabled: StateFlow<Boolean> = _vibrationEnabled.asStateFlow()

    private val _achievements = MutableStateFlow(manager.getAchievements())
    val achievements: StateFlow<List<GameAchievement>> = _achievements.asStateFlow()

    private val _isLevelComplete = MutableStateFlow(false)
    val isLevelComplete: StateFlow<Boolean> = _isLevelComplete.asStateFlow()

    private val _showDailyDialog = MutableStateFlow(false)
    val showDailyDialog: StateFlow<Boolean> = _showDailyDialog.asStateFlow()

    // Sound toggle state synchronizations
    init {
        audioPlayer.setSoundEnabled(manager.isSoundEnabled())
        audioPlayer.setMusicEnabled(manager.isMusicEnabled())
        if (manager.isMusicEnabled()) {
            audioPlayer.startAmbientMusic()
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stopAmbientMusic()
    }

    private fun getLevelById(id: Int): Level {
        return allLevels.find { it.id == id } ?: allLevels.first()
    }

    // Controls
    fun setLevel(levelId: Int) {
        val clampId = levelId.coerceIn(1, allLevels.size)
        _currentLevelIdx.value = clampId
        _activeLevel.value = getLevelById(clampId)
        _isLevelComplete.value = false
        manager.incrementPlayed()
        refreshStatsAndAchievements()
    }

    fun completeLevel() {
        if (_isLevelComplete.value) return
        _isLevelComplete.value = true
        
        val lvl = _activeLevel.value
        audioPlayer.playSuccess()
        
        // Add coins & unlock
        manager.addCoins(lvl.coinReward)
        manager.unlockNextLevel(lvl.id)
        
        _coins.value = manager.getCoins()
        
        refreshStatsAndAchievements()
    }

    fun skipLevel() {
        // Skips costs 100 coins
        val cost = 100
        if (manager.deductCoins(cost)) {
            manager.incrementSkips()
            val nextLvl = (_activeLevel.value.id + 1).coerceAtMost(allLevels.size)
            manager.unlockNextLevel(_activeLevel.value.id)
            setLevel(nextLvl)
            _coins.value = manager.getCoins()
            audioPlayer.playSuccess()
            refreshStatsAndAchievements()
        } else {
            audioPlayer.playDrawFailHint() // buzz error sound
        }
    }

    fun forceUnlockNextForFree() {
        // Used in case ad reward or skip action bypass is triggered
        val nextLvl = (_activeLevel.value.id + 1).coerceAtMost(allLevels.size)
        manager.unlockNextLevel(_activeLevel.value.id)
        setLevel(nextLvl)
        refreshStatsAndAchievements()
    }

    fun awardSurveyCoins(amount: Int) {
        manager.addCoins(amount)
        _coins.value = manager.getCoins()
        refreshStatsAndAchievements()
    }

    fun restartLevel() {
        _isLevelComplete.value = false
        audioPlayer.playClick()
        manager.incrementPlayed()
        refreshStatsAndAchievements()
    }

    fun onDrawFail() {
        audioPlayer.playFailure()
        manager.incrementFails()
        refreshStatsAndAchievements()
    }

    // Audio & Settings
    fun toggleSound() {
        val nextVal = !_soundEnabled.value
        _soundEnabled.value = nextVal
        manager.setSoundEnabled(nextVal)
        audioPlayer.setSoundEnabled(nextVal)
    }

    fun toggleMusic() {
        val nextVal = !_musicEnabled.value
        _musicEnabled.value = nextVal
        manager.setMusicEnabled(nextVal)
        audioPlayer.setMusicEnabled(nextVal)
    }

    fun toggleVibration() {
        val nextVal = !_vibrationEnabled.value
        _vibrationEnabled.value = nextVal
        manager.setVibrationEnabled(nextVal)
    }

    // Theme purchases
    fun buyOrSelectTheme(themeId: String) {
        val unlockedSet = manager.getUnlockedThemes()
        if (themeId in unlockedSet) {
            manager.setCurrentThemeId(themeId)
            _activeTheme.value = ThemeRegistry.getThemeById(themeId)
            audioPlayer.playClick()
        } else {
            val theme = ThemeRegistry.getThemeById(themeId)
            if (manager.unlockTheme(themeId)) {
                _coins.value = manager.getCoins()
                _unlockedThemes.value = manager.getUnlockedThemes()
                manager.setCurrentThemeId(themeId)
                _activeTheme.value = theme
                audioPlayer.playSuccess()
            } else {
                audioPlayer.playDrawFailHint() // not enough coins beep
            }
        }
        refreshStatsAndAchievements()
    }

    // Daily Claim Gift
    fun claimDailyReward(): Int? {
        val amt = manager.claimDailyReward()
        if (amt != null) {
            _coins.value = manager.getCoins()
            audioPlayer.playSuccess()
            refreshStatsAndAchievements()
        }
        return amt
    }

    fun checkDailyStatus(): Boolean {
        return manager.hasClaimedDailyToday()
    }

    // Reset Progress
    fun resetAllData() {
        manager.resetProgress()
        _coins.value = manager.getCoins()
        _currentLevelIdx.value = 1
        _activeLevel.value = getLevelById(1)
        _activeTheme.value = ThemeRegistry.NeonBlue
        _unlockedThemes.value = manager.getUnlockedThemes()
        _isLevelComplete.value = false
        audioPlayer.playSuccess()
        refreshStatsAndAchievements()
    }

    // Achievements reward claiming
    fun claimAchievement(id: String) {
        if (manager.claimAchievementReward(id)) {
            _coins.value = manager.getCoins()
            _achievements.value = manager.getAchievements()
            audioPlayer.playSuccess()
        }
    }

    fun isAchievementClaimed(id: String): Boolean {
        return manager.isAchievementClaimed(id)
    }

    // Helpers
    private fun refreshStatsAndAchievements() {
        _achievements.value = manager.getAchievements()
    }

    fun recordHintUsed() {
        manager.incrementHints()
        refreshStatsAndAchievements()
    }

    fun canAffordHint(cost: Int): Boolean {
        return manager.getCoins() >= cost
    }

    fun deductCoinsForHint(cost: Int): Boolean {
        val state = manager.deductCoins(cost)
        if (state) {
            _coins.value = manager.getCoins()
            recordHintUsed()
        }
        return state
    }

    fun getStats(): Map<String, Int> {
        return mapOf(
            "Games Played" to manager.getStatPlayed(),
            "Total Failures" to manager.getStatFails(),
            "Hints Exhausted" to manager.getStatHints(),
            "Levels Skipped" to manager.getStatSkips(),
            "Total Levels Solved" to (manager.getMaxUnlockedLevel() - 1)
        )
    }

    fun getAllLevels() = allLevels
}
