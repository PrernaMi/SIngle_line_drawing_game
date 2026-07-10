package com.example.game.levels

import com.example.game.models.Point
import com.example.game.models.Edge
import com.example.game.models.Level
import com.example.game.models.DifficultyGroup
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sqrt

object LevelGenerator {

    // Splits every edge into short collinear sub-segments so the player can grab the
    // line anywhere along its length (including where two edges visually cross, since
    // those crossings share no real vertex) instead of only at corner vertices.
    // Subdividing only adds degree-2 vertices, so Eulerian-path existence is unaffected.
    private const val MAX_SEGMENT_LEN = 0.05f

    private fun subdivideGraph(points: List<Point>, edges: List<Edge>): Pair<List<Point>, List<Edge>> {
        val newPoints = points.toMutableList()
        val newEdges = mutableListOf<Edge>()
        for (edge in edges) {
            val a = points[edge.u]
            val b = points[edge.v]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = sqrt(dx * dx + dy * dy)
            val segments = max(1, round(len / MAX_SEGMENT_LEN).toInt())

            var prevIdx = edge.u
            for (i in 1 until segments) {
                val t = i.toFloat() / segments
                newPoints.add(Point(a.x + dx * t, a.y + dy * t))
                val newIdx = newPoints.size - 1
                newEdges.add(Edge(prevIdx, newIdx))
                prevIdx = newIdx
            }
            newEdges.add(Edge(prevIdx, edge.v))
        }
        return Pair(newPoints, newEdges)
    }

    // Classic Hierholzer's Algorithm to find an Eulerian Path in an undirected graph
    fun getEulerPath(numVertices: Int, edges: List<Edge>): List<Int>? {
        if (numVertices == 0 || edges.isEmpty()) return emptyList()

        val adj = Array(numVertices) { mutableListOf<Pair<Int, Int>>() } // node to (neighbor, edgeIndex)
        edges.forEachIndexed { idx, edge ->
            adj[edge.u].add(Pair(edge.v, idx))
            adj[edge.v].add(Pair(edge.u, idx))
        }

        // Count degrees
        var startNode = -1
        var oddCount = 0
        val degrees = IntArray(numVertices) { adj[it].size }
        for (i in 0 until numVertices) {
            if (degrees[i] % 2 != 0) {
                oddCount++
                if (startNode == -1) startNode = i
            }
        }

        // Eulerian path requires exactly 0 or 2 odd-degree vertices
        if (oddCount != 0 && oddCount != 2) return null

        // If all vertices have even degrees, we can start from any vertex with edges
        if (startNode == -1) {
            for (i in 0 until numVertices) {
                if (degrees[i] > 0) {
                    startNode = i
                    break
                }
            }
        }
        if (startNode == -1) return emptyList()

        val visited = BooleanArray(edges.size)
        val path = mutableListOf<Int>()

        fun dfs(curr: Int) {
            val list = adj[curr]
            var i = 0
            while (i < list.size) {
                val (next, edgeIdx) = list[i]
                if (!visited[edgeIdx]) {
                    visited[edgeIdx] = true
                    dfs(next)
                }
                // Retrieve list dynamically since dfs moves it
                i++
            }
            path.add(curr)
        }

        // Run hierarchical traversal
        // Due to deep recursion on huge graphs we can do iterative, but 200 lines max E is ~40,
        // so recursion is extremely safe and lightweight here.
        dfs(startNode)
        path.reverse()

        // Verify that we actually traversed all edges
        if (path.size != edges.size + 1) {
            // Unconnected components with edges exist
            return null
        }

        return path
    }

