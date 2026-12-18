package com.famo2004.hampardeh.ui.watch

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.ui.components.GradientButton
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

/** Guests wait here until the host approves them; a small Snake game keeps them busy. */
@Composable
fun WaitingApprovalScreen(ui: WatchUiState, config: WatchConfig, onLeave: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070C1E), Color(0xFF101A45), Color(0xFF24105A))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLeave) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.watch_leave),
                        tint = Color.White
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.join_waiting_title),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (config.roomCode.isNotBlank()) {
                        Text(
                            text = RoomCodes.pretty(config.roomCode),
                            color = Color(0xFFB7BED8),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color(0xFFC9B0FF),
                    strokeWidth = 2.dp
                )
            }
            Image(
                painter = painterResource(R.drawable.wmt_logo),
                contentDescription = null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
            )
            Text(
                text = stringResource(R.string.join_waiting_text),
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            SnakeGame(prefs)
            Spacer(Modifier.height(10.dp))
        }
    }
    if (ui.joinRejected) {
        AlertDialog(
            onDismissRequest = onLeave,
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.join_rejected_title)) },
            text = { Text(stringResource(R.string.join_rejected_text)) },
            confirmButton = {
                TextButton(onClick = onLeave) { Text(stringResource(R.string.join_rejected_ok)) }
            }
        )
    }
}

private const val GRID = 14

@Composable
private fun SnakeGame(prefs: android.content.SharedPreferences) {
    var snake by remember { mutableStateOf(listOf(GRID / 2 to GRID / 2)) }
    var dir by remember { mutableStateOf(1 to 0) }
    var nextDir by remember { mutableStateOf(1 to 0) }
    var food by remember { mutableStateOf((GRID / 2 + 3) to (GRID / 2)) }
    var running by remember { mutableStateOf(true) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(prefs.getInt("snake_best", 0)) }

    fun reset() {
        snake = listOf(GRID / 2 to GRID / 2)
        dir = 1 to 0
        nextDir = 1 to 0
        food = (GRID / 2 + 3) to (GRID / 2)
        score = 0
        gameOver = false
        running = true
    }
    val setDir: (Int, Int) -> Unit = { dx, dy ->
        if (!(dx == -dir.first && dy == -dir.second)) {
            nextDir = dx to dy
        }
    }

    LaunchedEffect(running, gameOver) {
        while (running && !gameOver) {
            delay((420 - minOf(score * 7, 210)).toLong().coerceAtLeast(210L))
            val cur = snake
            val d = nextDir
            dir = d
            val head = cur.first()
            val nx = head.first + d.first
            val ny = head.second + d.second
            if (nx !in 0 until GRID || ny !in 0 until GRID || cur.contains(nx to ny)) {
                gameOver = true
                running = false
                break
            }
            val newHead = nx to ny
            val ate = newHead == food
            val next = ArrayList<Pair<Int, Int>>(cur.size + 1)
            next.add(newHead)
            if (ate) next.addAll(cur) else next.addAll(cur.dropLast(1))
            snake = next
            if (ate) {
                score += 1
                if (score > best) {
                    best = score
                    prefs.edit().putInt("snake_best", best).apply()
                }
                var f: Pair<Int, Int>
                do {
                    f = Random.nextInt(GRID) to Random.nextInt(GRID)
                } while (next.contains(f))
                food = f
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.snake_title),
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.snake_score, score) + "  ·  " + stringResource(R.string.snake_best, best),
                color = Color(0xFFC9B0FF),
                style = MaterialTheme.typography.labelMedium
            )
            IconButton(
                onClick = {
                    if (gameOver) reset() else running = !running
                }
            ) {
                Icon(
                    imageVector = if (gameOver) Icons.Rounded.Refresh else if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (running && !gameOver) R.string.snake_pause else R.string.snake_resume),
                    tint = Color.White
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF070B18))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        var sx = 0f
                        var sy = 0f
                        detectDragGestures(
                            onDragStart = { sx = 0f; sy = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                sx += dragAmount.x
                                sy += dragAmount.y
                                if (abs(sx) > 60f || abs(sy) > 60f) {
                                    if (abs(sx) > abs(sy)) {
                                        if (sx > 0) setDir(1, 0) else setDir(-1, 0)
                                    } else {
                                        if (sy > 0) setDir(0, 1) else setDir(0, -1)
                                    }
                                    sx = 0f
                                    sy = 0f
                                }
                            }
                        )
                    }
            ) {
                val cell = size.width / GRID
                val gridColor = Color.White.copy(alpha = 0.04f)
                for (i in 0..GRID) {
                    drawLine(gridColor, Offset(i * cell, 0f), Offset(i * cell, size.height), 1f)
                    drawLine(gridColor, Offset(0f, i * cell), Offset(size.width, i * cell), 1f)
                }
                val fx = food.first * cell + cell / 2f
                val fy = food.second * cell + cell / 2f
                drawCircle(Color(0xFFF472B6), radius = cell * 0.34f, center = Offset(fx, fy))
                snake.forEachIndexed { idx, (x, y) ->
                    val color = when {
                        idx == 0 -> Color(0xFF67E8F9)
                        else -> Color(0xFF7C3AED).copy(alpha = (1f - idx * 0.02f).coerceIn(0.45f, 1f))
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x * cell + cell * 0.08f, y * cell + cell * 0.08f),
                        size = Size(cell * 0.84f, cell * 0.84f),
                        cornerRadius = CornerRadius(cell * 0.24f, cell * 0.24f)
                    )
                }
            }
            if (gameOver) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.snake_game_over),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        GradientButton(
                            text = stringResource(R.string.snake_restart),
                            onClick = { reset() },
                            icon = Icons.Rounded.Refresh
                        )
                    }
                }
            } else if (!running) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = { running = true }) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.snake_resume),
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.snake_hint),
            color = Color.White.copy(alpha = 0.65f),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DpadButton(Icons.Rounded.KeyboardArrowUp) { setDir(0, -1) }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DpadButton(Icons.Rounded.KeyboardArrowLeft) { setDir(-1, 0) }
                DpadButton(Icons.Rounded.KeyboardArrowDown) { setDir(0, 1) }
                DpadButton(Icons.Rounded.KeyboardArrowRight) { setDir(1, 0) }
            }
        }
    }
}

@Composable
private fun DpadButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}
