package com.example.game.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.example.game.models.Edge
import com.example.game.models.Level
import com.example.game.theme.GameTheme
import kotlinx.coroutines.isActive
import kotlin.math.sqrt
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameDrawingCanvas(
    level: Level,
    theme: GameTheme,
    isComplete: Boolean,
    showHint: Boolean,
    particleEngine: ParticleEngine,
    onSuccess: () -> Unit,
    onFail: () -> Unit,
    onTick: () -> Unit,
    onVisitedEdgesCountChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    
    // Convert DPs to Pixels manually for speed
    val nodeRadiusPx = 14f * density
    val activeNodeRadiusPx = 18f * density
    val snapThresholdPx = 36f * density
    val startThresholdPx = 48f * density
    val maxDeviationThresholdPx = 80f * density

    // Active Drawing States
    var currentNodeIdx by remember(level.id) { mutableStateOf<Int?>(null) }
    var targetNodeIdx by remember(level.id) { mutableStateOf<Int?>(null) }
    val visitedEdges = remember(level.id) { mutableStateListOf<Edge>() }

    LaunchedEffect(visitedEdges.size) {
        onVisitedEdgesCountChanged(visitedEdges.size)
    }
    var fingerPos by remember(level.id) { mutableStateOf<Offset?>(null) }
    var isDrawing by remember(level.id) { mutableStateOf(false) }

    // Pulsing animations for active indicators
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Periodic updater loop for particles
    LaunchedEffect(Unit) {
        while (isActive) {
            particleEngine.update()
            withFrameMillis { } // frame tick sync
        }
    }

    // Periodic spark spawning along the active line and visited lines
    LaunchedEffect(isDrawing, visitedEdges.size, currentNodeIdx, fingerPos, theme) {
        if (isDrawing) {
            var lastSparkTime = 0L
            while (isActive) {
                val now = System.currentTimeMillis()
                if (now - lastSparkTime > 60L) {
                    lastSparkTime = now
                    val sizeX = canvasSize.width.toFloat()
                    val sizeY = canvasSize.height.toFloat()
                    if (sizeX > 0f && sizeY > 0f) {
                        val minDim = minOf(sizeX, sizeY)
                        val padX = (sizeX - minDim) / 2f
                        val padY = (sizeY - minDim) / 2f

                        // 1. Sparkles along visited/drawn edges
                        for (edge in visitedEdges) {
                            val uP = level.points[edge.u]
                            val vP = level.points[edge.v]
                            val start = Offset(padX + uP.x * minDim, padY + uP.y * minDim)
                            val end = Offset(padX + vP.x * minDim, padY + vP.y * minDim)
                            particleEngine.spawnSparkLine(start, end, theme.particleColors, density = 1)
                        }

                        // 2. Sparkles along the current active tracing line to user's finger
                        val currId = currentNodeIdx
                        val currentTouch = fingerPos
                        if (currId != null && currentTouch != null) {
                            val pNode = level.points[currId]
                            val nodePos = Offset(padX + pNode.x * minDim, padY + pNode.y * minDim)
                            particleEngine.spawnSparkLine(nodePos, currentTouch, theme.particleColors, density = 2)
                        }
                    }
                }
                withFrameMillis { }
            }
        }
    }

    // Reset loop if complete
    LaunchedEffect(isComplete) {
        if (isComplete) {
            isDrawing = false
            fingerPos = null
            currentNodeIdx = null
            targetNodeIdx = null
        } else {
            visitedEdges.clear()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(level.id, isComplete) {
                    if (isComplete) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            val position = change.position

                            if (change.pressed) {
                                fingerPos = position
                                if (!isDrawing) {
                                    // Start of touch (similar to ActionClick/Down)
                                    isDrawing = true
                                    // Map coordinates and find start node
                                    val sizeX = size.width.toFloat()
                                    val sizeY = size.height.toFloat()
                                    val minDim = minOf(sizeX, sizeY)
                                    val padX = (sizeX - minDim) / 2f
                                    val padY = (sizeY - minDim) / 2f

                                    var nearestIdx = -1
                                    var minDist = Float.MAX_VALUE

                                    for (i in level.points.indices) {
                                        val nodeP = level.points[i]
                                        val nodeX = padX + nodeP.x * minDim
                                        val nodeY = padY + nodeP.y * minDim
                                        val dx = position.x - nodeX
                                        val dy = position.y - nodeY
                                        val dist = sqrt(dx * dx + dy * dy)
                                        if (dist < dist) { /* ignore safety check */ }
                                        if (dist < minDist) {
                                            minDist = dist
                                            nearestIdx = i
                                        }
                                    }

                                    if (nearestIdx != -1 && minDist <= startThresholdPx) {
                                        currentNodeIdx = nearestIdx
                                        onTick()
                                        // Spawn spark
                                        val nodeP = level.points[nearestIdx]
                                        val startPos = Offset(padX + nodeP.x * minDim, padY + nodeP.y * minDim)
                                        particleEngine.spawnBurst(startPos, theme.particleColors, 8)
                                    } else {
                                        // Touched blank space. Drawing fails instantly.
                                        isDrawing = false
                                        currentNodeIdx = null
                                        fingerPos = null
                                        onFail()
                                    }
                                } else {
                                    // Movement (ActionMove)
                                    val currIdx = currentNodeIdx
                                    if (currIdx != null) {
                                        // We have a start node!
                                        val sizeX = size.width.toFloat()
                                        val sizeY = size.height.toFloat()
                                        val minDim = minOf(sizeX, sizeY)
                                        val padX = (sizeX - minDim) / 2f
                                        val padY = (sizeY - minDim) / 2f

                                        // Find adjacent unvisited neighbors
                                        val currentP = level.points[currIdx]
                                        val currentPos = Offset(padX + currentP.x * minDim, padY + currentP.y * minDim)

                                        var nearestNeighborIdx = -1
                                        var closestDistToNeighbor = Float.MAX_VALUE

                                        // Find which unvisited connected node the finger is closest to
                                        for (edge in level.edges) {
                                            if (edge.u == currIdx || edge.v == currIdx) {
                                                // Check if already visited
                                                val wasVisited = visitedEdges.any { it.connects(edge.u, edge.v) }
                                                if (!wasVisited) {
                                                    val neighborIdx = if (edge.u == currIdx) edge.v else edge.u
                                                    val neighborP = level.points[neighborIdx]
                                                    val neighborPos = Offset(padX + neighborP.x * minDim, padY + neighborP.y * minDim)
                                                    
                                                    val dx = position.x - neighborPos.x
                                                    val dy = position.y - neighborPos.y
                                                    val dist = sqrt(dx * dx + dy * dy)
                                                    if (dist < closestDistToNeighbor) {
                                                        closestDistToNeighbor = dist
                                                        nearestNeighborIdx = neighborIdx
                                                    }
                                                }
                                            }
                                        }

                                        if (nearestNeighborIdx != -1) {
                                            targetNodeIdx = nearestNeighborIdx
                                            
                                            // Distance to target
                                            if (closestDistToNeighbor <= snapThresholdPx) {
                                                // SNAP to target!
                                                val edgeToAdd = Edge(currIdx, nearestNeighborIdx)
                                                visitedEdges.add(edgeToAdd)
                                                
                                                val targetP = level.points[nearestNeighborIdx]
                                                val targetPos = Offset(padX + targetP.x * minDim, padY + targetP.y * minDim)
                                                
                                                particleEngine.spawnBurst(targetPos, theme.particleColors, 12)
                                                particleEngine.spawnSparkLine(currentPos, targetPos, theme.particleColors, 4)
                                                
                                                currentNodeIdx = nearestNeighborIdx
                                                targetNodeIdx = null
                                                onTick()

                                                // Level Solved checks
                                                if (visitedEdges.size == level.edges.size) {
                                                    isDrawing = false
                                                    fingerPos = null
                                                    currentNodeIdx = null
                                                    onSuccess()
                                                }
                                            } else {
                                                // Tracing. Check deviation!
                                                val neighborP = level.points[nearestNeighborIdx]
                                                val neighborPos = Offset(padX + neighborP.x * minDim, padY + neighborP.y * minDim)
                                                
                                                // Perpendicular distance from finger to currentPos - neighborPos segment
                                                val distToSegment = getDistanceToSegment(position, currentPos, neighborPos)
                                                if (distToSegment > maxDeviationThresholdPx) {
                                                    // Left allowed path area
                                                    isDrawing = false
                                                    currentNodeIdx = null
                                                    targetNodeIdx = null
                                                    visitedEdges.clear()
                                                    fingerPos = null
                                                    onFail()
                                                } else {
                                                    // Spawn tiny aesthetic tracing sparks
                                                    if (Math.random() > 0.85) {
                                                        particleEngine.spawnDragSpark(position, theme.particleColors)
                                                    }
                                                }
                                            }
                                        } else {
                                            // No valid unvisited connected nodes
                                            val distToCurrent = sqrt((position.x - currentPos.x) * (position.x - currentPos.x) + (position.y - currentPos.y) * (position.y - currentPos.y))
                                            if (distToCurrent > snapThresholdPx * 1.5f) {
                                                // Failed attempt
                                                isDrawing = false
                                                currentNodeIdx = null
                                                targetNodeIdx = null
                                                visitedEdges.clear()
                                                fingerPos = null
                                                onFail()
                                            }
                                        }
                                    }
                                }
                                change.consume()
                            } else {
                                // Touch lifted (ActionUp/End)
                                if (isDrawing) {
                                    isDrawing = false
                                    currentNodeIdx = null
                                    targetNodeIdx = null
                                    visitedEdges.clear()
                                    fingerPos = null
                                    onFail()
                                }
                            }
                        }
                    }
                }
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val minDim = minOf(canvasW, canvasH)
            val padX = (canvasW - minDim) / 2f
            val padY = (canvasH - minDim) / 2f

            // 1. Draw Inactive Background Outlines
            for (edge in level.edges) {
                val uP = level.points[edge.u]
                val vP = level.points[edge.v]
                val start = Offset(padX + uP.x * minDim, padY + uP.y * minDim)
                val end = Offset(padX + vP.x * minDim, padY + vP.y * minDim)

                // Background glow outline
                drawStrokeNeonGlow(
                    start = start,
                    end = end,
                    color = theme.primaryColor.copy(alpha = 0.12f),
                    innerColor = theme.primaryColor.copy(alpha = 0.05f),
                    width = 4f * density
                )
            }

            // 2. Draw Visited Active Segments (Gleaming neon tubes)
            for (edge in visitedEdges) {
                val uP = level.points[edge.u]
                val vP = level.points[edge.v]
                val start = Offset(padX + uP.x * minDim, padY + uP.y * minDim)
                val end = Offset(padX + vP.x * minDim, padY + vP.y * minDim)

                drawStrokeNeonGlow(
                    start = start,
                    end = end,
                    color = theme.primaryColor,
                    innerColor = Color.White,
                    width = 6f * density
                )
            }

            // 3. Draw Neon Path Tracing to Finger
            val currId = currentNodeIdx
            val currentTouch = fingerPos
            if (isDrawing && currId != null && currentTouch != null) {
                val pNode = level.points[currId]
                val nodePos = Offset(padX + pNode.x * minDim, padY + pNode.y * minDim)

                drawStrokeNeonGlow(
                    start = nodePos,
                    end = currentTouch,
                    color = theme.secondaryColor,
                    innerColor = Color.White,
                    width = 5f * density
                )
            }

            // 4. Draw Hint Elements
            if (showHint && !isComplete) {
                if (currentNodeIdx == null) {
                    // Highlight recommended starting point
                    val startP = level.points[level.hintStartNode]
                    val startPos = Offset(padX + startP.x * minDim, padY + startP.y * minDim)
                    
                    // Golden ring pulsating around start vertex
                    drawCircle(
                        color = Color(0xFFFFCC00).copy(alpha = pulseAlpha * 0.5f),
                        radius = (nodeRadiusPx * 2f),
                        center = startPos,
                        style = Stroke(width = 3f * density)
                    )
                    drawCircle(
                        color = Color(0xFFFFCC00),
                        radius = (nodeRadiusPx * 0.9f),
                        center = startPos
                    )
                } else {
                    // Draw first/next segment of the euler path solution
                    val currNode = currentNodeIdx!!
                    // Find next index in euler hint path
                    val path = level.hintPath
                    var nextNodeInPath = -1
                    for (i in 0 until path.size - 1) {
                        if (path[i] == currNode) {
                            // Check if the edge between path[i] and path[i+1] is unvisited
                            val alreadyVisited = visitedEdges.any { it.connects(path[i], path[i+1]) }
                            if (!alreadyVisited) {
                                nextNodeInPath = path[i+1]
                                break
                            }
                        }
                    }

                    if (nextNodeInPath != -1) {
                        val vP = level.points[nextNodeInPath]
                        val currP = level.points[currNode]
                        val start = Offset(padX + currP.x * minDim, padY + currP.y * minDim)
                        val end = Offset(padX + vP.x * minDim, padY + vP.y * minDim)

                        // Golden dashed path guiding the player
                        drawLine(
                            color = Color(0xFFFFCC00).copy(alpha = pulseAlpha),
                            start = start,
                            end = end,
                            strokeWidth = 4f * density,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                        )
                    }
                }
            }



            // 6. Draw Active Particle Embers
            for (p in particleEngine.particles) {
                if (p.isStar) {
                    val starPath = Path().apply {
                        moveTo(p.position.x, p.position.y - p.currentRadius)
                        quadraticTo(p.position.x, p.position.y, p.position.x + p.currentRadius, p.position.y)
                        quadraticTo(p.position.x, p.position.y, p.position.x, p.position.y + p.currentRadius)
                        quadraticTo(p.position.x, p.position.y, p.position.x - p.currentRadius, p.position.y)
                        quadraticTo(p.position.x, p.position.y, p.position.x, p.position.y - p.currentRadius)
                        close()
                    }
                    drawPath(starPath, color = p.color.copy(alpha = p.alpha))
                } else {
                    drawCircle(
                        color = p.color.copy(alpha = p.alpha),
                        radius = p.currentRadius,
                        center = p.position
                    )
                }
            }
        }
    }
}