    // High fidelity, beautiful geometric presets that scale elegantly with level index
    fun generateLevels(): List<Level> {
        val levelsList = mutableListOf<Level>()

        for (id in 1..210) {
            val difficultyGroup = when {
                id in DifficultyGroup.BEGINNER.levelRange -> DifficultyGroup.BEGINNER
                id in DifficultyGroup.MEDIUM.levelRange -> DifficultyGroup.MEDIUM
                id in DifficultyGroup.COMPLEX.levelRange -> DifficultyGroup.COMPLEX
                id in DifficultyGroup.ADVANCED.levelRange -> DifficultyGroup.ADVANCED
                else -> DifficultyGroup.EXPERT
            }

            val result = makeLevelGraph(id, difficultyGroup)
            val originalPointCount = result.first.size
            val (points, edges) = subdivideGraph(result.first, result.second)
            val name = result.third

            // Find solution
            val eulerPath = getEulerPath(points.size, edges)
            val hintStart = eulerPath?.firstOrNull() ?: 0
            val hintProgress = eulerPath ?: emptyList()

            // Calculate coins depending on index and difficulty
            val baseCoins = when (difficultyGroup) {
                DifficultyGroup.BEGINNER -> 15
                DifficultyGroup.MEDIUM -> 30
                DifficultyGroup.COMPLEX -> 50
                DifficultyGroup.ADVANCED -> 75
                DifficultyGroup.EXPERT -> 100
            }
            val bonus = (id % 5) * 5
            val coinReward = baseCoins + bonus

            levelsList.add(
                Level(
                    id = id,
                    group = difficultyGroup,
                    name = name,
                    points = points,
                    edges = edges,
                    coinReward = coinReward,
                    hintStartNode = hintStart,
                    hintPath = hintProgress,
                    originalPointCount = originalPointCount
                )
            )
        }
        return levelsList
    }

