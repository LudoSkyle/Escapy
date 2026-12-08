package fr.skyle.escapy.ui.screen.home.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.platform.motion.isReduceMotionRequested
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.currentCoroutineContext

/**
 * A maze of straight walls behind the home, laid on the diagonal, very faint, its heart on the logo
 * of the card put forward (the keyhole), faded at the edges of the screen and around the card. The
 * walls never change: a light drawn over them, a few lanterns that wander its corridors, lights the
 * walls they pass by. Still when the user asks for less motion: the lanterns stay where they are.
 *
 * [featuredBounds] is read while drawing only, in window coordinates: the card put forward, or null
 * for none (the maze then centers on the upper part of the screen).
 */
@Composable
internal fun MazeBackground(featuredBounds: () -> Rect?) {
    val wallColor = ESTheme.colors.textPrimary
    val lightColor = ESTheme.colors.primary
    val maze = remember { Maze.generate(seed = MAZE_SEED, size = MAZE_SIZE) }
    val layout = remember { MazeLayout(maze) }
    val lanterns = remember { Lanterns(maze = maze, random = Random(MAZE_SEED)) }
    val paint = remember { Paint().apply { strokeCap = StrokeCap.Square } }
    val maskPaint = remember { Paint().apply { blendMode = BlendMode.SrcIn } }
    val seconds = remember { mutableFloatStateOf(0f) }
    val windowOffset = remember { floatArrayOf(0f, 0f) }

    LaunchedEffect(Unit) {
        // Animations off (Android) or less motion (iOS): the lanterns stay where they are
        val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (scale == 0f || isReduceMotionRequested()) return@LaunchedEffect
        val start = withFrameNanos { it }
        var drawn = start
        while (true) {
            val now = withFrameNanos { it }
            // A slow motion: about 30 frames a second are enough, at half the cost
            if (now - drawn >= FRAME_INTERVAL_NANOS) {
                seconds.floatValue = (now - start) / NANOS_PER_SECOND
                drawn = now
            }
        }
    }

    // Where the maze lies on the screen, and the card to fade around, while drawing
    fun DrawScope.place(): Rect? {
        val card = featuredBounds()?.translate(-windowOffset[0], -windowOffset[1])
        val center = if (card != null) {
            Offset(card.center.x, card.top + FEATURED_LOGO_CENTER.toPx())
        } else {
            Offset(size.width / 2f, size.height * DEFAULT_CENTER_HEIGHT)
        }
        layout.update(center = center, screen = size, cell = CELL_SIZE.toPx())
        return card
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                windowOffset[0] = position.x
                windowOffset[1] = position.y
            },
    ) {
        // The walls, drawn again only when the maze moves: nothing here changes with time
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Drawn apart and opaque, then faded as a whole: the walls do not darken where
                // they meet, and the fades cut into the maze and not into the screen
                .graphicsLayer {
                    alpha = WALL_ALPHA
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            val card = place()
            paint.strokeWidth = WALL_WIDTH.toPx()
            paint.color = wallColor
            drawContext.canvas.drawRawPoints(PointMode.Lines, layout.walls, paint)
            drawFades(card = card)
        }

        // The light, over the walls: lanterns that wander the corridors, lighting the walls near them
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val time = seconds.floatValue
            val card = place()
            lanterns.update(time = time, layout = layout)

            // The walls as a mask, the light kept on them only (SrcIn)
            paint.strokeWidth = WALL_WIDTH.toPx()
            paint.color = Color.Black
            drawContext.canvas.drawRawPoints(PointMode.Lines, layout.walls, paint)
            drawContext.canvas.saveLayer(bounds = size.toRect(), paint = maskPaint)
            lanterns.forEachPosition(layout) { position ->
                drawGlow(center = position, radius = LANTERN_RADIUS.toPx(), color = lightColor.copy(alpha = LIGHT_ALPHA))
            }
            drawContext.canvas.restore()

            // A faint halo around each lantern, on the corridors too
            lanterns.forEachPosition(layout) { position ->
                drawGlow(center = position, radius = HALO_RADIUS.toPx(), color = lightColor.copy(alpha = HALO_ALPHA))
            }
            drawFades(card = card)
        }
    }
}

private fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(0f to color, 1f to Color.Transparent, center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

/** Faded at the edges of the screen, and around the card put forward, for the maze to sink in. */
private fun DrawScope.drawFades(card: Rect?) {
    drawRect(
        brush = Brush.horizontalGradient(
            0f to Color.Transparent,
            EDGE_FADE to Color.Black,
            1f - EDGE_FADE to Color.Black,
            1f to Color.Transparent,
        ),
        blendMode = BlendMode.DstIn,
    )
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color.Transparent,
            EDGE_FADE to Color.Black,
            1f - EDGE_FADE to Color.Black,
            1f to Color.Transparent,
        ),
        blendMode = BlendMode.DstIn,
    )
    if (card != null) {
        val radius = max(card.width, card.height) / 2f + CARD_CLEARANCE.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.Black,
                CARD_FADE_START to Color.Black,
                1f to Color.Transparent,
                center = card.center,
                radius = radius,
            ),
            radius = radius,
            center = card.center,
            blendMode = BlendMode.DstOut,
        )
    }
}

/**
 * A maze on a square grid of [size] cells a side, every cell reachable from every other by one way
 * only (dug from the middle, going as far as it can before turning back: long winding corridors).
 * A cell is a number, `row * size + column`.
 */
private class Maze(val size: Int, private val opensEast: BooleanArray, private val opensSouth: BooleanArray) {

    /**
     * The walls, four numbers each (from and to, in cells, from the top left corner of the grid):
     * the lines of the grid that no passage crosses, joined end to end where they follow one another.
     */
    val walls: FloatArray = wallsOf(size)

    private fun wallsOf(size: Int): FloatArray = buildList {
        // Across the grid, between two rows
        for (line in 0..size) {
            var start = NONE
            for (column in 0..size) {
                val isWall = column < size && (line == 0 || line == size || !opensSouth[(line - 1) * size + column])
                if (isWall && start == NONE) start = column
                if (!isWall && start != NONE) {
                    addAll(listOf(start.toFloat(), line.toFloat(), column.toFloat(), line.toFloat()))
                    start = NONE
                }
            }
        }
        // Down the grid, between two columns
        for (line in 0..size) {
            var start = NONE
            for (row in 0..size) {
                val isWall = row < size && (line == 0 || line == size || !opensEast[row * size + line - 1])
                if (isWall && start == NONE) start = row
                if (!isWall && start != NONE) {
                    addAll(listOf(line.toFloat(), start.toFloat(), line.toFloat(), row.toFloat()))
                    start = NONE
                }
            }
        }
    }.toFloatArray()

    /** The cells a passage leads to from [cell], put in [into]; how many. */
    fun neighbors(cell: Int, into: IntArray): Int {
        val row = cell / size
        val column = cell % size
        var count = 0
        if (column + 1 < size && opensEast[cell]) into[count++] = cell + 1
        if (column > 0 && opensEast[cell - 1]) into[count++] = cell - 1
        if (row + 1 < size && opensSouth[cell]) into[count++] = cell + size
        if (row > 0 && opensSouth[cell - size]) into[count++] = cell - size
        return count
    }

    companion object {
        fun generate(seed: Int, size: Int): Maze {
            val random = Random(seed)
            val opensEast = BooleanArray(size * size)
            val opensSouth = BooleanArray(size * size)
            val visited = BooleanArray(size * size)
            val stack = ArrayDeque<Int>()
            val start = size / 2 * size + size / 2
            visited[start] = true
            stack.addLast(start)
            val choices = IntArray(4)
            while (stack.isNotEmpty()) {
                val cell = stack.last()
                val row = cell / size
                val column = cell % size
                var count = 0
                if (column + 1 < size && !visited[cell + 1]) choices[count++] = cell + 1
                if (column > 0 && !visited[cell - 1]) choices[count++] = cell - 1
                if (row + 1 < size && !visited[cell + size]) choices[count++] = cell + size
                if (row > 0 && !visited[cell - size]) choices[count++] = cell - size
                if (count == 0) {
                    stack.removeLast()
                    continue
                }
                val next = choices[random.nextInt(count)]
                when (next) {
                    cell + 1 -> opensEast[cell] = true
                    cell - 1 -> opensEast[next] = true
                    cell + size -> opensSouth[cell] = true
                    else -> opensSouth[next] = true
                }
                visited[next] = true
                stack.addLast(next)
            }
            return Maze(size = size, opensEast = opensEast, opensSouth = opensSouth)
        }
    }
}

/**
 * The maze on the screen: turned an eighth of a turn, its middle on the center, its walls as points
 * for [PointMode.Lines] (those that cross the screen only). Made again only when the maze moves or
 * the screen changes size.
 */
private class MazeLayout(private val maze: Maze) {
    var walls = FloatArray(0)
        private set

    private var center = Offset.Unspecified
    private var screen = Size.Zero
    private var cell = 0f