// Draw a neon tube styling using layer painting
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStrokeNeonGlow(
    start: Offset,
    end: Offset,
    color: Color,
    innerColor: Color,
    width: Float
) {
    // 1st layer: broad ambient bloom
    drawLine(
        color = color.copy(alpha = 0.15f),
        start = start,
        end = end,
        strokeWidth = width * 4.0f,
        cap = StrokeCap.Round
    )
    // 2nd layer: tight neon glow
    drawLine(
        color = color.copy(alpha = 0.45f),
        start = start,
        end = end,
        strokeWidth = width * 2.0f,
        cap = StrokeCap.Round
    )
    // 3rd layer: white-hot center tube core
    drawLine(
        color = innerColor,
        start = start,
        end = end,
        strokeWidth = width * 0.65f,
        cap = StrokeCap.Round
    )
}

// Distance from point to line segment
private fun getDistanceToSegment(p: Offset, s1: Offset, s2: Offset): Float {
    val l2 = (s1.x - s2.x) * (s1.x - s2.x) + (s1.y - s2.y) * (s1.y - s2.y)
    if (l2 == 0f) return sqrt((p.x - s1.x) * (p.x - s1.x) + (p.y - s1.y) * (p.y - s1.y))
    
    // Project p on line s1 - s2
    val t = ((p.x - s1.x) * (s2.x - s1.x) + (p.y - s1.y) * (s2.y - s1.y)) / l2
    val tClamped = t.coerceIn(0f, 1f)
    
    val projectionX = s1.x + tClamped * (s2.x - s1.x)
    val projectionY = s1.y + tClamped * (s2.y - s1.y)
    
    val dx = p.x - projectionX
    val dy = p.y - projectionY
    return sqrt(dx * dx + dy * dy)
}