    // Mathematical graph generator
    private fun makeLevelGraph(id: Int, group: DifficultyGroup): Triple<List<Point>, List<Edge>, String> {
        val points = mutableListOf<Point>()
        val edges = mutableListOf<Edge>()
        var name = "Level $id"

        when (group) {
            DifficultyGroup.BEGINNER -> {
                // Levels 1-20: Simple base shapes (Triangles, Squares, Hourglass, Dart)
                val type = (id - 1) % 6
                when (type) {
                    0 -> { // Level 1, 7, 13...: Triangles
                        name = "Neon Triangle"
                        points.add(Point(0.5f, 0.2f))  // A (top)
                        points.add(Point(0.2f, 0.8f))  // B (bottom-left)
                        points.add(Point(0.8f, 0.8f))  // C (bottom-right)
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 0))
                    }
                    1 -> { // Level 2, 8, 14...: Square loop
                        name = "Cosmic Square"
                        points.add(Point(0.25f, 0.25f))
                        points.add(Point(0.75f, 0.25f))
                        points.add(Point(0.75f, 0.75f))
                        points.add(Point(0.25f, 0.75f))
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 0))
                    }
                    2 -> { // Hourglass (double triangle)
                        name = "Hourglass Link"
                        points.add(Point(0.2f, 0.25f)) // TL
                        points.add(Point(0.8f, 0.25f)) // TR
                        points.add(Point(0.5f, 0.5f))  // Mid
                        points.add(Point(0.2f, 0.75f)) // BL
                        points.add(Point(0.8f, 0.75f)) // BR
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 0))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 4))
                        edges.add(Edge(4, 2))
                    }
                    3 -> { // Envelope (X within a Box, but remove the bottom edge to make it Eulerian)
                        name = "Mystic House"
                        points.add(Point(0.2f, 0.75f)) // BL
                        points.add(Point(0.8f, 0.75f)) // BR
                        points.add(Point(0.8f, 0.45f)) // TR
                        points.add(Point(0.2f, 0.45f)) // TL
                        points.add(Point(0.5f, 0.2f))  // Roof Apex
                        
                        edges.add(Edge(0, 3)) // left wall
                        edges.add(Edge(3, 4)) // roof left
                        edges.add(Edge(4, 2)) // roof right
                        edges.add(Edge(2, 1)) // right wall
                        edges.add(Edge(1, 0)) // floor
                        edges.add(Edge(0, 2)) // diagonal BL-TR
                        edges.add(Edge(3, 1)) // diagonal TL-BR
                    }
                    4 -> { // Diamond with a tail (Kite)
                        name = "Laser Diamond"
                        points.add(Point(0.5f, 0.2f))  // top
                        points.add(Point(0.25f, 0.5f)) // left
                        points.add(Point(0.75f, 0.5f)) // right
                        points.add(Point(0.5f, 0.8f))  // bottom
                        points.add(Point(0.5f, 0.5f))  // center
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 2))
                        edges.add(Edge(2, 0))
                        edges.add(Edge(0, 4))
                        edges.add(Edge(4, 3))
                    }
                    else -> { // Level 6: Bow Tie outline with cross
                        name = "Neon Bowtie"
                        points.add(Point(0.2f, 0.3f))
                        points.add(Point(0.8f, 0.3f))
                        points.add(Point(0.5f, 0.5f))
                        points.add(Point(0.2f, 0.7f))
                        points.add(Point(0.8f, 0.7f))
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 4))
                        edges.add(Edge(4, 3))
                        edges.add(Edge(3, 2))
                        edges.add(Edge(2, 0))
                    }
                }
            }
            DifficultyGroup.MEDIUM -> {
                // Levels 21-50: Stars, Crowns, Arrows, Double Cubes (5 to 7 vertices)
                val type = (id - 21) % 6
                when (type) {
                    0 -> { // 5-pointed star
                        name = "Perfect Star"
                        val center = Point(0.5f, 0.55f)
                        val radius = 0.33f
                        // Generate star points in tracing order: 0-2-4-1-3-0
                        for (i in 0 until 5) {
                            val angle = -Math.PI / 2 + i * 2 * Math.PI / 5
                            points.add(Point(
                                (center.x + Math.cos(angle) * radius).toFloat(),
                                (center.y + Math.sin(angle) * radius).toFloat()
                            ))
                        }
                        edges.add(Edge(0, 2))
                        edges.add(Edge(2, 4))
                        edges.add(Edge(4, 1))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 0))
                    }
                    1 -> { // Crown shape
                        name = "Imperial Crown"
                        points.add(Point(0.2f, 0.7f))  // Base L
                        points.add(Point(0.8f, 0.7f))  // Base R
                        points.add(Point(0.8f, 0.4f))  // Peak R
                        points.add(Point(0.5f, 0.55f)) // Mid dip
                        points.add(Point(0.2f, 0.4f))  // Peak L
                        points.add(Point(0.5f, 0.3f))  // Crown Apex Center
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 4))
                        edges.add(Edge(4, 0))
                        edges.add(Edge(4, 5))
                        edges.add(Edge(5, 2))
                    }
                    2 -> { // Arrow
                        name = "Cyber Arrow"
                        points.add(Point(0.35f, 0.75f)) // shaft BL
                        points.add(Point(0.65f, 0.75f)) // shaft BR
                        points.add(Point(0.35f, 0.5f))  // joint L
                        points.add(Point(0.65f, 0.5f))  // joint R
                        points.add(Point(0.15f, 0.5f))  // prong L
                        points.add(Point(0.85f, 0.5f))  // prong R
                        points.add(Point(0.5f, 0.2f))   // tip
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 5))
                        edges.add(Edge(5, 6))
                        edges.add(Edge(6, 4))
                        edges.add(Edge(4, 2))
                        edges.add(Edge(2, 0))
                        edges.add(Edge(2, 3)) // joint line
                    }
                    3 -> { // Double house (Two houses side by side sharing a wall)
                        name = "Twin Spires"
                        points.add(Point(0.15f, 0.7f))  // BL
                        points.add(Point(0.5f, 0.7f))   // Middle bottom
                        points.add(Point(0.85f, 0.7f))  // BR
                        points.add(Point(0.15f, 0.45f)) // TL
                        points.add(Point(0.5f, 0.45f))  // Middle top
                        points.add(Point(0.85f, 0.45f)) // TR
                        points.add(Point(0.325f, 0.25f)) // Roof L
                        points.add(Point(0.675f, 0.25f)) // Roof R
                        
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 5))
                        edges.add(Edge(5, 7))
                        edges.add(Edge(7, 4))
                        edges.add(Edge(4, 6))
                        edges.add(Edge(6, 3))
                        edges.add(Edge(3, 0))
                        edges.add(Edge(1, 4)) // share center wall
                    }
                    4 -> { // Fish (triangle body, triangle tail)
                        name = "Astraea Fish"
                        points.add(Point(0.15f, 0.5f))  // nose
                        points.add(Point(0.45f, 0.3f))  // body top
                        points.add(Point(0.45f, 0.7f))  // body bottom
                        points.add(Point(0.65f, 0.5f))  // tail joint
                        points.add(Point(0.85f, 0.3f))  // fin top
                        points.add(Point(0.85f, 0.7f))  // fin bottom
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 0))
                        edges.add(Edge(0, 2))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 4))
                        edges.add(Edge(4, 5))
                        edges.add(Edge(5, 3))
                    }
                    else -> { // Double overlapping diamond (Star of David base)
                        name = "Arcane Diamond"
                        points.add(Point(0.5f, 0.15f))  // Top
                        points.add(Point(0.2f, 0.45f))  // Mid Left
                        points.add(Point(0.8f, 0.45f))  // Mid Right
                        points.add(Point(0.5f, 0.75f))  // Bottom
                        points.add(Point(0.5f, 0.45f))  // Center
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 2))
                        edges.add(Edge(2, 0))
                        edges.add(Edge(0, 4))
                        edges.add(Edge(4, 1))
                        edges.add(Edge(4, 2))
                        edges.add(Edge(4, 3))
                    }
                }
            }
            DifficultyGroup.COMPLEX -> {
                // Levels 51-100: Complex polygons, Symmetric spider-webs, pentagrams (7 to 10 vertices)
                val type = (id - 51) % 5
                when (type) {
                    0 -> { // Hexagram star outline
                        name = "Vector Hexagram"
                        val center = Point(0.5f, 0.5f)
                        for (i in 0 until 6) {
                            val angle1 = -Math.PI / 2 + i * Math.PI / 3
                            points.add(Point(
                                (center.x + Math.cos(angle1) * 0.3f).toFloat(),
                                (center.y + Math.sin(angle1) * 0.3f).toFloat()
                            ))
                        }
                        points.add(center) // index 6
                        // Hexagon loop
                        for (i in 0 until 6) {
                            edges.add(Edge(i, (i + 1) % 6))
                        }
                        // Radiating spokes to even-out odd vertices
                        edges.add(Edge(0, 6))
                        edges.add(Edge(3, 6))
                    }
                    1 -> { // Butterfly symmetric network
                        name = "Symmetric Chrysalis"
                        points.add(Point(0.15f, 0.25f)) // TL
                        points.add(Point(0.4f, 0.25f))  // Mid top left
                        points.add(Point(0.6f, 0.25f))  // Mid top right
                        points.add(Point(0.85f, 0.25f)) // TR
                        points.add(Point(0.5f, 0.5f))   // Center
                        points.add(Point(0.15f, 0.75f)) // BL
                        points.add(Point(0.4f, 0.75f))  // Mid bottom left
                        points.add(Point(0.6f, 0.75f))  // Mid bottom right
                        points.add(Point(0.85f, 0.75f)) // BR
                        
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 8))
                        edges.add(Edge(8, 7))
                        edges.add(Edge(7, 6))
                        edges.add(Edge(6, 5))
                        edges.add(Edge(5, 0))
                        
                        edges.add(Edge(1, 4))
                        edges.add(Edge(2, 4))
                        edges.add(Edge(6, 4))
                        edges.add(Edge(7, 4))
                    }
                    2 -> { // Lattice Ladder (Two overlapping squares + cap)
                        name = "Quantum Ladder"
                        points.add(Point(0.25f, 0.2f))
                        points.add(Point(0.75f, 0.2f))
                        points.add(Point(0.25f, 0.45f))
                        points.add(Point(0.75f, 0.45f))
                        points.add(Point(0.25f, 0.7f))
                        points.add(Point(0.75f, 0.7f))
                        // Ladder steps
                        edges.add(Edge(0, 1))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(4, 5))
                        // Verticles
                        edges.add(Edge(0, 2))
                        edges.add(Edge(2, 4))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 5))
                        // Diagonals
                        edges.add(Edge(0, 3))
                        edges.add(Edge(1, 2))
                    }
                    3 -> { // Octagram spider web
                        name = "Aether Web"
                        val center = Point(0.5f, 0.5f)
                        points.add(center) // 0
                        for (i in 0 until 8) {
                            val angle = i * Math.PI / 4
                            points.add(Point(
                                (center.x + Math.cos(angle) * 0.32f).toFloat(),
                                (center.y + Math.sin(angle) * 0.32f).toFloat()
                            ))
                        }
                        // Outer loop
                        for (i in 1..8) {
                            val next = if (i == 8) 1 else i + 1
                            edges.add(Edge(i, next))
                        }
                        // Alternate spokes connected to center to make degrees Eulerian
                        edges.add(Edge(1, 0))
                        edges.add(Edge(5, 0))
                    }
                    else -> { // Double Kite
                        name = "Golden Compass"
                        points.add(Point(0.5f, 0.15f))  // N
                        points.add(Point(0.2f, 0.5f))   // W
                        points.add(Point(0.8f, 0.5f))   // E
                        points.add(Point(0.5f, 0.85f))  // S
                        points.add(Point(0.5f, 0.5f))   // C
                        points.add(Point(0.35f, 0.35f)) // NW
                        points.add(Point(0.65f, 0.35f)) // NE
                        
                        edges.add(Edge(0, 5))
                        edges.add(Edge(5, 1))
                        edges.add(Edge(1, 3))
                        edges.add(Edge(3, 2))
                        edges.add(Edge(2, 6))
                        edges.add(Edge(6, 0))
                        edges.add(Edge(0, 4))
                        edges.add(Edge(4, 3))
                        edges.add(Edge(5, 4))
                        edges.add(Edge(6, 4))
                    }
                }
            }
            DifficultyGroup.ADVANCED -> {
                // Levels 101-150: Multi-layered polygons, geometric stars (10 to 14 vertices)
                val type = (id - 101) % 5
                when (type) {
                    0 -> { // Nested double squares with connected lines
                        name = "Grid Chrono"
                        // Outer square
                        points.add(Point(0.15f, 0.2f)) // 0
                        points.add(Point(0.85f, 0.2f)) // 1
                        points.add(Point(0.85f, 0.8f)) // 2
                        points.add(Point(0.15f, 0.8f)) // 3
                        // Inner square
                        points.add(Point(0.35f, 0.4f)) // 4
                        points.add(Point(0.65f, 0.4f)) // 5
                        points.add(Point(0.65f, 0.6f)) // 6
                        points.add(Point(0.35f, 0.6f)) // 7
                        
                        // Outer edges
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 0))
                        // Inner edges
                        edges.add(Edge(4, 5))
                        edges.add(Edge(5, 6))
                        edges.add(Edge(6, 7))
                        edges.add(Edge(7, 4))
                        // Cross linkages
                        edges.add(Edge(0, 4))
                        edges.add(Edge(1, 5))
                        edges.add(Edge(2, 6))
                        edges.add(Edge(3, 7))
                    }
                    1 -> { // 3D-effect Projection Cube (Wireframe projection)
                        name = "Hyper Cube"
                        points.add(Point(0.25f, 0.3f)) // Front FL
                        points.add(Point(0.65f, 0.3f)) // Front FR
                        points.add(Point(0.65f, 0.7f)) // Front BR
                        points.add(Point(0.25f, 0.7f)) // Front BL
                        
                        points.add(Point(0.4f, 0.15f))  // Back TL
                        points.add(Point(0.8f, 0.15f))  // Back TR
                        points.add(Point(0.8f, 0.55f))  // Back BR
                        points.add(Point(0.4f, 0.55f))  // Back BL
                        
                        // Front face
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 0))
                        // Back face
                        edges.add(Edge(4, 5))
                        edges.add(Edge(5, 6))
                        edges.add(Edge(6, 7))
                        edges.add(Edge(7, 4))
                        // Connecting posts
                        edges.add(Edge(0, 4))
                        edges.add(Edge(1, 5))
                        edges.add(Edge(2, 6))
                        edges.add(Edge(3, 7))
                    }
                    2 -> { // The Star Mandala
                        name = "Cosmic Mandala"
                        val center = Point(0.5f, 0.5f)
                        points.add(center) // 0
                        // Generate 6 outer tips and 6 inner points
                        for (i in 0 until 6) {
                            val angle = i * Math.PI / 3
                            // Inner circle
                            points.add(Point(
                                (center.x + Math.cos(angle) * 0.18f).toFloat(),
                                (center.y + Math.sin(angle) * 0.18f).toFloat()
                            ))
                            // Outer tips
                            points.add(Point(
                                (center.x + Math.cos(angle) * 0.35f).toFloat(),
                                (center.y + Math.sin(angle) * 0.35f).toFloat()
                            ))
                        }
                        
                        // Outer hexagon links (connecting tips to their adjacent inner circles)
                        // Inner circle coordinates at 1, 3, 5, 7, 9, 11
                        // Outer tips at 2, 4, 6, 8, 10, 12
                        for (i in 0 until 6) {
                            val innerIdx = 1 + i * 2
                            val tipIdx = 2 + i * 2
                            val nextInnerIdx = if (i == 5) 1 else innerIdx + 2
                            
                            edges.add(Edge(innerIdx, tipIdx))
                            edges.add(Edge(tipIdx, nextInnerIdx))
                            edges.add(Edge(innerIdx, nextInnerIdx)) // inner loop
                        }
                    }
                    3 -> { // Double Crossed Grid
                        name = "Lattice Fortress"
                        points.add(Point(0.2f, 0.25f)) // TL
                        points.add(Point(0.5f, 0.25f)) // TM
                        points.add(Point(0.8f, 0.25f)) // TR
                        points.add(Point(0.2f, 0.5f))  // ML
                        points.add(Point(0.5f, 0.5f))  // MM
                        points.add(Point(0.8f, 0.5f))  // MR
                        points.add(Point(0.2f, 0.75f)) // BL
                        points.add(Point(0.5f, 0.75f)) // BM
                        points.add(Point(0.8f, 0.75f)) // BR
                        
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(0, 3))
                        edges.add(Edge(1, 4))
                        edges.add(Edge(2, 5))
                        edges.add(Edge(3, 4))
                        edges.add(Edge(4, 5))
                        edges.add(Edge(3, 6))
                        edges.add(Edge(4, 7))
                        edges.add(Edge(5, 8))
                        edges.add(Edge(6, 7))
                        edges.add(Edge(7, 8))
                    }
                    else -> { // Hourglass Tower
                        name = "Ouroboros Column"
                        points.add(Point(0.3f, 0.15f))
                        points.add(Point(0.7f, 0.15f))
                        points.add(Point(0.5f, 0.35f))
                        points.add(Point(0.3f, 0.55f))
                        points.add(Point(0.7f, 0.55f))
                        points.add(Point(0.5f, 0.75f))
                        points.add(Point(0.3f, 0.9f))
                        points.add(Point(0.7f, 0.9f))
                        
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 0))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(2, 4))
                        edges.add(Edge(3, 4))
                        edges.add(Edge(3, 5))
                        edges.add(Edge(4, 5))
                        edges.add(Edge(5, 6))
                        edges.add(Edge(5, 7))
                        edges.add(Edge(6, 7))
                    }
                }
            }
            DifficultyGroup.EXPERT -> {
                // Levels 151-200+: Premium mastermind Eulerian challenges (14 to 22 vertices)
                val type = (id - 151) % 5
                when (type) {
                    0 -> { // Double Ring Web (Nested octa-grids)
                        name = "Event Horizon"
                        val center = Point(0.5f, 0.5f)
                        points.add(center) // 0
                        // Ring 1 (8 points)
                        for (i in 0 until 8) {
                            val angle = i * Math.PI / 4
                            points.add(Point(
                                (center.x + Math.cos(angle) * 0.18f).toFloat(),
                                (center.y + Math.sin(angle) * 0.18f).toFloat()
                            ))
                        }
                        // Ring 2 (8 points)
                        for (i in 0 until 8) {
                            val angle = i * Math.PI / 4
                            points.add(Point(
                                (center.x + Math.cos(angle) * 0.36f).toFloat(),
                                (center.y + Math.sin(angle) * 0.36f).toFloat()
                            ))
                        }
                        
                        // Ring 1 loop (nodes 1..8)
                        for (i in 1..8) {
                            val next = if (i == 8) 1 else i + 1
                            edges.add(Edge(i, next))
                        }
                        // Ring 2 loop (nodes 9..16)
                        for (i in 9..16) {
                            val next = if (i == 16) 9 else i + 1
                            edges.add(Edge(i, next))
                        }
                        // Connect spokes (1 to 9, 3 to 11, 5 to 13, 7 to 15) to maintain even degrees!
                        edges.add(Edge(1, 9))
                        edges.add(Edge(3, 11))
                        edges.add(Edge(5, 13))
                        edges.add(Edge(7, 15))
                        // Hub connections
                        edges.add(Edge(1, 0))
                        edges.add(Edge(5, 0))
                    }
                    1 -> { // The Star Destroyer (Incredibly massive overlapping geometrical maze)
                        name = "Siriis Maze"
                        val center = Point(0.5f, 0.5f)
                        // Make 12-point snowflake radiating mesh details
                        points.add(center) // 0
                        for (i in 0 until 12) {
                            val angle = i * Math.PI / 6
                            val dist = if (i % 2 == 0) 0.35f else 0.18f
                            points.add(Point(
                                (center.x + Math.cos(angle) * dist).toFloat(),
                                (center.y + Math.sin(angle) * dist).toFloat()
                            ))
                        }
                        // Connect star points in beautiful continuous cycles
                        // 1..12 are outer/inner alternating
                        for (i in 1..12) {
                            val next = if (i == 12) 1 else i + 1
                            edges.add(Edge(i, next))
                        }
                        // Add cross lines to form Eulerian path
                        edges.add(Edge(2, 8))
                        edges.add(Edge(4, 10))
                        edges.add(Edge(6, 12))
                    }
                    2 -> { // Dual Symmetric Hex Grid
                        name = "Honeycomb Hive"
                        points.add(Point(0.35f, 0.2f))  // 0
                        points.add(Point(0.65f, 0.2f))  // 1
                        points.add(Point(0.2f, 0.45f))  // 2
                        points.add(Point(0.5f, 0.45f))  // 3
                        points.add(Point(0.8f, 0.45f))  // 4
                        points.add(Point(0.35f, 0.7f))  // 5
                        points.add(Point(0.65f, 0.7f))  // 6
                        points.add(Point(0.5f, 0.9f))   // 7 (A base drop)
                        
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 4))
                        edges.add(Edge(4, 6))
                        edges.add(Edge(6, 7))
                        edges.add(Edge(7, 5))
                        edges.add(Edge(5, 2))
                        edges.add(Edge(2, 0))
                        edges.add(Edge(0, 3))
                        edges.add(Edge(3, 1))
                        edges.add(Edge(3, 5))
                        edges.add(Edge(3, 6))
                        edges.add(Edge(2, 3))
                        edges.add(Edge(3, 4))
                    }
                    3 -> { // Giant symmetric gear (16 nodes, 16 edges in outer spokes + core star)
                        name = "Omega Gear"
                        val center = Point(0.5f, 0.5f)
                        // 8 core points + 8 edge teeth
                        for (i in 0 until 8) {
                            val angle = i * Math.PI / 4
                            points.add(Point(
                                (center.x + Math.cos(angle) * 0.22f).toFloat(),
                                (center.y + Math.sin(angle) * 0.22f).toFloat()
                            ))
                            points.add(Point(
                                (center.x + Math.cos(angle + Math.PI/8) * 0.38f).toFloat(),
                                (center.y + Math.sin(angle + Math.PI/8) * 0.38f).toFloat()
                            ))
                        }
                        // Tracing teeth cyclic loop (nodes 0..15)
                        for (i in 0 until 16) {
                            edges.add(Edge(i, (i + 1) % 16))
                        }
                        // Add some cross edges to complete Euler puzzle
                        edges.add(Edge(0, 8))
                        edges.add(Edge(4, 12))
                    }
                    else -> { // Hyper-threaded Celtic Knot
                        name = "Celtic Infinity"
                        points.add(Point(0.2f, 0.3f))  // 0
                        points.add(Point(0.5f, 0.3f))  // 1
                        points.add(Point(0.8f, 0.3f))  // 2
                        points.add(Point(0.35f, 0.5f)) // 3
                        points.add(Point(0.65f, 0.5f)) // 4
                        points.add(Point(0.2f, 0.7f))  // 5
                        points.add(Point(0.5f, 0.7f))  // 6
                        points.add(Point(0.8f, 0.7f))  // 7
                        
                        edges.add(Edge(0, 1))
                        edges.add(Edge(1, 2))
                        edges.add(Edge(2, 4))
                        edges.add(Edge(4, 7))
                        edges.add(Edge(7, 6))
                        edges.add(Edge(6, 5))
                        edges.add(Edge(5, 3))
                        edges.add(Edge(3, 0))
                        
                        edges.add(Edge(1, 3))
                        edges.add(Edge(1, 4))
                        edges.add(Edge(6, 3))
                        edges.add(Edge(6, 4))
                    }
                }
            }
        }

        // Return points and edges, making sure we normalize if needed. Here they are pre-normalized [0.1..0.9] which is perfect!
        return Triple(points, edges, name)
    }
}