    fun update(center: Offset, screen: Size, cell: Float) {
        if (center == this.center && screen == this.screen && cell == this.cell) return
        this.center = center
        this.screen = screen
        this.cell = cell

        val all = maze.walls
        walls = buildList {
            for (index in all.indices step 4) {
                val from = pointAt(all[index], all[index + 1])
                val to = pointAt(all[index + 2], all[index + 3])
                val crosses = max(from.x, to.x) >= -cell && min(from.x, to.x) <= screen.width + cell &&
                    max(from.y, to.y) >= -cell && min(from.y, to.y) <= screen.height + cell
                if (crosses) addAll(listOf(from.x, from.y, to.x, to.y))
            }
        }.toFloatArray()
    }

    /** The middle of [cell] on the screen. */
    fun centerOf(cell: Int): Offset = pointAt(cell % maze.size + 0.5f, cell / maze.size + 0.5f)

    /** Whether the middle of [cell] is on the screen. */
    fun isShown(cell: Int): Boolean {
        val point = centerOf(cell)
        return point.x in 0f..screen.width && point.y in 0f..screen.height
    }

    /** A point of the grid, [column] and [row] in cells from its top left corner, on the screen. */
    private fun pointAt(column: Float, row: Float): Offset {
        val x = (column - maze.size / 2f) * cell
        val y = (row - maze.size / 2f) * cell
        return Offset(center.x + (x - y) * DIAGONAL, center.y + (x + y) * DIAGONAL)
    }
}

/**
 * Lanterns that wander the corridors of the maze, from the middle of a cell to the middle of the
 * next, never turning back but at a dead end, and never leaving the screen.
 */
private class Lanterns(private val maze: Maze, private val random: Random) {
    private val from = IntArray(LANTERNS) { NONE }
    private val to = IntArray(LANTERNS) { NONE }
    private val progress = FloatArray(LANTERNS)
    private val ways = IntArray(4)
    private var lastTime = Float.NaN

    fun update(time: Float, layout: MazeLayout) {
        val step = if (lastTime.isNaN()) 0f else (time - lastTime).coerceIn(0f, MAX_STEP_SECONDS)
        lastTime = time
        for (lantern in 0 until LANTERNS) {
            if (from[lantern] == NONE || !layout.isShown(from[lantern])) {
                from[lantern] = anyShownCell(layout)
                to[lantern] = nextCell(from[lantern], previous = NONE, layout = layout)
                progress[lantern] = 0f
            }
            progress[lantern] += step * LANTERN_SPEED
            while (progress[lantern] >= 1f) {
                progress[lantern] -= 1f
                val previous = from[lantern]
                from[lantern] = to[lantern]
                to[lantern] = nextCell(from[lantern], previous = previous, layout = layout)
            }
        }
    }

    inline fun forEachPosition(layout: MazeLayout, action: (Offset) -> Unit) {
        for (lantern in 0 until LANTERNS) {
            if (from[lantern] == NONE) continue
            action(lerp(layout.centerOf(from[lantern]), layout.centerOf(to[lantern]), progress[lantern]))
        }
    }

    private fun anyShownCell(layout: MazeLayout): Int {
        repeat(PLACING_TRIES) {
            val cell = random.nextInt(maze.size * maze.size)
            if (layout.isShown(cell)) return cell
        }
        return maze.size / 2 * maze.size + maze.size / 2
    }

    // Onwards at random, back only from a dead end, and staying put if there is nowhere to go
    private fun nextCell(cell: Int, previous: Int, layout: MazeLayout): Int {
        val found = maze.neighbors(cell, ways)
        var count = 0
        for (index in 0 until found) {
            val neighbor = ways[index]
            if (neighbor != previous && layout.isShown(neighbor)) ways[count++] = neighbor
        }
        return when {
            count > 0 -> ways[random.nextInt(count)]
            previous != NONE && layout.isShown(previous) -> previous
            else -> cell
        }
    }
}

private const val MAZE_SEED = 7
// Wide enough to cover a tablet, the maze turned
private const val MAZE_SIZE = 64
private const val DIAGONAL = 0.70710677f
private const val NONE = -1
private const val LANTERNS = 3
// In cells a second
private const val LANTERN_SPEED = 1.4f
private const val MAX_STEP_SECONDS = 0.1f
private const val PLACING_TRIES = 200
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val FRAME_INTERVAL_NANOS = 30_000_000L
private const val DEFAULT_CENTER_HEIGHT = 0.4f
private const val WALL_ALPHA = 0.05f
private const val LIGHT_ALPHA = 0.45f
private const val HALO_ALPHA = 0.05f
private const val EDGE_FADE = 0.16f
private const val CARD_FADE_START = 0.78f

private val FEATURED_LOGO_CENTER = 42.dp
private val CELL_SIZE = 24.dp
private val WALL_WIDTH = 3.dp
private val LANTERN_RADIUS = 84.dp
private val HALO_RADIUS = 120.dp
private val CARD_CLEARANCE = 28.dp
