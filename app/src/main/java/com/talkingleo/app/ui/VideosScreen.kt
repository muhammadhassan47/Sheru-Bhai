package com.talkingleo.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
// YouTube fallback (IFrame Player API via the android-youtube-player
// library): Google's official YouTube Android Player API is discontinued,
// so this is the policy-compliant way to play YouTube in an app — it
// plays through YouTube's own web player. Only used when Cloudinary
// fails AND the video has a youtubeId (see CloudinaryConfig.kt).
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import org.json.JSONArray

/** One video in Sheru's feed. The thumbnail is the poster/fallback —
 *  the real video streams from Cloudinary (see CloudinaryConfig.kt). */
private data class SheruVideo(
    val id: Int,
    val publicId: String,
    val title: String,
    val caption: String,
    val music: String,
    val imageRes: Int,
    val youtubeId: String?,
)

/** Videos come from CloudinaryConfig (public IDs, titles, captions,
 *  music, thumbnails, optional YouTube fallback IDs). Likes and comments
 *  start at 0 — only real likes and real comments from users are shown,
 *  never seeded or fake ones (Google Play's Deceptive Behavior policy
 *  bans fake engagement presented as real). */
private fun buildVideoList(): List<SheruVideo> {
    return VIDEOS.mapIndexed { idx, item ->
        SheruVideo(
            id = idx,
            publicId = item.publicId,
            title = item.title,
            caption = item.caption,
            music = item.music,
            imageRes = item.thumbnailRes,
            youtubeId = item.youtubeId,
        )
    }
}

/** The user's own comments on a video, stored in SharedPreferences so they
 *  survive app restarts. One JSON array of comment texts per video, keyed
 *  by the video's publicId (same pattern as CollectionUnlockRepository).
 *  Newest comment first. */
object UserCommentsRepository {
    private const val PREFS = "sheru_video_comments"

    fun load(context: Context, publicId: String): List<String> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("comments_$publicId", null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Adds [text] on top (newest first) and returns the updated list. */
    fun add(context: Context, publicId: String, text: String): List<String> {
        val updated = listOf(text) + load(context, publicId)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("comments_$publicId", arr.toString()).apply()
        return updated
    }
}

/** Formats a count the way social apps do: 3.6M, 845K, 12.4K, 987. */
private fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000 -> {
            val v = count / 1_000_000.0
            val s = if (v >= 10) v.toInt().toString()
            else "%.1f".format(v).trimEnd('0').trimEnd('.')
            "${s}M"
        }
        count >= 1_000 -> {
            val v = count / 1_000.0
            val s = if (v >= 100) v.toInt().toString()
            else "%.1f".format(v).trimEnd('0').trimEnd('.')
            "${s}K"
        }
        else -> count.toString()
    }
}

/**
 * Sheru's Videos tab — a real Shorts / TikTok / Reels style feed: one
 * full-screen video per page, swipe up/down to the next one, looping
 * forever (the list repeats, so it never ends). Double-tap to like with
 * the big heart pop, like button toggles, comments open a bottom sheet.
 * Videos stream from Cloudinary (ExoPlayer, adaptive HLS) when
 * CloudinaryConfig has a real cloud name; otherwise the thumbnail shows
 * as a poster, so the feed still looks good before any video is
 * uploaded. Mute is shared across the whole feed — unmute once and
 * every video plays with sound.
 */
