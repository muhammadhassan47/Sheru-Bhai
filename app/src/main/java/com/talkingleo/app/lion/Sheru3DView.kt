package com.talkingleo.app.lion

import android.graphics.PixelFormat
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
 * missing or cannot be loaded, [onModelAvailable] reports false and the
 * screen keeps showing the 2D drawing instead — the app never breaks.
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

    // Load sheru.glb from assets once the Filament view exists.
    LaunchedEffect(modelViewer) {
        val viewer = modelViewer ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            try {
                val bytes = context.assets.open("sheru.glb").use { it.readBytes() }
                viewer.loadModelGlb(ByteBuffer.wrap(bytes))
                viewer.transformToUnitCube()
                true
            } catch (_: Exception) {
                false
            }
        }
        if (loaded) {
            val names = (0 until (viewer.animator?.animationCount ?: 0)).mapNotNull { i ->
                viewer.animator?.getAnimationName(i)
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
        activeAnim = anim
        activeAnimStartNanos = System.nanoTime()
        val idx = animNames.indexOf(anim)
        val duration = viewer.animator?.getAnimationDuration(idx)?.coerceAtLeast(0.1f) ?: 1f
        delay((duration * 1000).toLong())
        if (activeAnim == anim) activeAnim = "Idle"
    }

    // Render loop: pick the animation for this moment and draw the frame.
    LaunchedEffect(modelViewer) {
        val viewer = modelViewer ?: return@LaunchedEffect
        while (true) {
            withFrameNanos { frameTimeNanos ->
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
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Utils.init()
            SurfaceView(ctx).also { surfaceView ->
                // Transparent surface: the 2D mansion room drawn behind
                // this view stays visible around the lion.
                surfaceView.holder.setFormat(PixelFormat.TRANSLUCENT)
                surfaceView.setZOrderOnTop(false)
                val viewer = ModelViewer(surfaceView)
                viewer.view.blendMode = View.BlendMode.TRANSLUCENT
                viewer.scene.skybox = null
                addLights(viewer)
                modelViewer = viewer
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            try {
                modelViewer?.destroy()
            } catch (_: Exception) {
            }
            modelViewer = null
        }
    }
}
