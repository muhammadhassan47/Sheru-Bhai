package com.talkingleo.app.lion

import android.graphics.PixelFormat
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.View
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * Finds an animation in the model by name, ignoring case and any
 * "Armature|" / "Scene/" prefix Blender adds on export.
 */
private fun findAnim(names: List<String>, wanted: String): String? {
    return names.firstOrNull {
        it.equals(wanted, ignoreCase = true) ||
            it.substringAfterLast('|').equals(wanted, ignoreCase = true) ||
            it.substringAfterLast('/').equals(wanted, ignoreCase = true)
    }
}

/** Two simple directional lights so the lion is lit even with no environment map. */
private fun addLights(viewer: ModelViewer) {
    val engine = viewer.engine
    val em = EntityManager.get()
    // Warm key light, front-top-right.
    val key = em.create()
    LightManager.Builder(LightManager.Type.DIRECTIONAL)
        .color(1.0f, 0.95f, 0.85f)
        .intensity(20000f)
        .direction(0.4f, -1.0f, -0.6f)
        .build(engine, key)
    viewer.scene.addEntity(key)
    // Cool fill light, front-left, softer.
    val fill = em.create()
    LightManager.Builder(LightManager.Type.DIRECTIONAL)
        .color(0.85f, 0.9f, 1.0f)
        .intensity(8000f)
        .direction(-0.6f, -0.4f, -0.8f)
        .build(engine, fill)
    viewer.scene.addEntity(fill)
}

/**
 * Sheru Bhai as a real 3D character, rendered with Google Filament.
 *
 * The model file must be at `app/src/main/assets/sheru.glb`. If the file is
 * missing, cannot be loaded, or the 3D view fails in any way,
 * [onModelAvailable] reports false and the screen keeps showing the 2D
 * drawing instead — the app never breaks because of 3D.
 *
 * Animations are picked by name when the model has them:
 * - "Idle" loops when he is doing nothing.
 * - "Talk" plays while he is speaking (voice or TTS).
 * - One-shot actions: [actionName] ("Roar", "Wave", "Dance") plays once
 *   whenever [actionKey] changes.
 * A model with no animations still shows and stands in the room; he just
 * does not move on his own.
 */
