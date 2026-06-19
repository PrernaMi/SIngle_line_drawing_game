package com.example.game.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.state.GameViewModel
import com.example.game.theme.GameTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GamePlayScreen(
    viewModel: GameViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val activeLevel by viewModel.activeLevel.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val isComplete by viewModel.isLevelComplete.collectAsStateWithLifecycle()
    val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()

    // Interactive Animation States
    var showHint by remember { mutableStateOf(false) }
    var redFailFlash by remember { mutableStateOf(false) }
    var scalePerfectState by remember { mutableStateOf(0f) }
    var showPauseMenu by remember { mutableStateOf(false) }

    // Floating/Explosive particles engine
    val particleEngine = remember { ParticleEngine() }

    // Tracing progress ratio helper computed in real-time
    var currentVisitedEdgesCount by remember { mutableStateOf(0) }

    // Listen for completion to scale "Perfect!" text
    LaunchedEffect(isComplete) {
        if (isComplete) {
            showHint = false
            // Spawn automatic cascade fireworks
            val width = 500f
            val height = 800f
            repeat(6) { index ->
                delay(120L)
                val randOffset = Offset(
                    (100f + Math.random() * (width - 200f)).toFloat(),
                    (200f + Math.random() * (height - 300f)).toFloat()
                )
                particleEngine.spawnBurst(randOffset, activeTheme.particleColors, 24)
            }
        } else {
            showHint = false
        }
    }

    // Dynamic Fail flashes
    LaunchedEffect(redFailFlash) {
        if (redFailFlash) {
            delay(150)
            redFailFlash = false
        }
    }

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
        
        // Dark translucent overlay to retain readability and blend with active theme, or show flash red on failure
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (redFailFlash) {
                            listOf(Color(0xFF530B0B).copy(alpha = 0.8f), Color.Black.copy(alpha = 0.9f))
                        } else {
                            listOf(
                                activeTheme.backgroundColor.copy(alpha = 0.7f),
                                Color(0xFF03050C).copy(alpha = 0.9f)
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- TOP HEADER ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back button
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                // Title Banner (Level, Difficulty)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LEVEL ${activeLevel.id}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = activeLevel.name.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeTheme.primaryColor,
                        letterSpacing = 2.sp
                    )
                }

                // Pause and Coins Wallet
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White.copy(alpha = 0.05f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Coins",
                                tint = Color(0xFFFFCC00),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = coins.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(onClick = { showPauseMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Pause",
                            tint = Color.White
                        )
                    }
                }
            }

            // Real-time trace lines Progress Bar (Immersive Design)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val ratio = if (activeLevel.edges.isEmpty()) 0f else currentVisitedEdgesCount.toFloat() / activeLevel.edges.size.toFloat()
                
                // Track Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(3.dp))
                ) {
                    // Gradual colored progress indicator
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(ratio.coerceIn(0f, 1f))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(activeTheme.primaryColor, activeTheme.secondaryColor)
                                ),
                                shape = RoundedCornerShape(3.dp)
                            )
                    )
                }
            }

            // --- CENTRAL MAIN DRAWING CANVAS ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Immersive atmospheric blurred background glow aura
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    activeTheme.primaryColor.copy(alpha = 0.15f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                GameDrawingCanvas(
                    level = activeLevel,
                    theme = activeTheme,
                    isComplete = isComplete,
                    showHint = showHint,
                    particleEngine = particleEngine,
                    onSuccess = {
                        viewModel.completeLevel()
                    },
                    onFail = {
                        redFailFlash = true
                        viewModel.onDrawFail()
                    },
                    onTick = {
                        viewModel.audioPlayer.playTick()
                    },
                    onVisitedEdgesCountChanged = { count ->
                        currentVisitedEdgesCount = count
                    }
                )
            }

            // --- BOTTOM ACTIONS BAR ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hint System button
                val hintCost = 35
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = {
                            if (showHint) return@IconButton
                            if (viewModel.canAffordHint(hintCost)) {
                                viewModel.deductCoinsForHint(hintCost)
                                showHint = true
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (showHint) Color.Gray else activeTheme.primaryColor.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = "Hint",
                            tint = if (showHint) Color.DarkGray else Color(0xFFFFCC00)
                        )
                    }
                    Text(
                        text = if (showHint) "ACTIVE" else "${hintCost}g HINT",
                        fontSize = 10.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Restart attempt button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = {
                            showHint = false
                            viewModel.restartLevel()
                            particleEngine.clear()
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = activeTheme.primaryColor.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Restart",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "RESTART",
                        fontSize = 10.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Skip level button
                val skipCost = 100
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = {
                            if (viewModel.coins.value >= skipCost) {
                                viewModel.skipLevel()
                            } else {
                                // Ad option representation: Unlock next level for free by watching "Ad Sponsor" (dialog confirmation)
                                coroutineScope.launch {
                                    viewModel.forceUnlockNextForFree()
                                }
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = activeTheme.primaryColor.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Skip Level",
                            tint = activeTheme.primaryColor
                        )
                    }
                    Text(
                        text = if (coins >= skipCost) "${skipCost}g SKIP" else "FREE SKIP",
                        fontSize = 10.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // --- SUCCESS "PERFECT" OVERLAY SCREEN ---
        if (isComplete) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = false) { }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pulsing Perfect Text
                    Text(
                        text = "PERFECT!",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF39FF14),
                        textAlign = TextAlign.Center,
                        letterSpacing = 4.sp,
                        modifier = Modifier.animateContentSize()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "LEVEL COMPLETED",
                        fontSize = 14.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Coins prize celebration box
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = activeTheme.primaryColor.copy(alpha = 0.12f)
                        ),
                        border = BorderStroke(1.5.dp, activeTheme.primaryColor),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Gold Coins",
                                tint = Color(0xFFFFCC00),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+${activeLevel.coinReward} GOLD",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(36.dp))

                    Button(
                        onClick = {
                            viewModel.forceUnlockNextForFree()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = activeTheme.primaryColor),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(52.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "NEXT LEVEL",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = activeTheme.backgroundColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.NavigateNext,
                                contentDescription = "Next",
                                tint = activeTheme.backgroundColor
                            )
                        }
                    }
                }
            }
        }

        // --- PAUSE MENU OVERLAY ---
        if (showPauseMenu) {
            Dialog(onDismissRequest = { showPauseMenu = false }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1224)),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, activeTheme.primaryColor.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "GAME PAUSED",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Audio toggle options inside pause
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Sound effects", color = Color.Gray, fontSize = 14.sp)
                            IconButton(onClick = { viewModel.toggleSound() }) {
                                Icon(
                                    imageVector = if (viewModel.soundEnabled.collectAsStateWithLifecycle().value) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                    contentDescription = "Sound Toggle",
                                    tint = activeTheme.primaryColor
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Ambient music", color = Color.Gray, fontSize = 14.sp)
                            IconButton(onClick = { viewModel.toggleMusic() }) {
                                Icon(
                                    imageVector = if (viewModel.musicEnabled.collectAsStateWithLifecycle().value) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                    contentDescription = "Music Toggle",
                                    tint = activeTheme.primaryColor
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Haptic Vibrations", color = Color.Gray, fontSize = 14.sp)
                            IconButton(onClick = { viewModel.toggleVibration() }) {
                                Icon(
                                    imageVector = if (viewModel.vibrationEnabled.collectAsStateWithLifecycle().value) Icons.Filled.Vibration else Icons.Filled.Vibration,
                                    contentDescription = "Vibration Toggle",
                                    tint = if (viewModel.vibrationEnabled.collectAsStateWithLifecycle().value) activeTheme.primaryColor else Color.Gray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = { showPauseMenu = false },
                            colors = ButtonDefaults.buttonColors(containerColor = activeTheme.primaryColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "RESUME PLAYING", color = activeTheme.backgroundColor, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                showPauseMenu = false
                                onNavigateBack()
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "EXIT TO LOBBY", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
