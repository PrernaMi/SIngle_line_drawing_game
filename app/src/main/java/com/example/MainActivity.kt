package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.game.state.GameViewModel
import com.example.game.ui.HomeScreen
import com.example.game.ui.GamePlayScreen
import com.example.game.ui.SplashScreen
import com.example.ui.theme.MyApplicationTheme

enum class Screen {
    Splash,
    MainMenu,
    Gameplay
}

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf(Screen.Splash) }

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    // We apply innerPadding inside specific screens to keep visual gradients bleeding full-bleed edge-to-edge!
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            Screen.Splash -> {
                                SplashScreen(
                                    onSplashFinished = { currentScreen = Screen.MainMenu }
                                )
                            }
                            Screen.MainMenu -> {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onNavigateToGame = { currentScreen = Screen.Gameplay }
                                )
                            }
                            Screen.Gameplay -> {
                                GamePlayScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { currentScreen = Screen.MainMenu }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

