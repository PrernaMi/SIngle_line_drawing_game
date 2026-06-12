package com.example.game.theme

import androidx.compose.ui.graphics.Color

data class GameTheme(
    val id: String,
    val name: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val backgroundColor: Color,
    val particleColors: List<Color>,
    val price: Int
)

object ThemeRegistry {
    val NeonBlue = GameTheme(
        id = "neon_blue",
        name = "Neon Blue",
        primaryColor = Color(0xFF00FFCC),
        secondaryColor = Color(0xFF0099FF),
        backgroundColor = Color(0xFF050507),
        particleColors = listOf(Color(0xFF00FFCC), Color(0xFF0099FF), Color(0xFFFFFFFF)),
        price = 0
    )

    val NeonGreen = GameTheme(
        id = "neon_green",
        name = "Neon Green",
        primaryColor = Color(0xFF39FF14),
        secondaryColor = Color(0xFF00E676),
        backgroundColor = Color(0xFF05140A),
        particleColors = listOf(Color(0xFF39FF14), Color(0xFF00E676), Color(0xFFFFFFFF)),
        price = 100
    )

    val NeonPurple = GameTheme(
        id = "neon_purple",
        name = "Neon Purple",
        primaryColor = Color(0xFFD500F9),
        secondaryColor = Color(0xFFFF007F),
        backgroundColor = Color(0xFF14051D),
        particleColors = listOf(Color(0xFFD500F9), Color(0xFFFF007F), Color(0xFFFFFFFF)),
        price = 200
    )

    val FireTheme = GameTheme(
        id = "fire",
        name = "Cosmic Fire",
        primaryColor = Color(0xFFFF3D00),
        secondaryColor = Color(0xFFFFC400),
        backgroundColor = Color(0xFF160505),
        particleColors = listOf(Color(0xFFFF3D00), Color(0xFFFFC400), Color(0xFFFF9100)),
        price = 350
    )

    val IceTheme = GameTheme(
        id = "ice",
        name = "Glacial Ice",
        primaryColor = Color(0xFF00E5FF),
        secondaryColor = Color(0xFFECEFF1),
        backgroundColor = Color(0xFF051720),
        particleColors = listOf(Color(0xFF00E5FF), Color(0xFFB2EBF2), Color(0xFF80DEEA)),
        price = 500
    )

    val CyberTheme = GameTheme(
        id = "cyber",
        name = "Cyberpunk",
        primaryColor = Color(0xFFFF007F),
        secondaryColor = Color(0xFF00F5FF),
        backgroundColor = Color(0xFF0F021B),
        particleColors = listOf(Color(0xFFFF007F), Color(0xFF00F5FF), Color(0xFFFFEA00)),
        price = 800
    )

    val GoldTheme = GameTheme(
        id = "gold",
        name = "Liquid Gold",
        primaryColor = Color(0xFFFFD600),
        secondaryColor = Color(0xFFFFAB00),
        backgroundColor = Color(0xFF1A1505),
        particleColors = listOf(Color(0xFFFFD600), Color(0xFFFFAB00), Color(0xFFFFFFFF)),
        price = 1200
    )

    val allThemes = listOf(NeonBlue, NeonGreen, NeonPurple, FireTheme, IceTheme, CyberTheme, GoldTheme)

    fun getThemeById(id: String): GameTheme {
        return allThemes.find { it.id == id } ?: NeonBlue
    }
}