@Composable
fun VideosScreen() {
    val videos = remember { buildVideoList() }
    // Fake-infinite scroll: 100 pages of the list, starting in the middle,
    // so the user can swipe up/down forever without hitting an end.
    val totalPages = videos.size * 100
    val startPage = videos.size * 50
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { totalPages }
    )
    // Like state per video id, kept in memory while the screen is open.
    val liked = remember { mutableStateMapOf<Int, Boolean>() }
    // ONE mute state for the whole feed: unmute once and every video —
    // the current one and the next ones after swiping — plays with sound.
    var muted by remember { mutableStateOf(true) }
    val context = LocalContext.current
    var commentsVideo by remember { mutableStateOf<SheruVideo?>(null) }
    // How many comments the user has added per video (loaded from
    // SharedPreferences once; bumped when they send one in the sheet).
    val userCommentCounts = remember {
        mutableStateMapOf<String, Int>().apply {
            videos.forEach { video ->
                put(video.publicId, UserCommentsRepository.load(context, video.publicId).size)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val video = videos[page % videos.size]
            val isLiked = liked[video.id] == true
            VideoPage(
                video = video,
                isCurrent = page == pagerState.currentPage,
                isLiked = isLiked,
                likeCount = if (isLiked) 1L else 0L,
                commentCount = (userCommentCounts[video.publicId] ?: 0).toLong(),
                muted = muted,
                onMuteToggle = { muted = !muted },
                onUnmute = { muted = false },
                onLikeToggle = { liked[video.id] = !isLiked },
                onDoubleTapLike = { if (!isLiked) liked[video.id] = true },
                onCommentClick = { commentsVideo = video },
                onShareClick = {
                    val text = "Watch \"${video.title}\" by Sheru Bhai 🦁👑 " +
                            "Can you beat him in Boli?"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    try {
                        context.startActivity(
                            Intent.createChooser(intent, "Share Sheru's video")
                        )
                    } catch (_: Exception) {
                    }
                }
            )
        }

        val sheetVideo = commentsVideo
        if (sheetVideo != null) {
            CommentsSheet(
                video = sheetVideo,
                onDismiss = { commentsVideo = null },
                onCommentAdded = { publicId ->
                    userCommentCounts[publicId] = (userCommentCounts[publicId] ?: 0) + 1
                }
            )
        }
    }
}

/** One full-screen video page in the feed.
 *  Only the current page plays its Cloudinary video (ExoPlayer, adaptive
 *  HLS, looped). Mute is feed-wide: the [muted] state lives in
 *  VideosScreen, so unmuting one video unmutes them all. If Cloudinary
 *  HLS and MP4 both fail and the video has a youtubeId, the YouTube
 *  IFrame player takes over (with all overlays hidden); otherwise the
 *  thumbnail shows instead, so the feed never shows a black screen. */
