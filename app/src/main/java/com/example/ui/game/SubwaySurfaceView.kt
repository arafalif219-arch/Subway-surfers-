package com.example.ui.game

import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GameAction
import com.example.data.SwipeSensitivity
import com.example.gl.SubwayWorldRenderer
import kotlin.math.abs

/**
 * Full-bleed hardware-accelerated OpenGL ES 2.0 viewport with configurable swipe sensitivity,
 * instant mid-drag lane/jump/roll detection, double-tap Hoverboard activation, and turntable spin.
 */
@Composable
fun SubwaySurfaceView(
    renderer: SubwayWorldRenderer,
    isPlaying: Boolean,
    isPreviewMode: Boolean,
    swipeSensitivity: SwipeSensitivity = SwipeSensitivity.MEDIUM,
    onAction: (GameAction) -> Unit,
    onRotatePreview: (Float) -> Unit,
    onForegroundChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView.onResume()
                    onForegroundChanged(true)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    onForegroundChanged(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val holder = remember { TouchStateHolder() }
    holder.isPlaying = isPlaying
    holder.isPreviewMode = isPreviewMode
    holder.onAction = onAction
    holder.onRotatePreview = onRotatePreview
    holder.swipeThresholdPx = swipeSensitivity.thresholdDp * context.resources.displayMetrics.density

    val gestureDetector = remember(context) {
        GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean = true

                override fun onDoubleTap(e: MotionEvent): Boolean {
                    if (holder.isPlaying) {
                        holder.onAction(GameAction.ACTIVATE_HOVERBOARD)
                        return true
                    }
                    return false
                }
            }
        )
    }

    AndroidView(
        factory = {
            glView.apply {
                setOnTouchListener { _, event ->
                    gestureDetector.onTouchEvent(event)

                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            holder.startX = event.x
                            holder.startY = event.y
                            holder.lastX = event.x
                            holder.swipeHandled = false
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (holder.isPreviewMode) {
                                val dx = event.x - holder.lastX
                                holder.lastX = event.x
                                holder.onRotatePreview(dx * 0.55f)
                                return@setOnTouchListener true
                            }
                            if (holder.isPlaying && !holder.swipeHandled) {
                                val dx = event.x - holder.startX
                                val dy = event.y - holder.startY
                                val thresh = holder.swipeThresholdPx
                                if (abs(dx) >= thresh || abs(dy) >= thresh) {
                                    holder.swipeHandled = true
                                    if (abs(dx) > abs(dy)) {
                                        holder.onAction(
                                            if (dx > 0f) GameAction.MOVE_RIGHT else GameAction.MOVE_LEFT
                                        )
                                    } else {
                                        holder.onAction(
                                            if (dy < 0f) GameAction.JUMP else GameAction.ROLL
                                        )
                                    }
                                    holder.startX = event.x
                                    holder.startY = event.y
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            holder.swipeHandled = false
                            true
                        }
                        else -> false
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

private class TouchStateHolder {
    var isPlaying = false
    var isPreviewMode = false
    var swipeThresholdPx = 70f
    var onAction: (GameAction) -> Unit = {}
    var onRotatePreview: (Float) -> Unit = {}
    var startX = 0f
    var startY = 0f
    var lastX = 0f
    var swipeHandled = false
}
