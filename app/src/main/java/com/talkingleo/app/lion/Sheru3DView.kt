package com.talkingleo.app.lion

import android.opengl.Matrix
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.gltfio.Animator
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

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

/** Everything Filament owns for one 3D view, so the render loop, the
 *  surface callbacks and the cleanup all see the same objects. */
private class FilamentHolder {
    var engine: Engine? = null
    var renderer: Renderer? = null
    var scene: Scene? = null
    var view: View? = null
    var camera: Camera? = null
    var cameraEntity: Int = 0
    var swapChain: SwapChain? = null
    var uiHelper: UiHelper? = null
    var assetLoader: AssetLoader? = null
    var resourceLoader: ResourceLoader? = null
    var asset: FilamentAsset? = null
    var animator: Animator? = null
    var animNames: List<String> = emptyList()
    var lightEntities: List<Int> = emptyList()
    var modelLoaded: Boolean = false
    var loadReported: Boolean = false
    var renderFailureReported: Boolean = false
    var activeAnim: String = "Idle"
    var activeAnimOneShot: Boolean = false
    var activeAnimStartNanos: Long = 0L
    var lastActionKey: Int = 0
}

/**
 * Sheru Bhai as a real 3D character, rendered with Google Filament.
 *
 * The model file must be at `app/src/main/assets/sheru.glb`. If the file is
 * missing, cannot be loaded, or the 3D view fails in any way,
 * [onModelAvailable] reports false and the screen keeps showing the 2D
 * drawing instead — the app never breaks because of 3D.
 *
 * Why this is a manual Filament setup instead of ModelViewer: ModelViewer
 * creates its swapchain with the default (opaque) flags, so the surface
 * came out solid black and hid the mansion behind the lion. Here the
 * swapchain is created with CONFIG_TRANSPARENT and the view blends
 * translucent, so the mansion image behind this view stays visible.
 *
 * The camera orbits the lion: [azimuthDeg] is the angle in degrees, driven
 * by dragging left/right on the screen. He is framed big — about 80% of
 * the screen height — and lit brightly, so he is easy to see.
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
    azimuthDeg: Float,
    onModelAvailable: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val holder = remember { FilamentHolder() }
    var alive by remember { mutableStateOf(true) }
    val latestAzimuth = rememberUpdatedState(azimuthDeg)
    val latestTalking = rememberUpdatedState(isTalking)
    val latestActionName = rememberUpdatedState(actionName)
    val latestActionKey = rememberUpdatedState(actionKey)
    val latestAvailable = rememberUpdatedState(onModelAvailable)

    fun reportLoad(ok: Boolean) {
        if (!holder.loadReported) {
            holder.loadReported = true
            latestAvailable.value(ok)
        }
    }

    // Load sheru.glb once the Filament engine exists.
    // Filament's JNI layer is NOT thread-safe: every Filament call must
    // run on the main thread. Only the file read runs on IO; createAsset
    // and loadResources run back on Main (this effect's dispatcher).
    // Loading the model on Dispatchers.IO is the documented native-crash
    // pattern (libfilament-jni.so) — and a native crash cannot be caught
    // by try/catch, which is why the earlier hardening alone may not stop it.
    LaunchedEffect(Unit) {
        val engine = holder.engine
        val assetLoader = holder.assetLoader
        val resourceLoader = holder.resourceLoader
        if (engine == null || assetLoader == null || resourceLoader == null) {
            reportLoad(false)
            return@LaunchedEffect
        }
        val bytes = try {
            withContext(Dispatchers.IO) {
                context.assets.open("sheru.glb").use { it.readBytes() }
            }
        } catch (_: Exception) {
            null
        }
        if (!alive) return@LaunchedEffect
        if (bytes == null) {
            reportLoad(false)
            return@LaunchedEffect
        }
        val ok = try {
            val asset = assetLoader.createAsset(ByteBuffer.wrap(bytes))
            if (asset == null) {
                reportLoad(false)
                return@LaunchedEffect
            }
            resourceLoader.loadResources(asset)
            // Centre the lion at the origin and scale his longest side
            // to exactly 1 metre, so the camera framing below always fits.
            val box = asset.boundingBox
            val c = box.center
            val he = box.halfExtent
            val longest = max(max(he[0], he[1]), he[2]) * 2f
            val s = 1f / longest
            val m = FloatArray(16)
            Matrix.setIdentityM(m, 0)
            Matrix.scaleM(m, 0, s, s, s)
            Matrix.translateM(m, 0, -c[0], -c[1], -c[2])
            val tm = engine.transformManager
            tm.setTransform(tm.getInstance(asset.root), m)
            holder.scene?.addEntities(asset.entities)
            holder.asset = asset
            holder.animator = asset.instance.animator
            holder.animNames = (0 until (holder.animator?.animationCount ?: 0))
                .mapNotNull { holder.animator?.getAnimationName(it) }
            holder.modelLoaded = true
            true
        } catch (_: Exception) {
            false
        }
        if (!alive) return@LaunchedEffect
        reportLoad(ok)
    }

    // Render loop: orbit the camera, pick the animation for this moment,
    // and draw the frame. Stops cleanly when the view goes away, and
    // falls back to the 2D lion (instead of crashing) if rendering fails.
    LaunchedEffect(Unit) {
        while (isActive && alive) {
            val engine = holder.engine
            val renderer = holder.renderer
            val view = holder.view
            val swapChain = holder.swapChain
            val camera = holder.camera
            val uiHelper = holder.uiHelper
            if (engine == null || renderer == null || view == null ||
                swapChain == null || camera == null || uiHelper?.isReadyToRender != true
            ) {
                delay(50)
                continue
            }
            try {
                withFrameNanos { frameTimeNanos ->
                    if (!alive) return@withFrameNanos
                    // Orbit: the camera walks a circle around the lion.
                    val az = Math.toRadians(latestAzimuth.value.toDouble())
                    val dist = 1.75f
                    val eyeX = (sin(az) * dist).toFloat()
                    val eyeZ = (cos(az) * dist).toFloat()
                    camera.lookAt(
                        eyeX.toDouble(), 0.30, eyeZ.toDouble(),
                        0.0, 0.02, 0.0,
                        0.0, 1.0, 0.0
                    )
                    // Animation for this moment.
                    val animator = holder.animator
                    if (animator != null && animator.animationCount > 0) {
                        val key = latestActionKey.value
                        if (key != 0 && key != holder.lastActionKey) {
                            holder.lastActionKey = key
                            findAnim(holder.animNames, latestActionName.value)?.let {
                                holder.activeAnim = it
                                holder.activeAnimOneShot = !it.equals("Idle", ignoreCase = true)
                                holder.activeAnimStartNanos = frameTimeNanos
                            }
                        }
                        val wanted = when {
                            latestTalking.value && findAnim(holder.animNames, "Talk") != null -> "Talk"
                            else -> holder.activeAnim
                        }
                        val animName = findAnim(holder.animNames, wanted)
                            ?: findAnim(holder.animNames, "Idle")
                        if (animName != null) {
                            val idx = holder.animNames.indexOf(animName)
                            if (idx >= 0) {
                                val duration =
                                    animator.getAnimationDuration(idx).coerceAtLeast(0.1f)
                                val elapsedSec =
                                    ((frameTimeNanos - holder.activeAnimStartNanos) / 1_000_000_000f)
                                        .coerceAtLeast(0f)
                                if (holder.activeAnimOneShot &&
                                    !latestTalking.value &&
                                    animName == holder.activeAnim &&
                                    elapsedSec >= duration
                                ) {
                                    holder.activeAnim = "Idle"
                                    holder.activeAnimOneShot = false
                                    holder.activeAnimStartNanos = frameTimeNanos
                                    val idleName = findAnim(holder.animNames, "Idle")
                                    val idleIdx = if (idleName != null) holder.animNames.indexOf(idleName) else -1
                                    if (idleIdx >= 0) {
                                        animator.applyAnimation(idleIdx, 0f)
                                    } else {
                                        animator.applyAnimation(idx, 0f)
                                    }
                                } else {
                                    animator.applyAnimation(idx, elapsedSec % duration)
                                }
                                animator.updateBoneMatrices()
                            }
                        }
                    }
                    if (renderer.beginFrame(swapChain, frameTimeNanos)) {
                        renderer.render(view)
                        renderer.endFrame()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!holder.renderFailureReported) {
                    holder.renderFailureReported = true
                    latestAvailable.value(false)
                }
                break
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).also { textureView ->
                // Transparent TextureView: composites directly in the Compose
                // layer order, above the mansion background and below the HUD.
                val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                    isOpaque = false
                }
                holder.uiHelper = uiHelper
                try {
                    Utils.init()
                    Gltfio.init()
                    val engine = Engine.create()
                    val renderer = engine.createRenderer().apply {
                        clearOptions = Renderer.ClearOptions().apply {
                            clear = true
                        }
                    }
                    val scene = engine.createScene()
                    val view = engine.createView()
                    view.scene = scene
                    // Translucent view + transparent swapchain: the
                    // mansion behind the lion stays visible.
                    view.blendMode = View.BlendMode.TRANSLUCENT
                    // Sharper edges: 4x MSAA + FXAA. The model has no
                    // texture map (colour comes only from vertices), so
                    // this cleans up the silhouette but cannot add
                    // detail the file does not have.
                    view.setSampleCount(4)
                    view.setAntiAliasing(View.AntiAliasing.FXAA)
                    view.viewport = Viewport(0, 0, 1, 1)
                    val em = EntityManager.get()
                    val camEntity = em.create()
                    val camera = engine.createCamera(camEntity)
                    // Brighter than the old default (16, 1/125, 100):
                    // about two stops more light, so the lion is easy
                    // to see instead of dark.
                    camera.setExposure(8f, 1f / 125f, 100f)
                    camera.setProjection(40.0, 0.5, 0.05, 100.0, Camera.Fov.VERTICAL)
                    view.camera = camera
                    holder.camera = camera
                    holder.cameraEntity = camEntity
                    // Six directional lights, from all sides, so no part
                    // of him is ever black: the old 3-light setup left
                    // his back and the top of his mane in the dark (only
                    // the weak rim light reached them). Key and fill light
                    // the front, two strong lights light the back, one
                    // lights the crown of the mane, one fills from below.
                    // Back lights are much stronger than the front key:
                    // on the phone the back still rendered almost black
                    // with equal lights, so the back gets 2.5x the key
                    // plus a straight-on back light, and every direction
                    // is normalised so Filament reads it exactly.
                    val lights = mutableListOf<Int>()
                    fun addLight(
                        r: Float, g: Float, b: Float,
                        intensity: Float, dx: Float, dy: Float, dz: Float
                    ) {
                        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
                        val e = em.create()
                        LightManager.Builder(LightManager.Type.DIRECTIONAL)
                            .color(r, g, b)
                            .intensity(intensity)
                            .direction(dx / len, dy / len, dz / len)
                            .build(engine, e)
                        scene.addEntity(e)
                        lights.add(e)
                    }
                    addLight(1.0f, 0.95f, 0.85f, 250000f, 0.4f, -1.0f, -0.6f)
                    addLight(0.85f, 0.9f, 1.0f, 125000f, -0.6f, -0.4f, -0.8f)
                    addLight(1.0f, 0.9f, 0.7f, 100000f, 0.2f, 0.5f, 1.0f)
                    addLight(1.0f, 0.9f, 0.8f, 100000f, -0.5f, 0.3f, 1.0f)
                    addLight(1.0f, 0.9f, 0.75f, 80000f, 0.0f, 0.15f, 1.0f)
                    addLight(1.0f, 0.95f, 0.9f, 30000f, 0.1f, -1.0f, 0.3f)
                    addLight(0.9f, 0.95f, 1.0f, 20000f, 0.0f, 0.6f, -1.0f)
                    holder.lightEntities = lights
                    holder.engine = engine
                    holder.renderer = renderer
                    holder.scene = scene
                    holder.view = view
                    holder.assetLoader =
                        AssetLoader(engine, UbershaderProvider(engine), em)
                    holder.resourceLoader = ResourceLoader(engine)

                    uiHelper.renderCallback = object : UiHelper.RendererCallback {
                        override fun onNativeWindowChanged(surface: Surface) {
                            try {
                                holder.swapChain?.let { engine.destroySwapChain(it) }
                                holder.swapChain = engine.createSwapChain(surface, uiHelper.swapChainFlags)
                            } catch (_: Exception) {
                            }
                        }

                        override fun onDetachedFromSurface() {
                            try {
                                holder.swapChain?.let { engine.destroySwapChain(it) }
                            } catch (_: Exception) {
                            }
                            holder.swapChain = null
                        }

                        override fun onResized(width: Int, height: Int) {
                            view.viewport = Viewport(0, 0, width, height)
                            val aspect = if (height > 0) width.toDouble() / height else 0.5
                            camera.setProjection(40.0, aspect, 0.05, 100.0, Camera.Fov.VERTICAL)
                        }
                    }
                    uiHelper.attachTo(textureView)
                } catch (_: Exception) {
                    // Filament could not start on this device: fall back
                    // to the 2D lion instead of crashing the app.
                    textureView.post { reportLoad(false) }
                }
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            alive = false
            try {
                holder.uiHelper?.detach()
            } catch (_: Exception) {
            }
            try {
                holder.asset?.let { holder.assetLoader?.destroyAsset(it) }
            } catch (_: Exception) {
            }
            try {
                holder.resourceLoader?.destroy()
            } catch (_: Exception) {
            }
            try {
                holder.assetLoader?.destroy()
            } catch (_: Exception) {
            }
            try {
                holder.swapChain?.let { holder.engine?.destroySwapChain(it) }
            } catch (_: Exception) {
            }
            try {
                holder.view?.let { holder.engine?.destroyView(it) }
            } catch (_: Exception) {
            }
            try {
                holder.scene?.let { holder.engine?.destroyScene(it) }
            } catch (_: Exception) {
            }
            try {
                holder.renderer?.let { holder.engine?.destroyRenderer(it) }
            } catch (_: Exception) {
            }
            try {
                if (holder.cameraEntity != 0) {
                    EntityManager.get().destroy(holder.cameraEntity)
                }
                holder.lightEntities.forEach { EntityManager.get().destroy(it) }
            } catch (_: Exception) {
            }
            try {
                holder.engine?.destroy()
            } catch (_: Exception) {
            }
            holder.uiHelper = null
            holder.engine = null
            holder.swapChain = null
        }
    }
}
