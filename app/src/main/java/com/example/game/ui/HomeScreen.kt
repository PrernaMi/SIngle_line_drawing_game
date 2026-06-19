package com.example.game.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.state.GameViewModel
import com.example.game.state.GameAchievement
import com.example.game.theme.GameTheme
import com.example.game.theme.ThemeRegistry

@Composable
fun HomeScreen(
    viewModel: GameViewModel,
    onNavigateToGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val maxLevelUnlocked by viewModel.currentLevelIdx.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val unlockedThemes by viewModel.unlockedThemes.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()

    val levelItems = viewModel.getAllLevels()

    // Dialog state controllers
    var showShop by remember { mutableStateOf(false) }
    var showAchievements by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDaily by remember { mutableStateOf(false) }

    // Pulsing welcome title glow
    val infiniteTransition = rememberInfiniteTransition(label = "titlePulse")
    val titleGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "titleGlowAlpha"
    )

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Background Image
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.game_bg),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        
        // Dark translucent overlay to retain readability and blend with active theme
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            activeTheme.backgroundColor.copy(alpha = 0.65f),
                            Color(0xFF03050C).copy(alpha = 0.9f)
                        )
                    )
                )
        )

        // Main Screen Scaffold (Layout Grid)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Coins and Top Bar Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Gold Coin indicator
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = activeTheme.primaryColor.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, activeTheme.primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { showShop = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = "Coins",
                            tint = Color(0xFFFFCC00),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = coins.toString(),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Header Utility Shortcuts
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Daily Gift indicator
                    val claimedToday = viewModel.checkDailyStatus()
                    IconButton(
                        onClick = { showDaily = true },
                        modifier = Modifier.background(
                            color = if (!claimedToday) activeTheme.primaryColor.copy(alpha = 0.2f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = "Daily Rewards",
                            tint = if (!claimedToday) activeTheme.primaryColor else Color.Gray,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(onClick = { showAchievements = true }) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = "Achievements",
                            tint = activeTheme.primaryColor
                        )
                    }

                    IconButton(onClick = { showStats = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Timeline,
                            contentDescription = "Statistics",
                            tint = activeTheme.primaryColor
                        )
                    }

                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = activeTheme.primaryColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Game Logo and Headline
            Text(
                text = "SINGLE LINE",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp
            )
            Text(
                text = "D R A W I N G",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = activeTheme.primaryColor.copy(alpha = titleGlowAlpha),
                textAlign = TextAlign.Center,
                letterSpacing = 8.sp,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Dynamic Progress Indicator (Immersive Design)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val progressRatio = (maxLevelUnlocked - 1) / levelsCountProgress(levelItems.size)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SOLVING MILESTONE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Text(
                        text = "${maxLevelUnlocked - 1} / ${levelItems.size} CLEARED",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeTheme.primaryColor
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                
                // Track Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(3.dp))
                ) {
                    // Gradual colored progress indicator
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressRatio.coerceIn(0f, 1f))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(activeTheme.primaryColor, activeTheme.secondaryColor)
                                ),
                                shape = RoundedCornerShape(3.dp)
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Level Selection Board Listing
            Text(
                text = "CHOOSE A LEVEL",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 12.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 65.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(levelItems.size) { index ->
                    val lvl = levelItems[index]
                    val isUnlocked = lvl.id <= maxLevelUnlocked
                    val isCleared = lvl.id < maxLevelUnlocked

                    LevelDot(
                        levelId = lvl.id,
                        isUnlocked = isUnlocked,
                        isCleared = isCleared,
                        theme = activeTheme,
                        onClick = {
                            if (isUnlocked) {
                                viewModel.setLevel(lvl.id)
                                onNavigateToGame()
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Massive Quick Play CTA Button
            Button(
                onClick = {
                    viewModel.setLevel(maxLevelUnlocked.coerceAtMost(levelItems.size))
                    onNavigateToGame()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeTheme.primaryColor
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(bottom = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play",
                        tint = activeTheme.backgroundColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "RESUME LEVEL $maxLevelUnlocked",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = activeTheme.backgroundColor
                    )
                }
            }
        }

        // --- Dialog overlays ---

        if (showShop) {
            ShopDialog(
                theme = activeTheme,
                unlockedThemes = unlockedThemes,
                coinsBudget = coins,
                onBuyOrSelect = { themeId -> viewModel.buyOrSelectTheme(themeId) },
                onDismiss = { showShop = false }
            )
        }

        if (showAchievements) {
            AchievementsDialog(
                theme = activeTheme,
                achievements = achievements,
                viewModel = viewModel,
                onDismiss = { showAchievements = false }
            )
        }

        if (showStats) {
            StatsDialog(
                theme = activeTheme,
                stats = viewModel.getStats(),
                onDismiss = { showStats = false }
            )
        }

        if (showSettings) {
            SettingsDialog(
                theme = activeTheme,
                soundOn = viewModel.soundEnabled.collectAsStateWithLifecycle().value,
                musicOn = viewModel.musicEnabled.collectAsStateWithLifecycle().value,
                vibrationOn = viewModel.vibrationEnabled.collectAsStateWithLifecycle().value,
                onToggleSound = { viewModel.toggleSound() },
                onToggleMusic = { viewModel.toggleMusic() },
                onToggleVibration = { viewModel.toggleVibration() },
                onResetProgress = { viewModel.resetAllData() },
                onDismiss = { showSettings = false }
            )
        }

        if (showDaily) {
            DailyRewardDialog(
                theme = activeTheme,
                claimedToday = viewModel.checkDailyStatus(),
                onClaim = { viewModel.claimDailyReward() },
                onDismiss = { showDaily = false }
            )
        }
    }
}

private fun levelsCountProgress(total: Int): Float = if (total == 0) 1.0f else total.toFloat()

@Composable
fun LevelDot(
    levelId: Int,
    isUnlocked: Boolean,
    isCleared: Boolean,
    theme: GameTheme,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulseDot")
    val currentPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val scaleFactor = if (isUnlocked && !isCleared) currentPulseScale else 1.0f

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isCleared -> theme.primaryColor.copy(alpha = 0.15f)
            isUnlocked -> theme.primaryColor
            else -> Color(0xFF151829)
        },
        border = BorderStroke(
            width = 1.5.dp,
            color = when {
                isCleared -> theme.primaryColor
                isUnlocked -> theme.secondaryColor
                else -> Color.White.copy(alpha = 0.05f)
            }
        ),
        modifier = Modifier
            .size(62.dp)
            .clickable(enabled = isUnlocked) { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            if (isUnlocked) {
                Text(
                    text = levelId.toString(),
                    color = if (isCleared) Color.White else theme.backgroundColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// Dialog Composables
@Composable
fun ShopDialog(
    theme: GameTheme,
    unlockedThemes: Set<String>,
    coinsBudget: Int,
    onBuyOrSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1224)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "THEMES SHOP",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(ThemeRegistry.allThemes) { item ->
                        val isUnlocked = item.id in unlockedThemes
                        val isSelected = item.id == theme.id

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) item.primaryColor.copy(alpha = 0.12f) else Color(0xFF161930)
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) item.primaryColor else Color.White.copy(alpha = 0.08f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Visual color sphere dots representing theme palette
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(item.primaryColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(item.secondaryColor)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = item.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = if (isUnlocked) "Owned" else "Cost: ${item.price} coins",
                                            color = Color.Gray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onBuyOrSelect(item.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) Color.Transparent else if (isUnlocked) item.primaryColor else Color(0xFFFFB300)
                                    ),
                                    border = if (isSelected) BorderStroke(1.dp, item.primaryColor) else null,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isSelected) "ACTIVE" else if (isUnlocked) "EQUIP" else "BUY",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) item.primaryColor else if (isUnlocked) Color.Black else Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsDialog(
    theme: GameTheme,
    achievements: List<GameAchievement>,
    viewModel: GameViewModel,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1224)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ACHIEVEMENTS",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(achievements) { ach ->
                        val isClaimed = viewModel.isAchievementClaimed(ach.id)
                        val ratio = if (ach.target == 0) 1f else ach.progress.toFloat() / ach.target.toFloat()

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161930)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ach.title,
                                            color = if (ach.isUnlocked) theme.primaryColor else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = ach.description,
                                            color = Color.LightGray,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        )
                                    }

                                    // Claim Button / Status
                                    if (isClaimed) {
                                        Text(
                                            text = "CLAIMED",
                                            color = Color.Gray,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else if (ach.isUnlocked) {
                                        Button(
                                            onClick = { viewModel.claimAchievement(ach.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.MonetizationOn,
                                                    contentDescription = "claim",
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "+${ach.rewardCoins}",
                                                    color = Color.Black,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "${ach.progress}/${ach.target}",
                                            color = Color.LightGray,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    color = theme.primaryColor,
                                    trackColor = Color.White.copy(alpha = 0.05f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsDialog(
    theme: GameTheme,
    stats: Map<String, Int>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1224)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STATISTICS",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                stats.forEach { (key, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = key, color = Color.Gray, fontSize = 14.sp)
                        Text(text = value.toString(), color = theme.primaryColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Divider(color = Color.White.copy(alpha = 0.05f))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "BACK TO LOBBY", color = theme.backgroundColor, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    theme: GameTheme,
    soundOn: Boolean,
    musicOn: Boolean,
    vibrationOn: Boolean,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var showConfirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1224)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SETTINGS",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Sound Toggles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "SOUND EFFECTS", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = soundOn,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.primaryColor)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "BACKGROUND MUSIC", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = musicOn,
                        onCheckedChange = { onToggleMusic() },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.primaryColor)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "HAPTIC VIBRATION", color = Color.White, fontSize = 14.sp)
                    Switch(
                        checked = vibrationOn,
                        onCheckedChange = { onToggleVibration() },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.primaryColor)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (!showConfirmReset) {
                    Button(
                        onClick = { showConfirmReset = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "RESET PROGRESS", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Are you absolutely sure? All progress, coins, and themes will be permanently lost.",
                            color = Color(0xFFFF8A80),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showConfirmReset = false },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "CANCEL", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    onResetProgress()
                                    showConfirmReset = false
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "YES, RESET", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyRewardDialog(
    theme: GameTheme,
    claimedToday: Boolean,
    onClaim: () -> Int?,
    onDismiss: () -> Unit
) {
    var rewardClaimedAmount by remember { mutableStateOf<Int?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1224)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "DAILY BONUS",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Icon(
                    imageVector = if (claimedToday || rewardClaimedAmount != null) Icons.Default.CardGiftcard else Icons.Default.CardGiftcard,
                    contentDescription = "Gift Box",
                    tint = if (claimedToday || rewardClaimedAmount != null) Color.Gray else theme.primaryColor,
                    modifier = Modifier.size(80.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (rewardClaimedAmount != null) {
                    Text(
                        text = "Claimed successfully!\n+${rewardClaimedAmount} Coins added to your pouch.",
                        color = theme.primaryColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                } else if (claimedToday) {
                    Text(
                        text = "You've claimed your gold for today!\nCome back tomorrow for more free coins.",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Receive 150 gold items instantly represent everyday loyalty prizes!",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (!claimedToday && rewardClaimedAmount == null) {
                    Button(
                        onClick = {
                            val amt = onClaim()
                            if (amt != null) {
                                rewardClaimedAmount = amt
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "CLAIM 150 COINS", color = theme.backgroundColor, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "LOBBY GATES", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