@Composable
private fun VideoPage(
    video: SheruVideo,
    isCurrent: Boolean,
    isLiked: Boolean,
    likeCount: Long,
    commentCount: Long,
    muted: Boolean,
    onMuteToggle: () -> Unit,
    onUnmute: () -> Unit,
    onLikeToggle: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Big double-tap heart animation (scale pop + fade).
    val heartScale = remember { Animatable(0f) }
    val heartAlpha = remember { Animatable(0f) }
    var heartTick by remember { mutableIntStateOf(0) }

    fun playBigHeart() {
        heartTick++
        scope.launch {
            heartAlpha.snapTo(1f)
            heartScale.snapTo(0.4f)
            heartScale.animateTo(1.15f, tween(220, easing = FastOutSlowInEasing))
            heartScale.animateTo(1f, tween(120))
            delay(400)
            heartAlpha.animateTo(0f, tween(300))
            heartScale.snapTo(0f)
        }
    }

    // Playback state. hasError and triedMp4Fallback are keyed ONLY on the
    // publicId (not on isCurrent): the player's error listener is created
    // once in the remember block below, so it must keep writing to the
    // SAME state objects for the whole life of the page. Both are reset in
    // LaunchedEffect(isCurrent) when the page becomes current again, so a
    // video that failed once is retried from HLS on the next visit.
    var hasError by remember(video.publicId) { mutableStateOf(false) }
    var triedMp4Fallback by remember(video.publicId) { mutableStateOf(false) }
    // True once Cloudinary HLS *and* MP4 both failed for this video and
    // it has a youtubeId: the YouTube IFrame player takes over instead of
    // the thumbnail. Keyed on publicId only, like the states above — the
    // player's error listener is created once and must keep writing to
    // the SAME state objects for the whole life of the page. Once set it
    // stays for the session; returning to the page shows YouTube again.
    var showYouTube by remember(video.publicId) { mutableStateOf(false) }
    var isPlaying by remember(video.publicId) { mutableStateOf(true) }
    // True while the player is buffering (e.g. slow internet) — shows the
    // loading spinner in the centre until the video actually plays.
    var isBuffering by remember(video.publicId) { mutableStateOf(true) }
    val showPlayer = isCurrent && CloudinaryConfig.isConfigured && !hasError

    // One stable ExoPlayer per page, held at page level (NOT inside the
    // showPlayer branch) so the tap-to-play/pause handler, the mute button
    // and the seek bar all talk to the SAME instance for the whole life of
    // the page. Created once; released when the page leaves composition.
    // Neighbour pages (the pager composes current ± 1) hold a player too,
    // so swiping stays smooth — only the current page actually plays.
    val player: ExoPlayer? = remember(video.publicId) {
        if (!CloudinaryConfig.isConfigured) null else {
            // Adaptive HLS stream (Cloudinary sp_auto): ExoPlayer picks the
            // rendition that fits the connection and adapts if it slows
            // down, so playback stops buffering on wifi. A bigger buffer
            // (30s min / 60s max) keeps these short videos smooth.
            val streamUrl = CloudinaryConfig.videoUrl(video.publicId)
            ExoPlayer.Builder(context)
                .setLoadControl(
                    DefaultLoadControl.Builder()
                        .setBufferDurationsMs(
                            30_000, // minBufferMs
                            60_000, // maxBufferMs
                            2_500,  // bufferForPlaybackMs
                            5_000   // bufferForPlaybackAfterRebufferMs
                        )
                        .build()
                )
                .build().apply {
                    setMediaItem(MediaItem.fromUri(streamUrl))
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = if (muted) 0f else 1f
                    addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            // HLS failed: fall back to the plain MP4 once
                            // for this visit. If that fails too, fall back
                            // to YouTube when this video has a youtubeId;
                            // only with no youtubeId do we show the
                            // thumbnail fallback (hasError).
                            if (!triedMp4Fallback) {
                                triedMp4Fallback = true
                                setMediaItem(
                                    MediaItem.fromUri(
                                        CloudinaryConfig.videoUrlMp4(video.publicId)
                                    )
                                )
                                prepare()
                            } else if (video.youtubeId != null) {
                                showYouTube = true
                            } else {
                                hasError = true
                            }
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            isBuffering = playbackState == Player.STATE_BUFFERING
                        }
                    })
                    prepare()
                }
        }
    }
    DisposableEffect(player) {
        onDispose { player?.release() }
    }
    // Keep every composed page's player volume in sync with the feed-wide
    // mute state: a neighbour page's player may have been created while
    // muted, and unmuting from any page (or the volume keys) must reach it.
    LaunchedEffect(muted) {
        player?.volume = if (muted) 0f else 1f
    }
    // Only the current page plays. When a page becomes current it resumes
    // playing (TikTok behaviour); if the player went idle after an error,
    // retry from the start — HLS again, with the MP4 fallback armed —
    // so a video that failed once can start on the next visit.
    LaunchedEffect(isCurrent) {
        val p = player ?: return@LaunchedEffect
        if (isCurrent) {
            // A page that fell back to YouTube stays on YouTube for this
            // session — do NOT retry Cloudinary behind its back, or the
            // ExoPlayer could start playing audio under the YouTube video.
            if (!showYouTube) {
                if (p.playbackState == Player.STATE_IDLE) {
                    triedMp4Fallback = false
                    hasError = false
                    p.setMediaItem(MediaItem.fromUri(CloudinaryConfig.videoUrl(video.publicId)))
                    p.prepare()
                }
                isPlaying = true
                p.playWhenReady = true
            }
        } else {
            p.playWhenReady = false
        }
    }

    // Hardware volume keys unmute the video: MainActivity bumps
    // VideoVolumeBus.unmuteRequests on a volume up/down press while the
    // Videos tab is active. Only the current page reacts — neighbour
    // pages ignore the signal (isCurrent is false for them).
    val unmuteSignal by VideoVolumeBus.unmuteRequests.collectAsState()
    LaunchedEffect(unmuteSignal) {
        if (unmuteSignal > 0 && isCurrent) {
            // Unmutes the whole feed (shared state), not just this page.
            onUnmute()
            player?.volume = 1f
        }
    }

    // Play/pause flash icon (centre, TikTok style).
    val flashScale = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }
    var flashIcon by remember { mutableStateOf(Icons.Filled.Pause) }
    var flashTick by remember { mutableIntStateOf(0) }

    fun playFlashIcon(icon: ImageVector) {
        flashIcon = icon
        flashTick++
        scope.launch {
            flashAlpha.snapTo(0.85f)
            flashScale.snapTo(0.7f)
            flashScale.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
            delay(350)
            flashAlpha.animateTo(0f, tween(250))
            flashScale.snapTo(0f)
        }
    }

    fun togglePlayPause() {
        val p = player ?: return
        val nowPlaying = !isPlaying
        isPlaying = nowPlaying
        p.playWhenReady = nowPlaying
        playFlashIcon(if (nowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow)
    }

    // YouTube fallback: only when Cloudinary HLS *and* MP4 both failed
    // for this video AND it has a youtubeId (null until the user sends
    // the YouTube links). While the YouTube player shows, showOverlays is
    // false — EVERY overlay on the page (gradients, tap gestures, sound
    // button, title/caption, like/comment/share rail, seek bar) is hidden
    // so nothing sits on top of the YouTube player, per the IFrame terms.
    // The YouTube player has its own controls and volume; the feed-wide
    // shared mute state applies to Cloudinary pages only. The YouTube
    // view only exists while this page is current, so it is created fresh
    // (and released) on every visit.
    val youtubeId = video.youtubeId
    val showYouTubePlayer = isCurrent && showYouTube && youtubeId != null
    val showOverlays = !showYouTubePlayer

    Box(modifier = Modifier.fillMaxSize()) {
        if (showYouTubePlayer && youtubeId != null) {
            AndroidView(
                factory = { ctx ->
                    YouTubePlayerView(ctx).apply {
                        addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                            override fun onReady(youTubePlayer: YouTubePlayer) {
                                // Muted autoplay: WebView blocks autoplay
                                // with sound, so start muted — the user
                                // unmutes with YouTube's own volume
                                // control. Loops on end, like the
                                // Cloudinary player.
                                youTubePlayer.mute()
                                youTubePlayer.loadVideo(youtubeId, 0f)
                            }

                            override fun onStateChange(
                                youTubePlayer: YouTubePlayer,
                                state: PlayerConstants.PlayerState
                            ) {
                                if (state == PlayerConstants.PlayerState.ENDED) {
                                    youTubePlayer.seekTo(0f)
                                    youTubePlayer.play()
                                }
                            }
                        })
                    }
                },
                onRelease = { it.release() },
                modifier = Modifier.fillMaxSize()
            )
        } else if (showPlayer) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Fallback poster: Cloudinary not configured yet, this page is
            // not the current one, or the video failed to load.
            Image(
                painter = painterResource(video.imageRes),
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        // Dark gradients top + bottom so text and buttons stay readable.
        // Hidden while the YouTube player shows (nothing may cover it).
        if (showOverlays) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )
        }

        // Single tap toggles play/pause; double-tap likes. detectTapGestures
        // waits out the double-tap timeout, so a double-tap never also fires
        // onTap, and swipes still scroll the pager.
        // Hidden while the YouTube player shows, so taps reach the
        // YouTube player's own controls instead of ours.
        if (showOverlays) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(video.id) {
                    detectTapGestures(
                        onTap = { togglePlayPause() },
                        onDoubleTap = {
                            onDoubleTapLike()
                            playBigHeart()
                        }
                    )
                }
        )
        }

        // Play/pause flash icon in the centre on single tap (TikTok style).
        if (flashTick > 0 && showOverlays) {
            Icon(
                imageVector = flashIcon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .size(84.dp)
                    .align(Alignment.Center)
                    .graphicsLayer {
                        scaleX = flashScale.value
                        scaleY = flashScale.value
                        alpha = flashAlpha.value
                    }
            )
        }

        // Big heart that pops in the centre on double-tap.
        if (heartTick > 0 && showOverlays) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF3040),
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.Center)
                    .graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                        alpha = heartAlpha.value
                    }
            )
        }

        // Loading spinner while the video buffers (slow internet) — only
        // while a real video is playing, never on the thumbnail fallback
        // or the YouTube player.
        if (showPlayer && isBuffering && showOverlays) {
            CircularProgressIndicator(
                color = Color(0xFFFFD54F),
                strokeWidth = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.Center)
            )
        }

        // Top-right: mute/unmute (only while a video is playing). The volume
        // is set IMPERATIVELY on the same stable player instance right inside
        // the click — never via a LaunchedEffect alone — so every tap flips
        // both the feed-wide state and the player's volume together, and
        // the icon always matches the actual volume.
        if (showPlayer && showOverlays) {
            IconButton(
                onClick = {
                    val p = player ?: return@IconButton
                    val newMuted = !muted
                    onMuteToggle()
                    p.volume = if (newMuted) 0f else 1f
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp, top = 72.dp)
                    .size(36.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(
                    imageVector = if (muted) Icons.Filled.VolumeOff
                    else Icons.Filled.VolumeUp,
                    contentDescription = if (muted) "Unmute" else "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom-left: who posted it, title, caption, music line.
        // Hidden while the YouTube player shows.
        if (showOverlays) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 76.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color(0xFFFFD54F), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🦁", fontSize = 18.sp, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "@sheru.bhai",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            Text(
                text = video.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = video.caption,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = video.music,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        }

        // Right action rail: like / comment / share, like the real apps.
        // Hidden while the YouTube player shows.
        if (showOverlays) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite
                        else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) Color(0xFFFE2C55) else Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                if (likeCount > 0) {
                    Text(
                        text = formatCount(likeCount),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onCommentClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubble,
                        contentDescription = "Comments",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                if (commentCount > 0) {
                    Text(
                        text = formatCount(commentCount),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Share",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        }

        // Red seek bar: thin progress line just above the bottom nav.
        // Drag it to seek forward/backward in the video.
        if (showPlayer && showOverlays) {
            VideoSeekBar(
                player = player,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 88.dp)
            )
        }
    }
}

/** Thin red seek bar (TikTok style) just above the bottom navigation.
 *  Shows playback progress and lets the user drag to seek forward or
 *  backward. Polls the player's position ~5x/sec; while the user drags,
 *  polled updates are ignored so the bar follows the finger instead of
 *  fighting it. Kept in its own composable so the 200ms polling only
 *  recomposes this small bar, never the whole video page. */
@Composable
private fun VideoSeekBar(
    player: ExoPlayer?,
    modifier: Modifier = Modifier,
) {
    val seekRed = Color(0xFFFE2C55)
    var progress by remember { mutableFloatStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var barWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val shownFraction = (if (isScrubbing) scrubFraction else progress).coerceIn(0f, 1f)

    // Poll position while the page is alive; skipped while dragging.
    LaunchedEffect(player) {
        val p = player ?: return@LaunchedEffect
        while (true) {
            if (!isScrubbing) {
                val dur = p.duration
                progress = if (dur > 0) {
                    (p.currentPosition.toFloat() / dur).coerceIn(0f, 1f)
                } else 0f
            }
            delay(200)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp) // generous touch target; the line itself is 3dp
            .onSizeChanged { barWidthPx = it.width }
            .pointerInput(player) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (barWidthPx > 0) {
                            isScrubbing = true
                            scrubFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        if (barWidthPx > 0) {
                            scrubFraction =
                                (change.position.x / barWidthPx).coerceIn(0f, 1f)
                        }
                    },
                    onDragEnd = {
                        val p = player
                        val dur = p?.duration ?: 0L
                        if (p != null && dur > 0) {
                            p.seekTo((scrubFraction * dur).toLong())
                            progress = scrubFraction
                        }
                        isScrubbing = false
                    },
                    onDragCancel = { isScrubbing = false }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Track.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.35f))
        )
        // Played portion.
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(shownFraction)
                .height(3.dp)
                .background(seekRed)
        )
        // Thumb, only while dragging.
        if (isScrubbing) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset {
                        val thumbPx = with(density) { 6.dp.toPx() }
                        IntOffset(
                            ((shownFraction * barWidthPx) - thumbPx).roundToInt(),
                            0
                        )
                    }
                    .size(12.dp)
                    .background(seekRed, CircleShape)
            )
        }
    }
}

