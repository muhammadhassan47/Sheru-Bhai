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
import com.google.android.filament.IndirectLight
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
import kotlin.math.sqrt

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
    var indirectLight: IndirectLight? = null
    var modelLoaded: Boolean = false
    var loadReported: Boolean = false
    var renderFailureReported: Boolean = false
    var activeAnim: String = "Idle"
    var activeAnimOneShot: Boolean = false
    var activeAnimStartNanos: Long = 0L
    var wasTalking: Boolean = false
    var lastActionKey: Int = 0
    // Toggleable accessories ("Glasses" and "GoldChain" nodes in the .glb):
    // the entity plus its original local transform, so hiding just scales
    // it to zero and showing restores it. Absent when the model has no
    // such node — then the toggle is a harmless no-op.
    var glassesEntity: Int = 0
    var glassesTransform: FloatArray? = null
    var chainEntity: Int = 0
    var chainTransform: FloatArray? = null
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
    onModelAvailable: (Boolean) -> Unit,
    // Which .glb in assets to load ("sheru.glb" by default). The Boli
    // screen passes an opponent file here (tiger.glb, bear.glb, ...).
    assetName: String = "sheru.glb",
    // Toggleable accessories (nodes named "Glasses" / "GoldChain" in the
    // .glb). Hidden by scaling the node to zero; harmless when the model
    // has no such node.
    showGlasses: Boolean = true,
    showChain: Boolean = true
) {
    val context = LocalContext.current
    val holder = remember { FilamentHolder() }
    var alive by remember { mutableStateOf(true) }
    val latestAzimuth = rememberUpdatedState(azimuthDeg)
    val latestTalking = rememberUpdatedState(isTalking)
    val latestActionName = rememberUpdatedState(actionName)
    val latestActionKey = rememberUpdatedState(actionKey)
    val latestAvailable = rememberUpdatedState(onModelAvailable)
    val latestShowGlasses = rememberUpdatedState(showGlasses)
    val latestShowChain = rememberUpdatedState(showChain)

    fun reportLoad(ok: Boolean) {
        if (!holder.loadReported) {
            holder.loadReported = true
            latestAvailable.value(ok)
        }
    }

    // Shows or hides one accessory node: restore its original transform
    // to show it, collapse it to zero size to hide it.
    fun applyAccessoryVisibility() {
        val engine = holder.engine ?: return
        if (!holder.modelLoaded) return
        val tm = engine.transformManager
        fun apply(entity: Int, orig: FloatArray?, visible: Boolean) {
            if (entity == 0 || orig == null) return
            val inst = try { tm.getInstance(entity) } catch (_: Exception) { 0 }
            if (inst == 0) return
            try {
                if (visible) {
                    tm.setTransform(inst, orig)
                } else {
                    val zero = FloatArray(16)
                    Matrix.setIdentityM(zero, 0)
                    Matrix.scaleM(zero, 0, 0f, 0f, 0f)
                    zero[12] = orig[12]
                    zero[13] = orig[13]
                    zero[14] = orig[14]
                    tm.setTransform(inst, zero)
                }
            } catch (_: Exception) {
            }
        }
        apply(holder.glassesEntity, holder.glassesTransform, latestShowGlasses.value)
        apply(holder.chainEntity, holder.chainTransform, latestShowChain.value)
    }

    // Re-apply the accessory toggles whenever they change.
    LaunchedEffect(showGlasses, showChain) {
        applyAccessoryVisibility()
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
                context.assets.open(assetName).use { it.readBytes() }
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
            // Remember the accessory nodes ("Glasses", "GoldChain") and
            // their original transforms, so the toggles can hide/show them.
            fun storeAccessory(name: String): Pair<Int, FloatArray?> {
                return try {
                    val e = asset.getFirstEntityByName(name)
                    if (e == 0) return 0 to null
                    val inst = tm.getInstance(e)
                    if (inst == 0) return 0 to null
                    val mat = FloatArray(16)
                    tm.getTransform(inst, mat)
                    e to mat
                } catch (_: Exception) {
                    0 to null
                }
            }
            val (gEnt, gMat) = storeAccessory("Glasses")
            holder.glassesEntity = gEnt
            holder.glassesTransform = gMat
            val (cEnt, cMat) = storeAccessory("GoldChain")
            holder.chainEntity = cEnt
            holder.chainTransform = cMat
            holder.modelLoaded = true
            true
        } catch (_: Exception) {
            false
        }
        if (!alive) return@LaunchedEffect
        if (ok) applyAccessoryVisibility()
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
                    // Pulled back slightly (dist = 2.35) and aimed slightly below
                    // origin (-0.11) so Sheru fits completely head-to-toe above
                    // the bottom action buttons.
                    val az = Math.toRadians(latestAzimuth.value.toDouble())
                    val dist = 2.35f
                    val eyeX = (sin(az) * dist).toFloat()
                    val eyeZ = (cos(az) * dist).toFloat()
                    camera.lookAt(
                        eyeX.toDouble(), 0.24, eyeZ.toDouble(),
                        0.0, -0.11, 0.0,
                        0.0, 1.0, 0.0
                    )
                    // Animation for this moment.
                    val animator = holder.animator
                    if (animator != null && animator.animationCount > 0) {
                        val talkingNow = latestTalking.value
                        if (talkingNow != holder.wasTalking) {
                            holder.wasTalking = talkingNow
                            holder.activeAnimStartNanos = frameTimeNanos
                            if (talkingNow) {
                                holder.activeAnim = "Idle"
                                holder.activeAnimOneShot = false
                            }
                        }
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
                            talkingNow && findAnim(holder.animNames, "Talk") != null -> "Talk"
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
                    // Standard PBR exposure (Sunny 16) paired with balanced
                    // directional + ambient lighting so highlights do not blow out.
                    camera.setExposure(16f, 1f / 125f, 100f)
                    camera.setProjection(40.0, 0.5, 0.05, 100.0, Camera.Fov.VERTICAL)
                    view.camera = camera
                    holder.camera = camera
                    holder.cameraEntity = camEntity
                    // Omnidirectional ambient light (IBL) fills shadows evenly on
                    // every side so the back and undersides never turn pitch black.
                    val indirectLight = IndirectLight.Builder()
                        .irradiance(1, floatArrayOf(1.0f, 1.0f, 1.0f))
                        .intensity(32_000f)
                        .build(engine)
                    scene.indirectLight = indirectLight
                    holder.indirectLight = indirectLight
                    // Symmetric front, back, and side directional lights of
                    // moderate intensity so all 360 degrees look natural and even.
                    val lights = mutableListOf<Int>()
                    fun addLight(
                        r: Float, g: Float, b: Float,
                        intensity: Float, dx: Float, dy: Float, dz: Float
                    ) {
                        val len = sqrt(dx * dx + dy * dy + dz * dz)
                        val e = em.create()
                        LightManager.Builder(LightManager.Type.DIRECTIONAL)
                            .color(r, g, b)
                            .intensity(intensity)
                            .direction(dx / len, dy / len, dz / len)
                            .build(engine, e)
                        scene.addEntity(e)
                        lights.add(e)
                    }
                    addLight(1.0f, 0.97f, 0.92f, 38_000f, 0.35f, -0.7f, -0.8f)
                    addLight(1.0f, 0.97f, 0.92f, 38_000f, -0.35f, -0.7f, 0.8f)
                    addLight(0.95f, 0.97f, 1.0f, 20_000f, 0.9f, -0.35f, 0.0f)
                    addLight(0.95f, 0.97f, 1.0f, 20_000f, -0.9f, -0.35f, 0.0f)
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
                holder.indirectLight?.let { holder.engine?.destroyIndirectLight(it) }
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
            holder.indirectLight = null
            holder.uiHelper = null
            holder.engine = null
            holder.swapChain = null
        }
    }
}
