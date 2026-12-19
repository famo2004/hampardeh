package com.famo2004.hampardeh.ui.watch

import android.graphics.Color as AndroidColor
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.famo2004.hampardeh.R
import kotlin.math.roundToInt

/** Draggable floating mini-player visible over every in-app screen while a room has media. */
@Composable
fun MiniPlayer(vm: WatchViewModel, onRestore: () -> Unit, modifier: Modifier = Modifier) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val miniW = 112.dp
    val miniH = 63.dp
    var parentSize by remember { mutableStateOf(IntSize.Zero) }
    var offset by remember { mutableStateOf(Offset(24f, 140f)) }
    val desc = stringResource(R.string.mini_return_video)
    val cornerActions = listOf("بالا", "پایین", "چپ", "راست")

    BoxWithConstraints(modifier.fillMaxSize().onSizeChanged { parentSize = it }) {
        val wPx = with(density) { miniW.toPx() }
        val hPx = with(density) { miniH.toPx() }
        val maxX = (parentSize.width - wPx).coerceAtLeast(0f)
        val maxY = (parentSize.height - hPx).coerceAtLeast(0f)
        LaunchedEffect(parentSize) {
            offset = Offset(offset.x.coerceIn(0f, maxX), offset.y.coerceIn(0f, maxY))
        }
        val shown = offset
        Box(
            modifier = Modifier
                .offset { IntOffset(shown.x.roundToInt(), shown.y.roundToInt()) }
                .size(miniW, miniH)
                .shadow(10.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                .testTag(com.famo2004.hampardeh.ui.TestTags.MINI_PLAYER)
                .semantics {
                    contentDescription = desc
                    onClick(label = desc) { onRestore(); true }
                    customActions = listOf(
                        CustomAccessibilityAction(cornerActions[0]) { offset = Offset(0f, 0f); true },
                        CustomAccessibilityAction(cornerActions[1]) { offset = Offset(0f, maxY); true },
                        CustomAccessibilityAction(cornerActions[2]) { offset = Offset(0f, maxY / 2f); true },
                        CustomAccessibilityAction(cornerActions[3]) { offset = Offset(maxX, maxY / 2f); true }
                    )
                }
                .pointerInput(maxX, maxY) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dragging = false
                        var total = Offset.Zero
                        drag(down.id) { change ->
                            val delta = change.positionChange()
                            total += delta
                            if (!dragging && total.getDistance() > viewConfiguration.touchSlop) dragging = true
                            if (dragging) {
                                offset = Offset(
                                    (offset.x + delta.x).coerceIn(0f, maxX),
                                    (offset.y + delta.y).coerceIn(0f, maxY)
                                )
                                change.consume()
                            }
                        }
                        if (!dragging) onRestore()
                    }
                }
        ) {
            if (ui.hasSource && ui.screenShare == null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            player = vm.player
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(AndroidColor.BLACK)
                        }
                    },
                    update = { pv ->
                        pv.player = vm.player
                        pv.subtitleView?.visibility = View.GONE
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF070C1E), Color(0xFF24105A)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
                }
            }
            if (ui.hasSource && !ui.isPlaying) {
                Box(
                    Modifier.align(Alignment.Center).size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            // Presence dot
            val dotColor = when (ui.conn) {
                ConnState.CONNECTED -> Color(0xFF34D399)
                ConnState.WAITING_PEER, ConnState.CONNECTING, ConnState.RECONNECTING -> Color(0xFFFBBF24)
                ConnState.ERROR -> Color(0xFFEF4444)
            }
            Box(
                Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape).background(dotColor).border(1.dp, Color.Black.copy(alpha = 0.5f), CircleShape)
            )
            if (ui.unreadCount > 0) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(Color(0xFFEF4444)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = if (ui.unreadCount > 9) "9+" else ui.unreadCount.toString(), color = Color.White, fontSize = 10.sp)
                }
            }
        }
    }
}