/** Comments bottom sheet for a video: ONLY the user's own real comments
 *  (stored in SharedPreferences, newest first, author "@you"). No fake
 *  or seeded comments — Google Play's Deceptive Behavior policy bans
 *  fake engagement presented as real. Every comment can be liked and
 *  replied to. The user can add their own comment from the input row
 *  pinned at the bottom; the count in the title is their real comments. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    video: SheruVideo,
    onDismiss: () -> Unit,
    onCommentAdded: (String) -> Unit,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // The sheet opens fully expanded so the input row is never below the
    // fold (see the keyboard note on the Column below).
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // The user's own comments, each with a stable id — a new comment goes
    // on top, so plain list indices would shift and steal like state.
    var userCommentItems by remember(video.publicId) {
        mutableStateOf(
            UserCommentsRepository.load(context, video.publicId)
                .mapIndexed { i, text -> "mine_$i" to text }
        )
    }
    var userIdCounter by remember { mutableIntStateOf(userCommentItems.size) }
    var replyIdCounter by remember { mutableIntStateOf(0) }
    // Like state per comment/reply id, in memory while the sheet is open.
    val likedComments = remember { mutableStateMapOf<String, Boolean>() }
    // Replies the user adds, keyed by the parent comment's id.
    val userReplies = remember { mutableStateMapOf<String, List<DisplayComment>>() }
    // Which comment currently has its reply box open, if any.
    var replyingTo by remember { mutableStateOf<String?>(null) }
    var replyDraft by remember { mutableStateOf("") }
    var draft by remember(video.publicId) { mutableStateOf("") }

    // Display list: only the user's real comments (newest on top).
    // Likes on a comment start at 0 and count up only when tapped.
    val displayComments = remember(userCommentItems) {
        userCommentItems.map { (id, text) ->
            DisplayComment(id, "@you", text)
        }
    }
    val totalCommentCount = userCommentItems.size

    fun sendComment() {
        val text = draft.trim()
        if (text.isBlank()) return
        val id = "mine_new_${userIdCounter++}"
        userCommentItems = listOf(id to text) + userCommentItems
        UserCommentsRepository.add(context, video.publicId, text)
        draft = ""
        keyboardController?.hide()
        onCommentAdded(video.publicId)
    }

    fun sendReply(parentId: String) {
        val text = replyDraft.trim()
        if (text.isBlank()) return
        val reply = DisplayComment("reply_${replyIdCounter++}", "@you", text)
        userReplies[parentId] = (userReplies[parentId] ?: emptyList()) + reply
        replyDraft = ""
        replyingTo = null
        keyboardController?.hide()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1210),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        // KEYBOARD FIX: the old layout had a fixed-height list (420dp) and
        // the activity had no windowSoftInputMode, so when the keyboard
        // opened the input row was pushed behind it and imePadding() had
        // nothing to work with. Now the sheet content is 92% of the screen
        // tall and the list takes the flexible weight; with adjustResize
        // on the activity (see AndroidManifest), opening the keyboard
        // shrinks the content area via imePadding(), the list absorbs the
        // shrink, and the input row stays pinned just above the keyboard.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (totalCommentCount > 0)
                    "Comments • ${formatCount(totalCommentCount.toLong())}"
                else "Comments",
                color = Color(0xFFFFD54F),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = video.title,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (displayComments.isEmpty()) {
                    item {
                        Text(
                            text = "Be the first to comment! 🦁",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }
                items(displayComments, key = { it.id }) { comment ->
                    CommentThread(
                        comment = comment,
                        userReplies = userReplies[comment.id] ?: emptyList(),
                        isLiked = likedComments[comment.id] == true,
                        onLikeToggle = {
                            likedComments[comment.id] =
                                !(likedComments[comment.id] == true)
                        },
                        isReplyLiked = { replyId -> likedComments[replyId] == true },
                        onReplyLikeToggle = { replyId ->
                            likedComments[replyId] = !(likedComments[replyId] == true)
                        },
                        replyBoxOpen = replyingTo == comment.id,
                        replyDraft = replyDraft,
                        onReplyDraftChange = { replyDraft = it },
                        onReplyClick = {
                            replyingTo =
                                if (replyingTo == comment.id) null else comment.id
                            replyDraft = ""
                        },
                        onSendReply = { sendReply(comment.id) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            // Input row pinned at the bottom of the sheet: type a comment
            // and send it — it appears at the top of the list and is saved
            // on the device, so it is still there after a restart.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = "Add a comment…",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendComment() }),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                        disabledContainerColor = Color.White.copy(alpha = 0.08f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        cursorColor = Color(0xFFFFD54F),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { sendComment() },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Send,
                        contentDescription = "Send comment",
                        tint = if (draft.isNotBlank()) Color(0xFFFFD54F)
                        else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/** One comment as shown in the sheet — a stable id so likes and replies
 *  stay attached to the right comment even when a new comment is added
 *  on top and the list shifts. Likes start at 0 (real taps only). */
