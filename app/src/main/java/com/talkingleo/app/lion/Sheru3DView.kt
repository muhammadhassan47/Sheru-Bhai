package com.talkingleo.app.lion

import android.graphics.PixelFormat
import android.opengl.Matrix
import android.view.SurfaceHolder
import android.view.SurfaceView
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
import com.google.android.filament.SwapChainFlags
import com.google.android.filament.View
import com.google.android.filament.Viewport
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
            val h = holder
            val engine = h.engine
            val renderer = h.renderer
            val view = h.view
            val swapChain = h.swapChain
            val camera = h.camera
            if (engine == null || renderer == null || view == null ||
                swapChain == null || camera == null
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
                    val animator = h.animator
                    if (animator != null && animator.animationCount > 0) {
                        val key = latestActionKey.value
                        if (key != 0 && key != h.lastActionKey) {
                            h.lastActionKey = key
                            findAnim(h.animNames, latestActionName.value)?.let {
                                h.activeAnim = it
                                h.activeAnimStartNanos = frameTimeNanos
                            }
                        }
                        val wanted = when {
                            latestTalking.value && findAnim(h.animNames, "Talk") != null -> "Talk"
                            else -> h.activeAnim
                        }
                        val animName = findAnim(h.animNames, wanted)
                            ?: findAnim(h.animNames, "Idle")
                        if (animName != null) {
                            val idx = h.animNames.indexOf(animName)
                            val duration =
                                animator.getAnimationDuration(idx).coerceAtLeast(0.1f)
                            val elapsed =
                                ((frameTimeNanos - h.activeAnimStartNanos) / 1_000_000_000f) % duration
                            animator.applyAnimation(idx, elapsed)
                            animator.updateBoneMatrices()
                        }
                    }
                    if (renderer.beginFrame(swapChain)) {
                        renderer.render(view)
                        renderer.endFrame()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!h.renderFailureReported) {
                    h.renderFailureReported = true
                    latestAvailable.value(false)
                }
                break
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SurfaceView(ctx).also { surfaceView ->
                // Transparent surface: the mansion image drawn behind this
                // view stays visible around the lion.
                surfaceView.holder.setFormat(PixelFormat.TRANSLUCENT)
                surfaceView.setZOrderOnTop(false)
                surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        try {
                            val engine = holder.engine ?: return
                            if (holder.swapChain == null) {
                                holder.swapChain = engine.createSwapChain(
                                    holder.surface,
                                    SwapChainFlags.CONFIG_TRANSPARENT
                                )
                            }
                        } catch (_: Exception) {
                        }
                    }

                    override fun surfaceChanged(
                        holder: SurfaceHolder,
                        format: Int,
                        width: Int,
                        height: Int
                    ) {
                        try {
                            val engine = holder.engine ?: return
                            if (holder.swapChain == null) {
                                holder.swapChain = engine.createSwapChain(
                                    holder.surface,
                                    SwapChainFlags.CONFIG_TRANSPARENT
                                )
                            }
                            holder.view?.viewport = Viewport(0, 0, width, height)
                            val aspect = if (height > 0) width.toDouble() / height else 0.5
                            holder.camera?.setProjection(40.0, aspect, 0.05, 100.0)
                        } catch (_: Exception) {
                        }
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        try {
                            holder.swapChain?.let { holder.engine?.destroySwapChain(it) }
                        } catch (_: Exception) {
                        }
                        holder.swapChain = null
                    }
                })
                try {
                    Utils.init()
                    Gltfio.init()
                    val engine = Engine.create()
                    val renderer = engine.createRenderer()
                    val scene = engine.createScene()
                    val view = engine.createView()
                    view.scene = scene
                    // Translucent view + transparent swapchain: the
                    // mansion behind the lion stays visible.
                    view.blendMode = View.BlendMode.TRANSLUCENT
                    view.viewport = Viewport(0, 0, 1, 1)
                    val em = EntityManager.get()
                    val camEntity = em.create()
                    val camera = engine.createCamera(camEntity)
                    // Brighter than the old default (16, 1/125, 100):
                    // about two stops more light, so the lion is easy
                    // to see instead of dark.
                    camera.setExposure(8f, 1f / 125f, 100f)
                    camera.setProjection(40.0, 0.5, 0.05, 100.0)
                    view.camera = camera
                    holder.camera = camera
                    holder.cameraEntity = camEntity
                    // Three strong directional lights — a bright key, a
                    // cool fill, and a rim from behind so his outline
                    // stands out against the mansion.
                    val lights = mutableListOf<Int>()
                    fun addLight(
                        r: Float, g: Float, b: Float,
                        intensity: Float, dx: Float, dy: Float, dz: Float
                    ) {
                        val e = em.create()
                        LightManager.Builder(LightManager.Type.DIRECTIONAL)
                            .color(r, g, b)
                            .intensity(intensity)
                            .direction(dx, dy, dz)
                            .build(engine, e)
                        scene.addEntity(e)
                        lights.add(e)
                    }
                    addLight(1.0f, 0.95f, 0.85f, 60000f, 0.4f, -1.0f, -0.6f)
                    addLight(0.85f, 0.9f, 1.0f, 30000f, -0.6f, -0.4f, -0.8f)
                    addLight(1.0f, 0.9f, 0.7f, 20000f, 0.2f, 0.5f, 1.0f)
                    holder.lightEntities = lights
                    holder.engine = engine
                    holder.renderer = renderer
                    holder.scene = scene
                    holder.view = view
                    holder.assetLoader =
                        AssetLoader(engine, UbershaderProvider(engine), em)
                    holder.resourceLoader = ResourceLoader(engine)
                } catch (_: Exception) {
                    // Filament could not start on this device: fall back
                    // to the 2D lion instead of crashing the app.
                    surfaceView.post { reportLoad(false) }
                }
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            alive = false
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
            holder.engine = null
            holder.swapChain = null
        }
    }
}
