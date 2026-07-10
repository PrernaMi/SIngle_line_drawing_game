package com.example.game.models

data class Point(val x: Float, val y: Float)

data class Edge(val u: Int, val v: Int) {
    fun connects(n1: Int, n2: Int): Boolean {
        return (u == n1 && v == n2) || (u == n2 && v == n1)
    }
}

enum class DifficultyGroup(val displayName: String, val levelRange: IntRange) {
    BEGINNER("Beginner", 1..20),
    MEDIUM("Novice", 21..50),
    COMPLEX("Challenger", 51..100),
    ADVANCED("Advanced", 101..150),
    EXPERT("Expert", 151..210)
}

data class Level(
    val id: Int,
    val group: DifficultyGroup,
    val name: String,
    val points: List<Point>,
    val edges: List<Edge>,
    val coinReward: Int,
    val hintStartNode: Int,
    val hintPath: List<Int>, // Eulerian path sequence of vertex ids
    // Points with index < this were real shape corners before edge subdivision;
    // points at or beyond this index are filler points inserted along an edge
    // so the player can grab/trace the line anywhere, not just at corners.
    val originalPointCount: Int = points.size
)