private data class DisplayComment(
    val id: String,
    val username: String,
    val text: String,
)

/** One comment row: avatar, name, text, a like button (heart + count)
 *  and — for top-level comments — a Reply button. Replies are rendered
 *  smaller (isReply) and get a like button only, no nested replies. */
@Composable
private fun CommentRow(
    comment: DisplayComment,
    isLiked: Boolean,
    onLikeToggle: () -> Unit,
    onReplyClick: (() -> Unit)?,
    isReply: Boolean = false,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(if (isReply) 28.dp else 38.dp)
                .background(Color(0xFFFFD54F), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = comment.username.drop(1).take(1).uppercase(),
                color = Color(0xFF4E342E),
                fontSize = if (isReply) 12.sp else 16.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = comment.username,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = if (isReply) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = comment.text,
                color = Color.White,
                fontSize = if (isReply) 13.sp else 14.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite
                        else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) Color(0xFFFE2C55)
                        else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                // Like count: only shown once someone actually liked it
                // (starts at 0 — no number beside the heart until then).
                if (isLiked) {
                    Text(
                        text = "1",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                if (onReplyClick != null) {
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Reply",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.clickable { onReplyClick() }
                    )
                }
            }
        }
    }
}

/** A top-level comment with its reply thread underneath: the user's own
 *  replies, all indented, plus the reply input box when Reply was tapped
 *  on this comment. */