@Composable
fun Sheru3DView(
    modifier: Modifier = Modifier,
    isTalking: Boolean,
    actionName: String,
    actionKey: Int,
    onModelAvailable: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var modelViewer by remember { mutableStateOf<ModelViewer?>(null) }
    var animNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeAnim by remember { mutableStateOf("Idle") }
    var activeAnimStartNanos by remember { mutableLongStateOf(0L) }
    // True while this view is on screen. Turned off in onDispose BEFORE the
    // Filament engine is destroyed, so the render loop can never draw with
    // a destroyed engine.
    var alive by remember { mutableStateOf(true) }
    // True once the SurfaceView's surface exists. Filament must not render
    // before that, or the first frames can crash on some devices.
    var surfaceReady by remember { mutableStateOf(false) }

    // Load sheru.glb from assets once the Filament view exists.
    // Filament's JNI layer is NOT thread-safe: every Filament call must
    // run on the main thread. Only the file read runs on IO; loadModelGlb
    // and transformToUnitCube run back on Main (this effect's dispatcher).
    // Loading the model on Dispatchers.IO is the documented native-crash
    // pattern (libfilament-jni.so) — and a native crash cannot be caught
    // by try/catch, which is why the earlier hardening alone may not stop it.
    LaunchedEffect(modelViewer) {
        val viewer = modelViewer ?: return@LaunchedEffect
        val bytes = try {
            withContext(Dispatchers.IO) {
                context.assets.open("sheru.glb").use { it.readBytes() }
            }
        } catch (_: Exception) {
            null
        }
        if (!alive) return@LaunchedEffect
        val loaded = try {
            if (bytes == null) false else {
                viewer.loadModelGlb(ByteBuffer.wrap(bytes))
                viewer.transformToUnitCube()
                true
            }
        } catch (_: Exception) {
            false
        }
        if (!alive) return@LaunchedEffect
        if (loaded) {
            val names = try {
                (0 until (viewer.animator?.animationCount ?: 0)).mapNotNull { i ->
                    viewer.animator?.getAnimationName(i)
                }
            } catch (_: Exception) {
                emptyList()
            }
            animNames = names
            onModelAvailable(true)
        } else {
            onModelAvailable(false)
        }
    }

    // A one-shot action (roar / wave / dance) plays once, then back to idle.
    LaunchedEffect(actionKey) {
        if (actionKey == 0) return@LaunchedEffect
        val viewer = modelViewer ?: return@LaunchedEffect
        val anim = findAnim(animNames, actionName) ?: return@LaunchedEffect
        try {
            activeAnim = anim
            activeAnimStartNanos = System.nanoTime()
            val idx = animNames.indexOf(anim)
            val duration = viewer.animator?.getAnimationDuration(idx)?.coerceAtLeast(0.1f) ?: 1f
            delay((duration * 1000).toLong())
            if (activeAnim == anim) activeAnim = "Idle"
        } catch (_: Exception) {
            // Animations are decoration: never crash the app over one.
        }
    }

    // Render loop: pick the animation for this moment and draw the frame.
    // Stops cleanly when the view goes away, and falls back to the 2D lion
    // (instead of crashing) if rendering ever fails.
    LaunchedEffect(modelViewer) {
        val viewer = modelViewer ?: return@LaunchedEffect
        var reportedFailure = false
        while (isActive && alive) {
            if (!surfaceReady) {
                delay(50)
                continue
            }
            try {
                withFrameNanos { frameTimeNanos ->
                    if (!alive) return@withFrameNanos
                    val animator = viewer.animator
                    if (animator != null && animator.animationCount > 0) {
                        val wanted = when {
                            isTalking && findAnim(animNames, "Talk") != null -> "Talk"
                            else -> activeAnim
                        }
                        val animName = findAnim(animNames, wanted)
                            ?: findAnim(animNames, "Idle")
                        if (animName != null) {
                            val idx = animNames.indexOf(animName)
                            val duration = animator.getAnimationDuration(idx).coerceAtLeast(0.1f)
                            val elapsed =
                                ((frameTimeNanos - activeAnimStartNanos) / 1_000_000_000f) % duration
                            animator.applyAnimation(idx, elapsed)
                            animator.updateBoneMatrices()
                        }
                    }
                    viewer.render(frameTimeNanos)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!reportedFailure) {
                    reportedFailure = true
                    onModelAvailable(false)
                }
                break
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SurfaceView(ctx).also { surfaceView ->
                // Transparent surface: the 2D mansion room drawn behind
                // this view stays visible around the lion.
                surfaceView.holder.setFormat(PixelFormat.TRANSLUCENT)
                surfaceView.setZOrderOnTop(false)
                surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        surfaceReady = true
                    }

                    override fun surfaceChanged(
                        holder: SurfaceHolder,
                        format: Int,
                        width: Int,
                        height: Int
                    ) {
                        surfaceReady = true
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        surfaceReady = false
                    }
                })
                try {
                    Utils.init()
                    val viewer = ModelViewer(surfaceView)
                    viewer.view.blendMode = View.BlendMode.TRANSLUCENT
                    viewer.scene.skybox = null
                    addLights(viewer)
                    // Set the viewer after this composition frame, never
                    // during it: writing state from the factory can crash.
                    surfaceView.post {
                        if (alive) {
                            modelViewer = viewer
                        } else {
                            try {
                                viewer.destroy()
                            } catch (_: Exception) {
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Filament could not start on this device: fall back
                    // to the 2D lion instead of crashing the app.
                    surfaceView.post { onModelAvailable(false) }
                }
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            alive = false
            surfaceReady = false
            try {
                modelViewer?.destroy()
            } catch (_: Exception) {
            }
            modelViewer = null
        }
    }
}
