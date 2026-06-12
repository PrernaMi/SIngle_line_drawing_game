package com.example.game.state

import android.content.Context
import android.content.SharedPreferences
import com.example.game.theme.ThemeRegistry
import java.util.Calendar

data class GameAchievement(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val progress: Int,
    val isUnlocked: Boolean,
    val rewardCoins: Int
)

class GameManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("single_line_game_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LVL_PROGRESS = "lvl_progress"
        private const val KEY_COINS = "coins"
        private const val KEY_CURRENT_THEME = "current_theme"
        private const val KEY_UNLOCKED_THEMES = "unlocked_themes"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_DAILY_REWARD_TIME = "daily_reward_time"
        
        // Stats
        private const val KEY_PLAYED = "stat_played"
        private const val KEY_FAILS = "stat_fails"
        private const val KEY_HINTS = "stat_hints"
        private const val KEY_SKIPS = "stat_skips"
    }

    init {
        // Initialize default free theme
        if (!prefs.contains(KEY_CURRENT_THEME)) {
            prefs.edit().putString(KEY_CURRENT_THEME, ThemeRegistry.NeonBlue.id).apply()
        }
        if (!prefs.contains(KEY_UNLOCKED_THEMES)) {
            prefs.edit().putString(KEY_UNLOCKED_THEMES, ThemeRegistry.NeonBlue.id).apply()
        }
        if (!prefs.contains(KEY_COINS)) {
            prefs.edit().putInt(KEY_COINS, 100).apply() // Free starting budget
        }
    }

    // Coins
    fun getCoins(): Int = prefs.getInt(KEY_COINS, 100)

    fun addCoins(amount: Int) {
        val current = getCoins()
        prefs.edit().putInt(KEY_COINS, current + amount).apply()
    }

    fun deductCoins(amount: Int): Boolean {
        val current = getCoins()
        if (current >= amount) {
            prefs.edit().putInt(KEY_COINS, current - amount).apply()
            return true
        }
        return false
    }

    // Level progression
    fun getMaxUnlockedLevel(): Int = prefs.getInt(KEY_LVL_PROGRESS, 1)

    fun unlockNextLevel(completedLevelId: Int) {
        val maxUnlocked = getMaxUnlockedLevel()
        if (completedLevelId >= maxUnlocked) {
            prefs.edit().putInt(KEY_LVL_PROGRESS, completedLevelId + 1).apply()
        }
    }

    fun resetProgress() {
        prefs.edit()
            .putInt(KEY_LVL_PROGRESS, 1)
            .putInt(KEY_COINS, 100)
            .putString(KEY_CURRENT_THEME, ThemeRegistry.NeonBlue.id)
            .putString(KEY_UNLOCKED_THEMES, ThemeRegistry.NeonBlue.id)
            .putInt(KEY_PLAYED, 0)
            .putInt(KEY_FAILS, 0)
            .putInt(KEY_HINTS, 0)
            .putInt(KEY_SKIPS, 0)
            .putLong(KEY_DAILY_REWARD_TIME, 0)
            .apply()
    }

    // Settings
    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    fun setSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()

    fun isMusicEnabled(): Boolean = prefs.getBoolean(KEY_MUSIC_ENABLED, true)
    fun setMusicEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply()

    fun isVibrationEnabled(): Boolean = prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
    fun setVibrationEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply()

    // Shop Themes
    fun getCurrentThemeId(): String = prefs.getString(KEY_CURRENT_THEME, ThemeRegistry.NeonBlue.id) ?: ThemeRegistry.NeonBlue.id

    fun setCurrentThemeId(themeId: String) {
        prefs.edit().putString(KEY_CURRENT_THEME, themeId).apply()
    }

    fun getUnlockedThemes(): Set<String> {
        val raw = prefs.getString(KEY_UNLOCKED_THEMES, ThemeRegistry.NeonBlue.id) ?: ThemeRegistry.NeonBlue.id
        return raw.split(",").filter { it.isNotEmpty() }.toSet()
    }

    fun unlockTheme(themeId: String): Boolean {
        val price = ThemeRegistry.getThemeById(themeId).price
        val unlocked = getUnlockedThemes().toMutableSet()
        if (themeId in unlocked) return true

        if (deductCoins(price)) {
            unlocked.add(themeId)
            prefs.edit().putString(KEY_UNLOCKED_THEMES, unlocked.joinToString(",")).apply()
            return true
        }
        return false
    }

    // Daily Reward Checks
    fun hasClaimedDailyToday(): Boolean {
        val lastClaimTime = prefs.getLong(KEY_DAILY_REWARD_TIME, 0)
        if (lastClaimTime == 0L) return false

        val lastClaimCal = Calendar.getInstance().apply { timeInMillis = lastClaimTime }
        val nowCal = Calendar.getInstance()

        return lastClaimCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                lastClaimCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    }

    fun claimDailyReward(): Int? {
        if (hasClaimedDailyToday()) return null

        val reward = 150 // standard Daily gift
        addCoins(reward)
        prefs.edit().putLong(KEY_DAILY_REWARD_TIME, System.currentTimeMillis()).apply()
        return reward
    }

    // Stats trackers
    fun getStatPlayed(): Int = prefs.getInt(KEY_PLAYED, 0)
    fun incrementPlayed() = prefs.edit().putInt(KEY_PLAYED, getStatPlayed() + 1).apply()

    fun getStatFails(): Int = prefs.getInt(KEY_FAILS, 0)
    fun incrementFails() = prefs.edit().putInt(KEY_FAILS, getStatFails() + 1).apply()

    fun getStatHints(): Int = prefs.getInt(KEY_HINTS, 0)
    fun incrementHints() = prefs.edit().putInt(KEY_HINTS, getStatHints() + 1).apply()

    fun getStatSkips(): Int = prefs.getInt(KEY_SKIPS, 0)
    fun incrementSkips() = prefs.edit().putInt(KEY_SKIPS, getStatSkips() + 1).apply()

    // Achievement evaluation engine
    fun getAchievements(): List<GameAchievement> {
        val maxCleared = getMaxUnlockedLevel() - 1
        val playedCount = getStatPlayed()
        val failCount = getStatFails()
        val hintsCount = getStatHints()
        val themesCount = getUnlockedThemes().size

        return listOf(
            GameAchievement(
                id = "ach_first_clear",
                title = "Geometric Spark",
                description = "Clear your very first geometric puzzle",
                target = 1,
                progress = if (maxCleared >= 1) 1 else 0,
                isUnlocked = maxCleared >= 1,
                rewardCoins = 30
            ),
            GameAchievement(
                id = "ach_ten_levels",
                title = "Linear Novice",
                description = "Clear 10 single-line levels",
                target = 10,
                progress = maxCleared.coerceAtMost(10),
                isUnlocked = maxCleared >= 10,
                rewardCoins = 50
            ),
            GameAchievement(
                id = "ach_fifty_levels",
                title = "Glow Adept",
                description = "Solve 50 neon outline puzzles",
                target = 50,
                progress = maxCleared.coerceAtMost(50),
                isUnlocked = maxCleared >= 50,
                rewardCoins = 150
            ),
            GameAchievement(
                id = "ach_hundred_levels",
                title = "Graph Sage",
                description = "Conquer 100 level structures",
                target = 100,
                progress = maxCleared.coerceAtMost(100),
                isUnlocked = maxCleared >= 100,
                rewardCoins = 300
            ),
            GameAchievement(
                id = "ach_climbing_high",
                title = "Euler Mastermind",
                description = "Reach Level 150 of your grid career",
                target = 150,
                progress = maxCleared.coerceAtMost(150),
                isUnlocked = maxCleared >= 150,
                rewardCoins = 500
            ),
            GameAchievement(
                id = "ach_failure_bonds",
                title = "Perseverant Tracer",
                description = "Recover after failing a node trail 15 times",
                target = 15,
                progress = failCount.coerceAtMost(15),
                isUnlocked = failCount >= 15,
                rewardCoins = 40
            ),
            GameAchievement(
                id = "ach_themes_collector",
                title = "Neon Collector",
                description = "Unlock 4 distinct aesthetic themes from the shop",
                target = 4,
                progress = themesCount.coerceAtMost(4),
                isUnlocked = themesCount >= 4,
                rewardCoins = 100
            ),
            GameAchievement(
                id = "ach_hint_lover",
                title = "Inquisitive Mind",
                description = "Reveal the trace sequence using hints 5 times",
                target = 5,
                progress = hintsCount.coerceAtMost(5),
                isUnlocked = hintsCount >= 5,
                rewardCoins = 40
            )
        )
    }

    // Claims an achievement reward. If already claimed, returns false.
    fun claimAchievementReward(achId: String): Boolean {
        val claimedKey = "claimed_$achId"
        if (prefs.getBoolean(claimedKey, false)) return false

        val ach = getAchievements().find { it.id == achId } ?: return false
        if (!ach.isUnlocked) return false

        addCoins(ach.rewardCoins)
        prefs.edit().putBoolean(claimedKey, true).apply()
        return true
    }

    fun isAchievementClaimed(achId: String): Boolean {
        return prefs.getBoolean("claimed_$achId", false)
    }
}