@Composable
private fun CommentThread(
    comment: DisplayComment,
    userReplies: List<DisplayComment>,
    isLiked: Boolean,
    onLikeToggle: () -> Unit,
    isReplyLiked: (String) -> Boolean,
    onReplyLikeToggle: (String) -> Unit,
    replyBoxOpen: Boolean,
    replyDraft: String,
    onReplyDraftChange: (String) -> Unit,
    onReplyClick: () -> Unit,
    onSendReply: () -> Unit,
) {
    Column {
        CommentRow(
            comment = comment,
            isLiked = isLiked,
            onLikeToggle = onLikeToggle,
            onReplyClick = onReplyClick,
        )
        val allReplies = userReplies
        allReplies.forEach { reply ->
            Box(
                modifier = Modifier.padding(start = 48.dp, top = 10.dp)
            ) {
                CommentRow(
                    comment = reply,
                    isLiked = isReplyLiked(reply.id),
                    onLikeToggle = { onReplyLikeToggle(reply.id) },
                    onReplyClick = null,
                    isReply = true,
                )
            }
        }
        if (replyBoxOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = replyDraft,
                    onValueChange = onReplyDraftChange,
                    placeholder = {
                        Text(
                            text = "Reply to ${comment.username}…",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSendReply() }),
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.08f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                        disabledContainerColor = Color.White.copy(alpha = 0.08f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        cursorColor = Color(0xFFFFD54F),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onSendReply,
                    enabled = replyDraft.isNotBlank(),
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Send,
                        contentDescription = "Send reply",
                        tint = if (replyDraft.isNotBlank()) Color(0xFFFFD54F)
                        else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
