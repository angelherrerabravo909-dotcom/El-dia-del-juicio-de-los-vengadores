package com.example.game

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@SuppressLint("ClickableViewAccessibility")
@Composable
fun GameSurfaceView(
    engine: GameEngine,
    quality: QualityPreset,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    @Suppress("UNUSED_EXPRESSION")
    quality

    val glView = remember {
        object : GLSurfaceView(context) {
            private var lastX = 0f
            private var lastY = 0f
            private var activePointerId = MotionEvent.INVALID_POINTER_ID

            init {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(GameRenderer(context.applicationContext, engine))
                renderMode = RENDERMODE_CONTINUOUSLY
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (engine.phase != GamePhase.PLAYING && engine.phase != GamePhase.FREE_ROAM) {
                    return false
                }
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        activePointerId = event.getPointerId(0)
                        lastX = event.x
                        lastY = event.y
                        return true
                    }
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        val actionIdx = event.actionIndex
                        if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                            activePointerId = event.getPointerId(actionIdx)
                            lastX = event.getX(actionIdx)
                            lastY = event.getY(actionIdx)
                        }
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val idx = event.findPointerIndex(activePointerId)
                        if (idx >= 0) {
                            val nx = event.getX(idx)
                            val ny = event.getY(idx)
                            engine.addCameraDrag(nx - lastX, ny - lastY)
                            lastX = nx
                            lastY = ny
                        }
                        return true
                    }
                    MotionEvent.ACTION_POINTER_UP -> {
                        val upIdx = event.actionIndex
                        val upId = event.getPointerId(upIdx)
                        if (upId == activePointerId) {
                            val nextIdx = if (upIdx == 0) 1 else 0
                            if (nextIdx < event.pointerCount) {
                                activePointerId = event.getPointerId(nextIdx)
                                lastX = event.getX(nextIdx)
                                lastY = event.getY(nextIdx)
                            } else {
                                activePointerId = MotionEvent.INVALID_POINTER_ID
                            }
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        activePointerId = MotionEvent.INVALID_POINTER_ID
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }
    }

    DisposableEffect(glView, active) {
        try {
            if (active) {
                glView.visibility = View.VISIBLE
                glView.onResume()
            } else {
                glView.onPause()
                glView.visibility = View.INVISIBLE
            }
        } catch (_: Throwable) {
        }
        onDispose {}
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            try {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> if (active) glView.onResume()
                    Lifecycle.Event.ON_PAUSE -> glView.onPause()
                    else -> Unit
                }
            } catch (_: Throwable) {
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                glView.onPause()
            } catch (_: Throwable) {
            }
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}
