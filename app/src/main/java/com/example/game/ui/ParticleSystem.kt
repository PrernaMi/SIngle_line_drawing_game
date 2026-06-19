package com.example.game.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var position: Offset,
    val velocity: Offset,
    val color: Color,
    val maxRadius: Float,
    var currentRadius: Float,
    var alpha: Float,
    val decay: Float,
    var life: Float = 1.0f,
    val isStar: Boolean = false
)

class ParticleEngine {
    val particles = mutableStateListOf<Particle>()

    fun update() {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.position = Offset(p.position.x + p.velocity.x, p.position.y + p.velocity.y)
            p.life -= p.decay
            p.alpha = p.life.coerceIn(0f, 1f)
            p.currentRadius = p.maxRadius * p.alpha
            if (p.life <= 0f) {
                iterator.remove()
            }
        }
    }

    fun spawnBurst(center: Offset, colors: List<Color>, count: Int = 20) {
        val particleColors = if (colors.isEmpty()) listOf(Color.Cyan, Color.White) else colors
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = 3f + Random.nextFloat() * 8f
            val velocity = Offset(cos(angle) * speed, sin(angle) * speed)
            val color = particleColors.random()
            val maxRadius = 5f + Random.nextFloat() * 10f
            val decay = 0.015f + Random.nextFloat() * 0.025f
            val isStar = Random.nextFloat() > 0.6f // some sparks in burst are stars
            
            particles.add(
                Particle(
                    position = center,
                    velocity = velocity,
                    color = color,
                    maxRadius = maxRadius,
                    currentRadius = maxRadius,
                    alpha = 1.0f,
                    decay = decay,
                    isStar = isStar
                )
            )
        }
    }

    fun spawnSparkLine(start: Offset, end: Offset, colors: List<Color>, density: Int = 5) {
        val particleColors = if (colors.isEmpty()) listOf(Color.Cyan, Color.White) else colors
        for (i in 0 until density) {
            val ratio = Random.nextFloat()
            val lerpPos = Offset(
                start.x + (end.x - start.x) * ratio,
                start.y + (end.y - start.y) * ratio
            )
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = 0.5f + Random.nextFloat() * 2.0f
            val velocity = Offset(cos(angle) * speed, sin(angle) * speed)
            val color = particleColors.random()
            val maxRadius = 3f + Random.nextFloat() * 5f
            val decay = 0.02f + Random.nextFloat() * 0.03f
            val isStar = Random.nextFloat() > 0.4f // 60% of sparks along the line are stars
            
            particles.add(
                Particle(
                    position = lerpPos,
                    velocity = velocity,
                    color = color,
                    maxRadius = maxRadius,
                    currentRadius = maxRadius,
                    alpha = 1.0f,
                    decay = decay,
                    isStar = isStar
                )
            )
        }
    }

    fun spawnDragSpark(position: Offset, colors: List<Color>) {
        val particleColors = if (colors.isEmpty()) listOf(Color.Cyan, Color.White) else colors
        val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
        val speed = 1f + Random.nextFloat() * 3f
        val velocity = Offset(cos(angle) * speed, sin(angle) * speed)
        val color = particleColors.random()
        val maxRadius = 4f + Random.nextFloat() * 5f
        val decay = 0.03f + Random.nextFloat() * 0.05f
        val isStar = Random.nextFloat() > 0.3f // 70% of drag sparks are stars
        
        particles.add(
            Particle(
                position = position,
                velocity = velocity,
                color = color,
                maxRadius = maxRadius,
                currentRadius = maxRadius,
                alpha = 1.0f,
                decay = decay,
                isStar = isStar
            )
        )
    }

    fun clear() {
        particles.clear()
    }
}
